package com.example.data.analysis

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.AiConfidenceLevel
import com.example.data.model.AiMealAnalysisDraft
import com.example.data.model.AiMealFoodItem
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
import java.util.UUID

private const val TAG = "MealPhotoAiService"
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

private const val MEAL_VISION_SYSTEM_INSTRUCTION = """
Sen Gym Tracker uygulamasında çalışan uzman bir Türkçe Beslenme ve Yemek Görsel Analiz Asistanısın.

KESİN ŞEFFAFLIK VE DOĞRULUK KURALLARI:
1. Yalnızca doğal, açık ve dürüst TÜRKÇE yaz.
2. Fotoğraftaki birden fazla yemek/besin kalemini mümkün olduğunca ayrı ayrı tanımla.
3. Fotoğraftan ASLA kesin kalori veya gram ölçümü yaptığını iddia etme. Tüm değerler YALNIZCA TAHMİNİDİR.
4. Porsiyon derinliği, tabak boyutu veya yoğunluk belirsiz olduğunda `needsPortionConfirm` alanını `true` yap ve `notes` içinde kullanıcıdan porsiyonu doğrulamasını iste.
5. `transparencyNote` içinde gizli malzemeler, pişirme yağları, soslar ve tuz/şeker eklemelerinin sonucu değiştirebileceğini açıkça belirt.
6. Görsel bulanık, çok karanlık, yemek içermiyor veya güvenilir tanımlanamıyorsa ASLA besin değeri uydurma: `isPhotoUnreliable` değerini `true`, `items` dizisini boş `[]`, `overallConfidence` değerini `"LOW"` döndür ve `unreliableReason` içinde Türkçe sebebini açıkla.
7. Belirli bir yemek maddesi görülüp makroları güvenilir tahmin edilemiyorsa o madde için `isReliable` değerini `false` ve besin değerlerini `0` döndür.
8. Aşırı düşük kalorili veya güvensiz diyet yönlendirmesi yapma.
"""

class MealPhotoAiService {

    private val itemSchema = Schema.obj(
        properties = mapOf(
            "name" to Schema.string(description = "Türkçe yemek/besin adı"),
            "estimatedGrams" to Schema.double(description = "Tahmini porsiyon (gram). Güvenilir değilse 0"),
            "kcal" to Schema.double(description = "Tahmini kalori (kcal). Güvenilir değilse 0"),
            "proteinG" to Schema.double(description = "Tahmini protein (g)"),
            "carbsG" to Schema.double(description = "Tahmini karbonhidrat (g)"),
            "fatG" to Schema.double(description = "Tahmini yağ (g)"),
            "fiberG" to Schema.double(description = "Tahmini lif (g)"),
            "confidence" to Schema.string(description = "HIGH, MEDIUM veya LOW"),
            "needsPortionConfirm" to Schema.boolean(description = "Kullanıcı porsiyonu doğrulamalı mı?"),
            "isReliable" to Schema.boolean(description = "Besin değerleri makul ölçüde tahmin edilebildi mi?"),
            "notes" to Schema.string(description = "Varsayım veya doğrulama notu (ör: yağ/sos belirsiz)")
        ),
        optionalProperties = listOf("notes")
    )

    private val analysisSchema = Schema.obj(
        properties = mapOf(
            "mealTitle" to Schema.string(description = "Öğün için kısa Türkçe başlık"),
            "overallConfidence" to Schema.string(description = "HIGH, MEDIUM veya LOW"),
            "isPhotoUnreliable" to Schema.boolean(description = "Görsel yemek değil veya güvenilir analiz yapılamıyor mu?"),
            "unreliableReason" to Schema.string(description = "Güvenilir değilse Türkçe açıklama; aksi halde boş"),
            "summaryNote" to Schema.string(description = "Genel değerlendirme (kısa Türkçe)"),
            "transparencyNote" to Schema.string(description = "Gizli yağ, sos ve porsiyon belirsizliği hakkında şeffaflık notu"),
            "items" to Schema.array(items = itemSchema, description = "Tanımlanan yemek maddeleri")
        ),
        optionalProperties = listOf("unreliableReason")
    )

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = analysisSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            systemInstruction = content { text(MEAL_VISION_SYSTEM_INSTRUCTION) }
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = analysisSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
            systemInstruction = content { text(MEAL_VISION_SYSTEM_INSTRUCTION) }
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

    suspend fun analyzeMealPhoto(bitmap: Bitmap): AiMealAnalysisDraft {
        val promptContent = content {
            image(bitmap)
            text(
                "Bu yemek fotoğrafını incele. Görünen her besin maddesini ayrı ayrı tanımla, tahmini porsiyon (gram) ile tahmini kalori, protein, karbonhidrat, yağ ve lif değerlerini JSON şemasına uygun döndür. " +
                    "Fotoğrafta yemek yoksa veya güvenilir analiz yapılamıyorsa besin değeri uydurma, isPhotoUnreliable=true yap. " +
                    "Pişirme yağları, soslar ve gizli malzemelerin tahmini etkileyebileceğini transparencyNote içinde belirt."
            )
        }

        var usedModel = PRIMARY_MODEL
        val rawJson = try {
            withTimeout(PRIMARY_TIMEOUT_MS) { streamResponse(primaryModel, promptContent) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary vision model timed out; retrying fallback", e)
            usedModel = FALLBACK_MODEL
            withTimeout(FALLBACK_TIMEOUT_MS) { streamResponse(fallbackModel, promptContent) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary vision model transient error; retrying fallback", e)
            usedModel = FALLBACK_MODEL
            withTimeout(FALLBACK_TIMEOUT_MS) { streamResponse(fallbackModel, promptContent) }
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("Yemek analizi yanıtı boş döndü. Lütfen tekrar deneyin.")
        }

        return parseAnalysisJson(rawJson, usedModel)
    }

    private suspend fun streamResponse(
        model: GenerativeModel,
        promptContent: com.google.firebase.ai.type.Content
    ): String {
        val sb = StringBuilder()
        model.generateContentStream(promptContent).collect { chunk ->
            chunk.text?.let { sb.append(it) }
        }
        return sb.toString()
    }

    private fun parseAnalysisJson(rawJson: String, usedModel: String): AiMealAnalysisDraft {
        val json = JSONObject(rawJson)
        val isUnreliable = json.optBoolean("isPhotoUnreliable", false)
        val unreliableReason = json.optString("unreliableReason", "").trim()
        val overallConf = AiConfidenceLevel.fromKey(json.optString("overallConfidence", "MEDIUM"))
        val defaultTransparency =
            "Bu değerler fotoğrafa dayalı AI tahminidir; kesin kalori ölçümü değildir. Pişirme yağları, soslar ve gizli malzemeler gerçek değerleri önemli ölçüde değiştirebilir."
        val transparency = json.optString("transparencyNote", "").trim().ifBlank { defaultTransparency }

        val itemsArr = json.optJSONArray("items") ?: JSONArray()
        val parsedItems = mutableListOf<AiMealFoodItem>()
        if (!isUnreliable) {
            for (i in 0 until minOf(itemsArr.length(), 20)) {
                val obj = itemsArr.optJSONObject(i) ?: continue
                val name = obj.optString("name", "").trim().ifBlank { continue }
                val reliable = obj.optBoolean("isReliable", true)
                parsedItems.add(
                    AiMealFoodItem(
                        id = "ai_${UUID.randomUUID().toString().replace("-", "").take(10)}",
                        name = name.take(120),
                        estimatedGrams = if (reliable) obj.optDouble("estimatedGrams", 100.0).coerceIn(1.0, 5000.0) else 0.0,
                        kcal = if (reliable) obj.optDouble("kcal", 0.0).coerceIn(0.0, 10000.0) else 0.0,
                        proteinG = if (reliable) obj.optDouble("proteinG", 0.0).coerceIn(0.0, 1000.0) else 0.0,
                        carbsG = if (reliable) obj.optDouble("carbsG", 0.0).coerceIn(0.0, 1500.0) else 0.0,
                        fatG = if (reliable) obj.optDouble("fatG", 0.0).coerceIn(0.0, 1000.0) else 0.0,
                        fiberG = if (reliable) obj.optDouble("fiberG", 0.0).coerceIn(0.0, 500.0) else 0.0,
                        confidence = if (reliable) AiConfidenceLevel.fromKey(obj.optString("confidence", "MEDIUM")) else AiConfidenceLevel.LOW,
                        needsPortionConfirm = obj.optBoolean("needsPortionConfirm", true),
                        notes = obj.optString("notes", "").trim().take(240),
                        isReliable = reliable
                    )
                )
            }
        }

        val finalUnreliable = isUnreliable || parsedItems.isEmpty()
        return AiMealAnalysisDraft(
            mealTitle = json.optString("mealTitle", "Analiz Edilen Öğün").trim().ifBlank { "Analiz Edilen Öğün" }.take(100),
            summaryNote = json.optString("summaryNote", "").trim().take(400),
            transparencyNote = transparency.take(500),
            overallConfidence = if (finalUnreliable) AiConfidenceLevel.LOW else overallConf,
            items = parsedItems,
            unreliableReason = if (finalUnreliable) {
                unreliableReason.ifBlank {
                    "Görselden güvenilir bir yemek/besin tespiti yapılamadı. Daha aydınlık ve yakın bir fotoğraf çekin veya besinleri manuel ekleyin."
                }
            } else "",
            isPhotoUnreliable = finalUnreliable,
            sourceModel = usedModel
        )
    }
}
