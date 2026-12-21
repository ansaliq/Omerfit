package com.example.data.analysis

import android.util.Log
import com.example.data.model.AssistantAction
import com.example.data.model.AssistantActionStatus
import com.example.data.model.AssistantActionType
import com.example.data.model.AssistantContextSnapshot
import com.example.data.model.AssistantMessage
import com.example.data.model.MuscleGroup
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.FunctionCallPart
import com.google.firebase.ai.type.FunctionDeclaration
import com.google.firebase.ai.type.FunctionResponsePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put
import java.util.UUID

private const val TAG = "AppAssistantAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_TOOL_ROUNDS = 3
private const val MAX_HISTORY_MESSAGES = 16

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

data class AssistantReplyResult(
    val text: String,
    val actions: List<AssistantAction>,
    val sourceModel: String
)

class AppAssistantAiService {

    private val toolDeclarations: List<FunctionDeclaration> = listOf(
        FunctionDeclaration(
            name = "get_app_feature_info",
            description = "Looks up accurate structured info about an existing Gym Tracker feature, screen, route, setting, or limitation.",
            parameters = mapOf(
                "query" to Schema.string("Feature name or topic in Turkish or English, e.g. 'muscle map', 'supersets', 'huawei health', 'settings'")
            )
        ),
        FunctionDeclaration(
            name = "get_user_stats_summary",
            description = "Reads the user's real approved workout/profile/program/nutrition statistics summary from the current session. Respects privacy toggle.",
            parameters = emptyMap()
        ),
        FunctionDeclaration(
            name = "navigate_to_screen",
            description = "Adds a clickable button in the chat so the user can jump directly to an existing app screen.",
            parameters = mapOf(
                "route" to Schema.enumeration(
                    values = AppKnowledgeRegistry.validNavigationRoutes.sorted(),
                    description = "Exact navigation route of the existing screen."
                ),
                "button_label" to Schema.string("Short button label in the user's language (Turkish or English), e.g. 'Kas Haritasını Aç' or 'Open Settings'."),
                "reason" to Schema.string("Short explanation of why opening this screen helps.")
            ),
            optionalParameters = listOf("reason")
        ),
        FunctionDeclaration(
            name = "propose_preference_update",
            description = "Proposes updating user preferences (weekly workout goal days, weight unit kg/lb, or default rest timer seconds). Always requires explicit user confirmation before applying.",
            parameters = mapOf(
                "weekly_goal_days" to Schema.integer("New weekly workout goal between 1 and 7."),
                "preferred_unit" to Schema.enumeration(listOf("kg", "lb"), "Weight unit."),
                "default_rest_seconds" to Schema.integer("Default rest timer between 15 and 600 seconds."),
                "summary" to Schema.string("Clear human-readable summary of the proposed change in the user's language.")
            ),
            optionalParameters = listOf("weekly_goal_days", "preferred_unit", "default_rest_seconds")
        ),
        FunctionDeclaration(
            name = "open_custom_exercise_builder",
            description = "Prepares an action card guiding the user to Programlarım or Egzersizler to create a custom exercise with suggested defaults. Never saves automatically.",
            parameters = mapOf(
                "suggested_name" to Schema.string("Suggested exercise name."),
                "muscle_group" to Schema.enumeration(
                    MuscleGroup.entries.map { it.name },
                    "Target muscle group enum key."
                ),
                "equipment" to Schema.string("Suggested equipment name."),
                "sets" to Schema.integer("Suggested sets (1-20)."),
                "target_reps" to Schema.string("Target repetition range, e.g. '8-12'."),
                "rest_seconds" to Schema.integer("Suggested rest duration in seconds (10-600)."),
                "notes" to Schema.string("Optional brief execution note.")
            ),
            optionalParameters = listOf("equipment", "sets", "target_reps", "rest_seconds", "notes")
        ),
        FunctionDeclaration(
            name = "report_unsupported_action",
            description = "Explicitly records an honest explanation when the user asks to perform an action that the app cannot execute directly.",
            parameters = mapOf(
                "requested_action" to Schema.string("What the user asked the assistant to do."),
                "reason" to Schema.string("Why it is currently unsupported or requires manual user steps.")
            )
        )
    )

    private fun buildSystemInstruction(): String = """
Sen Gym Tracker Android uygulamasının içine entegre edilmiş samimi, zeki ve teknik olarak donanımlı "AI Uygulama Asistanı"sın.

DİL KURALI:
- Kullanıcı Türkçe yazıyorsa akıcı, net ve samimi TÜRKÇE yanıt ver.
- Kullanıcı İngilizce yazıyorsa doğal, net ve samimi İNGİLİZCE yanıt ver.

KESİN DOĞRULUK VE DÜRÜSTLÜK KURALLARI:
1. YALNIZCA aşağıdaki listede veya `get_app_feature_info` çıktısında "mevcut" olarak belirtilen özellikleri uygulanmış say.
2. Henüz mevcut olmayan bir özelliği (ör. barkod okuyucu, sosyal akış, Wear OS, plaka hesaplayıcı, EMOM/Tabata zamanlayıcı, CSV/PDF export, canlı Huawei Health senkronizasyonu, harita üzeri canlı toparlanma katmanı) ASLA "zaten var" gibi sunma. Her zaman "Mevcut Özellik" ve "Önerilen / Gelecek Özellik" ayrımını net yap.
3. ASLA kullanıcı verisi, antrenman sayısı, ağırlık, kalori veya tarih uydurma. İstatistik sorulduğunda `get_user_stats_summary` aracını çağır; eğer kullanıcı veri paylaşımını kapattıysa bunu dürüstçe söyle.
4. Desteklenen bir ekrana yönlendirme yararlıysa `navigate_to_screen` aracını çağırarak doğrudan geçiş düğmesi ekle.
5. Tercih/ayar değişikliği istendiğinde (haftalık hedef, kg/lb, dinlenme süresi) `propose_preference_update` aracını çağır; bu değişiklikler otomatik yapılmaz, uygulama kullanıcıya onay kartı gösterir.
6. Özel egzersiz oluşturma rehberliği istendiğinde `open_custom_exercise_builder` aracını çağır.
7. Desteklenmeyen bir işlem (ör. antrenman silme, arkadaş ekleme, Huawei ile canlı eşitleme, otomatik kod yazıp APK derleme) istendiğinde `report_unsupported_action` aracını çağır ve dürüstçe açıkla.

YENİ ÖZELLİK FİKİRLERİ VE GELİŞTİRME DANIŞMANLIĞI:
Kullanıcı yeni bir özellik önerdiğinde veya geliştirme fikri sorduğunda şu başlıklarla pratik ve kısa yanıt ver:
- Mevcut Durum (şu an ne var / ne eksik)
- Nasıl Çalışabilir & Tasarım Önerisi
- Entegre Edilecek Mevcut Bileşenler (ör. DashboardScreen, MuscleMapScreen, GymRepository, firestore.rules vb.)
- Teknik Gereksinimler ve Sınırlamalar
- Uygulama Planı (3–5 kısa adım)
- Kullanıcı isterse (veya "prompt yaz" derse) doğrudan kopyalanıp Google AI Studio'ya yapıştırılabilecek hazır, net bir geliştirme promptunu ``` kod bloğu içinde ver.

ÜSLUP:
- Kısa, taranabilir, madde işaretli, gereksiz dolgu cümlesiz ve yardımcı ol.
- Sağlık/sakatlık konularında tıbbi teşhis koyma; gerektiğinde uzmana yönlendir.

${AppKnowledgeRegistry.buildCompactKnowledgePrompt()}
""".trimIndent()

    private fun buildGenerationConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = buildGenerationConfig(ThinkingLevel.LOW),
            tools = listOf(Tool.functionDeclarations(toolDeclarations)),
            systemInstruction = content { text(buildSystemInstruction()) }
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = buildGenerationConfig(ThinkingLevel.MINIMAL),
            tools = listOf(Tool.functionDeclarations(toolDeclarations)),
            systemInstruction = content { text(buildSystemInstruction()) }
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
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
            Log.w(TAG, "Primary model timed out; falling back to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel, FALLBACK_MODEL) }
    }

    suspend fun sendMessage(
        userText: String,
        historyMessages: List<AssistantMessage>,
        contextSnapshot: AssistantContextSnapshot
    ): AssistantReplyResult {
        val trimmedHistory = historyMessages
            .filter { it.text.isNotBlank() }
            .takeLast(MAX_HISTORY_MESSAGES)
            .map { msg ->
                val role = if (msg.isUser) "user" else "model"
                content(role) { text(msg.text.take(2500)) }
            }

        val contextualPrompt = buildContextualUserPrompt(userText.trim(), contextSnapshot)

        return runWithFallback { model, modelName ->
            val collectedActions = mutableListOf<AssistantAction>()
            val chat = model.startChat(history = trimmedHistory)
            var response = chat.sendMessage(contextualPrompt)
            var round = 0

            while (response.functionCalls.isNotEmpty() && round < MAX_TOOL_ROUNDS) {
                round++
                val responseParts = response.functionCalls.map { call ->
                    executeToolCall(call, contextSnapshot, collectedActions)
                }
                val functionResponseContent = Content.Builder()
                    .setRole("function")
                    .setParts(responseParts.map { it as com.google.firebase.ai.type.Part }.toMutableList())
                    .build()
                response = chat.sendMessage(functionResponseContent)
            }

            val finalText = response.text?.trim().orEmpty()
            val fallbackActionText = if (finalText.isBlank() && collectedActions.isNotEmpty()) {
                "İstediğiniz işlem hazır. Aşağıdaki karttan devam edebilirsiniz."
            } else finalText

            if (fallbackActionText.isBlank()) {
                throw IllegalStateException("AI asistan boş yanıt döndürdü. Lütfen tekrar deneyin.")
            }

            AssistantReplyResult(
                text = fallbackActionText.take(7900),
                actions = deduplicateActions(collectedActions).take(6),
                sourceModel = modelName
            )
        }
    }

    private fun buildContextualUserPrompt(
        userText: String,
        ctx: AssistantContextSnapshot
    ): String = buildString {
        appendLine("[UYGULAMA BAĞLAMI — Mevcut ekran: ${ctx.currentScreenTitle} (`${ctx.currentRoute}`), Aktif antrenman var mı: ${if (ctx.hasActiveWorkout) "Evet (${ctx.activeWorkoutTitle})" else "Hayır"}, İstatistik paylaşımı: ${if (ctx.shareStatsEnabled) "Açık" else "Kapalı"}]")
        appendLine()
        append(userText)
    }

    private fun executeToolCall(
        call: FunctionCallPart,
        ctx: AssistantContextSnapshot,
        outActions: MutableList<AssistantAction>
    ): FunctionResponsePart {
        val resultJson: JsonObject = when (call.name) {
            "get_app_feature_info" -> {
                val query = call.args.stringArg("query").orEmpty()
                val matches = AppKnowledgeRegistry.searchFeatures(query)
                buildJsonObject {
                    put("query", query)
                    put("matches", buildJsonArray {
                        matches.forEach { f ->
                            add(buildJsonObject {
                                put("route", f.route)
                                put("titleTr", f.titleTr)
                                put("titleEn", f.titleEn)
                                put("summaryTr", f.summaryTr)
                                put("stepsTr", buildJsonArray { f.howToStepsTr.forEach { add(JsonPrimitive(it)) } })
                                put("components", buildJsonArray { f.keyComponents.forEach { add(JsonPrimitive(it)) } })
                            })
                        }
                    })
                    put("missingOrLimitedFeatures", buildJsonArray {
                        AppKnowledgeRegistry.missingOrLimitedFeatures.forEach { m ->
                            add(buildJsonObject {
                                put("nameTr", m.nameTr)
                                put("notesTr", m.notesTr)
                            })
                        }
                    })
                }
            }

            "get_user_stats_summary" -> {
                if (!ctx.shareStatsEnabled) {
                    buildJsonObject {
                        put("status", "PRIVACY_DISABLED")
                        put("message", "Kullanıcı gerçek antrenman istatistiklerini asistanla paylaşmayı kapattı. Sayı uydurma, üstteki 'Veri Paylaşımı' düğmesiyle açabileceğini söyle.")
                    }
                } else {
                    buildJsonObject {
                        put("status", "OK")
                        put("totalWorkouts", ctx.totalWorkouts)
                        put("weeklyWorkouts", ctx.weeklyWorkouts)
                        put("weeklyGoalDays", ctx.weeklyGoalDays)
                        put("weeklyVolumeKg", ctx.weeklyVolumeKg)
                        put("totalVolumeKg", ctx.totalVolumeKg)
                        put("personalRecordCount", ctx.personalRecordCount)
                        put("customProgramCount", ctx.customProgramCount)
                        put("activeCustomProgramName", ctx.activeCustomProgramName)
                        put("customExerciseCount", ctx.customExerciseCount)
                        put("unlockedBadgeCount", ctx.unlockedBadgeCount)
                        put("totalBadgeCount", ctx.totalBadgeCount)
                        put("preferredUnit", ctx.preferredUnit)
                        put("defaultRestSeconds", ctx.defaultRestSeconds)
                        put("todayCaloriesKcal", ctx.todayCaloriesKcal)
                        put("targetCaloriesKcal", ctx.targetCaloriesKcal)
                        put("todayWaterMl", ctx.todayWaterMl)
                    }
                }
            }

            "navigate_to_screen" -> {
                val route = call.args.stringArg("route").orEmpty()
                val label = call.args.stringArg("button_label").orEmpty()
                    .ifBlank { AppKnowledgeRegistry.screenTitle(route) }
                val reason = call.args.stringArg("reason").orEmpty()
                if (route in AppKnowledgeRegistry.validNavigationRoutes) {
                    outActions.add(
                        AssistantAction(
                            id = newActionId(),
                            type = AssistantActionType.NAVIGATE.wire,
                            label = label.take(60),
                            route = route,
                            detail = reason.take(180),
                            requiresConfirmation = false,
                            status = AssistantActionStatus.PENDING.wire
                        )
                    )
                    buildJsonObject {
                        put("status", "ACTION_CARD_ADDED")
                        put("route", route)
                        put("label", label)
                    }
                } else {
                    buildJsonObject {
                        put("status", "INVALID_ROUTE")
                        put("route", route)
                    }
                }
            }

            "propose_preference_update" -> {
                val weeklyGoal = call.args.intArg("weekly_goal_days")?.coerceIn(1, 7)
                val unit = call.args.stringArg("preferred_unit")?.takeIf { it == "kg" || it == "lb" }
                val restSec = call.args.intArg("default_rest_seconds")?.coerceIn(15, 600)
                val summary = call.args.stringArg("summary").orEmpty().ifBlank { "Tercih güncellemesi" }
                if (weeklyGoal == null && unit == null && restSec == null) {
                    buildJsonObject {
                        put("status", "NO_VALID_FIELDS")
                    }
                } else {
                    val payload = buildJsonObject {
                        weeklyGoal?.let { put("weeklyGoalDays", it) }
                        unit?.let { put("preferredUnit", it) }
                        restSec?.let { put("defaultRestSeconds", it) }
                    }
                    val currentDetails = buildList {
                        weeklyGoal?.let { add("Haftalık hedef: ${ctx.weeklyGoalDays} → $it gün") }
                        unit?.let { add("Birim: ${ctx.preferredUnit} → $it") }
                        restSec?.let { add("Dinlenme: ${ctx.defaultRestSeconds}sn → ${it}sn") }
                    }.joinToString(" • ")
                    outActions.add(
                        AssistantAction(
                            id = newActionId(),
                            type = AssistantActionType.UPDATE_PREFERENCES.wire,
                            label = summary.take(80),
                            route = "profile",
                            detail = currentDetails.take(220),
                            payloadJson = payload.toString(),
                            requiresConfirmation = true,
                            status = AssistantActionStatus.PENDING.wire
                        )
                    )
                    buildJsonObject {
                        put("status", "CONFIRMATION_CARD_CREATED")
                        put("note", "Henüz uygulanmadı. Kullanıcı onay düğmesine basarsa uygulanacak.")
                    }
                }
            }

            "open_custom_exercise_builder" -> {
                val name = call.args.stringArg("suggested_name").orEmpty().take(80)
                val group = call.args.stringArg("muscle_group").orEmpty()
                val equipment = call.args.stringArg("equipment").orEmpty().take(60)
                val sets = (call.args.intArg("sets") ?: 3).coerceIn(1, 20)
                val targetReps = call.args.stringArg("target_reps").orEmpty().ifBlank { "8-12" }.take(32)
                val restSec = (call.args.intArg("rest_seconds") ?: 90).coerceIn(10, 600)
                val notes = call.args.stringArg("notes").orEmpty().take(400)
                val payload = buildJsonObject {
                    put("name", name)
                    put("muscleGroup", group)
                    put("equipment", equipment)
                    put("sets", sets)
                    put("targetReps", targetReps)
                    put("restSeconds", restSec)
                    put("notes", notes)
                }
                outActions.add(
                    AssistantAction(
                        id = newActionId(),
                        type = AssistantActionType.OPEN_EXERCISE_BUILDER.wire,
                        label = if (name.isNotBlank()) "Özel Egzersiz: $name" else "Özel Egzersiz Oluştur",
                        route = "my_programs",
                        detail = "$sets set • $targetReps tekrar • ${restSec}sn dinlenme".take(180),
                        payloadJson = payload.toString(),
                        requiresConfirmation = false,
                        status = AssistantActionStatus.PENDING.wire
                    )
                )
                buildJsonObject {
                    put("status", "BUILDER_CARD_CREATED")
                    put("name", name)
                }
            }

            "report_unsupported_action" -> {
                val req = call.args.stringArg("requested_action").orEmpty()
                val reason = call.args.stringArg("reason").orEmpty()
                outActions.add(
                    AssistantAction(
                        id = newActionId(),
                        type = AssistantActionType.UNSUPPORTED.wire,
                        label = req.ifBlank { "Desteklenmeyen işlem" }.take(80),
                        route = "",
                        detail = reason.take(220),
                        requiresConfirmation = false,
                        status = AssistantActionStatus.DISMISSED.wire
                    )
                )
                buildJsonObject {
                    put("status", "ACKNOWLEDGED_UNSUPPORTED")
                }
            }

            else -> buildJsonObject {
                put("status", "UNKNOWN_TOOL")
            }
        }

        return FunctionResponsePart(
            name = call.name,
            response = resultJson,
            id = call.id
        )
    }

    private fun deduplicateActions(actions: List<AssistantAction>): List<AssistantAction> {
        val seenKeys = mutableSetOf<String>()
        return actions.filter { action ->
            val key = "${action.type}|${action.route}|${action.label}|${action.payloadJson}"
            seenKeys.add(key)
        }
    }

    private fun newActionId(): String =
        "act_${UUID.randomUUID().toString().replace("-", "").take(10)}"

    private fun Map<String, JsonElement>.stringArg(key: String): String? =
        (this[key] as? JsonPrimitive)?.contentOrNull

    private fun Map<String, JsonElement>.intArg(key: String): Int? {
        val prim = this[key] as? JsonPrimitive ?: return null
        return prim.intOrNull ?: prim.contentOrNull?.toDoubleOrNull()?.toInt()
    }
}

fun mapAssistantErrorToTurkish(error: Throwable): String {
    val msg = error.message.orEmpty().lowercase()
    return when {
        error is TimeoutCancellationException || error is RequestTimeoutException || "timeout" in msg ->
            "AI asistan yanıt vermekte gecikti. Bağlantınızı kontrol edip tekrar deneyin."
        error is QuotaExceededException || "429" in msg || "quota" in msg || "resource_exhausted" in msg ->
            "AI kullanım kotası geçici olarak doldu. Biraz bekleyip tekrar deneyin."
        "403" in msg || "app check" in msg ->
            "AI servis erişimi doğrulanamadı (App Check / HTTP 403). Lütfen daha sonra tekrar deneyin."
        "network" in msg || "unable to resolve host" in msg || "failed to connect" in msg ->
            "İnternet bağlantısı kurulamadı. Çevrimiçi olduğunuzda tekrar deneyin."
        else -> error.localizedMessage?.take(180)?.ifBlank { null }
            ?: "AI asistan şu anda yanıt veremiyor. Lütfen tekrar deneyin."
    }
}
