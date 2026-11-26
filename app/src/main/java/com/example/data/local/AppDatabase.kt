package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.AppointmentEntity
import com.example.data.model.AuditLogEntity
import com.example.data.model.DoctorEntity
import com.example.data.model.HealthMetricEntity
import com.example.data.model.MedicalRecordEntity
import com.example.data.model.MedicationReminderEntity
import com.example.data.model.PatientFeedbackEntity
import com.example.data.model.PatientProfileEntity
import com.example.data.model.PrescriptionEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        PatientProfileEntity::class,
        DoctorEntity::class,
        AppointmentEntity::class,
        MedicalRecordEntity::class,
        PrescriptionEntity::class,
        MedicationReminderEntity::class,
        HealthMetricEntity::class,
        PatientFeedbackEntity::class,
        AuditLogEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun patientDao(): PatientDao
    abstract fun doctorDao(): DoctorDao
    abstract fun appointmentDao(): AppointmentDao
    abstract fun medicalRecordDao(): MedicalRecordDao
    abstract fun medicationDao(): MedicationDao
    abstract fun healthMetricDao(): HealthMetricDao
    abstract fun feedbackDao(): FeedbackDao
    abstract fun auditDao(): AuditDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE patient_feedback ADD COLUMN syncStatus TEXT NOT NULL DEFAULT 'PENDING_SYNC'"
                )
            }
        }

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "healthcare_plus_database"
                )
                .addMigrations(MIGRATION_1_2)
                .fallbackToDestructiveMigration(true)
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        // Seed default clinical and patient baseline data
                        INSTANCE?.let { database ->
                            scope.launch(Dispatchers.IO) {
                                DatabaseSeeder.seedInitialData(database)
                            }
                        }
                    }
                })
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
