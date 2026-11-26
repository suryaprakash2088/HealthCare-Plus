package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import com.example.data.model.DoctorEntity
import com.example.data.model.FeedbackSyncStatus
import com.example.data.model.PatientFeedbackEntity
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoContainer
import com.example.ui.theme.StatusWarning
import java.util.UUID

@Composable
fun PatientFeedbackFormComponent(
    doctors: List<DoctorEntity>,
    preselectedDoctorName: String = "",
    preselectedAppointmentId: String = "",
    onSubmitFeedback: (PatientFeedbackEntity) -> Unit,
    onSubmittedSuccessfully: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var selectedDoctor by remember(doctors, preselectedDoctorName) {
        mutableStateOf(
            doctors.firstOrNull { it.name.contains(preselectedDoctorName, ignoreCase = true) }
                ?: doctors.firstOrNull()
        )
    }
    var overallRating by remember { mutableIntStateOf(5) }
    var communicationRating by remember { mutableIntStateOf(5) }
    var waitTimeRating by remember { mutableIntStateOf(5) }
    var cleanlinessRating by remember { mutableIntStateOf(5) }
    var comments by remember { mutableStateOf("") }
    var commentError by remember { mutableStateOf<String?>(null) }
    var isAnonymous by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth()) {
        // Offline Room Queue Indicator
        Surface(
            color = StatusInfoContainer.copy(alpha = 0.6f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.CloudQueue,
                    contentDescription = null,
                    tint = StatusInfo,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Saved locally to encrypted Room DB and queued for future clinical sync.",
                    style = MaterialTheme.typography.labelSmall,
                    color = StatusInfo,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Doctor Selection Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "Select Clinician / Consultation:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                doctors.forEach { doc ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { selectedDoctor = doc }
                            .padding(vertical = 6.dp, horizontal = 4.dp)
                            .testTag("feedback_doctor_option_${doc.id}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selectedDoctor?.id == doc.id) MaterialTheme.colorScheme.primary else Color.LightGray
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selectedDoctor?.id == doc.id) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "${doc.name} (${doc.specialty})",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = if (selectedDoctor?.id == doc.id) FontWeight.Bold else FontWeight.Normal
                            )
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Ratings & Comments Form Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_patient_feedback_form"),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                FeedbackStarRatingRow(
                    title = "Overall Consultation Experience",
                    rating = overallRating,
                    tagPrefix = "overall",
                    onRatingChange = { overallRating = it }
                )

                Spacer(modifier = Modifier.height(10.dp))

                FeedbackStarRatingRow(
                    title = "Doctor Communication & Clarity",
                    rating = communicationRating,
                    tagPrefix = "communication",
                    onRatingChange = { communicationRating = it }
                )

                Spacer(modifier = Modifier.height(10.dp))

                FeedbackStarRatingRow(
                    title = "Punctuality & Wait Time",
                    rating = waitTimeRating,
                    tagPrefix = "wait_time",
                    onRatingChange = { waitTimeRating = it }
                )

                Spacer(modifier = Modifier.height(10.dp))

                FeedbackStarRatingRow(
                    title = "Facility Cleanliness / Telehealth Video Quality",
                    rating = cleanlinessRating,
                    tagPrefix = "cleanliness",
                    onRatingChange = { cleanlinessRating = it }
                )

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = comments,
                    onValueChange = {
                        comments = it
                        if (it.isNotBlank()) commentError = null
                    },
                    label = { Text("Detailed Comments & Suggestions") },
                    placeholder = {
                        Text("Tell us about your diagnosis clarity, doctor's bedside manner, or telehealth connection...")
                    },
                    minLines = 3,
                    isError = commentError != null,
                    supportingText = commentError?.let { err ->
                        { Text(err, color = MaterialTheme.colorScheme.error) }
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_feedback_comments")
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Submit Anonymously", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(
                            text = "Do not attach my name to the review shown to provider",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isAnonymous,
                        onCheckedChange = { isAnonymous = it },
                        modifier = Modifier.testTag("switch_anonymous_feedback")
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        val trimmedComment = comments.trim()
                        if (trimmedComment.isEmpty()) {
                            commentError = "Please enter a brief comment about your visit."
                            return@Button
                        }

                        val feedback = PatientFeedbackEntity(
                            id = "fb_" + UUID.randomUUID().toString().take(8),
                            patientId = if (isAnonymous) "ANONYMOUS_PATIENT" else "pat_default_01",
                            appointmentId = preselectedAppointmentId.ifEmpty { "apt_general" },
                            doctorId = selectedDoctor?.id ?: "doc_01",
                            doctorName = selectedDoctor?.name ?: "Dr. Sarah Jenkins, MD",
                            overallRating = overallRating,
                            communicationRating = communicationRating,
                            waitTimeRating = waitTimeRating,
                            cleanlinessRating = cleanlinessRating,
                            comment = trimmedComment,
                            submittedAt = System.currentTimeMillis(),
                            clinicResponse = "Saved locally in Room database. Queued for next clinical sync.",
                            syncStatus = FeedbackSyncStatus.PENDING_SYNC
                        )
                        onSubmitFeedback(feedback)
                        Toast.makeText(
                            context,
                            "Feedback saved to Room DB (queued for sync)!",
                            Toast.LENGTH_SHORT
                        ).show()
                        comments = ""
                        commentError = null
                        onSubmittedSuccessfully()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("btn_submit_feedback"),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.RateReview, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Submit Patient Feedback", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun FeedbackStarRatingRow(
    title: String,
    rating: Int,
    tagPrefix: String,
    onRatingChange: (Int) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
            )
            Text(
                text = "$rating/5",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
        }
        Row(
            modifier = Modifier.padding(top = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            for (i in 1..5) {
                IconButton(
                    onClick = { onRatingChange(i) },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("star_${tagPrefix}_$i")
                ) {
                    Icon(
                        imageVector = if (i <= rating) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = "$i Stars for $title",
                        tint = StatusWarning,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}
