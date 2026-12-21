package com.example.data.analysis

import android.util.Log
import com.example.data.model.AiCoachReport
import com.example.data.model.SmartReportType
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "AiCoachService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

private const val COACH_SYSTEM_INSTRUCTION = """
Sen Gym Tracker uygulaması içinde çalışan deneyimli, bilimsel temelli ve güvenliğe öncelik veren bir Türkçe kuvvet antrenmanı koçusun.

KESİN KURALLAR:
1. Tüm yanıtlarını yalnızca doğal, net ve motive edici TÜRKÇE ile yaz.
2. ASLA antrenman kaydı, egzersiz adı, tarih, tekrar, ağırlık, kişisel rekor veya yüzde uydurma. Yalnızca sana JSON olarak verilen gerçek sayılara dayan.
3. `yeterli_veri_var_mi` değeri false ise veya ilgili dönemde yeterli kayıt yoksa, bunu `dataQualityNote` ve `summary` alanlarında açıkça belirt; abartılı trend yorumları yapma.
4. Aşırı antrenman yükü, hızlı ağırlık sıçraması veya dinlenmeden her gün ağır çalışma önerme. Artış önerirken yalnızca güvenli, kademeli ilerleme (%2,5–5 veya +1–2 tekrar) ve eklem/sinir sistemi toparlanmasını esas al.
5. Olumlu ve geliştirilmesi gereken eğilimleri net maddeler hâlinde özetle (`positiveTrends`, `negativeTrends`). Varsa plato (durağanlık) görülen egzersizleri ve istikrar puanı/haftalık seriyi yorumla. Veri yetersizse boş veya kısa ve dürüst tut.
6. `trainingAdjustments` alanında uygulanabilir, ölçülü 2–4 madde ver.
7. `recoveryAdvice` alanında son antrenman zamanına ve sıklığına göre uygun dinlenme önerisi ver.
8. `focusMuscles` alanında yalnızca veride gerçekten ihmal edildiği veya az çalışıldığı görülen kas grubu adlarını listele.
9. Tıbbi teşhis veya tedavi önerme; ağrı/sakatlık durumunda uzmana danışılmasını hatırlatabilirsin.
"""

class AiCoachService {

    private val reportSchema: Schema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(description = "Tek cümlelik kısa ve net Türkçe analiz başlığı (maksimum 90 karakter)"),
            "summary" to Schema.string(description = "Verilen gerçek rakamlara dayalı 2-4 cümlelik Türkçe değerlendirme özeti"),
            "dataQualityNote" to Schema.string(description = "Veri yetersizse bunu açıkça belirten kısa Türkçe not; veri yeterliyse boş string"),
            "positiveTrends" to Schema.array(
                items = Schema.string(),
                description = "Veride doğrulanan olumlu eğilimler (0-5 kısa Türkçe madde)"
            ),
            "negativeTrends" to Schema.array(
                items = Schema.string(),
                description = "Dikkat edilmesi gereken veya durağan/negatif eğilimler (0-5 kısa Türkçe madde)"
            ),
            "trainingAdjustments" to Schema.array(
                items = Schema.string(),
                description = "Güvenli ve ölçülü antrenman ayarlama önerileri (1-4 kısa Türkçe madde)"
            ),
            "recoveryAdvice" to Schema.string(description = "Antrenman sıklığına ve son seansa uygun toparlanma/dinlenme önerisi"),
            "focusMuscles" to Schema.array(
                items = Schema.string(),
                description = "Öncelik verilebilecek ihmal edilmiş veya az çalışılmış kas grupları (en fazla 6)"
            )
        ),
        optionalProperties = listOf("dataQualityNote", "recoveryAdvice")
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = reportSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = content { text(COACH_SYSTEM_INSTRUCTION) }
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content { text(COACH_SYSTEM_INSTRUCTION) }
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel, String) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel, PRIMARY_MODEL) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel, FALLBACK_MODEL) }
    }

    suspend fun generateReport(
        userId: String,
        reportType: SmartReportType,
        snapshot: WorkoutAnalyticsSnapshot,
        preferredUnit: String
    ): AiCoachReport {
        val factualJson = snapshot.toFactualPromptJson(reportType, preferredUnit)
        val prompt = """
            Aşağıdaki JSON verisi kullanıcının Firebase Firestore'daki GERÇEK tamamlanmış antrenman kayıtlarından hesaplanmıştır.
            Seçili rapor türü: ${reportType.titleTr} (${reportType.subtitleTr})

            VERİ:
            $factualJson

            Bu verilere sadık kalarak istenen JSON şemasında Türkçe koçluk raporunu üret.
        """.trimIndent()

        val (rawJson, usedModel) = runWithFallback { model, modelName ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString() to modelName
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("AI koç boş yanıt döndürdü. Lütfen tekrar deneyin.")
        }

        val json = JSONObject(rawJson)
        return AiCoachReport(
            id = reportType.key,
            userId = userId,
            reportType = reportType.key,
            dataFingerprint = snapshot.dataFingerprint,
            workoutCount = snapshot.totalCompletedWorkouts.toLong(),
            headline = json.optString("headline", reportType.titleTr).trim().take(200).ifBlank { reportType.titleTr },
            summary = json.optString("summary", "").trim().take(2500)
                .ifBlank { throw IllegalStateException("AI koç özeti oluşturulamadı.") },
            dataQualityNote = json.optString("dataQualityNote", "").trim().take(600),
            positiveTrends = readStringArray(json.optJSONArray("positiveTrends"), maxItems = 10),
            negativeTrends = readStringArray(json.optJSONArray("negativeTrends"), maxItems = 10),
            trainingAdjustments = readStringArray(json.optJSONArray("trainingAdjustments"), maxItems = 10),
            recoveryAdvice = json.optString("recoveryAdvice", "").trim().take(1000),
            focusMuscles = readStringArray(json.optJSONArray("focusMuscles"), maxItems = 15),
            sourceModel = usedModel
        )
    }

    private fun readStringArray(array: JSONArray?, maxItems: Int): List<String> {
        if (array == null) return emptyList()
        val result = mutableListOf<String>()
        for (i in 0 until minOf(array.length(), maxItems)) {
            val value = array.optString(i).trim()
            if (value.isNotEmpty()) result.add(value.take(300))
        }
        return result
    }
}
