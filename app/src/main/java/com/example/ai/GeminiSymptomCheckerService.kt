package com.example.ai

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

enum class TriageUrgency {
    EMERGENCY,
    URGENT,
    ROUTINE,
    SELF_CARE
}

data class SymptomTriageResult(
    val urgency: TriageUrgency,
    val recommendedSpecialty: String,
    val summary: String,
    val possibleCauses: List<String>,
    val questionsForDoctor: List<String>,
    val selfCareMeasures: List<String>,
    val warningRedFlags: List<String>,
    val isAiGenerated: Boolean = true
)

object GeminiSymptomCheckerService {

    private const val MODEL_NAME = "gemini-3.5-flash"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/$MODEL_NAME:generateContent"

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun triageSymptoms(
        symptoms: String,
        duration: String,
        severity: String,
        patientDemographics: String = "Adult, O+ Blood Group, Known Penicillin & Sulfa allergy"
    ): SymptomTriageResult = withContext(Dispatchers.IO) {
        val apiKey = try {
            BuildConfig.GEMINI_API_KEY
        } catch (e: Exception) {
            ""
        }

        if (apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext ruleBasedClinicalFallback(symptoms, severity)
        }

        val systemPrompt = """
            You are a certified Clinical Triage Assistant for HealthCare Plus.
            Analyze the patient's reported symptoms, duration, and severity to provide an objective, safe triage evaluation before they book an appointment.
            
            IMPORTANT SAFETY RULES:
            1. You are NOT diagnosing or prescribing. Explicitly provide a clinical assessment of urgency to help them choose the right clinician.
            2. If there are red flag symptoms (severe chest pain, sudden numbness/paralysis, difficulty breathing, sudden severe headache), classify urgency as EMERGENCY.
            3. Choose one recommended specialty from: Cardiology, Internal Medicine, Neurology, Dermatology, Pediatrics, Orthopedics.
            4. Provide the output in strictly valid JSON format with keys:
               "urgency": ("EMERGENCY", "URGENT", "ROUTINE", "SELF_CARE"),
               "recommendedSpecialty": "...",
               "summary": "...",
               "possibleCauses": ["...", "..."],
               "questionsForDoctor": ["...", "..."],
               "selfCareMeasures": ["...", "..."],
               "warningRedFlags": ["...", "..."]
        """.trimIndent()

        val userPrompt = """
            Patient Profile: $patientDemographics
            Reported Symptoms: $symptoms
            Duration: $duration
            Severity: $severity
            
            Evaluate and return JSON triage.
        """.trimIndent()

        try {
            val jsonPayload = JSONObject().apply {
                val contentsArray = JSONArray()
                val userContent = JSONObject().apply {
                    put("role", "user")
                    val parts = JSONArray().apply {
                        put(JSONObject().put("text", "$systemPrompt\n\n$userPrompt"))
                    }
                    put("parts", parts)
                }
                contentsArray.put(userContent)
                put("contents", contentsArray)

                val generationConfig = JSONObject().apply {
                    put("responseMimeType", "application/json")
                    put("temperature", 0.2)
                }
                put("generationConfig", generationConfig)
            }

            val request = Request.Builder()
                .url("$BASE_URL?key=$apiKey")
                .post(jsonPayload.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val response = okHttpClient.newCall(request).execute()
            if (!response.isSuccessful) {
                return@withContext ruleBasedClinicalFallback(symptoms, severity)
            }

            val respBody = response.body?.string() ?: ""
            val jsonResponse = JSONObject(respBody)
            val candidates = jsonResponse.optJSONArray("candidates")
            val firstCandidate = candidates?.optJSONObject(0)
            val content = firstCandidate?.optJSONObject("content")
            val parts = content?.optJSONArray("parts")
            val text = parts?.optJSONObject(0)?.optString("text") ?: ""

            parseTriageJson(text)
        } catch (e: Exception) {
            ruleBasedClinicalFallback(symptoms, severity)
        }
    }

    private fun parseTriageJson(rawJson: String): SymptomTriageResult {
        return try {
            val cleaned = rawJson.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
            val obj = JSONObject(cleaned)

            val urgencyStr = obj.optString("urgency", "ROUTINE").uppercase()
            val urgency = when (urgencyStr) {
                "EMERGENCY" -> TriageUrgency.EMERGENCY
                "URGENT" -> TriageUrgency.URGENT
                "SELF_CARE" -> TriageUrgency.SELF_CARE
                else -> TriageUrgency.ROUTINE
            }

            val specialty = obj.optString("recommendedSpecialty", "Internal Medicine")
            val summary = obj.optString("summary", "Your reported symptoms indicate an evaluation by a physician is recommended.")

            val causes = jsonArrayToStringList(obj.optJSONArray("possibleCauses"))
            val questions = jsonArrayToStringList(obj.optJSONArray("questionsForDoctor"))
            val selfCare = jsonArrayToStringList(obj.optJSONArray("selfCareMeasures"))
            val redFlags = jsonArrayToStringList(obj.optJSONArray("warningRedFlags"))

            SymptomTriageResult(
                urgency = urgency,
                recommendedSpecialty = specialty,
                summary = summary,
                possibleCauses = if (causes.isNotEmpty()) causes else listOf("Benign transient irritation", "Mild exertion response"),
                questionsForDoctor = if (questions.isNotEmpty()) questions else listOf("How long should these symptoms last?", "Are tests needed?"),
                selfCareMeasures = if (selfCare.isNotEmpty()) selfCare else listOf("Stay hydrated", "Avoid strenuous physical exertion"),
                warningRedFlags = if (redFlags.isNotEmpty()) redFlags else listOf("Shortness of breath", "Sudden sharp worsening"),
                isAiGenerated = true
            )
        } catch (e: Exception) {
            ruleBasedClinicalFallback("General symptoms", "Moderate")
        }
    }

    private fun jsonArrayToStringList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        val list = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            list.add(arr.optString(i))
        }
        return list
    }

    fun ruleBasedClinicalFallback(symptoms: String, severity: String): SymptomTriageResult {
        val lower = symptoms.lowercase()

        // 1. Emergency detection
        if (lower.contains("chest pain") || lower.contains("heart attack") || lower.contains("stroke") ||
            lower.contains("can't breathe") || lower.contains("unconscious") || severity.equals("Severe", ignoreCase = true) && lower.contains("chest")) {
            return SymptomTriageResult(
                urgency = TriageUrgency.EMERGENCY,
                recommendedSpecialty = "Cardiology",
                summary = "Critical Alert: Symptoms could indicate an acute cardiovascular or respiratory event. Seek emergency care immediately.",
                possibleCauses = listOf("Acute Coronary Syndrome", "Severe Cardiac Arrhythmia", "Pulmonary Embolism"),
                questionsForDoctor = listOf("What is the source of the acute discomfort?", "Is immediate catheterization or angiography required?"),
                selfCareMeasures = listOf("Stop all activity immediately", "Call 911 / 112 emergency services"),
                warningRedFlags = listOf("Pain radiating to jaw or left arm", "Diaphoresis (cold sweats)", "Syncope / loss of consciousness"),
                isAiGenerated = false
            )
        }

        // 2. Cardiac / Vascular
        if (lower.contains("heart") || lower.contains("palpitation") || lower.contains("pulse") || lower.contains("blood pressure") || lower.contains("flutter")) {
            return SymptomTriageResult(
                urgency = TriageUrgency.URGENT,
                recommendedSpecialty = "Cardiology",
                summary = "Cardiovascular screening recommended to investigate reported palpitations or blood pressure elevation.",
                possibleCauses = listOf("Sinus Tachycardia", "Hypertensive Spikes", "Stress-induced arrhythmia", "Electrolyte imbalance"),
                questionsForDoctor = listOf("Should I wear a 24-hour Holter monitor?", "Does my current medication need dose titration?"),
                selfCareMeasures = listOf("Log blood pressure twice daily", "Limit caffeine and sodium intake", "Practice deep diaphragmatic breathing"),
                warningRedFlags = listOf("Severe dizziness or fainting", "Shortness of breath while resting"),
                isAiGenerated = false
            )
        }

        // 3. Neurological
        if (lower.contains("headache") || lower.contains("migraine") || lower.contains("dizzy") || lower.contains("vertigo") || lower.contains("numbness") || lower.contains("tingling")) {
            return SymptomTriageResult(
                urgency = TriageUrgency.ROUTINE,
                recommendedSpecialty = "Neurology",
                summary = "Neurological evaluation advised to assess headache patterns, vestibular balance, or sensory nerve signals.",
                possibleCauses = listOf("Tension or Migraine Headache", "Cervical Spine strain", "Benign Paroxysmal Positional Vertigo (BPPV)", "Peripheral neuropathy"),
                questionsForDoctor = listOf("Is a cranial MRI or CT scan indicated?", "What prophylactic migraine options are suitable?"),
                selfCareMeasures = listOf("Rest in a dim, quiet room", "Stay adequately hydrated with electrolytes", "Maintain a sleep log"),
                warningRedFlags = listOf("Thunderclap headache of sudden peak intensity", "Visual field loss or facial drooping"),
                isAiGenerated = false
            )
        }

        // 4. Dermatological
        if (lower.contains("rash") || lower.contains("skin") || lower.contains("itch") || lower.contains("mole") || lower.contains("acne") || lower.contains("lesion")) {
            return SymptomTriageResult(
                urgency = TriageUrgency.ROUTINE,
                recommendedSpecialty = "Dermatology",
                summary = "Dermatological assessment recommended for visual dermoscopy of skin eruptions or lesions.",
                possibleCauses = listOf("Contact Dermatitis", "Eczema / Atopic Eruption", "Urticaria", "Fungal or allergic reaction"),
                questionsForDoctor = listOf("Is a topical corticosteroid or antihistamine appropriate?", "Should a skin scraping/biopsy be performed?"),
                selfCareMeasures = listOf("Apply cold compress to relieve itching", "Avoid scented soaps or harsh detergents", "Do not scratch affected areas"),
                warningRedFlags = listOf("Rapidly spreading redness with high fever", "Swelling of lips or tongue"),
                isAiGenerated = false
            )
        }

        // 5. Orthopedic / Joint
        if (lower.contains("joint") || lower.contains("knee") || lower.contains("back pain") || lower.contains("shoulder") || lower.contains("sprain") || lower.contains("bone")) {
            return SymptomTriageResult(
                urgency = TriageUrgency.ROUTINE,
                recommendedSpecialty = "Orthopedics",
                summary = "Musculoskeletal exam suggested to assess ligament stability, cartilage, or spinal alignment.",
                possibleCauses = listOf("Ligamentous Sprain", "Tendonitis / Bursitis", "Lumbar strain", "Early Osteoarthritis"),
                questionsForDoctor = listOf("Would an X-ray or MRI be helpful?", "Is physical therapy recommended before imaging?"),
                selfCareMeasures = listOf("RICE protocol (Rest, Ice, Compression, Elevation)", "Avoid high-impact jumping or heavy lifting"),
                warningRedFlags = listOf("Inability to bear any weight", "Loss of bladder/bowel sensation"),
                isAiGenerated = false
            )
        }

        // 6. General / Internal Medicine default
        return SymptomTriageResult(
            urgency = if (severity.equals("Severe", ignoreCase = true)) TriageUrgency.URGENT else TriageUrgency.ROUTINE,
            recommendedSpecialty = "Internal Medicine",
            summary = "A comprehensive internal medicine consultation will help triage these systemic symptoms and establish necessary lab work.",
            possibleCauses = listOf("Viral Infection / Flu", "Systemic Fatigue", "Mild Nutritional or Vitamin Deficit", "Metabolic adjustment"),
            questionsForDoctor = listOf("Which baseline blood labs (CBC, metabolic panel) should be ordered?", "Could my symptoms relate to current medications?"),
            selfCareMeasures = listOf("Drink at least 2 liters of fluid daily", "Ensure 7-8 hours of uninterrupted sleep", "Monitor body temperature"),
            warningRedFlags = listOf("Persistent fever above 102°F (39°C)", "Inability to keep liquids down for 24 hours"),
            isAiGenerated = false
        )
    }
}
