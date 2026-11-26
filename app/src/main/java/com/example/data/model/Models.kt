package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class AppointmentType {
    IN_PERSON,
    TELEHEALTH_VIDEO
}

enum class AppointmentStatus {
    CONFIRMED,
    IN_PROGRESS,
    COMPLETED,
    CANCELLED
}

enum class RecordType {
    LAB_REPORT,
    CLINICAL_NOTE,
    IMMUNIZATION,
    DIAGNOSTIC_IMAGING,
    DISCHARGE_SUMMARY,
    PRESCRIPTION
}

enum class RecordProvenance {
    CLINICIAN_VERIFIED,
    HOSPITAL_IMPORTED,
    PATIENT_ENTERED
}

enum class AdherenceStatus {
    PENDING,
    TAKEN,
    SNOOZED,
    SKIPPED
}

enum class MetricType {
    BLOOD_PRESSURE,
    HEART_RATE,
    BLOOD_SUGAR,
    SPO2,
    WEIGHT
}

enum class FeedbackSyncStatus {
    PENDING_SYNC,
    SYNCED
}

@Entity(tableName = "patient_profile")
data class PatientProfileEntity(
    @PrimaryKey val id: String = "pat_default_01",
    val fullName: String,
    val email: String,
    val phone: String,
    val dateOfBirth: String,
    val bloodGroup: String,
    val allergies: String,
    val emergencyContactName: String,
    val emergencyContactPhone: String,
    val isBiometricEnabled: Boolean = true,
    val hipaaConsentAcceptedAt: Long = System.currentTimeMillis(),
    val pinHash: String = "1234"
)

@Entity(tableName = "doctors")
data class DoctorEntity(
    @PrimaryKey val id: String,
    val name: String,
    val specialty: String,
    val qualification: String,
    val experienceYears: Int,
    val rating: Float,
    val reviewCount: Int,
    val clinicName: String,
    val clinicAddress: String,
    val consultationFee: Double,
    val consultationTypes: String, // "IN_PERSON,TELEHEALTH_VIDEO"
    val avatarResName: String = "",
    val availableDays: String, // "Mon, Wed, Fri"
    val availableSlots: String // comma-separated time slots e.g. "09:00 AM,10:30 AM,02:00 PM,04:30 PM"
)

@Entity(tableName = "appointments")
data class AppointmentEntity(
    @PrimaryKey val id: String,
    val patientId: String = "pat_default_01",
    val doctorId: String,
    val doctorName: String,
    val doctorSpecialty: String,
    val clinicOrLink: String,
    val date: String, // "YYYY-MM-DD"
    val timeSlot: String, // "10:30 AM"
    val type: AppointmentType,
    val status: AppointmentStatus,
    val reason: String,
    val notes: String = "",
    val meetingRoomId: String = "",
    val encryptionKeyFingerprint: String = "AES256-GCM-7F3A-88D2",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "medical_records")
data class MedicalRecordEntity(
    @PrimaryKey val id: String,
    val patientId: String = "pat_default_01",
    val title: String,
    val recordType: RecordType,
    val doctorName: String,
    val facilityName: String,
    val date: String, // "YYYY-MM-DD"
    val summary: String,
    val diagnosis: String,
    val observations: String,
    val provenance: RecordProvenance,
    val documentUrl: String = "",
    val isEncrypted: Boolean = true
)

@Entity(tableName = "prescriptions")
data class PrescriptionEntity(
    @PrimaryKey val id: String,
    val patientId: String = "pat_default_01",
    val doctorName: String,
    val datePrescribed: String,
    val diagnosis: String,
    val medicinesSummary: String,
    val instructions: String,
    val active: Boolean = true
)

@Entity(tableName = "medication_reminders")
data class MedicationReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val patientId: String = "pat_default_01",
    val medicineName: String,
    val dosage: String,
    val frequency: String, // "Once daily", "Twice daily", "Every 8 hours"
    val reminderTime: String, // "08:00 AM"
    val instructions: String, // "Take with food"
    val adherenceStatus: AdherenceStatus = AdherenceStatus.PENDING,
    val lastTakenTimestamp: Long = 0L,
    val isActive: Boolean = true
)

@Entity(tableName = "health_metrics")
data class HealthMetricEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val patientId: String = "pat_default_01",
    val metricType: MetricType,
    val primaryValue: Double,
    val secondaryValue: Double? = null,
    val unit: String,
    val measuredAt: Long = System.currentTimeMillis(),
    val source: String = "PATIENT_ENTERED",
    val statusNote: String = "Normal"
)

@Entity(tableName = "patient_feedback")
data class PatientFeedbackEntity(
    @PrimaryKey val id: String,
    val patientId: String = "pat_default_01",
    val appointmentId: String,
    val doctorId: String,
    val doctorName: String,
    val overallRating: Int, // 1 to 5
    val communicationRating: Int,
    val waitTimeRating: Int,
    val cleanlinessRating: Int,
    val comment: String,
    val submittedAt: Long = System.currentTimeMillis(),
    val clinicResponse: String = "",
    val syncStatus: FeedbackSyncStatus = FeedbackSyncStatus.PENDING_SYNC
)

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val patientId: String = "pat_default_01",
    val action: String, // e.g., "VIEWED_MEDICAL_RECORD", "EXPORTED_EHR", "JOINED_TELEHEALTH", "BIOMETRIC_AUTH"
    val resourceType: String,
    val resourceId: String,
    val outcome: String = "SUCCESS",
    val timestamp: Long = System.currentTimeMillis()
)
