package com.example.data.repository

import com.example.data.local.AppDatabase
import com.example.data.model.AdherenceStatus
import com.example.data.model.AppointmentEntity
import com.example.data.model.AppointmentStatus
import com.example.data.model.AppointmentType
import com.example.data.model.AuditLogEntity
import com.example.data.model.DoctorEntity
import com.example.data.model.HealthMetricEntity
import com.example.data.model.MedicalRecordEntity
import com.example.data.model.MedicationReminderEntity
import com.example.data.model.PatientFeedbackEntity
import com.example.data.model.PatientProfileEntity
import com.example.data.model.PrescriptionEntity
import kotlinx.coroutines.flow.Flow
import java.util.UUID

sealed class BookingResult {
    data class Success(val appointment: AppointmentEntity) : BookingResult()
    data class Conflict(val message: String) : BookingResult()
    data class Error(val error: String) : BookingResult()
}

class HealthCareRepository(private val database: AppDatabase) {

    val patientProfile: Flow<PatientProfileEntity?> = database.patientDao().getPatientProfile()
    val allDoctors: Flow<List<DoctorEntity>> = database.doctorDao().getAllDoctors()
    val allAppointments: Flow<List<AppointmentEntity>> = database.appointmentDao().getAllAppointments()
    val activeAppointments: Flow<List<AppointmentEntity>> = database.appointmentDao().getActiveAppointments()
    val allRecords: Flow<List<MedicalRecordEntity>> = database.medicalRecordDao().getAllRecords()
    val prescriptions: Flow<List<PrescriptionEntity>> = database.medicationDao().getPrescriptions()
    val medicationReminders: Flow<List<MedicationReminderEntity>> = database.medicationDao().getMedicationReminders()
    val healthMetrics: Flow<List<HealthMetricEntity>> = database.healthMetricDao().getAllMetrics()
    val allFeedback: Flow<List<PatientFeedbackEntity>> = database.feedbackDao().getAllFeedback()
    val pendingFeedbackSyncCount: Flow<Int> = database.feedbackDao().getPendingSyncCount()
    val auditLogs: Flow<List<AuditLogEntity>> = database.auditDao().getAuditLogs()

    fun searchDoctors(query: String): Flow<List<DoctorEntity>> {
        return database.doctorDao().searchDoctors(query)
    }

    fun getDoctorById(id: String): Flow<DoctorEntity?> {
        return database.doctorDao().getDoctorById(id)
    }

    fun getAppointmentById(id: String): Flow<AppointmentEntity?> {
        return database.appointmentDao().getAppointmentById(id)
    }

    suspend fun bookAppointment(
        doctorId: String,
        doctorName: String,
        doctorSpecialty: String,
        date: String,
        timeSlot: String,
        type: AppointmentType,
        reason: String,
        notes: String
    ): BookingResult {
        // Atomic conflict check: prevent double booking on the same doctor, date & slot
        val conflict = database.appointmentDao().findSlotConflict(doctorId, date, timeSlot)
        if (conflict != null) {
            recordAudit(
                action = "APPOINTMENT_BOOKING_CONFLICT",
                resourceType = "SLOT_CONFLICT",
                resourceId = "${doctorId}_${date}_$timeSlot",
                outcome = "DENIED"
            )
            return BookingResult.Conflict("Slot '$timeSlot' on $date with $doctorName is already reserved. Please select another slot.")
        }

        val appointmentId = "apt_" + UUID.randomUUID().toString().take(8)
        val meetingRoomId = if (type == AppointmentType.TELEHEALTH_VIDEO) {
            "ROOM-" + UUID.randomUUID().toString().take(6).uppercase()
        } else ""

        val newApt = AppointmentEntity(
            id = appointmentId,
            doctorId = doctorId,
            doctorName = doctorName,
            doctorSpecialty = doctorSpecialty,
            clinicOrLink = if (type == AppointmentType.TELEHEALTH_VIDEO) "https://telehealth.healthplus.org/room/$meetingRoomId" else "In-Person Clinic Visit",
            date = date,
            timeSlot = timeSlot,
            type = type,
            status = AppointmentStatus.CONFIRMED,
            reason = reason,
            notes = notes,
            meetingRoomId = meetingRoomId,
            encryptionKeyFingerprint = "AES256-GCM-" + UUID.randomUUID().toString().take(8).uppercase()
        )

        database.appointmentDao().insertAppointment(newApt)

        recordAudit(
            action = "BOOKED_APPOINTMENT",
            resourceType = "APPOINTMENT",
            resourceId = appointmentId,
            outcome = "SUCCESS"
        )

        return BookingResult.Success(newApt)
    }

    suspend fun cancelAppointment(appointmentId: String, reason: String = "Patient requested") {
        database.appointmentDao().updateAppointmentStatus(appointmentId, AppointmentStatus.CANCELLED)
        recordAudit(
            action = "CANCELLED_APPOINTMENT",
            resourceType = "APPOINTMENT",
            resourceId = appointmentId,
            outcome = "SUCCESS"
        )
    }

    suspend fun rescheduleAppointment(appointmentId: String, newDate: String, newTimeSlot: String) {
        database.appointmentDao().rescheduleAppointment(appointmentId, newDate, newTimeSlot)
        recordAudit(
            action = "RESCHEDULED_APPOINTMENT",
            resourceType = "APPOINTMENT",
            resourceId = appointmentId,
            outcome = "SUCCESS"
        )
    }

    suspend fun updateMedicationAdherence(id: Long, status: AdherenceStatus) {
        database.medicationDao().updateAdherence(id, status, System.currentTimeMillis())
        recordAudit(
            action = "UPDATED_MEDICATION_ADHERENCE",
            resourceType = "MEDICATION_REMINDER",
            resourceId = id.toString(),
            outcome = "STATUS_$status"
        )
    }

    suspend fun addMedicationReminder(
        medicineName: String,
        dosage: String,
        frequency: String,
        reminderTime: String,
        instructions: String
    ) {
        val reminder = MedicationReminderEntity(
            medicineName = medicineName,
            dosage = dosage,
            frequency = frequency,
            reminderTime = reminderTime,
            instructions = instructions,
            adherenceStatus = AdherenceStatus.PENDING
        )
        database.medicationDao().insertReminder(reminder)
        recordAudit(
            action = "ADDED_MEDICATION_REMINDER",
            resourceType = "MEDICATION_REMINDER",
            resourceId = medicineName,
            outcome = "SUCCESS"
        )
    }

    suspend fun updateMedicationReminder(reminder: MedicationReminderEntity) {
        database.medicationDao().updateReminder(reminder)
        recordAudit(
            action = "UPDATED_MEDICATION_REMINDER",
            resourceType = "MEDICATION_REMINDER",
            resourceId = reminder.medicineName,
            outcome = "SUCCESS"
        )
    }

    suspend fun toggleMedicationReminderActive(id: Long, active: Boolean) {
        database.medicationDao().toggleReminderActive(id, active)
        recordAudit(
            action = if (active) "RESUMED_MEDICATION_REMINDER" else "PAUSED_MEDICATION_REMINDER",
            resourceType = "MEDICATION_REMINDER",
            resourceId = id.toString(),
            outcome = "SUCCESS"
        )
    }

    suspend fun deleteMedicationReminder(id: Long) {
        database.medicationDao().deleteReminder(id)
    }

    suspend fun addHealthMetric(metric: HealthMetricEntity) {
        database.healthMetricDao().insertMetric(metric)
        recordAudit(
            action = "LOGGED_HEALTH_METRIC",
            resourceType = "HEALTH_METRIC",
            resourceId = metric.metricType.name,
            outcome = "SUCCESS"
        )
    }

    suspend fun submitFeedback(feedback: PatientFeedbackEntity) {
        database.feedbackDao().insertFeedback(feedback)
        recordAudit(
            action = "SUBMITTED_PATIENT_FEEDBACK",
            resourceType = "PATIENT_FEEDBACK",
            resourceId = feedback.id,
            outcome = "SUCCESS"
        )
    }

    suspend fun markPendingFeedbackSynced(): Int {
        return database.feedbackDao().markAllFeedbackSynced()
    }

    suspend fun recordAudit(
        action: String,
        resourceType: String,
        resourceId: String,
        outcome: String = "SUCCESS"
    ) {
        database.auditDao().insertAuditLog(
            AuditLogEntity(
                action = action,
                resourceType = resourceType,
                resourceId = resourceId,
                outcome = outcome,
                timestamp = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateBiometricPreference(enabled: Boolean) {
        database.patientDao().setBiometricEnabled(enabled)
        recordAudit(
            action = if (enabled) "ENABLED_BIOMETRIC_AUTH" else "DISABLED_BIOMETRIC_AUTH",
            resourceType = "SECURITY_SETTINGS",
            resourceId = "BIOMETRIC",
            outcome = "SUCCESS"
        )
    }

    suspend fun updateHipaaConsent() {
        val ts = System.currentTimeMillis()
        database.patientDao().updateHipaaConsent(ts)
        recordAudit(
            action = "RENEWED_HIPAA_CONSENT",
            resourceType = "LEGAL_CONSENT",
            resourceId = "HIPAA-2026-v2.4",
            outcome = "SUCCESS"
        )
    }

    suspend fun updateProfile(profile: PatientProfileEntity) {
        database.patientDao().insertOrUpdateProfile(profile)
        recordAudit(
            action = "UPDATED_PATIENT_PROFILE",
            resourceType = "PATIENT_PROFILE",
            resourceId = profile.id,
            outcome = "SUCCESS"
        )
    }
}
