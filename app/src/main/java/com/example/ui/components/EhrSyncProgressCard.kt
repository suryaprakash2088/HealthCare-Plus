package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.sync.MedicalRecordSyncState
import com.example.data.sync.SyncStage
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun EhrSyncProgressCard(
    syncState: MedicalRecordSyncState,
    onTriggerSync: () -> Unit,
    modifier: Modifier = Modifier
) {
    val timeFormatter = remember { SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()) }

    val animatedProgress by animateFloatAsState(
        targetValue = syncState.progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 350),
        label = "ehr_sync_progress"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "sync_icon_spin")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sync_rotation"
    )

    val accentColor = when {
        syncState.isSyncing -> MaterialTheme.colorScheme.primary
        syncState.stage == SyncStage.ERROR -> StatusWarning
        syncState.pendingUploadCount > 0 -> StatusWarning
        else -> StatusSuccess
    }

    val badgeContainerColor = when {
        syncState.isSyncing -> MaterialTheme.colorScheme.primaryContainer
        syncState.stage == SyncStage.ERROR || syncState.pendingUploadCount > 0 -> StatusWarningContainer
        else -> StatusSuccessContainer
    }

    val badgeTextColor = when {
        syncState.isSyncing -> MaterialTheme.colorScheme.onPrimaryContainer
        syncState.stage == SyncStage.ERROR || syncState.pendingUploadCount > 0 -> StatusWarning
        else -> StatusSuccess
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_ehr_sync_progress"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(badgeContainerColor),
                        contentAlignment = Alignment.Center
                    ) {
                        val icon = when {
                            syncState.isSyncing -> Icons.Default.Sync
                            syncState.stage == SyncStage.ERROR -> Icons.Default.Warning
                            syncState.pendingUploadCount > 0 -> Icons.Default.CloudSync
                            syncState.lastSyncedAt > 0L -> Icons.Default.CloudDone
                            else -> Icons.Default.CloudQueue
                        }
                        Icon(
                            imageVector = icon,
                            contentDescription = "EHR Background Sync Status",
                            tint = badgeTextColor,
                            modifier = Modifier
                                .size(19.dp)
                                .then(if (syncState.isSyncing) Modifier.rotate(spinAngle) else Modifier)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = syncState.statusTitle,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                color = badgeContainerColor,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                val badgeLabel = when {
                                    syncState.isSyncing -> "${(animatedProgress * 100).roundToInt()}%"
                                    syncState.pendingUploadCount > 0 -> "${syncState.pendingUploadCount} Queued"
                                    else -> "100%"
                                }
                                Text(
                                    text = badgeLabel,
                                    color = badgeTextColor,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    fontSize = 10.sp,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Text(
                            text = syncState.statusDetail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("text_ehr_sync_status")
                        )
                    }
                }

                TextButton(
                    onClick = onTriggerSync,
                    enabled = !syncState.isSyncing,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("btn_trigger_ehr_sync")
                ) {
                    Text(
                        text = if (syncState.isSyncing) "Syncing" else "Sync Now",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (syncState.isSyncing) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LinearProgressIndicator(
                progress = { if (syncState.isSyncing) animatedProgress else if (syncState.pendingUploadCount > 0) 0.85f else 1f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .testTag("linear_ehr_sync_progress"),
                color = accentColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round
            )

            AnimatedVisibility(visible = syncState.lastSyncedAt > 0L || syncState.syncedEhrCount > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = syncState.remoteServiceName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                        fontSize = 10.sp
                    )
                    if (syncState.lastSyncedAt > 0L) {
                        Text(
                            text = "Last synced: ${timeFormatter.format(Date(syncState.lastSyncedAt))}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }
    }
}
