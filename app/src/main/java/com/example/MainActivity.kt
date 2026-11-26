package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VideoCall
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.data.local.AppDatabase
import com.example.data.local.DatabaseSeeder
import com.example.data.model.AdherenceStatus
import com.example.data.model.AppointmentEntity
import com.example.data.model.AppointmentType
import com.example.data.model.DoctorEntity
import com.example.data.model.HealthMetricEntity
import com.example.data.model.MedicalRecordEntity
import com.example.data.model.PatientFeedbackEntity
import com.example.data.model.PatientProfileEntity
import com.example.data.repository.BookingResult
import com.example.data.preferences.AppThemeConfig
import com.example.data.preferences.ThemePreferencesRepository
import com.example.data.repository.HealthCareRepository
import com.example.data.sync.MedicalRecordSyncManager
import com.example.security.NotificationHelper
import com.example.ui.components.HealthTopBar
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DoctorBookingMainScreen
import com.example.ui.screens.MedicalRecordsScreen
import com.example.ui.screens.MedicationScheduleScreen
import com.example.ui.screens.PatientFeedbackScreen
import com.example.ui.screens.SettingsAndSecurityScreen
import com.example.ui.screens.SymptomCheckerScreen
import com.example.ui.screens.TelehealthConsultationScreen
import com.example.ui.screens.VitalsAnalyticsScreen
import com.example.ui.theme.AppColorPalette
import com.example.ui.theme.HealthCarePlusTheme
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

enum class Screen {
    DASHBOARD,
    APPOINTMENTS,
    TELEHEALTH,
    RECORDS,
    MEDICATIONS,
    FEEDBACK,
    SETTINGS,
    VITALS_TRENDS,
    SYMPTOM_CHECKER
}

class MainActivity : FragmentActivity() {

    private lateinit var database: AppDatabase
    private lateinit var repository: HealthCareRepository
    private lateinit var themePreferencesRepository: ThemePreferencesRepository
    private lateinit var syncManager: MedicalRecordSyncManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize Notification Channels
        NotificationHelper.initNotificationChannels(this)

        // Initialize Database, Preferences, Repository & Background Sync Manager
        database = AppDatabase.getDatabase(this, lifecycleScope)
        repository = HealthCareRepository(database)
        themePreferencesRepository = ThemePreferencesRepository(applicationContext)
        syncManager = MedicalRecordSyncManager(
            repository = repository,
            preferencesRepository = themePreferencesRepository,
            scope = lifecycleScope
        )

        // Ensure database is populated on first run
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val patient = repository.patientProfile.firstOrNull()
                if (patient == null) {
                    DatabaseSeeder.seedInitialData(database)
                }
            } catch (e: Exception) {
                Log.e("MainActivity", "Error during initial database seeding", e)
            }
        }

        setContent {
            val themeConfig by themePreferencesRepository.themeConfig.collectAsStateWithLifecycle(
                initialValue = AppThemeConfig()
            )
            HealthCarePlusTheme(
                themeMode = themeConfig.themeMode,
                colorPalette = themeConfig.colorPalette
            ) {
                MainAppContainer(
                    repository = repository,
                    syncManager = syncManager,
                    themeConfig = themeConfig,
                    onThemeModeChange = { mode ->
                        lifecycleScope.launch {
                            themePreferencesRepository.setThemeMode(mode)
                        }
                    },
                    onColorPaletteChange = { palette ->
                        lifecycleScope.launch {
                            themePreferencesRepository.setColorPalette(palette)
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun MainAppContainer(
    repository: HealthCareRepository,
    syncManager: MedicalRecordSyncManager? = null,
    themeConfig: AppThemeConfig = AppThemeConfig(),
    onThemeModeChange: (ThemeMode) -> Unit = {},
    onColorPaletteChange: (AppColorPalette) -> Unit = {}
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Authentication & Session lock state
    var isUnlocked by remember { mutableStateOf(false) }

    // Screen navigation state
    var currentScreen by remember { mutableStateOf(Screen.DASHBOARD) }
    var selectedTelehealthAppointmentId by remember { mutableStateOf("apt_001") }
    var feedbackDoctorName by remember { mutableStateOf("") }
    var feedbackAppointmentId by remember { mutableStateOf("") }
    var preselectedSpecialty by remember { mutableStateOf<String?>(null) }

    // Data collections from Room
    val patientProfile by repository.patientProfile.collectAsStateWithLifecycle(initialValue = null)
    val doctors by repository.allDoctors.collectAsStateWithLifecycle(initialValue = emptyList())
    val appointments by repository.allAppointments.collectAsStateWithLifecycle(initialValue = emptyList())
    val records by repository.allRecords.collectAsStateWithLifecycle(initialValue = emptyList())
    val prescriptions by repository.prescriptions.collectAsStateWithLifecycle(initialValue = emptyList())
    val medicationReminders by repository.medicationReminders.collectAsStateWithLifecycle(initialValue = emptyList())
    val healthMetrics by repository.healthMetrics.collectAsStateWithLifecycle(initialValue = emptyList())
    val feedbacks by repository.allFeedback.collectAsStateWithLifecycle(initialValue = emptyList())
    val auditLogs by repository.auditLogs.collectAsStateWithLifecycle(initialValue = emptyList())
    val syncState by (syncManager?.syncState
        ?: remember { kotlinx.coroutines.flow.MutableStateFlow(com.example.data.sync.MedicalRecordSyncState()) })
        .collectAsStateWithLifecycle()

    // Notification Permission Launcher for Android 13+
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            coroutineScope.launch {
                repository.recordAudit(
                    action = "NOTIFICATION_PERMISSION_GRANTED",
                    resourceType = "SYSTEM_PERMISSION",
                    resourceId = Manifest.permission.POST_NOTIFICATIONS
                )
            }
        }
    }

    LaunchedEffect(isUnlocked) {
        if (isUnlocked) {
            syncManager?.triggerBackgroundSync(reason = "SESSION_UNLOCK_SYNC")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) {
                    try {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } catch (e: Exception) {
                        Log.w("MainActivity", "Notification permission prompt skipped", e)
                    }
                }
            }
        }
    }

    // Handle Android system back button
    if (currentScreen != Screen.DASHBOARD && isUnlocked) {
        BackHandler {
            currentScreen = Screen.DASHBOARD
        }
    }

    if (!isUnlocked) {
        AuthScreen(
            patient = patientProfile,
            onAuthenticated = {
                isUnlocked = true
                coroutineScope.launch {
                    repository.recordAudit(
                        action = "PATIENT_SESSION_UNLOCKED",
                        resourceType = "BIOMETRIC_AUTH",
                        resourceId = patientProfile?.id ?: "pat_default_01"
                    )
                }
            }
        )
    } else {
        Scaffold(
            topBar = {
                if (currentScreen != Screen.TELEHEALTH) {
                    val title = when (currentScreen) {
                        Screen.DASHBOARD -> "HealthCare Plus"
                        Screen.APPOINTMENTS -> "Appointments & Doctors"
                        Screen.RECORDS -> "Medical Records (EHR)"
                        Screen.MEDICATIONS -> "Medication Schedule"
                        Screen.FEEDBACK -> "Patient Feedback"
                        Screen.SETTINGS -> "Settings & Privacy"
                        Screen.TELEHEALTH -> "Encrypted Telehealth"
                        Screen.VITALS_TRENDS -> "Vitals Trends (Room)"
                        Screen.SYMPTOM_CHECKER -> "AI Clinical Triage"
                    }

                    HealthTopBar(
                        title = title,
                        onLockApp = {
                            isUnlocked = false
                            coroutineScope.launch {
                                repository.recordAudit(
                                    action = "MANUAL_LOCK_SESSION",
                                    resourceType = "SESSION_SECURITY",
                                    resourceId = "PATIENT_APP"
                                )
                            }
                        },
                        onTestNotification = {
                            val ok = NotificationHelper.sendMedicationReminder(
                                context = context,
                                medicineName = "Atorvastatin",
                                dosage = "20 mg",
                                instructions = "Take with water. Doctor review scheduled."
                            )
                        }
                    )
                }
            },
            bottomBar = {
                if (currentScreen != Screen.TELEHEALTH) {
                    NavigationBar(
                        modifier = Modifier.testTag("main_bottom_nav_bar")
                    ) {
                        NavigationBarItem(
                            selected = currentScreen == Screen.DASHBOARD,
                            onClick = { currentScreen = Screen.DASHBOARD },
                            icon = {
                                Icon(
                                    imageVector = if (currentScreen == Screen.DASHBOARD) Icons.Default.Home else Icons.Outlined.Home,
                                    contentDescription = "Home Dashboard"
                                )
                            },
                            label = { Text("Home") },
                            modifier = Modifier.testTag("nav_item_dashboard")
                        )

                        NavigationBarItem(
                            selected = currentScreen == Screen.APPOINTMENTS,
                            onClick = { currentScreen = Screen.APPOINTMENTS },
                            icon = {
                                Icon(
                                    imageVector = if (currentScreen == Screen.APPOINTMENTS) Icons.Default.CalendarMonth else Icons.Outlined.CalendarMonth,
                                    contentDescription = "Appointments"
                                )
                            },
                            label = { Text("Visits") },
                            modifier = Modifier.testTag("nav_item_appointments")
                        )

                        NavigationBarItem(
                            selected = currentScreen == Screen.RECORDS,
                            onClick = { currentScreen = Screen.RECORDS },
                            icon = {
                                Icon(
                                    imageVector = if (currentScreen == Screen.RECORDS) Icons.Default.Description else Icons.Outlined.Description,
                                    contentDescription = "Medical Records"
                                )
                            },
                            label = { Text("Records") },
                            modifier = Modifier.testTag("nav_item_records")
                        )

                        NavigationBarItem(
                            selected = currentScreen == Screen.MEDICATIONS,
                            onClick = { currentScreen = Screen.MEDICATIONS },
                            icon = {
                                Icon(
                                    imageVector = if (currentScreen == Screen.MEDICATIONS) Icons.Default.Medication else Icons.Outlined.Medication,
                                    contentDescription = "Medications"
                                )
                            },
                            label = { Text("Meds") },
                            modifier = Modifier.testTag("nav_item_medications")
                        )

                        NavigationBarItem(
                            selected = currentScreen == Screen.SETTINGS,
                            onClick = { currentScreen = Screen.SETTINGS },
                            icon = {
                                Icon(
                                    imageVector = if (currentScreen == Screen.SETTINGS) Icons.Default.Settings else Icons.Outlined.Settings,
                                    contentDescription = "Settings"
                                )
                            },
                            label = { Text("Security") },
                            modifier = Modifier.testTag("nav_item_settings")
                        )
                    }
                }
            }
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                when (currentScreen) {
                    Screen.DASHBOARD -> {
                        DashboardScreen(
                            patient = patientProfile,
                            upcomingAppointments = appointments,
                            medicationReminders = medicationReminders,
                            healthMetrics = healthMetrics,
                            medicalRecords = records,
                            prescriptions = prescriptions,
                            syncState = syncState,
                            onTriggerSync = {
                                syncManager?.triggerBackgroundSync(reason = "MANUAL_DASHBOARD_REFRESH")
                            },
                            onNavigateToAppointments = { currentScreen = Screen.APPOINTMENTS },
                            onNavigateToTelehealth = { aptId ->
                                selectedTelehealthAppointmentId = aptId
                                currentScreen = Screen.TELEHEALTH
                            },
                            onNavigateToRecords = { currentScreen = Screen.RECORDS },
                            onNavigateToMedications = { currentScreen = Screen.MEDICATIONS },
                            onNavigateToFeedback = { currentScreen = Screen.FEEDBACK },
                            onNavigateToSettings = { currentScreen = Screen.SETTINGS },
                            onNavigateToVitalsTrends = { currentScreen = Screen.VITALS_TRENDS },
                            onNavigateToSymptomChecker = { currentScreen = Screen.SYMPTOM_CHECKER },
                            onUpdateAdherence = { id, status ->
                                coroutineScope.launch {
                                    repository.updateMedicationAdherence(id, status)
                                }
                            },
                            onAddMetric = { metric ->
                                coroutineScope.launch {
                                    repository.addHealthMetric(metric)
                                }
                            }
                        )
                    }

                    Screen.APPOINTMENTS -> {
                        DoctorBookingMainScreen(
                            doctors = doctors,
                            appointments = appointments,
                            initialSpecialty = preselectedSpecialty,
                            onBookSlot = { doc, date, slot, type, reason, notes ->
                                repository.bookAppointment(
                                    doctorId = doc.id,
                                    doctorName = doc.name,
                                    doctorSpecialty = doc.specialty,
                                    date = date,
                                    timeSlot = slot,
                                    type = type,
                                    reason = reason,
                                    notes = notes
                                )
                            },
                            onCancelAppointment = { aptId ->
                                coroutineScope.launch {
                                    repository.cancelAppointment(aptId)
                                }
                            },
                            onRescheduleAppointment = { aptId, newDate, newSlot ->
                                coroutineScope.launch {
                                    repository.rescheduleAppointment(aptId, newDate, newSlot)
                                }
                            },
                            onJoinTelehealth = { aptId ->
                                selectedTelehealthAppointmentId = aptId
                                currentScreen = Screen.TELEHEALTH
                            }
                        )
                    }

                    Screen.TELEHEALTH -> {
                        val activeApt = appointments.firstOrNull { it.id == selectedTelehealthAppointmentId }
                            ?: appointments.firstOrNull { it.type == AppointmentType.TELEHEALTH_VIDEO }

                        TelehealthConsultationScreen(
                            appointment = activeApt,
                            onEndCall = { doctorName, appointmentId ->
                                feedbackDoctorName = doctorName
                                feedbackAppointmentId = appointmentId
                                currentScreen = Screen.FEEDBACK
                                coroutineScope.launch {
                                    repository.recordAudit(
                                        action = "COMPLETED_TELEHEALTH_CALL",
                                        resourceType = "TELEHEALTH_SESSION",
                                        resourceId = appointmentId
                                    )
                                }
                            },
                            onBack = { currentScreen = Screen.DASHBOARD },
                            onPermissionAudit = { auditAction ->
                                coroutineScope.launch {
                                    repository.recordAudit(
                                        action = auditAction,
                                        resourceType = "HARDWARE_PERMISSION",
                                        resourceId = activeApt?.id ?: "TELEHEALTH_VIDEO"
                                    )
                                }
                            }
                        )
                    }

                    Screen.RECORDS -> {
                        MedicalRecordsScreen(
                            records = records,
                            prescriptions = prescriptions,
                            auditLogs = auditLogs,
                            onRecordViewed = { rec ->
                                coroutineScope.launch {
                                    repository.recordAudit(
                                        action = "VIEWED_MEDICAL_RECORD",
                                        resourceType = rec.recordType.name,
                                        resourceId = rec.id
                                    )
                                }
                            },
                            onExportSummary = {
                                coroutineScope.launch {
                                    repository.recordAudit(
                                        action = "EXPORTED_EHR_HEALTH_SUMMARY",
                                        resourceType = "PATIENT_EHR_EXPORT",
                                        resourceId = patientProfile?.id ?: "pat_default_01"
                                    )
                                }
                            }
                        )
                    }

                    Screen.MEDICATIONS -> {
                        MedicationScheduleScreen(
                            reminders = medicationReminders,
                            prescriptions = prescriptions,
                            onUpdateAdherence = { id, status ->
                                coroutineScope.launch {
                                    repository.updateMedicationAdherence(id, status)
                                }
                            },
                            onAddReminder = { name, dosage, frequency, time, instructions ->
                                coroutineScope.launch {
                                    repository.addMedicationReminder(name, dosage, frequency, time, instructions)
                                }
                            },
                            onUpdateReminder = { updated ->
                                coroutineScope.launch {
                                    repository.updateMedicationReminder(updated)
                                }
                            },
                            onToggleActive = { id, active ->
                                coroutineScope.launch {
                                    repository.toggleMedicationReminderActive(id, active)
                                }
                            },
                            onDeleteReminder = { id ->
                                coroutineScope.launch {
                                    repository.deleteMedicationReminder(id)
                                }
                            }
                        )
                    }

                    Screen.FEEDBACK -> {
                        PatientFeedbackScreen(
                            doctors = doctors,
                            feedbacks = feedbacks,
                            preselectedDoctorName = feedbackDoctorName,
                            preselectedAppointmentId = feedbackAppointmentId,
                            onSubmitFeedback = { feedback ->
                                coroutineScope.launch {
                                    repository.submitFeedback(feedback)
                                }
                            }
                        )
                    }

                    Screen.SETTINGS -> {
                        SettingsAndSecurityScreen(
                            patient = patientProfile,
                            themeConfig = themeConfig,
                            onThemeModeChange = onThemeModeChange,
                            onColorPaletteChange = onColorPaletteChange,
                            onToggleBiometric = { enabled ->
                                coroutineScope.launch {
                                    repository.updateBiometricPreference(enabled)
                                }
                            },
                            onRenewHipaaConsent = {
                                coroutineScope.launch {
                                    repository.updateHipaaConsent()
                                }
                            },
                            onUpdateProfile = { updated ->
                                coroutineScope.launch {
                                    repository.updateProfile(updated)
                                }
                            },
                            onLockApp = {
                                isUnlocked = false
                            }
                        )
                    }

                    Screen.VITALS_TRENDS -> {
                        VitalsAnalyticsScreen(
                            healthMetrics = healthMetrics,
                            onAddMetric = { metric ->
                                coroutineScope.launch {
                                    repository.addHealthMetric(metric)
                                    Toast.makeText(context, "Logged reading to Room DB", Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                    }

                    Screen.SYMPTOM_CHECKER -> {
                        SymptomCheckerScreen(
                            onBookSpecialty = { specialty ->
                                preselectedSpecialty = specialty
                                currentScreen = Screen.APPOINTMENTS
                            }
                        )
                    }
                }
            }
        }
    }
}
