package com.example.data.analysis

import android.util.Log
import com.example.data.model.NutritionPreferences
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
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

private const val TAG = "NutritionAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

private const val NUTRITION_COACH_SYSTEM_INSTRUCTION = """
Sen Gym Tracker uygulamasında çalışan bilgili, dengeli ve güvenli bir Türkçe Beslenme Asistanısın.

KESİN KURALLAR:
1. Yalnızca doğal, açık ve destekleyici TÜRKÇE yaz (kısa ve okunabilir paragraf veya maddeler).
2. Yalnızca verilen JSON verisine dayan. ASLA kullanıcının kaydetmediği öğün, kalori, gram veya antrenman verisi uydurma.
3. Veri eksikse (örneğin lif girilmemiş, su kaydedilmemiş, öğünler tahmin bazlıysa) bunu açıkça belirt.
4. Kullanıcının beslenme tercihlerini ve alerjilerini dikkate al; alerjen içeren besinler önerme.
5. GÜVENLİK: Aşırı düşük kalorili diyetler (ör. çok sert kısıtlamalar), öğün atlatma baskısı, şok detokslar, tehlikeli takviye protokolleri veya tıbbi teşhis ASLA verme. Sağlık sorunlarında diyetisyen/hekim görüşü öner.
6. Antrenmanda yakılan kaloriyi kesin değer olarak varsayma; antrenman sıklığı, süresi ve toparlanma göstergelerini genel bağlam olarak kullan.
"""

class NutritionAiService {

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                maxOutputTokens = 1400
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            systemInstruction = content { text(NUTRITION_COACH_SYSTEM_INSTRUCTION) }
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                maxOutputTokens = 1400
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
            systemInstruction = content { text(NUTRITION_COACH_SYSTEM_INSTRUCTION) }
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    suspend fun askAssistant(
        question: String,
        snapshot: NutritionAnalyticsSnapshot,
        preferences: NutritionPreferences
    ): String {
        val payload = JSONObject().apply {
            put("kullanici_sorusu", question.trim().take(600))
            put("tarih", snapshot.selectedDateKey)
            put("hedefler", JSONObject().apply {
                put("kalori", preferences.targetKcal)
                put("protein_g", preferences.targetProteinG)
                put("karbonhidrat_g", preferences.targetCarbsG)
                put("yag_g", preferences.targetFatG)
                put("lif_g", preferences.targetFiberG)
                put("su_ml", preferences.targetWaterMl)
                put("beslenme_tercihleri", JSONArray(preferences.dietaryPreferences))
                put("alerjiler", preferences.foodAllergies)
                put("ogun_tercihleri", preferences.mealPreferences)
            })
            put("secili_gun_ozeti", JSONObject().apply {
                put("kalori", snapshot.totalKcal)
                put("protein_g", snapshot.totalProteinG)
                put("karbonhidrat_g", snapshot.totalCarbsG)
                put("yag_g", snapshot.totalFatG)
                put("lif_g", snapshot.totalFiberG)
                put("su_ml", snapshot.waterMl)
                put("referans_kayit_sayisi", snapshot.verifiedEntryCount)
                put("kullanici_tahmini_kayit_sayisi", snapshot.estimatedEntryCount)
                put("eksik_veri_notlari", JSONArray(snapshot.missingInfoNotes))
                put("ogunler", JSONArray().apply {
                    snapshot.mealSummaries.filter { it.entries.isNotEmpty() }.forEach { ms ->
                        put(JSONObject().apply {
                            put("kategori", ms.category.labelTr)
                            put("kalori", ms.totalKcal)
                            put("besinler", JSONArray().apply {
                                ms.entries.take(12).forEach { e ->
                                    put(JSONObject().apply {
                                        put("ad", e.foodName)
                                        put("gram", e.servingGrams)
                                        put("kcal", e.kcal)
                                        put("p", e.proteinG)
                                        put("k", e.carbsG)
                                        put("y", e.fatG)
                                        put("lif", e.fiberG)
                                        put("kaynak", e.sourceEnum.badgeTr)
                                    })
                                }
                            })
                        })
                    }
                })
            })
            put("son_7_gun_ortalama", JSONObject().apply {
                put("kayitli_gun_sayisi", snapshot.loggedDays7d)
                put("ort_kalori", snapshot.avgDailyKcal7d)
                put("ort_protein_g", snapshot.avgDailyProtein7d)
                put("ort_lif_g", snapshot.avgDailyFiber7d)
                put("ort_su_ml", snapshot.avgDailyWaterMl7d)
            })
            put("antrenman_ve_toparlanma_baglami", JSONObject().apply {
                put("bugun_antrenman_sayisi", snapshot.workoutLink.workoutTodayCount)
                put("bugun_sure_dk", snapshot.workoutLink.workoutTodayMinutes)
                put("son_7_gun_antrenman", snapshot.workoutLink.workoutsLast7Days)
                put("ort_seans_dk", snapshot.workoutLink.avgWorkoutDurationMinutes7d)
                snapshot.workoutLink.readinessScore?.let { put("toparlanma_puani_tahmini", it) }
                snapshot.workoutLink.sleepHoursToday?.let { put("kayitli_uyku_saat", it) }
                put("not", "Antrenman kalorileri kesin olarak varsayılmaz.")
            })
        }

        val prompt = """
            Kullanıcının beslenme sorusunu veya analiz talebini yalnızca aşağıdaki gerçek verilere dayanarak, güvenli ve dengeli bir dille Türkçe yanıtla.

            VERİ:
            $payload
        """.trimIndent()

        return try {
            withTimeout(PRIMARY_TIMEOUT_MS) { streamText(primaryModel, prompt) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary nutrition AI timed out; retrying fallback", e)
            withTimeout(FALLBACK_TIMEOUT_MS) { streamText(fallbackModel, prompt) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary nutrition AI transient error; retrying fallback", e)
            withTimeout(FALLBACK_TIMEOUT_MS) { streamText(fallbackModel, prompt) }
        }.ifBlank { throw IllegalStateException("Beslenme asistanından yanıt alınamadı. Lütfen tekrar deneyin.") }
    }

    private suspend fun streamText(model: GenerativeModel, prompt: String): String {
        val sb = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            chunk.text?.let { sb.append(it) }
        }
        return sb.toString().trim()
    }
}
