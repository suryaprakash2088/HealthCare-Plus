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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppointmentEntity
import com.example.data.model.AppointmentStatus
import com.example.data.model.AppointmentType
import com.example.data.model.DoctorEntity
import com.example.data.repository.BookingResult
import com.example.ui.theme.HealthTealPrimary
import com.example.ui.theme.StatusAlert
import com.example.ui.theme.StatusAlertContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import com.example.ui.theme.TelehealthActive
import com.example.ui.theme.TelehealthActiveContainer
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun DoctorBookingMainScreen(
    doctors: List<DoctorEntity>,
    appointments: List<AppointmentEntity>,
    initialSpecialty: String? = null,
    onBookSlot: suspend (DoctorEntity, String, String, AppointmentType, String, String) -> BookingResult,
    onCancelAppointment: (String) -> Unit,
    onRescheduleAppointment: (String, String, String) -> Unit,
    onJoinTelehealth: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedDoctorForBooking by remember { mutableStateOf<DoctorEntity?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
            edgePadding = 16.dp,
            modifier = Modifier.fillMaxWidth().testTag("tabs_appointments_doctors")
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Find Doctors", fontWeight = FontWeight.Bold) },
                modifier = Modifier.testTag("tab_find_doctors")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("My Scheduled Visits (${appointments.count { it.status != AppointmentStatus.CANCELLED }})", fontWeight = FontWeight.Bold) },
                modifier = Modifier.testTag("tab_my_visits")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Visit History", fontWeight = FontWeight.Bold) },
                modifier = Modifier.testTag("tab_visit_history")
            )
        }

        when (selectedTab) {
            0 -> {
                DoctorDirectoryView(
                    doctors = doctors,
                    initialSpecialty = initialSpecialty,
                    onSelectDoctor = { doctor ->
                        selectedDoctorForBooking = doctor
                    }
                )
            }
            1 -> {
                ScheduledAppointmentsView(
                    appointments = appointments.filter { it.status != AppointmentStatus.CANCELLED && it.status != AppointmentStatus.COMPLETED },
                    onCancel = onCancelAppointment,
                    onReschedule = onRescheduleAppointment,
                    onJoinTelehealth = onJoinTelehealth
                )
            }
            2 -> {
                HistoryAppointmentsView(
                    appointments = appointments.filter { it.status == AppointmentStatus.CANCELLED || it.status == AppointmentStatus.COMPLETED }
                )
            }
        }
    }

    if (selectedDoctorForBooking != null) {
        BookingModalDialog(
            doctor = selectedDoctorForBooking!!,
            onDismiss = { selectedDoctorForBooking = null },
            onConfirmBooking = onBookSlot
        )
    }
}

@Composable
fun DoctorDirectoryView(
    doctors: List<DoctorEntity>,
    initialSpecialty: String? = null,
    onSelectDoctor: (DoctorEntity) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedSpecialty by remember(initialSpecialty) {
        mutableStateOf(initialSpecialty?.let { spec ->
            if (spec.contains("Cardio", true)) "Cardiology"
            else if (spec.contains("Neuro", true)) "Neurology"
            else if (spec.contains("Derma", true)) "Dermatology"
            else if (spec.contains("Pedia", true)) "Pediatrics"
            else if (spec.contains("Ortho", true)) "Orthopedics"
            else if (spec.contains("Internal", true)) "Internal Medicine"
            else "All"
        } ?: "All")
    }

    val specialties = listOf("All", "Cardiology", "Internal Medicine", "Neurology", "Dermatology", "Pediatrics", "Orthopedics")

    val filteredDoctors = doctors.filter { doctor ->
        val matchesQuery = doctor.name.contains(searchQuery, ignoreCase = true) ||
                doctor.specialty.contains(searchQuery, ignoreCase = true) ||
                doctor.clinicName.contains(searchQuery, ignoreCase = true)

        val matchesSpecialty = if (selectedSpecialty == "All") true else doctor.specialty.contains(selectedSpecialty, ignoreCase = true)
        matchesQuery && matchesSpecialty
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(modifier = Modifier.height(12.dp))

        // Search Input
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search by doctor name or specialty...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search Icon") },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Cancel, contentDescription = "Clear")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("input_search_doctors")
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Specialty Filter Chips
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            items(specialties) { spec ->
                FilterChip(
                    selected = selectedSpecialty == spec,
                    onClick = { selectedSpecialty = spec },
                    label = { Text(spec, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier.testTag("chip_specialty_$spec")
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Verified Clinicians (${filteredDoctors.size})",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(6.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            items(filteredDoctors) { doctor ->
                DoctorCard(doctor = doctor, onBookClick = { onSelectDoctor(doctor) })
            }
        }
    }
}

@Composable
fun DoctorCard(
    doctor: DoctorEntity,
    onBookClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("doctor_card_${doctor.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "Doctor Avatar",
                        tint = HealthTealPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = doctor.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = "Verified Doctor",
                            tint = HealthTealPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = "${doctor.specialty} • ${doctor.experienceYears} yrs exp",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    color = StatusWarningContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = StatusWarning, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = "${doctor.rating}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = StatusWarning
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = doctor.qualification,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${doctor.clinicName} • ${doctor.clinicAddress}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Consultation Fee",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                    Text(
                        text = "$${doctor.consultationFee.toInt()}.00",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Button(
                    onClick = onBookClick,
                    modifier = Modifier.testTag("btn_book_${doctor.id}"),
                    colors = ButtonDefaults.buttonColors(containerColor = HealthTealPrimary),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Select Slot", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun BookingModalDialog(
    doctor: DoctorEntity,
    onDismiss: () -> Unit,
    onConfirmBooking: suspend (DoctorEntity, String, String, AppointmentType, String, String) -> BookingResult
) {
    val coroutineScope = rememberCoroutineScope()
    val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val cal = Calendar.getInstance()

    // 5 upcoming selectable dates
    val availableDates = remember {
        val list = mutableListOf<String>()
        for (i in 0..5) {
            val c = Calendar.getInstance()
            c.add(Calendar.DAY_OF_YEAR, i)
            list.add(dateFormat.format(c.time))
        }
        list
    }

    var selectedDate by remember { mutableStateOf(availableDates.first()) }
    val slots = remember(doctor) { doctor.availableSlots.split(",") }
    var selectedSlot by remember { mutableStateOf(slots.firstOrNull() ?: "10:00 AM") }
    var consultationType by remember { mutableStateOf(AppointmentType.TELEHEALTH_VIDEO) }
    var patientReason by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var bookingInProgress by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Schedule Consultation", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(doctor.name, style = MaterialTheme.typography.bodySmall, color = HealthTealPrimary)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .fillMaxWidth()
            ) {
                if (errorMessage != null) {
                    Surface(
                        color = StatusAlertContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                    ) {
                        Text(
                            text = errorMessage!!,
                            color = StatusAlert,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Text("1. Select Consultation Mode:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { consultationType = AppointmentType.TELEHEALTH_VIDEO },
                        modifier = Modifier.weight(1f).testTag("btn_mode_telehealth"),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (consultationType == AppointmentType.TELEHEALTH_VIDEO) TelehealthActiveContainer else Color.Transparent
                        )
                    ) {
                        Icon(Icons.Default.VideoCall, contentDescription = null, tint = TelehealthActive, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Telehealth", fontSize = 12.sp, color = TelehealthActive)
                    }

                    OutlinedButton(
                        onClick = { consultationType = AppointmentType.IN_PERSON },
                        modifier = Modifier.weight(1f).testTag("btn_mode_inperson"),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (consultationType == AppointmentType.IN_PERSON) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                        )
                    ) {
                        Icon(Icons.Default.MedicalServices, contentDescription = null, tint = HealthTealPrimary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("In-Person", fontSize = 12.sp, color = HealthTealPrimary)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text("2. Choose Visit Date:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(availableDates) { dateStr ->
                        Surface(
                            color = if (selectedDate == dateStr) HealthTealPrimary else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .clickable { selectedDate = dateStr }
                                .testTag("slot_date_$dateStr")
                        ) {
                            Text(
                                text = dateStr,
                                color = if (selectedDate == dateStr) Color.White else MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text("3. Available Time Slot:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(slots) { slot ->
                        Surface(
                            color = if (selectedSlot == slot) HealthTealPrimary else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .clickable { selectedSlot = slot }
                                .testTag("slot_time_$slot")
                        ) {
                            Text(
                                text = slot,
                                color = if (selectedSlot == slot) Color.White else MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = patientReason,
                    onValueChange = { patientReason = it },
                    label = { Text("Chief Complaint / Reason for visit") },
                    placeholder = { Text("e.g. Follow-up consultation or symptoms") },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().testTag("input_appointment_reason")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (patientReason.isBlank()) {
                        patientReason = "General Consultation"
                    }
                    bookingInProgress = true
                    coroutineScope.launch {
                        val result = onConfirmBooking(
                            doctor,
                            selectedDate,
                            selectedSlot,
                            consultationType,
                            patientReason,
                            "Patient requested $consultationType booking"
                        )
                        bookingInProgress = false
                        when (result) {
                            is BookingResult.Success -> {
                                onDismiss()
                            }
                            is BookingResult.Conflict -> {
                                errorMessage = result.message
                            }
                            is BookingResult.Error -> {
                                errorMessage = result.error
                            }
                        }
                    }
                },
                enabled = !bookingInProgress,
                colors = ButtonDefaults.buttonColors(containerColor = HealthTealPrimary),
                modifier = Modifier.testTag("btn_confirm_booking_submit")
            ) {
                Text(if (bookingInProgress) "Checking Availability..." else "Confirm Booking")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun ScheduledAppointmentsView(
    appointments: List<AppointmentEntity>,
    onCancel: (String) -> Unit,
    onReschedule: (String, String, String) -> Unit,
    onJoinTelehealth: (String) -> Unit
) {
    if (appointments.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(56.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text("No Active Appointments", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(
                    "You do not have any upcoming doctor visits scheduled.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(appointments) { apt ->
                ScheduledAppointmentCard(
                    appointment = apt,
                    onCancel = { onCancel(apt.id) },
                    onReschedule = { onReschedule(apt.id, apt.date, "03:30 PM") },
                    onJoinTelehealth = { onJoinTelehealth(apt.id) }
                )
            }
        }
    }
}

@Composable
fun ScheduledAppointmentCard(
    appointment: AppointmentEntity,
    onCancel: () -> Unit,
    onReschedule: () -> Unit,
    onJoinTelehealth: () -> Unit
) {
    var showCancelDialog by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("appointment_card_${appointment.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = if (appointment.type == AppointmentType.TELEHEALTH_VIDEO) TelehealthActiveContainer else MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = if (appointment.type == AppointmentType.TELEHEALTH_VIDEO) "TELEHEALTH VIDEO" else "IN-PERSON VISIT",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (appointment.type == AppointmentType.TELEHEALTH_VIDEO) TelehealthActive else HealthTealPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Surface(
                    color = StatusSuccessContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = appointment.status.name,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = StatusSuccess,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = appointment.doctorName,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                text = appointment.doctorSpecialty,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = HealthTealPrimary, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${appointment.date} at ${appointment.timeSlot}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Reason: ${appointment.reason}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            if (appointment.type == AppointmentType.TELEHEALTH_VIDEO) {
                Button(
                    onClick = onJoinTelehealth,
                    modifier = Modifier.fillMaxWidth().height(46.dp).testTag("btn_join_telehealth_${appointment.id}"),
                    colors = ButtonDefaults.buttonColors(containerColor = TelehealthActive),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.VideoCall, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Join Telehealth Consultation")
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onReschedule,
                    modifier = Modifier.weight(1f).testTag("btn_reschedule_${appointment.id}"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.EventRepeat, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reschedule", fontSize = 12.sp)
                }

                OutlinedButton(
                    onClick = { showCancelDialog = true },
                    modifier = Modifier.weight(1f).testTag("btn_cancel_${appointment.id}"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusAlert)
                ) {
                    Icon(Icons.Default.Cancel, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Cancel", fontSize = 12.sp)
                }
            }
        }
    }

    if (showCancelDialog) {
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            title = { Text("Cancel Appointment?") },
            text = { Text("Are you sure you want to cancel your visit with ${appointment.doctorName}? This slot will be released back to other patients.") },
            confirmButton = {
                Button(
                    onClick = {
                        showCancelDialog = false
                        onCancel()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusAlert),
                    modifier = Modifier.testTag("btn_confirm_cancel_${appointment.id}")
                ) {
                    Text("Yes, Cancel", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelDialog = false }) { Text("Keep Visit") }
            }
        )
    }
}

@Composable
fun HistoryAppointmentsView(appointments: List<AppointmentEntity>) {
    if (appointments.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("No past or cancelled appointment records.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(appointments) { apt ->
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("history_apt_${apt.id}"),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(apt.doctorName, fontWeight = FontWeight.Bold)
                            Text("${apt.doctorSpecialty} • ${apt.date}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Status: ${apt.status.name}", style = MaterialTheme.typography.labelSmall, color = if (apt.status == AppointmentStatus.COMPLETED) StatusSuccess else StatusAlert)
                        }
                    }
                }
            }
        }
    }
}
