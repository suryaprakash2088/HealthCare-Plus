package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import com.example.ai.GeminiSymptomCheckerService
import com.example.ai.SymptomTriageResult
import com.example.ai.TriageUrgency
import com.example.ui.theme.HealthTealPrimary
import com.example.ui.theme.StatusAlert
import com.example.ui.theme.StatusAlertContainer
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SymptomCheckerScreen(
    onBookSpecialty: (String) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()

    val quickSymptoms = listOf(
        "Chest tightness / discomfort",
        "Palpitations & rapid pulse",
        "Throbbing headache / migraine",
        "Skin rash & intense itching",
        "Persistent dry cough",
        "Knee joint swelling / stiffness",
        "Dizziness & lightheadedness",
        "Fever & body chills",
        "Unexplained fatigue"
    )

    val selectedSymptoms = remember { mutableStateListOf<String>() }
    var customSymptomText by remember { mutableStateOf("") }
    var selectedDuration by remember { mutableStateOf("2-3 Days") }
    var selectedSeverity by remember { mutableStateOf("Moderate") }

    var isAnalyzing by remember { mutableStateOf(false) }
    var triageResult by remember { mutableStateOf<SymptomTriageResult?>(null) }

    val durations = listOf("< 24 Hours", "2-3 Days", "1-2 Weeks", "Over a Month")
    val severities = listOf("Mild", "Moderate", "Severe")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("screen_symptom_checker")
    ) {
        // AI Title Header
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(HealthTealPrimary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = "Gemini AI",
                    tint = HealthTealPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "AI Clinical Triage Assistant",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Powered by Gemini 3.5 Flash • Pre-Appointment Guidance",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Clinical Safety Disclaimer Banner
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Shield, contentDescription = null, tint = HealthTealPrimary, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "This triage tool helps you determine clinical urgency and recommended medical specialties. It is not an autonomous diagnosis. In emergencies, call 911 immediately.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Symptom Input Card
        Card(
            modifier = Modifier.fillMaxWidth().testTag("card_symptom_input"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "1. Select or Describe Your Symptoms:",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )

                Spacer(modifier = Modifier.height(8.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickSymptoms.forEach { symptom ->
                        val isSelected = selectedSymptoms.contains(symptom)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                if (isSelected) selectedSymptoms.remove(symptom)
                                else selectedSymptoms.add(symptom)
                            },
                            label = { Text(symptom, fontSize = 12.sp) },
                            leadingIcon = if (isSelected) {
                                { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.testTag("chip_sym_${symptom.take(8)}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = customSymptomText,
                    onValueChange = { customSymptomText = it },
                    label = { Text("Additional symptoms or specifics...") },
                    placeholder = { Text("e.g. Began after jogging, worse when bending down") },
                    shape = RoundedCornerShape(10.dp),
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("input_custom_symptoms")
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Duration Selector
                Text(
                    text = "2. How long have you had these symptoms?",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(durations) { dur ->
                        Surface(
                            color = if (selectedDuration == dur) HealthTealPrimary else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .clickable { selectedDuration = dur }
                                .testTag("chip_dur_$dur")
                        ) {
                            Text(
                                text = dur,
                                color = if (selectedDuration == dur) Color.White else MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Severity Selector
                Text(
                    text = "3. Symptom Severity Level:",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    severities.forEach { sev ->
                        OutlinedButton(
                            onClick = { selectedSeverity = sev },
                            modifier = Modifier.weight(1f).testTag("btn_sev_$sev"),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (selectedSeverity == sev) {
                                    if (sev == "Severe") StatusAlertContainer else MaterialTheme.colorScheme.primaryContainer
                                } else Color.Transparent
                            )
                        ) {
                            Text(
                                text = sev,
                                fontSize = 12.sp,
                                color = if (selectedSeverity == sev && sev == "Severe") StatusAlert else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = {
                        val combinedSymptoms = (selectedSymptoms + listOfNotNull(customSymptomText.ifBlank { null }))
                            .joinToString("; ")
                            .ifEmpty { "General discomfort and fatigue" }

                        isAnalyzing = true
                        coroutineScope.launch {
                            val result = GeminiSymptomCheckerService.triageSymptoms(
                                symptoms = combinedSymptoms,
                                duration = selectedDuration,
                                severity = selectedSeverity
                            )
                            triageResult = result
                            isAnalyzing = false
                        }
                    },
                    enabled = !isAnalyzing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("btn_run_ai_triage"),
                    colors = ButtonDefaults.buttonColors(containerColor = HealthTealPrimary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (isAnalyzing) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Analyzing with Gemini AI...", fontWeight = FontWeight.SemiBold)
                    } else {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Analyze Symptoms & Triage Care", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // TRIAGE RESULTS DISPLAY CARD
        AnimatedVisibility(visible = triageResult != null) {
            triageResult?.let { result ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("card_triage_results"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        // Urgency Header Banner
                        val (urgencyColor, urgencyBg, urgencyTitle, urgencyIcon) = when (result.urgency) {
                            TriageUrgency.EMERGENCY -> Quad(StatusAlert, StatusAlertContainer, "EMERGENT CARE RECOMMENDED", Icons.Default.Emergency)
                            TriageUrgency.URGENT -> Quad(StatusWarning, StatusWarningContainer, "URGENT CONSULTATION ADVISED", Icons.Default.Warning)
                            TriageUrgency.ROUTINE -> Quad(HealthTealPrimary, MaterialTheme.colorScheme.primaryContainer, "ROUTINE CLINICIAN VISIT", Icons.Default.Check)
                            TriageUrgency.SELF_CARE -> Quad(StatusSuccess, StatusSuccessContainer, "SELF-CARE & MONITORING", Icons.Default.Info)
                        }

                        Surface(
                            color = urgencyBg,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(urgencyIcon, contentDescription = null, tint = urgencyColor, modifier = Modifier.size(22.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = urgencyTitle,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = urgencyColor
                                    )
                                    Text(
                                        text = "Recommended Specialty: ${result.recommendedSpecialty}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = "Clinical Triage Summary:",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = result.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Potential Clinical Considerations
                        Text(
                            text = "Potential Clinical Considerations:",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        result.possibleCauses.forEach { cause ->
                            Row(modifier = Modifier.padding(vertical = 2.dp)) {
                                Text("• ", color = HealthTealPrimary, fontWeight = FontWeight.Bold)
                                Text(cause, style = MaterialTheme.typography.bodySmall)
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Questions for your Doctor
                        Text(
                            text = "Questions for your Appointment:",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        result.questionsForDoctor.forEach { q ->
                            Row(modifier = Modifier.padding(vertical = 2.dp)) {
                                Text("? ", color = HealthTealPrimary, fontWeight = FontWeight.Bold)
                                Text(q, style = MaterialTheme.typography.bodySmall)
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Warning Red Flags
                        if (result.warningRedFlags.isNotEmpty()) {
                            Surface(
                                color = StatusAlertContainer.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("Seek Emergency Care If You Develop:", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = StatusAlert)
                                    result.warningRedFlags.forEach { rf ->
                                        Text("⚠️ $rf", fontSize = 11.sp, color = StatusAlert)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                        }

                        // Direct CTA to schedule with recommended specialist
                        Button(
                            onClick = { onBookSpecialty(result.recommendedSpecialty) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("btn_book_recommended_specialist"),
                            colors = ButtonDefaults.buttonColors(containerColor = HealthTealPrimary),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Book with ${result.recommendedSpecialty} Specialist", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(30.dp))
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
