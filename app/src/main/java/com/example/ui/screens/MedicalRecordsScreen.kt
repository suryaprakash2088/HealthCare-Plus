package com.example.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MedicalInformation
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Vaccines
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AuditLogEntity
import com.example.data.model.MedicalRecordEntity
import com.example.data.model.PrescriptionEntity
import com.example.data.model.RecordProvenance
import com.example.data.model.RecordType
import com.example.ui.components.HipaaBadge
import com.example.ui.components.ProvenanceBadge
import com.example.ui.theme.HealthTealPrimary
import com.example.ui.theme.StatusAlert
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MedicalRecordsScreen(
    records: List<MedicalRecordEntity>,
    prescriptions: List<PrescriptionEntity>,
    auditLogs: List<AuditLogEntity>,
    onRecordViewed: (MedicalRecordEntity) -> Unit,
    onExportSummary: () -> Unit
) {
    val context = LocalContext.current
    var selectedCategoryIndex by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var inspectingRecord by remember { mutableStateOf<MedicalRecordEntity?>(null) }
    var inspectingPrescription by remember { mutableStateOf<PrescriptionEntity?>(null) }

    val categories = listOf("All Records", "Lab Reports", "Clinical Notes", "Immunizations", "Prescriptions", "HIPAA Audit Trail")

    val filteredRecords = records.filter { rec ->
        val matchesQuery = rec.title.contains(searchQuery, ignoreCase = true) ||
                rec.diagnosis.contains(searchQuery, ignoreCase = true) ||
                rec.doctorName.contains(searchQuery, ignoreCase = true) ||
                rec.facilityName.contains(searchQuery, ignoreCase = true)

        val matchesTab = when (selectedCategoryIndex) {
            0 -> true
            1 -> rec.recordType == RecordType.LAB_REPORT
            2 -> rec.recordType == RecordType.CLINICAL_NOTE
            3 -> rec.recordType == RecordType.IMMUNIZATION
            4 -> false // Handled in prescriptions list
            5 -> false // Handled in audit trail
            else -> true
        }
        matchesQuery && matchesTab
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Category Selector Tabs
        ScrollableTabRow(
            selectedTabIndex = selectedCategoryIndex,
            containerColor = MaterialTheme.colorScheme.surface,
            edgePadding = 16.dp,
            modifier = Modifier.fillMaxWidth().testTag("tabs_medical_records")
        ) {
            categories.forEachIndexed { index, title ->
                Tab(
                    selected = selectedCategoryIndex == index,
                    onClick = { selectedCategoryIndex = index },
                    text = { Text(title, fontWeight = FontWeight.SemiBold, fontSize = 13.sp) },
                    modifier = Modifier.testTag("tab_record_cat_$index")
                )
            }
        }

        // Subheader with Export & Search
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                HipaaBadge()

                OutlinedButton(
                    onClick = {
                        onExportSummary()
                        Toast.makeText(context, "Encrypted Health Summary Generated (HIPAA Audit Logged)", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("btn_export_ehr_summary")
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Export Summary", fontSize = 12.sp)
                }
            }

            if (selectedCategoryIndex != 5) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search records by condition, lab test, or clinician...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("input_search_records")
                )
            }
        }

        when (selectedCategoryIndex) {
            4 -> {
                // Prescriptions List
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(prescriptions) { rx ->
                        PrescriptionCard(
                            rx = rx,
                            onClick = { inspectingPrescription = rx }
                        )
                    }
                }
            }
            5 -> {
                // HIPAA Audit Trail View
                AuditTrailView(auditLogs = auditLogs)
            }
            else -> {
                // EHR Records List
                if (filteredRecords.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No matching medical records found in offline encrypted storage.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(filteredRecords) { record ->
                            RecordCard(
                                record = record,
                                onClick = {
                                    inspectingRecord = record
                                    onRecordViewed(record)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (inspectingRecord != null) {
        RecordDetailDialog(
            record = inspectingRecord!!,
            onDismiss = { inspectingRecord = null }
        )
    }

    if (inspectingPrescription != null) {
        PrescriptionDetailDialog(
            prescription = inspectingPrescription!!,
            onDismiss = { inspectingPrescription = null }
        )
    }
}

@Composable
fun RecordCard(
    record: MedicalRecordEntity,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("record_card_${record.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProvenanceBadge(provenance = record.provenance)

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Lock, contentDescription = "Encrypted", tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(12.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = record.date,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = record.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = "${record.doctorName} • ${record.facilityName}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(6.dp))

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    Text(
                        text = "Diagnosis: ${record.diagnosis}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = HealthTealPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = record.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2
                    )
                }
            }
        }
    }
}

@Composable
fun PrescriptionCard(
    rx: PrescriptionEntity,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("prescription_card_${rx.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = rx.medicinesSummary,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    color = if (rx.active) StatusSuccess else MaterialTheme.colorScheme.outline,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = if (rx.active) "Active Rx" else "Completed",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Prescribed by ${rx.doctorName} on ${rx.datePrescribed}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Clinical Indication: ${rx.diagnosis}",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = HealthTealPrimary
            )
            Text(
                text = rx.instructions,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun AuditTrailView(auditLogs: List<AuditLogEntity>) {
    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Shield, contentDescription = null, tint = HealthTealPrimary, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "HIPAA Access Control Audit Trail (§ 164.312(b))",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
            )
        }
        Text(
            text = "Every access to protected health information (PHI) is permanently logged on-device with timestamps and outcomes.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            items(auditLogs) { log ->
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("audit_item_${log.id}"),
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(HealthTealPrimary.copy(alpha = 0.1f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.History, contentDescription = null, tint = HealthTealPrimary, modifier = Modifier.size(16.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = log.action,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Resource: ${log.resourceType} • ${log.resourceId}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.sp
                            )
                            Text(
                                text = dateFormat.format(Date(log.timestamp)),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline,
                                fontSize = 10.sp
                            )
                        }
                        Surface(
                            color = if (log.outcome == "SUCCESS") StatusSuccess else StatusAlert,
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = log.outcome,
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RecordDetailDialog(
    record: MedicalRecordEntity,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                ProvenanceBadge(provenance = record.provenance)
                Spacer(modifier = Modifier.height(4.dp))
                Text(record.title, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text("Doctor: ${record.doctorName}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                Text("Facility: ${record.facilityName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Date of Service: ${record.date}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                Spacer(modifier = Modifier.height(10.dp))

                Text("Diagnosis:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                Text(record.diagnosis, style = MaterialTheme.typography.bodyMedium, color = HealthTealPrimary)

                Spacer(modifier = Modifier.height(10.dp))

                Text("Clinical Findings & Observations:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                Text(record.observations, style = MaterialTheme.typography.bodySmall)

                Spacer(modifier = Modifier.height(10.dp))

                Text("Summary:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                Text(record.summary, style = MaterialTheme.typography.bodySmall)

                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Encrypted in local Room Database • Validated Digital Clinical Signature",
                        style = MaterialTheme.typography.labelSmall,
                        color = HealthTealPrimary,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = HealthTealPrimary),
                modifier = Modifier.testTag("btn_close_record_detail")
            ) {
                Text("Close Record")
            }
        }
    )
}

@Composable
fun PrescriptionDetailDialog(
    prescription: PrescriptionEntity,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Prescription Details", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text("Medication: ${prescription.medicinesSummary}", fontWeight = FontWeight.Bold, color = HealthTealPrimary)
                Text("Prescribed By: ${prescription.doctorName}")
                Text("Date: ${prescription.datePrescribed}")
                Spacer(modifier = Modifier.height(8.dp))
                Text("Clinical Indication: ${prescription.diagnosis}")
                Spacer(modifier = Modifier.height(8.dp))
                Text("Instructions: ${prescription.instructions}", style = MaterialTheme.typography.bodyMedium)
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("OK") }
        }
    )
}
