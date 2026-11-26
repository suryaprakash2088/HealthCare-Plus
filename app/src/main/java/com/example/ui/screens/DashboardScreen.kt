package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateListOf
import kotlinx.coroutines.launch
import com.example.ai.GeminiHealthTipsService
import com.example.ai.HealthTip
import com.example.data.model.MedicalRecordEntity
import com.example.data.model.PrescriptionEntity
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AdherenceStatus
import com.example.data.model.AppointmentEntity
import com.example.data.model.AppointmentType
import com.example.data.model.HealthMetricEntity
import com.example.data.model.MedicationReminderEntity
import com.example.data.model.MetricType
import com.example.data.model.PatientProfileEntity
import com.example.data.sync.MedicalRecordSyncState
import com.example.ui.components.EhrSyncProgressCard
import com.example.ui.components.HealthCalendarSection
import com.example.ui.components.HipaaBadge
import com.example.ui.theme.StatusAlert
import com.example.ui.theme.StatusAlertContainer
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import com.example.ui.theme.TelehealthActive
import com.example.ui.theme.TelehealthActiveContainer

@Composable
fun DashboardScreen(
    patient: PatientProfileEntity?,
    upcomingAppointments: List<AppointmentEntity>,
    medicationReminders: List<MedicationReminderEntity>,
    healthMetrics: List<HealthMetricEntity>,
    medicalRecords: List<MedicalRecordEntity> = emptyList(),
    prescriptions: List<PrescriptionEntity> = emptyList(),
    syncState: MedicalRecordSyncState = MedicalRecordSyncState(),
    onTriggerSync: () -> Unit = {},
    onNavigateToAppointments: () -> Unit,
    onNavigateToTelehealth: (String) -> Unit,
    onNavigateToRecords: () -> Unit,
    onNavigateToMedications: () -> Unit,
    onNavigateToFeedback: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToVitalsTrends: () -> Unit,
    onNavigateToSymptomChecker: () -> Unit,
    onUpdateAdherence: (Long, AdherenceStatus) -> Unit,
    onAddMetric: (HealthMetricEntity) -> Unit
) {
    var showAddMetricDialog by remember { mutableStateOf(false) }

    val nextAppointment = upcomingAppointments.firstOrNull { it.status != com.example.data.model.AppointmentStatus.CANCELLED }

    val coroutineScope = rememberCoroutineScope()
    var isRefreshingTips by remember { mutableStateOf(false) }
    var selectedTipCategory by remember { mutableStateOf("All") }
    val bookmarkedTipIds = remember { mutableStateListOf<String>() }

    var healthTips by remember {
        mutableStateOf(
            GeminiHealthTipsService.getClinicallyCuratedFallbackTips(
                diagnoses = medicalRecords.map { it.diagnosis },
                prescriptions = prescriptions
            )
        )
    }

    androidx.compose.runtime.LaunchedEffect(medicalRecords, prescriptions) {
        if (medicalRecords.isNotEmpty() || prescriptions.isNotEmpty()) {
            healthTips = GeminiHealthTipsService.getClinicallyCuratedFallbackTips(
                diagnoses = medicalRecords.map { it.diagnosis },
                prescriptions = prescriptions
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Patient Welcome & Safety Indicators
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Welcome back,",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = patient?.fullName ?: "Alex Morgan",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "Blood Group: ${patient?.bloodGroup ?: "O+"}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Allergy Warning Banner
        if (!patient?.allergies.isNullOrEmpty()) {
            Surface(
                color = StatusAlertContainer.copy(alpha = 0.7f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Allergy Warning",
                        tint = StatusAlert,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Clinical Allergy Alert: ${patient?.allergies}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = StatusAlert
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HipaaBadge(modifier = Modifier.fillMaxWidth())

        Spacer(modifier = Modifier.height(12.dp))

        // BACKGROUND ROOM DATABASE <-> REMOTE EHR SYNC PROGRESS INDICATOR
        EhrSyncProgressCard(
            syncState = syncState,
            onTriggerSync = onTriggerSync
        )

        Spacer(modifier = Modifier.height(16.dp))

        // NEXT UPCOMING APPOINTMENT HERO CARD
        if (nextAppointment != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hero_appointment_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (nextAppointment.type == AppointmentType.TELEHEALTH_VIDEO) TelehealthActiveContainer else MaterialTheme.colorScheme.secondaryContainer
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = if (nextAppointment.type == AppointmentType.TELEHEALTH_VIDEO) TelehealthActive else MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (nextAppointment.type == AppointmentType.TELEHEALTH_VIDEO) Icons.Default.VideoCall else Icons.Default.CalendarMonth,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (nextAppointment.type == AppointmentType.TELEHEALTH_VIDEO) "TELEHEALTH CONSULTATION" else "CLINIC VISIT",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    fontSize = 11.sp
                                )
                            }
                        }

                        Text(
                            text = "${nextAppointment.date} • ${nextAppointment.timeSlot}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = nextAppointment.doctorName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = nextAppointment.doctorSpecialty,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Reason: ${nextAppointment.reason}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    if (nextAppointment.type == AppointmentType.TELEHEALTH_VIDEO) {
                        Button(
                            onClick = { onNavigateToTelehealth(nextAppointment.id) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("btn_join_telehealth_hero"),
                            colors = ButtonDefaults.buttonColors(containerColor = TelehealthActive),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Enter Encrypted Video Room", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        OutlinedButton(
                            onClick = onNavigateToAppointments,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("btn_view_clinic_appointment"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("View Visit Directions & Details")
                        }
                    }
                }
            }
        } else {
            // Empty state for appointments
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigateToAppointments() }
                    .testTag("card_schedule_prompt"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "No Upcoming Visits",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Schedule an in-person or telehealth visit with certified doctors.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // VISUAL CARE & MEDICATION CALENDAR (ROOM DB)
        HealthCalendarSection(
            appointments = upcomingAppointments,
            medicationReminders = medicationReminders,
            onNavigateToAppointments = onNavigateToAppointments,
            onNavigateToTelehealth = onNavigateToTelehealth,
            onNavigateToMedications = onNavigateToMedications,
            onUpdateAdherence = onUpdateAdherence
        )

        Spacer(modifier = Modifier.height(20.dp))

        // DAILY PERSONALIZED HEALTH TIPS FEED (GEMINI AI)
        HealthTipsSection(
            tips = healthTips,
            isRefreshing = isRefreshingTips,
            selectedCategory = selectedTipCategory,
            bookmarkedIds = bookmarkedTipIds,
            onSelectCategory = { selectedTipCategory = it },
            onToggleBookmark = { id ->
                if (bookmarkedTipIds.contains(id)) bookmarkedTipIds.remove(id)
                else bookmarkedTipIds.add(id)
            },
            onRefreshTips = {
                isRefreshingTips = true
                coroutineScope.launch {
                    val newTips = GeminiHealthTipsService.generatePersonalizedTips(
                        diagnoses = medicalRecords.map { it.diagnosis },
                        prescriptions = prescriptions,
                        recentVitals = healthMetrics,
                        allergies = patient?.allergies ?: "None"
                    )
                    healthTips = newTips
                    isRefreshingTips = false
                }
            }
        )

        Spacer(modifier = Modifier.height(20.dp))

        // QUICK ACTIONS GRID
        Text(
            text = "Healthcare Services",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ServiceTile(
                icon = Icons.Default.CalendarMonth,
                title = "Book Doctor",
                subtitle = "In-Person & Slots",
                bgColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                iconColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f).testTag("tile_book_doctor"),
                onClick = onNavigateToAppointments
            )
            ServiceTile(
                icon = Icons.Default.VideoCall,
                title = "Telehealth",
                subtitle = "AES-256 E2EE Video",
                bgColor = TelehealthActiveContainer,
                iconColor = TelehealthActive,
                modifier = Modifier.weight(1f).testTag("tile_telehealth"),
                onClick = { onNavigateToTelehealth(nextAppointment?.id ?: "apt_001") }
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ServiceTile(
                icon = Icons.Default.Description,
                title = "EHR Records",
                subtitle = "Labs & Diagnostics",
                bgColor = StatusInfoContainer,
                iconColor = StatusInfo,
                modifier = Modifier.weight(1f).testTag("tile_ehr_records"),
                onClick = onNavigateToRecords
            )
            ServiceTile(
                icon = Icons.Default.Medication,
                title = "Medications",
                subtitle = "Reminders & Rx",
                bgColor = StatusWarningContainer,
                iconColor = StatusWarning,
                modifier = Modifier.weight(1f).testTag("tile_medications"),
                onClick = onNavigateToMedications
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ServiceTile(
                icon = Icons.Default.Feedback,
                title = "Patient Feedback",
                subtitle = "Ratings & Reviews",
                bgColor = StatusSuccessContainer,
                iconColor = StatusSuccess,
                modifier = Modifier.weight(1f).testTag("tile_patient_feedback"),
                onClick = onNavigateToFeedback
            )
            ServiceTile(
                icon = Icons.Default.Security,
                title = "Security & HIPAA",
                subtitle = "Biometrics & Audit",
                bgColor = MaterialTheme.colorScheme.secondaryContainer,
                iconColor = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.weight(1f).testTag("tile_security_hipaa"),
                onClick = onNavigateToSettings
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ServiceTile(
                icon = Icons.Default.AutoAwesome,
                title = "AI Symptom Checker",
                subtitle = "Gemini Clinical Triage",
                bgColor = MaterialTheme.colorScheme.primaryContainer,
                iconColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f).testTag("tile_ai_symptom_checker"),
                onClick = onNavigateToSymptomChecker
            )
            ServiceTile(
                icon = Icons.AutoMirrored.Filled.ShowChart,
                title = "Vitals Trends",
                subtitle = "Room Data Visualization",
                bgColor = StatusInfoContainer,
                iconColor = StatusInfo,
                modifier = Modifier.weight(1f).testTag("tile_vitals_trends"),
                onClick = onNavigateToVitalsTrends
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // TODAY'S MEDICATION REMINDERS
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Prescription Reminders",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
            TextButton(
                onClick = onNavigateToMedications,
                modifier = Modifier.testTag("btn_see_all_meds")
            ) {
                Text("Manage All")
            }
        }

        medicationReminders.take(3).forEach { reminder ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .testTag("med_reminder_card_${reminder.id}"),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                if (reminder.adherenceStatus == AdherenceStatus.TAKEN) StatusSuccessContainer else MaterialTheme.colorScheme.primaryContainer
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (reminder.adherenceStatus == AdherenceStatus.TAKEN) Icons.Default.CheckCircle else Icons.Default.Medication,
                            contentDescription = null,
                            tint = if (reminder.adherenceStatus == AdherenceStatus.TAKEN) StatusSuccess else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${reminder.medicineName} • ${reminder.dosage}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "${reminder.reminderTime} • ${reminder.instructions}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (reminder.adherenceStatus == AdherenceStatus.TAKEN) {
                        Surface(
                            color = StatusSuccessContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "Taken",
                                color = StatusSuccess,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    } else {
                        Button(
                            onClick = { onUpdateAdherence(reminder.id, AdherenceStatus.TAKEN) },
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("btn_take_med_${reminder.id}"),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) {
                            Text("Take", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // HEALTH VITALS / METRICS
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Patient Vitals & Health Metrics",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = onNavigateToVitalsTrends,
                    modifier = Modifier.testTag("btn_dashboard_view_trends")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ShowChart, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Trends Chart", fontSize = 12.sp)
                }

                IconButton(
                    onClick = { showAddMetricDialog = true },
                    modifier = Modifier.testTag("btn_add_health_metric")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Log New Reading", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }

        DashboardVitalsTrendPreview(
            healthMetrics = healthMetrics,
            onOpenFullTrends = onNavigateToVitalsTrends
        )

        Spacer(modifier = Modifier.height(12.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            items(healthMetrics) { metric ->
                VitalsCard(metric = metric)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }

    if (showAddMetricDialog) {
        AddMetricDialog(
            onDismiss = { showAddMetricDialog = false },
            onConfirm = { newMetric ->
                onAddMetric(newMetric)
                showAddMetricDialog = false
            }
        )
    }
}

@Composable
fun ServiceTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    bgColor: Color,
    iconColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .height(90.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(bgColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(24.dp))
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
fun VitalsCard(metric: HealthMetricEntity) {
    val (icon, tint) = when (metric.metricType) {
        MetricType.BLOOD_PRESSURE -> Pair(Icons.Default.Speed, StatusAlert)
        MetricType.HEART_RATE -> Pair(Icons.Default.Favorite, StatusAlert)
        MetricType.SPO2 -> Pair(Icons.Default.WaterDrop, StatusInfo)
        MetricType.BLOOD_SUGAR -> Pair(Icons.Default.Speed, StatusWarning)
        MetricType.WEIGHT -> Pair(Icons.Default.Speed, MaterialTheme.colorScheme.primary)
    }

    Card(
        modifier = Modifier
            .width(145.dp)
            .testTag("vital_card_${metric.metricType.name}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                Surface(
                    color = StatusSuccessContainer,
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = metric.statusNote,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = StatusSuccess,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            val displayValue = if (metric.secondaryValue != null) {
                "${metric.primaryValue.toInt()}/${metric.secondaryValue.toInt()}"
            } else {
                metric.primaryValue.toString()
            }

            Text(
                text = displayValue,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = "${metric.metricType.name.replace('_', ' ')} (${metric.unit})",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.sp
            )
        }
    }
}

@Composable
fun AddMetricDialog(
    onDismiss: () -> Unit,
    onConfirm: (HealthMetricEntity) -> Unit
) {
    var selectedType by remember { mutableStateOf(MetricType.BLOOD_PRESSURE) }
    var primaryVal by remember { mutableStateOf("120") }
    var secondaryVal by remember { mutableStateOf("80") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Health Reading", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text("Select Metric Type:", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MetricType.values().take(3).forEach { type ->
                        OutlinedButton(
                            onClick = { selectedType = type },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (selectedType == type) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                            )
                        ) {
                            Text(type.name.take(4), fontSize = 11.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = primaryVal,
                    onValueChange = { primaryVal = it },
                    label = { Text(if (selectedType == MetricType.BLOOD_PRESSURE) "Systolic (mmHg)" else "Value") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_metric_primary")
                )

                if (selectedType == MetricType.BLOOD_PRESSURE) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = secondaryVal,
                        onValueChange = { secondaryVal = it },
                        label = { Text("Diastolic (mmHg)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("input_metric_secondary")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val p = primaryVal.toDoubleOrNull() ?: 120.0
                    val s = if (selectedType == MetricType.BLOOD_PRESSURE) secondaryVal.toDoubleOrNull() ?: 80.0 else null
                    val unit = when (selectedType) {
                        MetricType.BLOOD_PRESSURE -> "mmHg"
                        MetricType.HEART_RATE -> "BPM"
                        MetricType.SPO2 -> "%"
                        MetricType.BLOOD_SUGAR -> "mg/dL"
                        MetricType.WEIGHT -> "kg"
                    }
                    onConfirm(
                        HealthMetricEntity(
                            metricType = selectedType,
                            primaryValue = p,
                            secondaryValue = s,
                            unit = unit,
                            source = "PATIENT_ENTERED",
                            statusNote = "Logged"
                        )
                    )
                },
                modifier = Modifier.testTag("btn_save_metric")
            ) {
                Text("Save Reading")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun HealthTipsSection(
    tips: List<HealthTip>,
    isRefreshing: Boolean,
    selectedCategory: String,
    bookmarkedIds: List<String>,
    onSelectCategory: (String) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onRefreshTips: () -> Unit,
    modifier: Modifier = Modifier
) {
    val categories = listOf("All", "Prescription Care", "Cardiovascular", "Nutrition", "Activity & Sleep")
    val filteredTips = if (selectedCategory == "All") {
        tips
    } else {
        tips.filter { it.category.equals(selectedCategory, ignoreCase = true) }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Daily Health Tips",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Gemini AI Personalized Wellness",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 11.sp
                    )
                }
            }

            if (isRefreshing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.5.dp,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                TextButton(
                    onClick = onRefreshTips,
                    modifier = Modifier.testTag("btn_refresh_health_tips"),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh Tips",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Refresh", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Category filter chips
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 2.dp)
        ) {
            items(categories) { cat ->
                val isSelected = selectedCategory == cat
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectCategory(cat) },
                    label = { Text(cat, fontSize = 12.sp) },
                    leadingIcon = if (cat == "All" && isSelected) {
                        { Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp)) }
                    } else null,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = Color.White,
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier.testTag("filter_chip_$cat")
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (filteredTips.isEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "No tips available for $selectedCategory",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = { onSelectCategory("All") }) {
                        Text("Show All Tips")
                    }
                }
            }
        } else {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(filteredTips, key = { it.id }) { tip ->
                    HealthTipCard(
                        tip = tip,
                        isBookmarked = bookmarkedIds.contains(tip.id),
                        onToggleBookmark = { onToggleBookmark(tip.id) }
                    )
                }
            }
        }
    }
}

@Composable
fun HealthTipCard(
    tip: HealthTip,
    isBookmarked: Boolean,
    onToggleBookmark: () -> Unit,
    modifier: Modifier = Modifier
) {
    val categoryIcon = when (tip.category) {
        "Prescription Care" -> Icons.Default.Medication
        "Cardiovascular" -> Icons.Default.Favorite
        "Nutrition" -> Icons.Default.Lightbulb
        "Activity & Sleep" -> Icons.Default.Speed
        else -> Icons.Default.AutoAwesome
    }

    val categoryColor = when (tip.category) {
        "Prescription Care" -> StatusWarning
        "Cardiovascular" -> StatusAlert
        "Nutrition" -> StatusSuccess
        "Activity & Sleep" -> StatusInfo
        else -> MaterialTheme.colorScheme.primary
    }

    Card(
        modifier = modifier
            .width(285.dp)
            .testTag("health_tip_card_${tip.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // Header: Category badge + Bookmark button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = categoryColor.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = categoryIcon,
                            contentDescription = null,
                            tint = categoryColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = tip.category,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = categoryColor,
                            fontSize = 11.sp
                        )
                    }
                }

                IconButton(
                    onClick = onToggleBookmark,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("btn_bookmark_tip_${tip.id}")
                ) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = if (isBookmarked) "Bookmarked" else "Bookmark Tip",
                        tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Tip Title
            Text(
                text = tip.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Clinical advice
            Text(
                text = tip.advice,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                maxLines = 3
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Actionable Item Box
            Surface(
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp).padding(top = 1.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(
                            text = "Today's Action:",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 11.sp
                        )
                        Text(
                            text = tip.actionableItem,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Relevance reason footnote
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = tip.relevanceReason,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 10.sp,
                    maxLines = 1
                )
            }
        }
    }
}

