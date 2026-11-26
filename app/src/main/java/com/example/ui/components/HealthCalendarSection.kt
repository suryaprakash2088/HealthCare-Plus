package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AdherenceStatus
import com.example.data.model.AppointmentEntity
import com.example.data.model.AppointmentStatus
import com.example.data.model.AppointmentType
import com.example.data.model.MedicationReminderEntity
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import com.example.ui.theme.TelehealthActive
import com.example.ui.theme.TelehealthActiveContainer
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private data class CalendarDayCell(
    val dateKey: String,
    val dayNumber: Int,
    val isCurrentMonth: Boolean,
    val isToday: Boolean,
    val isFutureOrToday: Boolean
)

@Composable
fun HealthCalendarSection(
    appointments: List<AppointmentEntity>,
    medicationReminders: List<MedicationReminderEntity>,
    onNavigateToAppointments: () -> Unit,
    onNavigateToTelehealth: (String) -> Unit,
    onNavigateToMedications: () -> Unit,
    onUpdateAdherence: (Long, AdherenceStatus) -> Unit,
    modifier: Modifier = Modifier
) {
    val isoFormatter = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val monthTitleFormatter = remember { SimpleDateFormat("MMMM yyyy", Locale.getDefault()) }
    val dayTitleFormatter = remember { SimpleDateFormat("EEE, MMM d", Locale.getDefault()) }

    val todayCalendar = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }
    val todayKey = remember { isoFormatter.format(todayCalendar.time) }

    var monthOffset by remember { mutableIntStateOf(0) }
    var selectedDateKey by remember { mutableStateOf(todayKey) }

    val displayedMonthCal = remember(monthOffset) {
        (todayCalendar.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, monthOffset)
        }
    }

    val activeAppointments = remember(appointments) {
        appointments.filter { it.status != AppointmentStatus.CANCELLED }
    }
    val appointmentsByDate = remember(activeAppointments) {
        activeAppointments.groupBy { it.date }
    }
    val activeMeds = remember(medicationReminders) {
        medicationReminders.filter { it.isActive }
    }

    val calendarCells = remember(monthOffset, todayKey) {
        buildMonthCells(
            monthStart = displayedMonthCal,
            todayKey = todayKey,
            isoFormatter = isoFormatter
        )
    }

    val selectedAppointments = appointmentsByDate[selectedDateKey].orEmpty()
    val isSelectedToday = selectedDateKey == todayKey
    val isSelectedUpcoming = selectedDateKey >= todayKey
    val scheduledMedsForSelectedDay = if (isSelectedUpcoming) activeMeds else emptyList()

    val selectedDateFormatted = remember(selectedDateKey) {
        try {
            val parsed = isoFormatter.parse(selectedDateKey)
            if (parsed != null) dayTitleFormatter.format(parsed) else selectedDateKey
        } catch (e: Exception) {
            selectedDateKey
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // Section Header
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
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Care & Medication Calendar",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Upcoming visits & daily Rx doses",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 11.sp
                    )
                }
            }

            if (monthOffset != 0 || selectedDateKey != todayKey) {
                TextButton(
                    onClick = {
                        monthOffset = 0
                        selectedDateKey = todayKey
                    },
                    modifier = Modifier.testTag("btn_calendar_jump_today")
                ) {
                    Text("Today", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_dashboard_calendar"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                // Month Stepper Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { monthOffset -= 1 },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("btn_calendar_prev_month")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Previous Month",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Text(
                        text = monthTitleFormatter.format(displayedMonthCal.time),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("text_calendar_month_title")
                    )

                    IconButton(
                        onClick = { monthOffset += 1 },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("btn_calendar_next_month")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Next Month",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Weekday Labels
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach { dayName ->
                        Text(
                            text = dayName,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Calendar Weeks Grid
                val weeks = calendarCells.chunked(7)
                weeks.forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        week.forEach { cell ->
                            val dayAppointments = appointmentsByDate[cell.dateKey].orEmpty()
                            val hasTelehealth = dayAppointments.any { it.type == AppointmentType.TELEHEALTH_VIDEO }
                            val hasInPerson = dayAppointments.any { it.type == AppointmentType.IN_PERSON }
                            val hasMedication = cell.isFutureOrToday && activeMeds.isNotEmpty()
                            val isSelected = cell.dateKey == selectedDateKey
                            val allMedsTakenToday = cell.isToday && activeMeds.isNotEmpty() &&
                                activeMeds.all { it.adherenceStatus == AdherenceStatus.TAKEN }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .padding(2.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        when {
                                            isSelected -> MaterialTheme.colorScheme.primary
                                            dayAppointments.isNotEmpty() && cell.isCurrentMonth ->
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                                            else -> Color.Transparent
                                        }
                                    )
                                    .then(
                                        if (cell.isToday && !isSelected) {
                                            Modifier.border(
                                                1.5.dp,
                                                MaterialTheme.colorScheme.primary,
                                                RoundedCornerShape(10.dp)
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .clickable { selectedDateKey = cell.dateKey }
                                    .testTag("calendar_day_${cell.dateKey}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = cell.dayNumber.toString(),
                                        fontSize = 13.sp,
                                        fontWeight = if (cell.isToday || isSelected || dayAppointments.isNotEmpty()) {
                                            FontWeight.Bold
                                        } else {
                                            FontWeight.Normal
                                        },
                                        color = when {
                                            isSelected -> Color.White
                                            !cell.isCurrentMonth -> MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                            cell.isToday -> MaterialTheme.colorScheme.primary
                                            else -> MaterialTheme.colorScheme.onSurface
                                        }
                                    )

                                    Spacer(modifier = Modifier.height(3.dp))

                                    // Highlight Dots Row
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (hasTelehealth) {
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isSelected) Color.White else TelehealthActive)
                                            )
                                        }
                                        if (hasInPerson) {
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isSelected) Color.White else StatusInfo)
                                            )
                                        }
                                        if (hasMedication) {
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        when {
                                                            isSelected -> Color(0xFFFDE68A)
                                                            allMedsTakenToday -> StatusSuccess
                                                            else -> StatusWarning
                                                        }
                                                    )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Color Legend
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CalendarLegendDot(color = TelehealthActive, label = "Telehealth")
                    CalendarLegendDot(color = StatusInfo, label = "Clinic Visit")
                    CalendarLegendDot(color = StatusWarning, label = "Med Dose")
                    CalendarLegendDot(color = StatusSuccess, label = "Doses Taken")
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
                )

                // Selected Date Agenda Breakdown
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isSelectedToday) "Today • $selectedDateFormatted" else selectedDateFormatted,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${selectedAppointments.size} visit(s) • ${scheduledMedsForSelectedDay.size} Rx",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (selectedAppointments.isEmpty() && scheduledMedsForSelectedDay.isEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (selectedDateKey < todayKey) {
                                "No recorded doctor visits on this past date."
                            } else {
                                "No appointments or active medications scheduled for this day."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    // Appointments for selected date
                    selectedAppointments.forEach { apt ->
                        val isTelehealth = apt.type == AppointmentType.TELEHEALTH_VIDEO
                        Surface(
                            color = if (isTelehealth) {
                                TelehealthActiveContainer.copy(alpha = 0.6f)
                            } else {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .testTag("calendar_agenda_apt_${apt.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isTelehealth) Icons.Default.VideoCall else Icons.Default.CalendarMonth,
                                    contentDescription = null,
                                    tint = if (isTelehealth) TelehealthActive else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${apt.timeSlot} • ${apt.doctorName}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${apt.doctorSpecialty} • ${apt.reason}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Button(
                                    onClick = {
                                        if (isTelehealth) onNavigateToTelehealth(apt.id)
                                        else onNavigateToAppointments()
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isTelehealth) TelehealthActive else MaterialTheme.colorScheme.primary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Text(
                                        text = if (isTelehealth) "Join" else "View",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    // Medication Doses for selected date (shown for today and upcoming dates)
                    scheduledMedsForSelectedDay.take(4).forEach { med ->
                        val isTakenToday = isSelectedToday && med.adherenceStatus == AdherenceStatus.TAKEN
                        Surface(
                            color = if (isTakenToday) {
                                StatusSuccessContainer.copy(alpha = 0.55f)
                            } else {
                                StatusWarningContainer.copy(alpha = 0.4f)
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clickable { onNavigateToMedications() }
                                .testTag("calendar_agenda_med_${med.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isTakenToday) Icons.Default.CheckCircle else Icons.Default.Medication,
                                    contentDescription = null,
                                    tint = if (isTakenToday) StatusSuccess else StatusWarning,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${med.reminderTime} • ${med.medicineName} (${med.dosage})",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = med.instructions,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                if (isSelectedToday && !isTakenToday) {
                                    Button(
                                        onClick = { onUpdateAdherence(med.id, AdherenceStatus.TAKEN) },
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.height(32.dp)
                                    ) {
                                        Text("Take", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                } else {
                                    Surface(
                                        color = if (isTakenToday) StatusSuccessContainer else MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = if (isTakenToday) "Taken" else "Scheduled",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isTakenToday) StatusSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun buildMonthCells(
    monthStart: Calendar,
    todayKey: String,
    isoFormatter: SimpleDateFormat
): List<CalendarDayCell> {
    val cal = monthStart.clone() as Calendar
    val targetMonth = cal.get(Calendar.MONTH)
    val firstDayOfWeekOffset = cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
    cal.add(Calendar.DAY_OF_MONTH, -firstDayOfWeekOffset)

    val daysInMonth = monthStart.getActualMaximum(Calendar.DAY_OF_MONTH)
    val totalCells = if (firstDayOfWeekOffset + daysInMonth > 35) 42 else 35

    val cells = ArrayList<CalendarDayCell>(totalCells)
    for (i in 0 until totalCells) {
        val dateKey = isoFormatter.format(cal.time)
        cells.add(
            CalendarDayCell(
                dateKey = dateKey,
                dayNumber = cal.get(Calendar.DAY_OF_MONTH),
                isCurrentMonth = cal.get(Calendar.MONTH) == targetMonth,
                isToday = dateKey == todayKey,
                isFutureOrToday = dateKey >= todayKey
            )
        )
        cal.add(Calendar.DAY_OF_MONTH, 1)
    }
    return cells
}
