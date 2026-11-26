package com.example.data.local

import com.example.data.model.AdherenceStatus
import com.example.data.model.AppointmentEntity
import com.example.data.model.AppointmentStatus
import com.example.data.model.AppointmentType
import com.example.data.model.AuditLogEntity
import com.example.data.model.DoctorEntity
import com.example.data.model.FeedbackSyncStatus
import com.example.data.model.HealthMetricEntity
import com.example.data.model.MedicalRecordEntity
import com.example.data.model.MedicationReminderEntity
import com.example.data.model.PatientFeedbackEntity
import com.example.data.model.PatientProfileEntity
import com.example.data.model.PrescriptionEntity
import com.example.data.model.RecordProvenance
import com.example.data.model.RecordType
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DatabaseSeeder {

    suspend fun seedInitialData(database: AppDatabase) {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val today = dateFormat.format(Date())
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, 2)
        val inTwoDays = dateFormat.format(cal.time)
        cal.add(Calendar.DAY_OF_YEAR, -5)
        val fiveDaysAgo = dateFormat.format(cal.time)

        // 1. Seed Patient
        val patient = PatientProfileEntity(
            id = "pat_default_01",
            fullName = "Alex Morgan",
            email = "alex.morgan@healthplus.org",
            phone = "+1 (555) 234-8970",
            dateOfBirth = "1988-05-14",
            bloodGroup = "O+",
            allergies = "Penicillin, Sulfa drugs",
            emergencyContactName = "Sarah Morgan (Spouse)",
            emergencyContactPhone = "+1 (555) 234-8971",
            isBiometricEnabled = true,
            hipaaConsentAcceptedAt = System.currentTimeMillis() - 86400000L * 15,
            pinHash = "1234"
        )
        database.patientDao().insertOrUpdateProfile(patient)

        // 2. Seed Doctors
        val doctors = listOf(
            DoctorEntity(
                id = "doc_01",
                name = "Dr. Sarah Jenkins, MD",
                specialty = "Cardiology",
                qualification = "MD, FACC - Johns Hopkins University",
                experienceYears = 14,
                rating = 4.9f,
                reviewCount = 184,
                clinicName = "Metropolitan Heart & Vascular Institute",
                clinicAddress = "742 Evergreen Terrace, Medical Suite 400",
                consultationFee = 120.0,
                consultationTypes = "IN_PERSON,TELEHEALTH_VIDEO",
                availableDays = "Mon, Tue, Wed, Fri",
                availableSlots = "09:00 AM,10:30 AM,02:00 PM,03:30 PM,04:45 PM"
            ),
            DoctorEntity(
                id = "doc_02",
                name = "Dr. Rajesh Patel, MD",
                specialty = "Internal Medicine",
                qualification = "MBBS, MD - Harvard Medical School",
                experienceYears = 12,
                rating = 4.8f,
                reviewCount = 210,
                clinicName = "City Center Family Health",
                clinicAddress = "120 Lexington Ave, Suite 210",
                consultationFee = 95.0,
                consultationTypes = "IN_PERSON,TELEHEALTH_VIDEO",
                availableDays = "Mon, Wed, Thu, Sat",
                availableSlots = "09:30 AM,11:00 AM,01:30 PM,03:00 PM,05:00 PM"
            ),
            DoctorEntity(
                id = "doc_03",
                name = "Dr. Elena Rostov, MD",
                specialty = "Neurology",
                qualification = "MD, PhD - Stanford University",
                experienceYears = 16,
                rating = 4.95f,
                reviewCount = 142,
                clinicName = "Pacific Brain & Spine Pavilion",
                clinicAddress = "88 Neuro Way, Tower B, Level 3",
                consultationFee = 160.0,
                consultationTypes = "IN_PERSON,TELEHEALTH_VIDEO",
                availableDays = "Tue, Thu, Fri",
                availableSlots = "10:00 AM,11:30 AM,02:30 PM,04:00 PM"
            ),
            DoctorEntity(
                id = "doc_04",
                name = "Dr. Marcus Lee, MD",
                specialty = "Dermatology",
                qualification = "MD, FAAD - Columbia University",
                experienceYears = 9,
                rating = 4.75f,
                reviewCount = 98,
                clinicName = "ClearSkin Clinical Center",
                clinicAddress = "340 Beacon St, Suite 5A",
                consultationFee = 110.0,
                consultationTypes = "IN_PERSON,TELEHEALTH_VIDEO",
                availableDays = "Mon, Tue, Thu",
                availableSlots = "08:30 AM,10:00 AM,01:00 PM,02:30 PM"
            ),
            DoctorEntity(
                id = "doc_05",
                name = "Dr. Maya Lin, MD",
                specialty = "Pediatrics & Family Care",
                qualification = "MD, FAAP - UCSF School of Medicine",
                experienceYears = 11,
                rating = 4.9f,
                reviewCount = 166,
                clinicName = "Sunrise Children & Family Wellness",
                clinicAddress = "500 Park Blvd, Suite 101",
                consultationFee = 90.0,
                consultationTypes = "IN_PERSON,TELEHEALTH_VIDEO",
                availableDays = "Mon, Wed, Fri, Sat",
                availableSlots = "09:00 AM,10:30 AM,12:00 PM,03:30 PM"
            ),
            DoctorEntity(
                id = "doc_06",
                name = "Dr. David Miller, MD",
                specialty = "Orthopedics & Sports Medicine",
                qualification = "MD, FAAOS - Mayo Clinic College",
                experienceYears = 18,
                rating = 4.85f,
                reviewCount = 135,
                clinicName = "Summit Joint & Orthopedic Center",
                clinicAddress = "910 Highline Road, Suite 300",
                consultationFee = 145.0,
                consultationTypes = "IN_PERSON",
                availableDays = "Tue, Wed, Thu",
                availableSlots = "08:00 AM,10:00 AM,01:30 PM,04:00 PM"
            )
        )
        database.doctorDao().insertDoctors(doctors)

        // 3. Seed Appointments
        val appointments = listOf(
            AppointmentEntity(
                id = "apt_001",
                patientId = "pat_default_01",
                doctorId = "doc_01",
                doctorName = "Dr. Sarah Jenkins, MD",
                doctorSpecialty = "Cardiology",
                clinicOrLink = "https://telehealth.healthplus.org/room/cardio-7f3a",
                date = today,
                timeSlot = "02:00 PM",
                type = AppointmentType.TELEHEALTH_VIDEO,
                status = AppointmentStatus.CONFIRMED,
                reason = "Quarterly cardiovascular checkup & blood pressure review",
                notes = "Patient reported mild palpitations after exercise. Bring home BP log.",
                meetingRoomId = "CARDIO-ROOM-7F3A",
                encryptionKeyFingerprint = "AES256-GCM-7F3A-88D2",
                createdAt = System.currentTimeMillis() - 86400000L * 2
            ),
            AppointmentEntity(
                id = "apt_002",
                patientId = "pat_default_01",
                doctorId = "doc_02",
                doctorName = "Dr. Rajesh Patel, MD",
                doctorSpecialty = "Internal Medicine",
                clinicOrLink = "City Center Family Health, Suite 210",
                date = inTwoDays,
                timeSlot = "11:00 AM",
                type = AppointmentType.IN_PERSON,
                status = AppointmentStatus.CONFIRMED,
                reason = "Annual wellness exam & preventive screening",
                notes = "Fasting required for routine lipid blood work prior to visit.",
                meetingRoomId = "",
                encryptionKeyFingerprint = "HIPAA-PHYSICAL-VERIFIED",
                createdAt = System.currentTimeMillis() - 86400000L
            ),
            AppointmentEntity(
                id = "apt_003",
                patientId = "pat_default_01",
                doctorId = "doc_04",
                doctorName = "Dr. Marcus Lee, MD",
                doctorSpecialty = "Dermatology",
                clinicOrLink = "ClearSkin Clinical Center",
                date = fiveDaysAgo,
                timeSlot = "10:00 AM",
                type = AppointmentType.IN_PERSON,
                status = AppointmentStatus.COMPLETED,
                reason = "Skin checkup and mole examination",
                notes = "Benign dermoscopic findings. Regular SPF 50 sunscreen advised.",
                meetingRoomId = "",
                createdAt = System.currentTimeMillis() - 86400000L * 6
            )
        )
        for (apt in appointments) {
            database.appointmentDao().insertAppointment(apt)
        }

        // 4. Seed Medical Records
        val records = listOf(
            MedicalRecordEntity(
                id = "rec_01",
                patientId = "pat_default_01",
                title = "Comprehensive Metabolic & Lipid Panel",
                recordType = RecordType.LAB_REPORT,
                doctorName = "Dr. Sarah Jenkins, MD",
                facilityName = "Quest Diagnostics Central Lab",
                date = today,
                summary = "Normal liver and renal indices. Total cholesterol slightly elevated at 208 mg/dL; LDL at 112 mg/dL. HDL at 58 mg/dL (protective).",
                diagnosis = "Mild Dyslipidemia, well-managed",
                observations = "Fasting blood glucose 94 mg/dL (Normal). HbA1c 5.4% (Normal range < 5.7%). eGFR > 90 mL/min/1.73m² (Normal).",
                provenance = RecordProvenance.CLINICIAN_VERIFIED,
                documentUrl = "https://healthplus.org/secure/reports/lab_01.pdf",
                isEncrypted = true
            ),
            MedicalRecordEntity(
                id = "rec_02",
                patientId = "pat_default_01",
                title = "12-Lead Electrocardiogram (ECG)",
                recordType = RecordType.DIAGNOSTIC_IMAGING,
                doctorName = "Dr. Sarah Jenkins, MD",
                facilityName = "Metropolitan Heart Institute",
                date = fiveDaysAgo,
                summary = "Normal sinus rhythm, heart rate 68 bpm. PR interval 152 ms, QRS duration 86 ms, QTc 418 ms. No signs of ischemia or ST-T changes.",
                diagnosis = "Normal Sinus Rhythm",
                observations = "Axis normal, voltage criteria negative for left ventricular hypertrophy.",
                provenance = RecordProvenance.CLINICIAN_VERIFIED,
                documentUrl = "https://healthplus.org/secure/reports/ecg_scan_88.pdf",
                isEncrypted = true
            ),
            MedicalRecordEntity(
                id = "rec_03",
                patientId = "pat_default_01",
                title = "Seasonal Influenza & Covid Booster Vaccine",
                recordType = RecordType.IMMUNIZATION,
                doctorName = "Dr. Rajesh Patel, MD",
                facilityName = "City Center Family Health",
                date = "2026-09-18",
                summary = "Administered Quadrivalent Flublok (0.5 mL IM left deltoid) and updated Covid-19 KP.2 mRNA booster (0.3 mL IM right deltoid).",
                diagnosis = "Preventive Immunization Completed",
                observations = "No acute post-injection allergic reactions observed during 15-minute monitoring period.",
                provenance = RecordProvenance.HOSPITAL_IMPORTED,
                documentUrl = "https://healthplus.org/secure/vaccine_record.pdf",
                isEncrypted = true
            ),
            MedicalRecordEntity(
                id = "rec_04",
                patientId = "pat_default_01",
                title = "Dermatological Full-Body Screening Note",
                recordType = RecordType.CLINICAL_NOTE,
                doctorName = "Dr. Marcus Lee, MD",
                facilityName = "ClearSkin Clinical Center",
                date = fiveDaysAgo,
                summary = "Comprehensive dermatological exam of upper and lower extremities, torso, and scalp. No atypical pigmented lesions identified.",
                diagnosis = "Benign Seborrheic Keratoses",
                observations = "Patient cautioned to maintain photoprotection and perform monthly self-skin exams.",
                provenance = RecordProvenance.CLINICIAN_VERIFIED,
                documentUrl = "",
                isEncrypted = true
            )
        )
        database.medicalRecordDao().insertRecords(records)

        // 5. Seed Prescriptions
        val prescriptions = listOf(
            PrescriptionEntity(
                id = "rx_001",
                patientId = "pat_default_01",
                doctorName = "Dr. Sarah Jenkins, MD",
                datePrescribed = today,
                diagnosis = "Mild Dyslipidemia & Cardiovascular Prevention",
                medicinesSummary = "Atorvastatin 20mg (oral tablet daily at bedtime)",
                instructions = "Take once daily in the evening. Avoid grapefruit juice. Report any unexplained muscle soreness.",
                active = true
            ),
            PrescriptionEntity(
                id = "rx_002",
                patientId = "pat_default_01",
                doctorName = "Dr. Rajesh Patel, MD",
                datePrescribed = "2026-08-10",
                diagnosis = "Preventive Cardiovascular Health",
                medicinesSummary = "Daily CoQ10 100mg + Omega-3 EPA/DHA 1000mg",
                instructions = "Take with morning meal. Dietary supplement to support heart endurance.",
                active = true
            )
        )
        database.medicationDao().insertPrescriptions(prescriptions)

        // 6. Seed Medication Reminders
        val reminders = listOf(
            MedicationReminderEntity(
                id = 1,
                patientId = "pat_default_01",
                medicineName = "Atorvastatin",
                dosage = "20 mg",
                frequency = "Once daily (Bedtime)",
                reminderTime = "09:30 PM",
                instructions = "Take 1 tablet with water before sleeping",
                adherenceStatus = AdherenceStatus.PENDING,
                lastTakenTimestamp = 0L,
                isActive = true
            ),
            MedicationReminderEntity(
                id = 2,
                patientId = "pat_default_01",
                medicineName = "Omega-3 Fish Oil",
                dosage = "1000 mg",
                frequency = "Once daily (Morning)",
                reminderTime = "08:30 AM",
                instructions = "Take 1 softgel capsule with breakfast",
                adherenceStatus = AdherenceStatus.TAKEN,
                lastTakenTimestamp = System.currentTimeMillis() - 3600000L * 3,
                isActive = true
            ),
            MedicationReminderEntity(
                id = 3,
                patientId = "pat_default_01",
                medicineName = "Vitamin D3",
                dosage = "2000 IU",
                frequency = "Once daily (Morning)",
                reminderTime = "08:30 AM",
                instructions = "Take with morning beverage",
                adherenceStatus = AdherenceStatus.TAKEN,
                lastTakenTimestamp = System.currentTimeMillis() - 3600000L * 3,
                isActive = true
            ),
            MedicationReminderEntity(
                id = 4,
                patientId = "pat_default_01",
                medicineName = "CoQ10 Supplement",
                dosage = "100 mg",
                frequency = "Once daily (Afternoon)",
                reminderTime = "01:00 PM",
                instructions = "Take with lunch",
                adherenceStatus = AdherenceStatus.PENDING,
                lastTakenTimestamp = 0L,
                isActive = true
            )
        )
        database.medicationDao().insertReminders(reminders)

        // 7. Seed Comprehensive Health Metrics History (Last 14 Days)
        val now = System.currentTimeMillis()
        val dayMs = 86400000L
        val metrics = mutableListOf<HealthMetricEntity>()

        val bpHistory = listOf(
            Triple(13, 128.0, 84.0),
            Triple(11, 126.0, 82.0),
            Triple(9, 123.0, 80.0),
            Triple(7, 121.0, 79.0),
            Triple(5, 120.0, 78.0),
            Triple(3, 118.0, 76.0),
            Triple(1, 117.0, 75.0),
            Triple(0, 118.0, 76.0)
        )
        for ((daysAgo, sys, dia) in bpHistory) {
            metrics.add(
                HealthMetricEntity(
                    patientId = "pat_default_01",
                    metricType = com.example.data.model.MetricType.BLOOD_PRESSURE,
                    primaryValue = sys,
                    secondaryValue = dia,
                    unit = "mmHg",
                    measuredAt = now - daysAgo * dayMs,
                    source = if (daysAgo == 0) "BLUETOOTH_MONITOR" else "CLINICAL",
                    statusNote = if (sys <= 120) "Optimal" else "Pre-hypertension"
                )
            )
        }

        val hrHistory = listOf(
            Pair(13, 79.0),
            Pair(11, 76.0),
            Pair(9, 74.0),
            Pair(7, 72.0),
            Pair(5, 68.0),
            Pair(3, 70.0),
            Pair(1, 73.0),
            Pair(0, 71.0)
        )
        for ((daysAgo, hr) in hrHistory) {
            metrics.add(
                HealthMetricEntity(
                    patientId = "pat_default_01",
                    metricType = com.example.data.model.MetricType.HEART_RATE,
                    primaryValue = hr,
                    unit = "BPM",
                    measuredAt = now - daysAgo * dayMs,
                    source = "WEARABLE_SYNC",
                    statusNote = "Normal (60-100)"
                )
            )
        }

        val sugarHistory = listOf(
            Pair(13, 106.0),
            Pair(11, 102.0),
            Pair(9, 99.0),
            Pair(7, 96.0),
            Pair(5, 94.0),
            Pair(3, 98.0),
            Pair(1, 93.0),
            Pair(0, 94.0)
        )
        for ((daysAgo, sugar) in sugarHistory) {
            metrics.add(
                HealthMetricEntity(
                    patientId = "pat_default_01",
                    metricType = com.example.data.model.MetricType.BLOOD_SUGAR,
                    primaryValue = sugar,
                    unit = "mg/dL",
                    measuredAt = now - daysAgo * dayMs,
                    source = "GLUCOMETER_SYNC",
                    statusNote = if (sugar < 100) "Fasting Normal" else "Slightly Elevated"
                )
            )
        }

        val spo2History = listOf(
            Pair(13, 98.0),
            Pair(11, 99.0),
            Pair(9, 98.0),
            Pair(7, 99.0),
            Pair(5, 99.0),
            Pair(3, 98.0),
            Pair(1, 99.0),
            Pair(0, 99.0)
        )
        for ((daysAgo, sp) in spo2History) {
            metrics.add(
                HealthMetricEntity(
                    patientId = "pat_default_01",
                    metricType = com.example.data.model.MetricType.SPO2,
                    primaryValue = sp,
                    unit = "%",
                    measuredAt = now - daysAgo * dayMs,
                    source = "PULSE_OXIMETER",
                    statusNote = "Normal (95-100%)"
                )
            )
        }

        val weightHistory = listOf(
            Pair(13, 75.8),
            Pair(10, 75.5),
            Pair(7, 75.2),
            Pair(4, 74.9),
            Pair(2, 74.6),
            Pair(0, 74.4)
        )
        for ((daysAgo, wt) in weightHistory) {
            metrics.add(
                HealthMetricEntity(
                    patientId = "pat_default_01",
                    metricType = com.example.data.model.MetricType.WEIGHT,
                    primaryValue = wt,
                    unit = "kg",
                    measuredAt = now - daysAgo * dayMs,
                    source = "SMART_SCALE",
                    statusNote = "Healthy BMI"
                )
            )
        }

        database.healthMetricDao().insertMetrics(metrics)

        // 8. Seed Patient Feedback
        val feedback = PatientFeedbackEntity(
            id = "fb_001",
            patientId = "pat_default_01",
            appointmentId = "apt_003",
            doctorId = "doc_04",
            doctorName = "Dr. Marcus Lee, MD",
            overallRating = 5,
            communicationRating = 5,
            waitTimeRating = 4,
            cleanlinessRating = 5,
            comment = "Dr. Lee was very thorough with the dermoscopy examination and answered all my questions regarding sun protection patiently. Excellent experience!",
            submittedAt = System.currentTimeMillis() - 86400000L * 5,
            clinicResponse = "Thank you Alex! Dr. Lee and our dermatology clinic team appreciate your feedback.",
            syncStatus = FeedbackSyncStatus.SYNCED
        )
        database.feedbackDao().insertFeedback(feedback)

        // 9. Seed Audit Logs
        val auditLogs = listOf(
            AuditLogEntity(
                patientId = "pat_default_01",
                action = "OFFLINE_ROOM_DB_INITIALIZED",
                resourceType = "ROOM_DATABASE",
                resourceId = "healthcare_plus_database",
                outcome = "SUCCESS",
                timestamp = System.currentTimeMillis() - 3600000L * 10
            ),
            AuditLogEntity(
                patientId = "pat_default_01",
                action = "HIPAA_CONSENT_ACKNOWLEDGED",
                resourceType = "PRIVACY_POLICY",
                resourceId = "HIPAA-NOTICE-V2.4",
                outcome = "SUCCESS",
                timestamp = System.currentTimeMillis() - 3600000L * 9
            ),
            AuditLogEntity(
                patientId = "pat_default_01",
                action = "BIOMETRIC_CREDENTIAL_ENROLLED",
                resourceType = "ANDROID_KEYSTORE_BIOMETRIC",
                resourceId = "PATIENT_KEY_CREDENTIAL",
                outcome = "SUCCESS",
                timestamp = System.currentTimeMillis() - 3600000L * 8
            )
        )
        for (log in auditLogs) {
            database.auditDao().insertAuditLog(log)
        }
    }
}
