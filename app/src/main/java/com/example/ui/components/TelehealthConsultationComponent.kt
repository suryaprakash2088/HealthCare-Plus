package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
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
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.AppointmentEntity
import com.example.ui.theme.StatusAlert
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TelehealthActive
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun TelehealthConsultationComponent(
    appointment: AppointmentEntity?,
    onEndCall: (doctorName: String, appointmentId: String) -> Unit,
    onBack: () -> Unit,
    onPermissionAudit: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionPromptDismissed by remember { mutableStateOf(false) }

    var isMicMuted by remember { mutableStateOf(!hasMicPermission) }
    var isVideoOff by remember { mutableStateOf(!hasCameraPermission) }
    var isFrontCamera by remember { mutableStateOf(true) }
    var showChatPanel by remember { mutableStateOf(false) }
    var showRxHandover by remember { mutableStateOf(true) }
    var showConfirmEndDialog by remember { mutableStateOf(false) }

    // Detect camera hardware availability when camera permission is granted
    val cameraStatusLabel = remember(hasCameraPermission, isFrontCamera) {
        if (!hasCameraPermission) {
            "Permission Needed"
        } else {
            detectCameraHardwareLabel(context, isFrontCamera)
        }
    }

    val mediaPermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val camGranted = grants[Manifest.permission.CAMERA] ?: hasCameraPermission
        val micGranted = grants[Manifest.permission.RECORD_AUDIO] ?: hasMicPermission

        hasCameraPermission = camGranted
        hasMicPermission = micGranted

        if (camGranted) {
            isVideoOff = false
            onPermissionAudit("TELEHEALTH_CAMERA_PERMISSION_GRANTED")
        } else {
            isVideoOff = true
        }

        if (micGranted) {
            isMicMuted = false
            onPermissionAudit("TELEHEALTH_MIC_PERMISSION_GRANTED")
        } else {
            isMicMuted = true
        }
    }

    // Refresh permission states when returning from OS settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val camNow = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED
                val micNow = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                hasCameraPermission = camNow
                hasMicPermission = micNow
                if (!camNow) isVideoOff = true
                if (!micNow) isMicMuted = true
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Automatically request permissions on first launch if neither is granted yet
    LaunchedEffect(Unit) {
        val missing = buildList {
            if (!hasCameraPermission) add(Manifest.permission.CAMERA)
            if (!hasMicPermission) add(Manifest.permission.RECORD_AUDIO)
        }
        if (missing.isNotEmpty()) {
            try {
                mediaPermissionsLauncher.launch(missing.toTypedArray())
            } catch (_: Exception) {
                // Keep manual grant card visible if system launcher cannot open
            }
        }
    }

    // Call duration timer
    var callSeconds by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            callSeconds++
        }
    }

    val formattedDuration = remember(callSeconds) {
        String.format(Locale.US, "%02d:%02d", callSeconds / 60, callSeconds % 60)
    }

    // Animated pulse for clinician audio and active camera stream
    val infiniteTransition = rememberInfiniteTransition(label = "telehealth_audio_anim")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val doctorDisplayName = appointment?.doctorName ?: "Dr. Sarah Jenkins, MD"
    val inCallMessages = remember(doctorDisplayName) {
        mutableStateListOf(
            "$doctorDisplayName: Hello Alex, I am reviewing your blood pressure records right now.",
            "Alex Morgan: Good afternoon doctor, I've had normal readings around 118/76.",
            "$doctorDisplayName: The ECG and lipid profile look very stable. Keep up the Atorvastatin regimen."
        )
    }
    var chatInput by remember { mutableStateOf("") }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0F172A))
            .testTag("telehealth_video_room")
    ) {
        // MAIN CLINICIAN VIDEO FEED STAGE
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 96.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF1E293B),
                                Color(0xFF0F172A)
                            )
                        )
                    )
            )

            // Clinician live stream placeholder
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 24.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(130.dp)
                        .clip(CircleShape)
                        .border(4.dp, TelehealthActive.copy(alpha = pulseAlpha), CircleShape)
                        .background(Color(0xFF334155)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "Doctor Live Video Stream",
                        tint = Color.White,
                        modifier = Modifier.size(72.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = doctorDisplayName,
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )

                Text(
                    text = "${appointment?.doctorSpecialty ?: "Cardiology"} • Attending Clinician",
                    color = Color(0xFF94A3B8),
                    style = MaterialTheme.typography.bodyMedium
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Speaking audio waveform indicator
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    repeat(5) { index ->
                        val barHeight = (12 + (index * 6 * pulseAlpha).toInt()).dp
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(barHeight)
                                .clip(RoundedCornerShape(2.dp))
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Clinician Audio Active",
                        color = Color(0xFF67E8F9),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Hardware Permission Status Pills
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HardwareStatusPill(
                        label = if (hasCameraPermission && !isVideoOff) "Camera Active"
                        else if (!hasCameraPermission) "Camera Denied"
                        else "Camera Paused",
                        isActive = hasCameraPermission && !isVideoOff,
                        tag = "pill_camera_status"
                    )
                    HardwareStatusPill(
                        label = if (hasMicPermission && !isMicMuted) "Mic Live"
                        else if (!hasMicPermission) "Mic Denied"
                        else "Mic Muted",
                        isActive = hasMicPermission && !isMicMuted,
                        tag = "pill_mic_status"
                    )
                }
            }

            // PERMISSION PROMPT CARD WHEN CAMERA OR MIC NOT YET GRANTED
            if ((!hasCameraPermission || !hasMicPermission) && !permissionPromptDismissed) {
                Card(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 16.dp, end = 140.dp, bottom = 20.dp)
                        .testTag("card_telehealth_permissions_prompt"),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B).copy(alpha = 0.96f))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Camera & Microphone Access",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Allow camera and microphone permissions to transmit your live video and voice to your doctor.",
                            color = Color(0xFFCBD5E1),
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = {
                                    mediaPermissionsLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.CAMERA,
                                            Manifest.permission.RECORD_AUDIO
                                        )
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.testTag("btn_grant_telehealth_permissions")
                            ) {
                                Text("Enable Access", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                            TextButton(
                                onClick = { permissionPromptDismissed = true },
                                modifier = Modifier.testTag("btn_dismiss_telehealth_permissions")
                            ) {
                                Text("Listen Only", color = Color(0xFF94A3B8), fontSize = 11.sp)
                            }
                        }
                    }
                }
            }

            // PATIENT SELF-VIEW (PICTURE IN PICTURE)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 20.dp)
                    .size(width = 114.dp, height = 156.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(
                        width = 2.dp,
                        color = if (hasCameraPermission && !isVideoOff) MaterialTheme.colorScheme.primary else Color(0xFF475569),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .background(Color(0xFF1E293B))
                    .clickable {
                        if (!hasCameraPermission) {
                            mediaPermissionsLauncher.launch(
                                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                            )
                        } else {
                            isFrontCamera = !isFrontCamera
                        }
                    }
                    .testTag("patient_self_view_pip"),
                contentAlignment = Alignment.Center
            ) {
                if (!hasCameraPermission) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.VideocamOff,
                            contentDescription = "Camera permission required",
                            tint = StatusWarning
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap to Enable Cam",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else if (isVideoOff) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.VideocamOff,
                            contentDescription = "Camera paused",
                            tint = Color.LightGray
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Video Off", color = Color.White, fontSize = 10.sp)
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFF134E4A),
                                        Color(0xFF1E293B)
                                    )
                                )
                            )
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = "Local Camera Self Preview",
                                tint = Color(0xFFE2E8F0),
                                modifier = Modifier.size(44.dp)
                            )
                            Text("You (Live)", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = cameraStatusLabel,
                                color = Color(0xFF99F6E4),
                                fontSize = 9.sp
                            )
                        }

                        Surface(
                            color = Color.Black.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(StatusSuccess)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = if (isFrontCamera) "Front" else "Rear",
                                    color = Color.White,
                                    fontSize = 9.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // TOP ENCRYPTED HEADER & CALL STATS
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f))
                            .testTag("btn_telehealth_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Return to Dashboard",
                            tint = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        color = Color.Black.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = "AES-256 E2EE",
                                tint = Color(0xFF34D399),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "E2EE • ${appointment?.meetingRoomId?.ifEmpty { "ROOM-7F3A" } ?: "ROOM-7F3A"}",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Surface(
                    color = Color.Black.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(StatusSuccess)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = formattedDuration,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // E-PRESCRIPTION DIRECT HANDOVER NOTIFICATION
            AnimatedVisibility(visible = showRxHandover) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .testTag("banner_eprescription_handover"),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF064E3B).copy(alpha = 0.92f))
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = Color(0xFF34D399),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Electronic Prescription Issued",
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "Dr. Jenkins generated Rx for Atorvastatin 20mg. Saved to Medical Records.",
                                color = Color(0xFFA7F3D0),
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 11.sp
                            )
                        }
                        IconButton(
                            onClick = { showRxHandover = false },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Dismiss",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // IN-CALL CHAT DRAWER / OVERLAY
        AnimatedVisibility(
            visible = showChatPanel,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 96.dp, start = 16.dp, end = 16.dp)
        ) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                modifier = Modifier
                    .height(240.dp)
                    .testTag("telehealth_chat_panel")
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Encrypted Clinical Notes & Chat",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        IconButton(
                            onClick = { showChatPanel = false },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close Chat",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                    ) {
                        inCallMessages.forEach { msg ->
                            Text(
                                text = msg,
                                color = if (msg.startsWith("Dr.")) Color(0xFF67E8F9) else Color(0xFFE2E8F0),
                                fontSize = 12.sp,
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = chatInput,
                            onValueChange = { chatInput = it },
                            placeholder = {
                                Text(
                                    "Send private note to doctor...",
                                    fontSize = 12.sp,
                                    color = Color(0xFF94A3B8)
                                )
                            },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("input_telehealth_chat")
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        IconButton(
                            onClick = {
                                if (chatInput.isNotBlank()) {
                                    inCallMessages.add("Alex Morgan: ${chatInput.trim()}")
                                    chatInput = ""
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("btn_send_chat")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // BOTTOM CALL CONTROLS BAR
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            color = Color(0xFF0F172A).copy(alpha = 0.96f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Mic Mute / Unmute Toggle (Permission-aware)
                IconButton(
                    onClick = {
                        if (!hasMicPermission) {
                            mediaPermissionsLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
                        } else {
                            isMicMuted = !isMicMuted
                        }
                    },
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(
                            if (!hasMicPermission || isMicMuted) StatusAlert else Color(0xFF334155)
                        )
                        .testTag("btn_toggle_mic")
                ) {
                    Icon(
                        imageVector = if (!hasMicPermission || isMicMuted) Icons.Default.MicOff else Icons.Default.Mic,
                        contentDescription = if (!hasMicPermission) "Request Microphone Permission"
                        else if (isMicMuted) "Unmute Mic"
                        else "Mute Mic",
                        tint = Color.White
                    )
                }

                // Video On / Off Toggle (Permission-aware)
                IconButton(
                    onClick = {
                        if (!hasCameraPermission) {
                            mediaPermissionsLauncher.launch(arrayOf(Manifest.permission.CAMERA))
                        } else {
                            isVideoOff = !isVideoOff
                        }
                    },
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(
                            if (!hasCameraPermission || isVideoOff) StatusAlert else Color(0xFF334155)
                        )
                        .testTag("btn_toggle_video")
                ) {
                    Icon(
                        imageVector = if (!hasCameraPermission || isVideoOff) Icons.Default.VideocamOff else Icons.Default.Videocam,
                        contentDescription = if (!hasCameraPermission) "Request Camera Permission"
                        else if (isVideoOff) "Enable Video"
                        else "Disable Video",
                        tint = Color.White
                    )
                }

                // Switch Camera (Front/Back)
                IconButton(
                    onClick = {
                        if (!hasCameraPermission) {
                            mediaPermissionsLauncher.launch(arrayOf(Manifest.permission.CAMERA))
                        } else {
                            isFrontCamera = !isFrontCamera
                        }
                    },
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF334155))
                        .testTag("btn_switch_camera")
                ) {
                    Icon(
                        imageVector = Icons.Default.Cameraswitch,
                        contentDescription = "Switch Camera",
                        tint = Color.White
                    )
                }

                // Chat / Notes Toggle
                IconButton(
                    onClick = { showChatPanel = !showChatPanel },
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(if (showChatPanel) MaterialTheme.colorScheme.primary else Color(0xFF334155))
                        .testTag("btn_toggle_in_call_chat")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Chat,
                        contentDescription = "In-Call Chat & Clinical Notes",
                        tint = Color.White
                    )
                }

                // End Call Button
                IconButton(
                    onClick = { showConfirmEndDialog = true },
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(StatusAlert)
                        .testTag("btn_end_telehealth_call")
                ) {
                    Icon(
                        imageVector = Icons.Default.CallEnd,
                        contentDescription = "End Consultation",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }

    if (showConfirmEndDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmEndDialog = false },
            title = { Text("End Video Consultation?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Are you ready to disconnect this encrypted session? You will be invited to leave patient feedback.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmEndDialog = false
                        onEndCall(
                            appointment?.doctorName ?: "Dr. Sarah Jenkins, MD",
                            appointment?.id ?: "apt_001"
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusAlert),
                    modifier = Modifier.testTag("btn_confirm_end_call")
                ) {
                    Text("End Session", color = Color.White)
                }
            },
            dismissButton = {
                Row {
                    if (!hasCameraPermission || !hasMicPermission) {
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", context.packageName, null)
                                )
                                context.startActivity(intent)
                            }
                        ) {
                            Text("App Settings")
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    TextButton(onClick = { showConfirmEndDialog = false }) { Text("Resume Call") }
                }
            }
        )
    }
}

@Composable
private fun HardwareStatusPill(
    label: String,
    isActive: Boolean,
    tag: String
) {
    Surface(
        color = if (isActive) {
            StatusSuccess.copy(alpha = 0.2f)
        } else {
            StatusWarning.copy(alpha = 0.2f)
        },
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (isActive) StatusSuccess else StatusWarning)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

private fun detectCameraHardwareLabel(context: Context, useFrontCamera: Boolean): String {
    return try {
        val manager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            ?: return if (useFrontCamera) "Front Cam Ready" else "Rear Cam Ready"
        val targetFacing = if (useFrontCamera) {
            CameraCharacteristics.LENS_FACING_FRONT
        } else {
            CameraCharacteristics.LENS_FACING_BACK
        }
        val matched = manager.cameraIdList.any { id ->
            manager.getCameraCharacteristics(id)
                .get(CameraCharacteristics.LENS_FACING) == targetFacing
        }
        when {
            matched && useFrontCamera -> "Front HD Ready"
            matched && !useFrontCamera -> "Rear HD Ready"
            manager.cameraIdList.isNotEmpty() -> "Camera Ready"
            else -> "Simulated Feed"
        }
    } catch (_: Exception) {
        if (useFrontCamera) "Front Cam Ready" else "Rear Cam Ready"
    }
}
