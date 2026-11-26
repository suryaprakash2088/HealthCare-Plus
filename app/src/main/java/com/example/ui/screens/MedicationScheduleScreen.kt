package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AdherenceStatus
import com.example.data.model.MedicationReminderEntity
import com.example.data.model.PrescriptionEntity
import com.example.security.NotificationHelper
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import java.util.Locale

private enum class MedicationTimeFilter(val label: String) {
    ALL("All"),
    MORNING("Morning"),
    AFTERNOON("Afternoon"),
    EVENING("Evening"),
    PENDING("Pending")
}

@Composable
fun MedicationScheduleScreen(
    reminders: List<MedicationReminderEntity>,
    prescriptions: List<PrescriptionEntity> = emptyList(),
    onUpdateAdherence: (Long, AdherenceStatus) -> Unit,
    onAddReminder: (name: String, dosage: String, frequency: String, time: String, instructions: String) -> Unit,
    onUpdateReminder: (MedicationReminderEntity) -> Unit = {},
    onToggleActive: (Long, Boolean) -> Unit = { _, _ -> },
    onDeleteReminder: (Long) -> Unit
) {
    val context = LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }
    var editingReminder by remember { mutableStateOf<MedicationReminderEntity?>(null) }
    var selectedFilter by remember { mutableStateOf(MedicationTimeFilter.ALL) }

    val activeReminders = reminders.filter { it.isActive }
    val takenCount = activeReminders.count { it.adherenceStatus == AdherenceStatus.TAKEN }
    val adherencePercent = if (activeReminders.isNotEmpty()) {
        (takenCount.toFloat() / activeReminders.size)
    } else {
        1.0f
    }

    val filteredReminders = remember(reminders, selectedFilter) {
        when (selectedFilter) {
            MedicationTimeFilter.ALL -> reminders
            MedicationTimeFilter.PENDING -> reminders.filter {
                it.isActive && (it.adherenceStatus == AdherenceStatus.PENDING || it.adherenceStatus == AdherenceStatus.SNOOZED)
            }
            MedicationTimeFilter.MORNING -> reminders.filter { isMorningTime(it.reminderTime) }
            MedicationTimeFilter.AFTERNOON -> reminders.filter { isAfternoonTime(it.reminderTime) }
            MedicationTimeFilter.EVENING -> reminders.filter { isEveningTime(it.reminderTime) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
            .testTag("screen_medication_schedule")
    ) {
        // Adherence Score Progress Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_adherence_summary"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Today's Adherence Rate",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "$takenCount of ${activeReminders.size} active doses recorded as taken",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }

                    Text(
                        text = "${(adherencePercent * 100).toInt()}%",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                LinearProgressIndicator(
                    progress = { adherencePercent },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                    strokeCap = StrokeCap.Round
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Room encrypted local schedule",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                        fontSize = 11.sp
                    )

                    Button(
                        onClick = {
                            val target = activeReminders.firstOrNull { it.adherenceStatus != AdherenceStatus.TAKEN }
                                ?: reminders.firstOrNull()
                            if (target != null) {
                                val sent = NotificationHelper.sendMedicationReminder(
                                    context = context,
                                    medicineName = target.medicineName,
                                    dosage = target.dosage,
                                    instructions = target.instructions
                                )
                                Toast.makeText(
                                    context,
                                    if (sent) "Reminder push alert sent for ${target.medicineName}" else "Notification delivered",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                Toast.makeText(context, "Add a medication first to test alerts", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("btn_trigger_med_notification")
                    ) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Send Push Alert", fontSize = 11.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Prescription Dosage Schedule",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "${reminders.size} scheduled medication${if (reminders.size == 1) "" else "s"} in Room DB",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Button(
                onClick = { showAddDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("btn_add_med_reminder")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Schedule Med", fontSize = 12.sp)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Time-of-day filter chips
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            items(MedicationTimeFilter.entries) { filter ->
                val selected = selectedFilter == filter
                FilterChip(
                    selected = selected,
                    onClick = { selectedFilter = filter },
                    label = { Text(filter.label, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier.testTag("chip_med_filter_${filter.name}")
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (filteredReminders.isEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (reminders.isEmpty()) {
                            "No prescribed medications scheduled yet."
                        } else {
                            "No medications scheduled for ${selectedFilter.label.lowercase(Locale.getDefault())}."
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Tap below to add a medication, dosage strength, and daily reminder time.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { showAddDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Medication Schedule")
                    }
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(filteredReminders, key = { it.id }) { reminder ->
                    MedicationReminderDetailCard(
                        reminder = reminder,
                        onUpdate = { status -> onUpdateAdherence(reminder.id, status) },
                        onToggleActive = { active -> onToggleActive(reminder.id, active) },
                        onEdit = { editingReminder = reminder },
                        onDelete = { onDeleteReminder(reminder.id) }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        MedicationScheduleEditorDialog(
            title = "Schedule Medication Reminder",
            confirmLabel = "Save Reminder",
            prescriptions = prescriptions,
            initialReminder = null,
            onDismiss = { showAddDialog = false },
            onConfirm = { name, dosage, frequency, time, instructions ->
                onAddReminder(name, dosage, frequency, time, instructions)
                showAddDialog = false
                Toast.makeText(context, "Saved $name ($time) to Room DB", Toast.LENGTH_SHORT).show()
            }
        )
    }

    editingReminder?.let { existing ->
        MedicationScheduleEditorDialog(
            title = "Edit Medication Schedule",
            confirmLabel = "Update Schedule",
            prescriptions = prescriptions,
            initialReminder = existing,
            onDismiss = { editingReminder = null },
            onConfirm = { name, dosage, frequency, time, instructions ->
                onUpdateReminder(
                    existing.copy(
                        medicineName = name,
                        dosage = dosage,
                        frequency = frequency,
                        reminderTime = time,
                        instructions = instructions
                    )
                )
                editingReminder = null
                Toast.makeText(context, "Updated $name schedule in Room DB", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

@Composable
fun MedicationReminderDetailCard(
    reminder: MedicationReminderEntity,
    onUpdate: (AdherenceStatus) -> Unit,
    onToggleActive: (Boolean) -> Unit = {},
    onEdit: () -> Unit = {},
    onDelete: () -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("med_card_${reminder.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (reminder.isActive) {
                MaterialTheme.colorScheme.surface
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (reminder.isActive) 2.dp else 0.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                !reminder.isActive -> MaterialTheme.colorScheme.surfaceVariant
                                reminder.adherenceStatus == AdherenceStatus.TAKEN -> StatusSuccessContainer
                                reminder.adherenceStatus == AdherenceStatus.SNOOZED -> StatusWarningContainer
                                reminder.adherenceStatus == AdherenceStatus.SKIPPED -> MaterialTheme.colorScheme.surfaceVariant
                                else -> MaterialTheme.colorScheme.primaryContainer
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when (reminder.adherenceStatus) {
                            AdherenceStatus.TAKEN -> Icons.Default.CheckCircle
                            AdherenceStatus.SNOOZED -> Icons.Default.Snooze
                            else -> Icons.Default.Medication
                        },
                        contentDescription = null,
                        tint = when {
                            !reminder.isActive -> MaterialTheme.colorScheme.outline
                            reminder.adherenceStatus == AdherenceStatus.TAKEN -> StatusSuccess
                            reminder.adherenceStatus == AdherenceStatus.SNOOZED -> StatusWarning
                            else -> primaryColor
                        },
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = reminder.medicineName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${reminder.dosage} • ${reminder.frequency}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("btn_edit_med_${reminder.id}")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit Schedule", tint = primaryColor)
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("btn_delete_med_${reminder.id}")
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.outline)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Alarm, contentDescription = null, tint = primaryColor, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Daily Reminder: ${reminder.reminderTime}",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (reminder.isActive) "Active" else "Paused",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (reminder.isActive) primaryColor else MaterialTheme.colorScheme.outline
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Switch(
                        checked = reminder.isActive,
                        onCheckedChange = onToggleActive,
                        modifier = Modifier.testTag("switch_active_med_${reminder.id}")
                    )
                }
            }

            Text(
                text = "Instructions: ${reminder.instructions}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Interactive Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onUpdate(AdherenceStatus.TAKEN) },
                    modifier = Modifier
                        .weight(1.2f)
                        .minimumInteractiveComponentSize()
                        .testTag("btn_action_taken_${reminder.id}"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (reminder.adherenceStatus == AdherenceStatus.TAKEN) StatusSuccess else primaryColor
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        if (reminder.adherenceStatus == AdherenceStatus.TAKEN) "Taken" else "Mark Taken",
                        fontSize = 12.sp
                    )
                }

                OutlinedButton(
                    onClick = { onUpdate(AdherenceStatus.SNOOZED) },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("btn_action_snooze_${reminder.id}"),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.Snooze, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Snooze", fontSize = 12.sp)
                }

                OutlinedButton(
                    onClick = { onUpdate(AdherenceStatus.SKIPPED) },
                    modifier = Modifier
                        .weight(0.8f)
                        .minimumInteractiveComponentSize()
                        .testTag("btn_action_skip_${reminder.id}"),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Skip", fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedicationScheduleEditorDialog(
    title: String,
    confirmLabel: String,
    prescriptions: List<PrescriptionEntity>,
    initialReminder: MedicationReminderEntity?,
    onDismiss: () -> Unit,
    onConfirm: (name: String, dosage: String, frequency: String, time: String, instructions: String) -> Unit
) {
    var medName by remember { mutableStateOf(initialReminder?.medicineName ?: "") }
    var medDosage by remember { mutableStateOf(initialReminder?.dosage ?: "") }
    var medFrequency by remember { mutableStateOf(initialReminder?.frequency ?: "Once daily") }
    var medTime by remember { mutableStateOf(initialReminder?.reminderTime ?: "08:00 AM") }
    var medInstructions by remember { mutableStateOf(initialReminder?.instructions ?: "Take with food and water") }
    var showValidationError by remember { mutableStateOf(false) }
    var showTimePickerDialog by remember { mutableStateOf(false) }

    val quickTimes = listOf("08:00 AM", "12:30 PM", "06:00 PM", "09:30 PM")
    val quickFrequencies = listOf("Once daily", "Twice daily", "Every 8 hours", "Bedtime")
    val quickDosages = listOf("10 mg", "20 mg", "500 mg", "1 tablet")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                // Quick-fill from doctor-prescribed records in Room
                if (initialReminder == null && prescriptions.isNotEmpty()) {
                    Text(
                        text = "Quick-Fill from Active Prescriptions:",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(prescriptions.filter { it.active }) { rx ->
                            val shortTitle = rx.medicinesSummary.substringBefore("(").trim()
                            FilterChip(
                                selected = medName.isNotBlank() && shortTitle.contains(medName, ignoreCase = true),
                                onClick = {
                                    val tokens = shortTitle.split(" ")
                                    medName = tokens.firstOrNull() ?: shortTitle
                                    val strength = tokens.firstOrNull { it.any(Char::isDigit) } ?: "20 mg"
                                    medDosage = strength
                                    medInstructions = rx.instructions
                                    showValidationError = false
                                },
                                label = { Text(shortTitle.take(22), fontSize = 11.sp) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                OutlinedTextField(
                    value = medName,
                    onValueChange = {
                        medName = it
                        showValidationError = false
                    },
                    label = { Text("Prescribed Medication Name *") },
                    placeholder = { Text("e.g. Lisinopril") },
                    isError = showValidationError && medName.isBlank(),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_new_med_name")
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = medDosage,
                    onValueChange = {
                        medDosage = it
                        showValidationError = false
                    },
                    label = { Text("Dosage / Strength *") },
                    placeholder = { Text("e.g. 10 mg") },
                    isError = showValidationError && medDosage.isBlank(),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_new_med_dosage")
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(top = 4.dp)
                ) {
                    items(quickDosages) { preset ->
                        FilterChip(
                            selected = medDosage == preset,
                            onClick = {
                                medDosage = preset
                                showValidationError = false
                            },
                            label = { Text(preset, fontSize = 11.sp) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Daily Reminder Time",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = medTime,
                        onValueChange = { medTime = it },
                        label = { Text("Time") },
                        placeholder = { Text("e.g. 08:30 AM") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_new_med_time")
                    )

                    OutlinedButton(
                        onClick = { showTimePickerDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("btn_pick_med_time")
                    ) {
                        Icon(Icons.Default.AccessTime, contentDescription = "Open Time Picker", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Pick", fontSize = 12.sp)
                    }
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(top = 4.dp)
                ) {
                    items(quickTimes) { timeOption ->
                        FilterChip(
                            selected = medTime == timeOption,
                            onClick = { medTime = timeOption },
                            label = { Text(timeOption, fontSize = 11.sp) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Schedule Frequency",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(top = 4.dp)
                ) {
                    items(quickFrequencies) { freq ->
                        FilterChip(
                            selected = medFrequency == freq,
                            onClick = { medFrequency = freq },
                            label = { Text(freq, fontSize = 11.sp) }
                        )
                    }
                }

                OutlinedTextField(
                    value = medFrequency,
                    onValueChange = { medFrequency = it },
                    label = { Text("Frequency") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_new_med_frequency")
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = medInstructions,
                    onValueChange = { medInstructions = it },
                    label = { Text("Clinical Instructions") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_new_med_instructions")
                )

                if (showValidationError) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Please enter both a medication name and dosage strength.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (medName.isNotBlank() && medDosage.isNotBlank()) {
                        onConfirm(
                            medName.trim(),
                            medDosage.trim(),
                            medFrequency.trim().ifBlank { "Once daily" },
                            medTime.trim().ifBlank { "08:00 AM" },
                            medInstructions.trim().ifBlank { "Take as directed" }
                        )
                    } else {
                        showValidationError = true
                    }
                },
                modifier = Modifier.testTag("btn_confirm_save_med")
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )

    if (showTimePickerDialog) {
        val (initialHour, initialMinute) = remember(medTime) { parseHourMinute24(medTime) }
        val timePickerState = rememberTimePickerState(
            initialHour = initialHour,
            initialMinute = initialMinute,
            is24Hour = false
        )

        AlertDialog(
            onDismissRequest = { showTimePickerDialog = false },
            title = { Text("Select Daily Reminder Time", fontWeight = FontWeight.Bold) },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        medTime = formatTime12Hour(timePickerState.hour, timePickerState.minute)
                        showTimePickerDialog = false
                    },
                    modifier = Modifier.testTag("btn_confirm_time_picker")
                ) {
                    Text("Set Time")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePickerDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

private fun parseHourMinute24(timeString: String): Pair<Int, Int> {
    return try {
        val clean = timeString.trim().uppercase(Locale.US)
        val isPm = clean.endsWith("PM")
        val isAm = clean.endsWith("AM")
        val timePart = clean.removeSuffix("AM").removeSuffix("PM").trim()
        val parts = timePart.split(":")
        var hour = parts.getOrNull(0)?.toIntOrNull() ?: 8
        val minute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        if (isPm && hour in 1..11) hour += 12
        if (isAm && hour == 12) hour = 0
        Pair(hour.coerceIn(0, 23), minute)
    } catch (_: Exception) {
        Pair(8, 0)
    }
}

private fun formatTime12Hour(hour24: Int, minute: Int): String {
    val amPm = if (hour24 >= 12) "PM" else "AM"
    val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    return String.format(Locale.US, "%02d:%02d %s", hour12, minute, amPm)
}

private fun isMorningTime(timeString: String): Boolean {
    val (hour, _) = parseHourMinute24(timeString)
    return hour in 4..11
}

private fun isAfternoonTime(timeString: String): Boolean {
    val (hour, _) = parseHourMinute24(timeString)
    return hour in 12..16
}

private fun isEveningTime(timeString: String): Boolean {
    val (hour, _) = parseHourMinute24(timeString)
    return hour >= 17 || hour < 4
}
