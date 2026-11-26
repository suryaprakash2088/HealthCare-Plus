package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.AdherenceStatus
import com.example.data.model.AppointmentEntity
import com.example.data.model.AppointmentStatus
import com.example.data.model.AuditLogEntity
import com.example.data.model.DoctorEntity
import com.example.data.model.HealthMetricEntity
import com.example.data.model.MedicalRecordEntity
import com.example.data.model.MedicationReminderEntity
import com.example.data.model.PatientFeedbackEntity
import com.example.data.model.PatientProfileEntity
import com.example.data.model.PrescriptionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PatientDao {
    @Query("SELECT * FROM patient_profile WHERE id = :id LIMIT 1")
    fun getPatientProfile(id: String = "pat_default_01"): Flow<PatientProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateProfile(profile: PatientProfileEntity)

    @Query("UPDATE patient_profile SET isBiometricEnabled = :enabled WHERE id = :id")
    suspend fun setBiometricEnabled(enabled: Boolean, id: String = "pat_default_01")

    @Query("UPDATE patient_profile SET hipaaConsentAcceptedAt = :timestamp WHERE id = :id")
    suspend fun updateHipaaConsent(timestamp: Long, id: String = "pat_default_01")
}

@Dao
interface DoctorDao {
    @Query("SELECT * FROM doctors ORDER BY rating DESC")
    fun getAllDoctors(): Flow<List<DoctorEntity>>

    @Query("SELECT * FROM doctors WHERE specialty LIKE '%' || :query || '%' OR name LIKE '%' || :query || '%'")
    fun searchDoctors(query: String): Flow<List<DoctorEntity>>

    @Query("SELECT * FROM doctors WHERE id = :id LIMIT 1")
    fun getDoctorById(id: String): Flow<DoctorEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDoctors(doctors: List<DoctorEntity>)
}

@Dao
interface AppointmentDao {
    @Query("SELECT * FROM appointments ORDER BY date ASC, timeSlot ASC")
    fun getAllAppointments(): Flow<List<AppointmentEntity>>

    @Query("SELECT * FROM appointments WHERE status != 'CANCELLED' ORDER BY date ASC, timeSlot ASC")
    fun getActiveAppointments(): Flow<List<AppointmentEntity>>

    @Query("SELECT * FROM appointments WHERE id = :id LIMIT 1")
    fun getAppointmentById(id: String): Flow<AppointmentEntity?>

    @Query("SELECT * FROM appointments WHERE doctorId = :doctorId AND date = :date AND timeSlot = :timeSlot AND status != 'CANCELLED' LIMIT 1")
    suspend fun findSlotConflict(doctorId: String, date: String, timeSlot: String): AppointmentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAppointment(appointment: AppointmentEntity)

    @Query("UPDATE appointments SET status = :status WHERE id = :id")
    suspend fun updateAppointmentStatus(id: String, status: AppointmentStatus)

    @Query("UPDATE appointments SET date = :newDate, timeSlot = :newTimeSlot, status = 'CONFIRMED' WHERE id = :id")
    suspend fun rescheduleAppointment(id: String, newDate: String, newTimeSlot: String)
}

@Dao
interface MedicalRecordDao {
    @Query("SELECT * FROM medical_records ORDER BY date DESC")
    fun getAllRecords(): Flow<List<MedicalRecordEntity>>

    @Query("SELECT * FROM medical_records WHERE id = :id LIMIT 1")
    fun getRecordById(id: String): Flow<MedicalRecordEntity?>

    @Query("SELECT * FROM medical_records WHERE recordType = :type ORDER BY date DESC")
    fun getRecordsByType(type: String): Flow<List<MedicalRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: MedicalRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecords(records: List<MedicalRecordEntity>)
}

@Dao
interface MedicationDao {
    @Query("SELECT * FROM prescriptions ORDER BY datePrescribed DESC")
    fun getPrescriptions(): Flow<List<PrescriptionEntity>>

    @Query("SELECT * FROM medication_reminders ORDER BY reminderTime ASC")
    fun getMedicationReminders(): Flow<List<MedicationReminderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(reminder: MedicationReminderEntity)

    @androidx.room.Update
    suspend fun updateReminder(reminder: MedicationReminderEntity)

    @Query("UPDATE medication_reminders SET isActive = :active WHERE id = :id")
    suspend fun toggleReminderActive(id: Long, active: Boolean)

    @Query("UPDATE medication_reminders SET adherenceStatus = :status, lastTakenTimestamp = :timestamp WHERE id = :id")
    suspend fun updateAdherence(id: Long, status: AdherenceStatus, timestamp: Long)

    @Query("DELETE FROM medication_reminders WHERE id = :id")
    suspend fun deleteReminder(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPrescriptions(prescriptions: List<PrescriptionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminders(reminders: List<MedicationReminderEntity>)
}

@Dao
interface HealthMetricDao {
    @Query("SELECT * FROM health_metrics ORDER BY measuredAt DESC")
    fun getAllMetrics(): Flow<List<HealthMetricEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMetric(metric: HealthMetricEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMetrics(metrics: List<HealthMetricEntity>)
}

@Dao
interface FeedbackDao {
    @Query("SELECT * FROM patient_feedback ORDER BY submittedAt DESC")
    fun getAllFeedback(): Flow<List<PatientFeedbackEntity>>

    @Query("SELECT COUNT(*) FROM patient_feedback WHERE syncStatus = 'PENDING_SYNC'")
    fun getPendingSyncCount(): Flow<Int>

    @Query("UPDATE patient_feedback SET syncStatus = 'SYNCED' WHERE syncStatus = 'PENDING_SYNC'")
    suspend fun markAllFeedbackSynced(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFeedback(feedback: PatientFeedbackEntity)
}

@Dao
interface AuditDao {
    @Query("SELECT * FROM audit_logs ORDER BY timestamp DESC")
    fun getAuditLogs(): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(log: AuditLogEntity)
}
