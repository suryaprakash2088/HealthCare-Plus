package com.example.ui.screens

import androidx.compose.runtime.Composable
import com.example.data.model.AppointmentEntity
import com.example.ui.components.TelehealthConsultationComponent

@Composable
fun TelehealthConsultationScreen(
    appointment: AppointmentEntity?,
    onEndCall: (doctorName: String, appointmentId: String) -> Unit,
    onBack: () -> Unit,
    onPermissionAudit: (String) -> Unit = {}
) {
    TelehealthConsultationComponent(
        appointment = appointment,
        onEndCall = onEndCall,
        onBack = onBack,
        onPermissionAudit = onPermissionAudit
    )
}
