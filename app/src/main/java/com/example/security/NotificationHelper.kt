package com.example.security

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity

object NotificationHelper {

    private const val CHANNEL_MEDICATION_ID = "channel_healthcare_medications"
    private const val CHANNEL_MEDICATION_NAME = "Medication Reminders"
    private const val CHANNEL_APPOINTMENT_ID = "channel_healthcare_appointments"
    private const val CHANNEL_APPOINTMENT_NAME = "Doctor Visit & Telehealth Alerts"

    fun initNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val medChannel = NotificationChannel(
                CHANNEL_MEDICATION_ID,
                CHANNEL_MEDICATION_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Timely prescription dosage alerts for patient adherence"
                enableVibration(true)
                setShowBadge(true)
            }

            val aptChannel = NotificationChannel(
                CHANNEL_APPOINTMENT_ID,
                CHANNEL_APPOINTMENT_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Upcoming in-person visits and encrypted telehealth consultation reminders"
                enableVibration(true)
                setShowBadge(true)
            }

            notificationManager.createNotificationChannel(medChannel)
            notificationManager.createNotificationChannel(aptChannel)
        }
    }

    fun sendMedicationReminder(
        context: Context,
        medicineName: String,
        dosage: String,
        instructions: String
    ): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                return false
            }
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            1001,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_MEDICATION_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Rx Dose Reminder: $medicineName")
            .setContentText("Take $dosage now. $instructions")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("Prescription Dose Reminder:\n$medicineName ($dosage)\nInstructions: $instructions\nTap to record adherence in HealthCare Plus.")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(System.currentTimeMillis().toInt(), notification)
            true
        } catch (e: SecurityException) {
            false
        }
    }

    fun sendAppointmentReminder(
        context: Context,
        doctorName: String,
        timeSlot: String,
        isTelehealth: Boolean
    ): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                return false
            }
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            1002,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val title = if (isTelehealth) "Telehealth Visit Ready: $doctorName" else "Upcoming Doctor Visit: $doctorName"
        val subtitle = if (isTelehealth) "Encrypted consultation starting at $timeSlot. Tap to enter consultation room." else "In-person visit scheduled for $timeSlot."

        val notification = NotificationCompat.Builder(context, CHANNEL_APPOINTMENT_ID)
            .setSmallIcon(android.R.drawable.ic_menu_my_calendar)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setStyle(NotificationCompat.BigTextStyle().bigText(subtitle))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(System.currentTimeMillis().toInt() + 1, notification)
            true
        } catch (e: SecurityException) {
            false
        }
    }
}
