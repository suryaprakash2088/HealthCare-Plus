package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.DatabaseSeeder
import com.example.data.model.AdherenceStatus
import com.example.data.model.AppointmentType
import com.example.data.model.PatientFeedbackEntity
import com.example.data.repository.BookingResult
import com.example.data.repository.HealthCareRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    private lateinit var db: AppDatabase
    private lateinit var repository: HealthCareRepository
    private lateinit var context: Context

    @Before
    fun createDb() {
        context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = HealthCareRepository(db)
    }

    @After
    @Throws(IOException::class)
    fun closeDb() {
        db.close()
    }

    @Test
    fun `verify app name resource matches HealthCare Plus`() {
        val appName = context.getString(R.string.app_name)
        assertEquals("HealthCare Plus", appName)
    }

    @Test
    fun `seed database and verify doctors and patient are present`() = runBlocking {
        DatabaseSeeder.seedInitialData(db)

        val patient = repository.patientProfile.first()
        assertNotNull(patient)
        assertEquals("Alex Morgan", patient?.fullName)
        assertEquals("O+", patient?.bloodGroup)

        val doctors = repository.allDoctors.first()
        assertTrue("Expected doctors to be seeded", doctors.size >= 6)
        assertTrue(doctors.any { it.specialty.contains("Cardiology") })
    }

    @Test
    fun `booking appointment succeeds and prevents conflicting double-booking`() = runBlocking {
        DatabaseSeeder.seedInitialData(db)

        // Book slot with Dr. Jenkins
        val result1 = repository.bookAppointment(
            doctorId = "doc_01",
            doctorName = "Dr. Sarah Jenkins, MD",
            doctorSpecialty = "Cardiology",
            date = "2026-11-01",
            timeSlot = "09:00 AM",
            type = AppointmentType.TELEHEALTH_VIDEO,
            reason = "Blood pressure review",
            notes = "Test consultation"
        )
        assertTrue("First booking should succeed", result1 is BookingResult.Success)

        // Attempt duplicate booking on the exact same doctor, date and slot
        val result2 = repository.bookAppointment(
            doctorId = "doc_01",
            doctorName = "Dr. Sarah Jenkins, MD",
            doctorSpecialty = "Cardiology",
            date = "2026-11-01",
            timeSlot = "09:00 AM",
            type = AppointmentType.IN_PERSON,
            reason = "Another consultation attempt",
            notes = "Should conflict"
        )
        assertTrue("Second conflicting booking should be blocked", result2 is BookingResult.Conflict)

        // Verify audit log has the conflict logged
        val auditLogs = repository.auditLogs.first()
        assertTrue(auditLogs.any { it.action == "APPOINTMENT_BOOKING_CONFLICT" && it.outcome == "DENIED" })
    }

    @Test
    fun `medication adherence can be updated and logged`() = runBlocking {
        DatabaseSeeder.seedInitialData(db)

        val reminders = repository.medicationReminders.first()
        assertTrue(reminders.isNotEmpty())

        val target = reminders.first()
        repository.updateMedicationAdherence(target.id, AdherenceStatus.TAKEN)

        val updatedReminders = repository.medicationReminders.first()
        val updated = updatedReminders.first { it.id == target.id }
        assertEquals(AdherenceStatus.TAKEN, updated.adherenceStatus)
        assertTrue(updated.lastTakenTimestamp > 0)
    }

    @Test
    fun `medication schedule supports adding updating toggling and deleting in Room`() = runBlocking {
        DatabaseSeeder.seedInitialData(db)

        repository.addMedicationReminder(
            medicineName = "Lisinopril",
            dosage = "10 mg",
            frequency = "Once daily",
            reminderTime = "07:45 AM",
            instructions = "Take every morning with water"
        )

        val afterAdd = repository.medicationReminders.first()
        val added = afterAdd.firstOrNull { it.medicineName == "Lisinopril" }
        assertNotNull("New medication reminder should be saved in Room", added)
        assertEquals("10 mg", added?.dosage)
        assertEquals("07:45 AM", added?.reminderTime)

        repository.updateMedicationReminder(
            added!!.copy(dosage = "20 mg", reminderTime = "08:15 AM")
        )
        repository.toggleMedicationReminderActive(added.id, false)

        val afterUpdate = repository.medicationReminders.first().first { it.id == added.id }
        assertEquals("20 mg", afterUpdate.dosage)
        assertEquals("08:15 AM", afterUpdate.reminderTime)
        assertEquals(false, afterUpdate.isActive)

        repository.deleteMedicationReminder(added.id)
        val afterDelete = repository.medicationReminders.first()
        assertTrue(afterDelete.none { it.id == added.id })
    }

    @Test
    fun `patient feedback can be submitted and retrieved`() = runBlocking {
        DatabaseSeeder.seedInitialData(db)

        val feedback = PatientFeedbackEntity(
            id = "fb_test_99",
            patientId = "pat_default_01",
            appointmentId = "apt_001",
            doctorId = "doc_01",
            doctorName = "Dr. Sarah Jenkins, MD",
            overallRating = 5,
            communicationRating = 5,
            waitTimeRating = 4,
            cleanlinessRating = 5,
            comment = "Excellent video consultation clarity.",
            submittedAt = System.currentTimeMillis()
        )
        repository.submitFeedback(feedback)

        val allFeedback = repository.allFeedback.first()
        val saved = allFeedback.firstOrNull { it.id == "fb_test_99" }
        assertNotNull("Feedback should be saved to Room", saved)
        assertEquals(
            com.example.data.model.FeedbackSyncStatus.PENDING_SYNC,
            saved?.syncStatus
        )
    }

    @Test
    fun `health metrics are seeded and can query historical trends from Room`() = runBlocking {
        DatabaseSeeder.seedInitialData(db)

        val metrics = repository.healthMetrics.first()
        assertTrue("Metrics should contain multiple readings", metrics.size >= 8)

        com.example.data.model.MetricType.values().forEach { type ->
            assertTrue(
                "Expected seeded Room data for ${type.name}",
                metrics.any { it.metricType == type }
            )
        }

        val bpList = metrics.filter { it.metricType == com.example.data.model.MetricType.BLOOD_PRESSURE }
        assertTrue("Blood pressure history should have readings", bpList.isNotEmpty())
        assertTrue("Latest reading has valid systolic value", bpList.first().primaryValue > 100.0)

        val newHr = com.example.data.model.HealthMetricEntity(
            patientId = "pat_default_01",
            metricType = com.example.data.model.MetricType.HEART_RATE,
            primaryValue = 69.0,
            unit = "bpm",
            source = "PATIENT_ENTERED",
            statusNote = "Normal (60-100)"
        )
        repository.addHealthMetric(newHr)

        val updatedMetrics = repository.healthMetrics.first()
        assertTrue(
            "Newly added heart rate metric should be persisted in Room",
            updatedMetrics.any {
                it.metricType == com.example.data.model.MetricType.HEART_RATE &&
                    it.primaryValue == 69.0 &&
                    it.source == "PATIENT_ENTERED"
            }
        )
    }

    @Test
    fun `AI symptom checker correctly triages symptoms and recommends specialist`() {
        val cardiacResult = com.example.ai.GeminiSymptomCheckerService.ruleBasedClinicalFallback("Chest tightness and palpitation", "Moderate")
        assertEquals("Cardiology", cardiacResult.recommendedSpecialty)
        assertTrue(cardiacResult.questionsForDoctor.isNotEmpty())

        val neuroResult = com.example.ai.GeminiSymptomCheckerService.ruleBasedClinicalFallback("Severe throbbing migraine and dizziness", "Moderate")
        assertEquals("Neurology", neuroResult.recommendedSpecialty)

        val emergencyResult = com.example.ai.GeminiSymptomCheckerService.ruleBasedClinicalFallback("Severe crushing chest pain and shortness of breath", "Severe")
        assertEquals(com.example.ai.TriageUrgency.EMERGENCY, emergencyResult.urgency)
    }

    @Test
    fun `AI health tips provides personalized wellness advice from medical history`() {
        val tips = com.example.ai.GeminiHealthTipsService.getClinicallyCuratedFallbackTips(
            diagnoses = listOf("Essential Hypertension", "Mild Hyperlipidemia"),
            prescriptions = emptyList()
        )
        assertTrue("Health tips should generate multiple recommendations", tips.isNotEmpty())
        assertTrue("Cardiovascular or medication advice should be included", tips.any { it.category == "Cardiovascular" || it.category == "Prescription Care" })
        assertTrue("Advice contains actionable item", tips.all { it.actionableItem.isNotBlank() })
    }

    @Test
    fun `background EHR sync manager reconciles Room records and flushes pending feedback`() = runBlocking {
        DatabaseSeeder.seedInitialData(db)

        val pendingFeedback = PatientFeedbackEntity(
            id = "fb_sync_test_01",
            patientId = "pat_default_01",
            appointmentId = "apt_001",
            doctorId = "doc_01",
            doctorName = "Dr. Sarah Jenkins, MD",
            overallRating = 5,
            communicationRating = 5,
            waitTimeRating = 5,
            cleanlinessRating = 5,
            comment = "Ready for background remote EHR sync",
            submittedAt = System.currentTimeMillis()
        )
        repository.submitFeedback(pendingFeedback)

        val syncScope = kotlinx.coroutines.CoroutineScope(
            kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO
        )
        try {
            val syncManager = com.example.data.sync.MedicalRecordSyncManager(
                repository = repository,
                preferencesRepository = null,
                scope = syncScope
            )
            syncManager.triggerBackgroundSync("UNIT_TEST")

            // Wait until sync reaches COMPLETED
            val completedState = kotlinx.coroutines.withTimeout(10_000L) {
                syncManager.syncState.first {
                    it.stage == com.example.data.sync.SyncStage.COMPLETED
                }
            }
            assertEquals(1f, completedState.progress)
            assertTrue(completedState.syncedEhrCount > 0)
            assertTrue(completedState.syncedVitalsCount > 0)
            assertEquals(0, completedState.pendingUploadCount)

            val updatedFeedback = repository.allFeedback.first().first { it.id == "fb_sync_test_01" }
            assertEquals(
                com.example.data.model.FeedbackSyncStatus.SYNCED,
                updatedFeedback.syncStatus
            )
        } finally {
            syncScope.coroutineContext[kotlinx.coroutines.Job]?.cancel()
        }
    }

    @Test
    fun `theme preferences persist theme mode and dynamic color palette`() = runBlocking {
        val prefs = com.example.data.preferences.ThemePreferencesRepository(context)
        prefs.setThemeMode(com.example.ui.theme.ThemeMode.DARK)
        prefs.setColorPalette(com.example.ui.theme.AppColorPalette.OCEAN_BLUE)

        val config = prefs.themeConfig.first {
            it.themeMode == com.example.ui.theme.ThemeMode.DARK &&
                it.colorPalette == com.example.ui.theme.AppColorPalette.OCEAN_BLUE
        }
        assertEquals(com.example.ui.theme.ThemeMode.DARK, config.themeMode)
        assertEquals(com.example.ui.theme.AppColorPalette.OCEAN_BLUE, config.colorPalette)
    }

    @Test
    fun `launch MainActivity does not crash`() {
        val controller = org.robolectric.Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        assertNotNull(activity)
    }
}

