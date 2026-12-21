package com.example.data.analysis

import android.util.Log
import com.example.data.model.ExerciseCatalogItem
import com.example.data.model.GymEquipment
import com.example.data.model.MuscleGroup
import com.example.data.model.ProgramDay
import com.example.data.model.ProgramExercise
import com.example.data.model.ProgramStatus
import com.example.data.model.SmartProgram
import com.example.data.model.TrainingExperience
import com.example.data.model.TrainingGoal
import com.example.data.model.UserProfile
import com.example.data.model.WeekDaysTr
import com.example.data.model.WorkoutSession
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

private const val TAG = "SmartProgramAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PROGRAM_PRIMARY_TIMEOUT_MS = 40_000L
private const val PROGRAM_FALLBACK_TIMEOUT_MS = 50_000L
private const val COACH_PRIMARY_TIMEOUT_MS = 25_000L
private const val COACH_FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

private const val PROGRAM_SYSTEM_INSTRUCTION = """
Sen Gym Tracker içinde çalışan uzman bir Türkçe kuvvet ve kondisyon antrenörüsün.

KESİN KURALLAR:
1. Yalnızca doğal, profesyonel ve güvenli TÜRKÇE yaz.
2. Programı kullanıcının yaşı, boyu, kilosu, deneyim seviyesi, haftalık müsait günü, seans süresi, hedefleri, ekipmanı ve sakatlık/kısıt notlarına göre özelleştir.
3. ASLA geçmiş antrenman verisi veya başlangıç ağırlığı uydurma. `tarihsel_agirlik_ozeti` içinde gerçekten kayıt yoksa `suggestedWeightKg` değerini `0` olarak döndür.
4. Kullanıcının belirttiği sakatlık/hareket kısıtlarına aykırı veya aşırı riskli egzersiz önerme; her egzersiz için güvenli alternatifler ekle.
5. `days` dizisi her zaman 7 gün (`dayIndex` 0=Pazartesi .. 6=Pazar) içermelidir. Haftalık antrenman günü sayısı kadar antrenman günü, kalanları dinlenme günü (`isRestDay: true`, `exercises: []`) olarak planla ve kas grupları arasında yeterli toparlanma bırak.
6. Mümkün oldukça `egzersiz_katalogu` listesindeki gerçek egzersiz adlarını ve `exerciseId` değerlerini kullan.
7. Ağırlık artışı önerilerini kademeli ve güvenli tut (%2.5–5 veya +1–2 tekrar); aşırı yük önerme.
"""

private const val COACH_QA_SYSTEM_INSTRUCTION = """
Sen Gym Tracker'ın Akıllı Program Koçusun. Kullanıcının oluşturulan programı ve gerçek antrenman geçmişi hakkındaki sorularını TÜRKÇE yanıtlarsın.

KESİN KURALLAR:
1. Yalnızca verilen JSON verisine dayan; ASLA antrenman kaydı, kilo, tekrar, tarih veya rekor uydurma.
2. Veri yetersizse bunu açıkça söyle.
3. Egzersizlerin neden seçildiğini, progresyon mantığını ve toparlanma süresini net ve anlaşılır şekilde açıkla.
4. Güvensiz veya aşırı yüklenmeli tavsiyeler verme. Sakatlık/ağrı durumunda uzman görüşü öner.
5. Yanıtlarını kısa, düzenli ve uygulanabilir tut (en fazla 3–5 kısa paragraf veya madde).
"""

data class ProgramGenerationInput(
    val userId: String,
    val programNameHint: String,
    val profile: UserProfile,
    val age: Int?,
    val heightCm: Double?,
    val weightKg: Double?,
    val experience: TrainingExperience,
    val daysPerWeek: Int,
    val sessionDurationMinutes: Int,
    val goals: List<TrainingGoal>,
    val equipment: List<GymEquipment>,
    val injuriesNotes: String,
    val preferredUnit: String
)

class SmartProgramAiService {

    private val exerciseSchema = Schema.obj(
        properties = mapOf(
            "exerciseId" to Schema.string(description = "Eşleşen katalog ID'si; yoksa boş string"),
            "exerciseName" to Schema.string(description = "Egzersiz adı"),
            "muscleGroup" to Schema.string(description = "CHEST, BACK, SHOULDERS, BICEPS, TRICEPS, LEGS veya ABS"),
            "sets" to Schema.integer(description = "Set sayısı (2–6)"),
            "repRange" to Schema.string(description = "Tekrar aralığı, örn: 8-12"),
            "restSeconds" to Schema.integer(description = "Set arası dinlenme saniyesi (45–240)"),
            "suggestedWeightKg" to Schema.double(description = "Geçmiş veri varsa güvenli başlangıç kg, yoksa 0"),
            "rationale" to Schema.string(description = "Bu egzersizin neden seçildiğini açıklayan kısa Türkçe cümle"),
            "alternatives" to Schema.array(items = Schema.string(), description = "2–3 güvenli alternatif egzersiz")
        ),
        optionalProperties = listOf("exerciseId", "suggestedWeightKg", "rationale", "alternatives")
    )

    private val daySchema = Schema.obj(
        properties = mapOf(
            "dayIndex" to Schema.integer(description = "0=Pzt, 1=Sal, 2=Çar, 3=Per, 4=Cum, 5=Cmt, 6=Paz"),
            "title" to Schema.string(description = "Örn: Üst Vücut (İtiş), Dinlenme Günü"),
            "isRestDay" to Schema.boolean(description = "Dinlenme günü mü?"),
            "muscleGroups" to Schema.array(items = Schema.string(), description = "CHEST, BACK, SHOULDERS, BICEPS, TRICEPS, LEGS, ABS"),
            "estimatedMinutes" to Schema.integer(description = "Tahmini süre dakika"),
            "exercises" to Schema.array(items = exerciseSchema)
        )
    )

    private val programSchema = Schema.obj(
        properties = mapOf(
            "name" to Schema.string(description = "Kısa ve motive edici Türkçe program adı"),
            "goalSummary" to Schema.string(description = "Program hedefinin 1–2 cümlelik Türkçe özeti"),
            "coachNotes" to Schema.string(description = "Kişiselleştirme gerekçesi ve genel koç notu"),
            "recoveryNotes" to Schema.string(description = "Dinlenme, uyku ve seans arası toparlanma notu"),
            "progressionGuidance" to Schema.string(description = "Güvenli kademeli ilerleme rehberi"),
            "days" to Schema.array(items = daySchema, description = "Her zaman 7 gün (0..6)")
        )
    )

    private val primaryProgramModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = programSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            systemInstruction = content { text(PROGRAM_SYSTEM_INSTRUCTION) }
        )
    }

    private val fallbackProgramModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = programSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
            systemInstruction = content { text(PROGRAM_SYSTEM_INSTRUCTION) }
        )
    }

    private val primaryCoachModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                maxOutputTokens = 1500
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            systemInstruction = content { text(COACH_QA_SYSTEM_INSTRUCTION) }
        )
    }

    private val fallbackCoachModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                maxOutputTokens = 1500
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
            systemInstruction = content { text(COACH_QA_SYSTEM_INSTRUCTION) }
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

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        primaryTimeoutMs: Long,
        fallbackTimeoutMs: Long,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(primaryTimeoutMs) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; retrying with fallback", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; retrying with fallback", e)
        }
        return withTimeout(fallbackTimeoutMs) { block(fallback) }
    }

    suspend fun generateProgram(
        input: ProgramGenerationInput,
        completedWorkouts: List<WorkoutSession>,
        analyticsSnapshot: WorkoutAnalyticsSnapshot,
        catalog: List<ExerciseCatalogItem>
    ): SmartProgram {
        val contextJson = buildGenerationContextJson(input, completedWorkouts, analyticsSnapshot, catalog)
        val prompt = """
            Aşağıdaki kullanıcı profili ve gerçek Firestore antrenman geçmişine göre 7 günlük (0=Pzt .. 6=Paz) kişiselleştirilmiş Türkçe haftalık antrenman programı oluştur.
            ${if (input.programNameHint.isNotBlank()) "Kullanıcının tercih ettiği ad: ${input.programNameHint}" else ""}

            VERİ:
            $contextJson
        """.trimIndent()

        val rawJson = runWithFallback(
            primary = primaryProgramModel,
            fallback = fallbackProgramModel,
            primaryTimeoutMs = PROGRAM_PRIMARY_TIMEOUT_MS,
            fallbackTimeoutMs = PROGRAM_FALLBACK_TIMEOUT_MS
        ) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                chunk.text?.let { sb.append(it) }
            }
            sb.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("Program oluşturulamadı, boş yanıt alındı. Lütfen tekrar deneyin.")
        }

        return parseProgramJson(rawJson, input, catalog, completedWorkouts)
    }

    suspend fun askCoach(
        question: String,
        program: SmartProgram,
        completedWorkouts: List<WorkoutSession>,
        analyticsSnapshot: WorkoutAnalyticsSnapshot,
        preferredUnit: String
    ): String {
        val payload = JSONObject().apply {
            put("kullanici_sorusu", question.trim().take(600))
            put("program", JSONObject().apply {
                put("ad", program.name)
                put("hedef", program.goalSummary)
                put("seviye", program.experienceLevel)
                put("haftalik_gun", program.daysPerWeek)
                put("seans_dk", program.sessionDurationMinutes)
                put("durum", program.status)
                put("koç_notu", program.coachNotes)
                put("toparlanma_notu", program.recoveryNotes)
                put("gunler", JSONArray().apply {
                    program.days.sortedBy { it.dayIndex }.forEach { d ->
                        put(JSONObject().apply {
                            put("gun", WeekDaysTr.fullName(d.dayIndex.toInt()))
                            put("baslik", d.title)
                            put("dinlenme_mi", d.isRestDay)
                            put("tamamlandi", d.completed)
                            if (!d.isRestDay) {
                                put("egzersizler", JSONArray().apply {
                                    d.exercises.forEach { e ->
                                        put(JSONObject().apply {
                                            put("ad", e.exerciseName)
                                            put("set", e.sets)
                                            put("tekrar", e.repRange)
                                            put("dinlenme_sn", e.restSeconds)
                                            e.suggestedWeightKg?.let { put("onerilen_kg", it) }
                                            if (e.rationale.isNotBlank()) put("gerekce", e.rationale)
                                        })
                                    }
                                })
                            }
                        })
                    }
                })
            })
            put("gercek_gecmis_ozeti", JSONObject().apply {
                put("toplam_tamamlanan_seans", analyticsSnapshot.totalCompletedWorkouts)
                put("son_7_gun_seans", analyticsSnapshot.workoutsLast7Days)
                analyticsSnapshot.avgRestDaysBetweenWorkouts?.let { put("ort_dinlenme_gun", it) }
                analyticsSnapshot.hoursSinceLastWorkout?.let { put("son_seans_saat_once", it) }
                put("birim", preferredUnit)
                put("gecmis_kayit_sayisi", completedWorkouts.size)
            })
        }

        val prompt = """
            Kullanıcı aktif programı hakkında soru soruyor. Yalnızca aşağıdaki gerçek JSON verilerine dayanarak Türkçe yanıt ver.

            VERİ:
            $payload
        """.trimIndent()

        val text = runWithFallback(
            primary = primaryCoachModel,
            fallback = fallbackCoachModel,
            primaryTimeoutMs = COACH_PRIMARY_TIMEOUT_MS,
            fallbackTimeoutMs = COACH_FALLBACK_TIMEOUT_MS
        ) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                chunk.text?.let { sb.append(it) }
            }
            sb.toString().trim()
        }

        return text.ifBlank { throw IllegalStateException("AI koçtan yanıt alınamadı. Lütfen tekrar deneyin.") }
    }

    private fun buildGenerationContextJson(
        input: ProgramGenerationInput,
        completedWorkouts: List<WorkoutSession>,
        snapshot: WorkoutAnalyticsSnapshot,
        catalog: List<ExerciseCatalogItem>
    ): String {
        val root = JSONObject()
        root.put("kullanici_profili", JSONObject().apply {
            input.age?.let { put("yas", it) }
            input.heightCm?.let { put("boy_cm", it) }
            input.weightKg?.let { put("kilo_kg", it) }
            put("deneyim", "${input.experience.key} (${input.experience.labelTr})")
            put("haftalik_musait_gun", input.daysPerWeek)
            put("seans_suresi_dk", input.sessionDurationMinutes)
            put("hedefler", JSONArray(input.goals.map { "${it.key} (${it.labelTr})" }))
            put("ekipman", JSONArray(input.equipment.map { "${it.key} (${it.labelTr})" }))
            put("sakatlik_kisitlar", input.injuriesNotes.ifBlank { "Belirtilmedi" })
        })

        // Real historical weights (never fabricated)
        val latestWeightsById = mutableMapOf<String, Double>()
        val latestWeightsByName = mutableMapOf<String, Double>()
        completedWorkouts.sortedBy { (it.completedAt ?: it.createdAt)?.toDate()?.time ?: 0L }.forEach { w ->
            w.exercises.forEach { ex ->
                val maxW = ex.sets.filter { it.completed && it.weightKg > 0.0 }.maxOfOrNull { it.weightKg }
                if (maxW != null) {
                    if (ex.exerciseId.isNotBlank()) latestWeightsById[ex.exerciseId] = maxW
                    if (ex.exerciseName.isNotBlank()) latestWeightsByName[ex.exerciseName.lowercase()] = maxW
                }
            }
        }

        val histArray = JSONArray()
        snapshot.exerciseComparisons.take(18).forEach { ex ->
            histArray.put(JSONObject().apply {
                put("exerciseId", ex.exerciseId)
                put("ad", ex.exerciseName)
                put("son_maks_kg", ex.latestMaxWeightKg)
                put("durum", ex.trend.labelTr)
                put("seans_sayisi", ex.sessionCount)
                put("plato_mu", ex.isPlateau)
            })
        }
        root.put("tarihsel_agirlik_ozeti", JSONObject().apply {
            put("toplam_tamamlanan_seans", snapshot.totalCompletedWorkouts)
            put("son_7_gun_seans", snapshot.workoutsLast7Days)
            snapshot.avgRestDaysBetweenWorkouts?.let { put("ort_dinlenme_gun", it) }
            put("egzersizler", histArray)
        })

        val mgArray = JSONArray()
        snapshot.muscleGroupItems.forEach { mg ->
            mgArray.put(JSONObject().apply {
                put("kas", mg.muscleGroup.name)
                put("haftalik_set", mg.weeklySets)
                put("aylik_seans", mg.monthlySessionCount)
                put("ihmal_edildi", mg.isNeglected)
            })
        }
        root.put("kas_grubu_frekansi", mgArray)

        val catalogArr = JSONArray()
        catalog.take(55).forEach { c ->
            catalogArr.put(JSONObject().apply {
                put("exerciseId", c.id)
                put("ad", c.name)
                put("kas", c.muscleGroup.name)
                put("ekipman", c.equipment)
            })
        }
        root.put("egzersiz_katalogu", catalogArr)

        return root.toString()
    }

    private fun parseProgramJson(
        rawJson: String,
        input: ProgramGenerationInput,
        catalog: List<ExerciseCatalogItem>,
        completedWorkouts: List<WorkoutSession>
    ): SmartProgram {
        val json = JSONObject(rawJson)
        val catalogById = catalog.associateBy { it.id.lowercase() }
        val catalogByName = catalog.associateBy { it.name.lowercase() }

        // Real weight lookup to ensure suggestedWeightKg is strictly grounded in history
        val realWeightById = mutableMapOf<String, Double>()
        val realWeightByName = mutableMapOf<String, Double>()
        completedWorkouts.sortedBy { (it.completedAt ?: it.createdAt)?.toDate()?.time ?: 0L }.forEach { w ->
            w.exercises.forEach { ex ->
                val wKg = ex.sets.filter { it.completed && it.weightKg > 0.0 }.maxOfOrNull { it.weightKg }
                if (wKg != null) {
                    if (ex.exerciseId.isNotBlank()) realWeightById[ex.exerciseId.lowercase()] = wKg
                    realWeightByName[ex.exerciseName.lowercase()] = wKg
                }
            }
        }

        val daysArray = json.optJSONArray("days") ?: JSONArray()
        val parsedDaysByIndex = mutableMapOf<Int, ProgramDay>()

        for (i in 0 until daysArray.length()) {
            val d = daysArray.optJSONObject(i) ?: continue
            val dayIdx = d.optInt("dayIndex", i).coerceIn(0, 6)
            val isRest = d.optBoolean("isRestDay", false)
            val exArray = d.optJSONArray("exercises") ?: JSONArray()
            val exercises = mutableListOf<ProgramExercise>()
            if (!isRest) {
                for (j in 0 until minOf(exArray.length(), 14)) {
                    val e = exArray.optJSONObject(j) ?: continue
                    val rawId = e.optString("exerciseId", "").trim()
                    val rawName = e.optString("exerciseName", "").trim().ifBlank { continue }
                    val matched = catalogById[rawId.lowercase()] ?: catalogByName[rawName.lowercase()]
                    val resolvedId = matched?.id ?: rawId
                    val resolvedGroup = matched?.muscleGroup?.name ?: normalizeMuscleGroup(e.optString("muscleGroup"))

                    // Never allow hallucinated starting weights when user has no history for the exercise
                    val historicalMax = realWeightById[resolvedId.lowercase()]
                        ?: realWeightByName[rawName.lowercase()]
                    val aiSuggested = e.optDouble("suggestedWeightKg", 0.0).takeIf { !it.isNaN() && it > 0.0 }
                    val safeWeight = if (historicalMax != null) {
                        aiSuggested?.coerceIn(historicalMax * 0.6, historicalMax * 1.05) ?: historicalMax
                    } else null

                    val alts = mutableListOf<String>()
                    val altArr = e.optJSONArray("alternatives")
                    if (altArr != null) {
                        for (k in 0 until minOf(altArr.length(), 4)) {
                            val alt = altArr.optString(k).trim()
                            if (alt.isNotEmpty() && !alt.equals(rawName, ignoreCase = true)) alts.add(alt.take(100))
                        }
                    }

                    exercises.add(
                        ProgramExercise(
                            id = "pe_${UUID.randomUUID().toString().replace("-", "").take(10)}",
                            exerciseId = resolvedId.take(64),
                            exerciseName = rawName.take(100),
                            muscleGroup = resolvedGroup,
                            sets = e.optLong("sets", 3L).coerceIn(1L, 10L),
                            repRange = e.optString("repRange", "8-12").trim().take(24).ifBlank { "8-12" },
                            restSeconds = e.optLong("restSeconds", 90L).coerceIn(30L, 480L),
                            suggestedWeightKg = safeWeight,
                            rationale = e.optString("rationale", "").trim().take(400),
                            alternatives = alts
                        )
                    )
                }
            }

            val mgList = mutableListOf<String>()
            val mgArr = d.optJSONArray("muscleGroups")
            if (mgArr != null) {
                for (m in 0 until minOf(mgArr.length(), 7)) {
                    mgList.add(normalizeMuscleGroup(mgArr.optString(m)))
                }
            }
            val finalMgs = if (mgList.isNotEmpty()) mgList.distinct()
            else exercises.map { it.muscleGroup }.distinct()

            val effectiveRest = isRest || exercises.isEmpty()
            parsedDaysByIndex[dayIdx] = ProgramDay(
                dayIndex = dayIdx.toLong(),
                title = d.optString("title", if (effectiveRest) "Dinlenme Günü" else "${WeekDaysTr.fullName(dayIdx)} Antrenmanı")
                    .trim().take(100),
                isRestDay = effectiveRest,
                muscleGroups = if (effectiveRest) emptyList() else finalMgs,
                estimatedMinutes = if (effectiveRest) 0L else d.optLong("estimatedMinutes", input.sessionDurationMinutes.toLong()).coerceIn(15L, 180L),
                exercises = if (effectiveRest) emptyList() else exercises
            )
        }

        // Guarantee full 7-day calendar (0..6)
        val allDays = (0..6).map { idx ->
            parsedDaysByIndex[idx] ?: ProgramDay(
                dayIndex = idx.toLong(),
                title = "Dinlenme Günü",
                isRestDay = true
            )
        }

        val scheduledCount = allDays.count { !it.isRestDay && it.exercises.isNotEmpty() }.coerceAtLeast(1)

        return SmartProgram(
            id = "",
            userId = input.userId,
            name = input.programNameHint.trim().ifBlank {
                json.optString("name", "Kişisel Antrenman Programı").trim()
            }.take(120),
            goalSummary = json.optString("goalSummary", "").trim().take(300),
            experienceLevel = input.experience.key,
            daysPerWeek = scheduledCount.toLong(),
            sessionDurationMinutes = input.sessionDurationMinutes.toLong().coerceIn(20L, 180L),
            status = ProgramStatus.ACTIVE.key,
            coachNotes = json.optString("coachNotes", "").trim().take(1500),
            recoveryNotes = json.optString("recoveryNotes", "").trim().take(1000),
            progressionGuidance = json.optString("progressionGuidance", "").trim().take(1000),
            days = allDays
        )
    }

    private fun normalizeMuscleGroup(raw: String?): String {
        val up = raw.orEmpty().trim().uppercase()
        return when {
            up in setOf("CHEST", "GÖĞÜS", "GOGUS") -> MuscleGroup.CHEST.name
            up in setOf("BACK", "SIRT") -> MuscleGroup.BACK.name
            up in setOf("SHOULDERS", "OMUZ", "OMUZLAR") -> MuscleGroup.SHOULDERS.name
            up in setOf("BICEPS", "BİCEPS") -> MuscleGroup.BICEPS.name
            up in setOf("TRICEPS", "TRİCEPS") -> MuscleGroup.TRICEPS.name
            up in setOf("LEGS", "BACAK") -> MuscleGroup.LEGS.name
            up in setOf("ABS", "KARIN", "CORE") -> MuscleGroup.ABS.name
            else -> MuscleGroup.CHEST.name
        }
    }
}
