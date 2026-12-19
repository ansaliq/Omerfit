package com.example.data.model

import com.google.firebase.Timestamp
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.max

object MuscleMappingEngine {

    private val builtInMappings: Map<String, ExerciseMuscleMapping> = mapOf(
        // GÖĞÜS (CHEST)
        "bench_press" to ExerciseMuscleMapping(
            primary = listOf(AnatomicalMuscle.CHEST),
            secondary = listOf(AnatomicalMuscle.FRONT_SHOULDERS, AnatomicalMuscle.TRICEPS)
        ),
        "incline_db_press" to ExerciseMuscleMapping(
            primary = listOf(AnatomicalMuscle.CHEST, AnatomicalMuscle.FRONT_SHOULDERS),
            secondary = listOf(AnatomicalMuscle.TRICEPS)
        ),
        "incline_barbell_press" to ExerciseMuscleMapping(
            primary = listOf(AnatomicalMuscle.CHEST, AnatomicalMuscle.FRONT_SHOULDERS),
            secondary = listOf(AnatomicalMuscle.TRICEPS)
        ),
        "dumbbell_fly" to ExerciseMuscleMapping(
            primary = listOf(AnatomicalMuscle.CHEST),
            secondary = listOf(AnatomicalMuscle.FRONT_SHOULDERS)
        ),
        "cable_crossover" to ExerciseMuscleMapping(
            primary = listOf(AnatomicalMuscle.CHEST),
            secondary = listOf(AnatomicalMuscle.FRONT_SHOULDERS)
        ),
        "chest_dips" to ExerciseMuscleMapping(
            primary = listOf(AnatomicalMuscle.CHEST, AnatomicalMuscle.TRICEPS),
            secondary = listOf(AnatomicalMuscle.FRONT_SHOULDERS)
        ),
        "push_up" to ExerciseMuscleMapping(
            primary = listOf(AnatomicalMuscle.CHEST),
            secondary = listOf(AnatomicalMuscle.FRONT_SHOULDERS, AnatomicalMuscle.TRICEPS, AnatomicalMuscle.ABS)
        ),

        // SIRT (BACK)
        "deadlift" to ExerciseMuscleMapping(
            primary = listOf(AnatomicalMuscle.LOWER_BACK, AnatomicalMuscle.GLUTES, AnatomicalMuscle.HAMSTRINGS),
            secondary = listOf(AnatomicalMuscle.UPPER_BACK, AnatomicalMuscle.LATS, AnatomicalMuscle.FOREARMS)
        ),
        "lat_pulldown" to ExerciseMuscleMapping(
            primary = listOf(AnatomicalMuscle.LATS),
            secondary = listOf(AnatomicalMuscle.BICEPS, AnatomicalMuscle.UPPER_BACK, AnatomicalMuscle.FOREARMS)
        ),
        "barbell_row" to ExerciseMuscleMapping(
            primary = listOf(AnatomicalMuscle.UPPER_BACK, AnatomicalMuscle.LATS),
            secondary = listOf(AnatomicalMuscle.LOWER_BACK, AnatomicalMuscle.REAR_SHOULDERS, AnatomicalMuscle.BICEPS, AnatomicalMuscle.FOREARMS)
        ),
        "seated_cable_row" to ExerciseMuscleMapping(
            primary = listOf(AnatomicalMuscle.UPPER_BACK, AnatomicalMuscle.LATS),
            secondary = listOf(AnatomicalMuscle.REAR_SHOULDERS, AnatomicalMuscle.BICEPS, AnatomicalMuscle.FOREARMS)
        ),
        "pull_up" to ExerciseMuscleMapping(
            primary = listOf(AnatomicalMuscle.LATS),
            secondary = listOf(AnatomicalMuscle.UPPER_BACK, AnatomicalMuscle.BICEPS, AnatomicalMuscle.FOREARMS, AnatomicalMuscle.ABS)
        ),
        "single_arm_db_row" to ExerciseMuscleMapping(
            primary = listOf(AnatomicalMuscle.LATS, AnatomicalMuscle.UPPER_BACK),
            secondary = listOf(AnatomicalMuscle.REAR_SHOULDERS, AnatomicalMuscle.BICEPS, AnatomicalMuscle.FOREARMS)
        ),
        "face_pull" to ExerciseMuscleMapping(
            primary = listOf(AnatomicalMuscle.REAR_SHOULDERS, AnatomicalMuscle.UPPER_BACK),
            secondary = listOf(AnatomicalMuscle.BICEPS)
        ),

        // OMUZ (SHOULDERS)
        "overhead_press" to ExerciseMuscleMapping(
            primary = listOf(AnatomicalMuscle.FRONT_SHOULDERS, AnatomicalMuscle.SIDE_SHOULDERS),
            secondary = listOf(AnatomicalMuscle.TRICEPS, AnatomicalMuscle.UPPER_BACK, AnatomicalMuscle.ABS)
        ),
        "db_shoulder_press" to ExerciseMuscleMapping(
            primary = listOf(AnatomicalMuscle.FRONT_SHOULDERS, AnatomicalMuscle.SIDE_SHOULDERS),
            secondary = listOf(AnatomicalMuscle.TRICEPS)
        ),
        "lateral_raise" to ExerciseMuscleMapping(
            primary = listOf(AnatomicalMuscle.SIDE_SHOULDERS),
            secondary = listOf(AnatomicalMuscle.UPPER_BACK)
        ),
        "cable_lateral_raise" to ExerciseMuscleMapping(
            primary = listOf(AnatomicalMuscle.SIDE_SHOULDERS),
            secondary = listOf(AnatomicalMuscle.UPPER_BACK)
        ),
        "rear_delt_fly" to ExerciseMuscleMapping(
            primary = listOf(AnatomicalMuscle.REAR_SHOULDERS),
            secondary = listOf(AnatomicalMuscle.UPPER_BACK)
        ),
        "arnold_press" to ExerciseMuscleMapping(
            primary = listOf(AnatomicalMuscle.FRONT_SHOULDERS, AnatomicalMuscle.SIDE_SHOULDERS),
            secondary = listOf(AnatomicalMuscle.TRICEPS)
        ),
        "upright_row" to ExerciseMuscleMapping(
            primary = listOf(AnatomicalMuscle.SIDE_SHOULDERS, AnatomicalMuscle.UPPER_BACK),
            secondary = listOf(AnatomicalMuscle.BICEPS, AnatomicalMuscle.FOREARMS)
        ),

        // BİCEPS (BICEPS)
        "barbell_curl" to ExerciseMuscleMapping(
            primary = listOf(AnatomicalMuscle.BICEPS),
            secondary = listOf(AnatomicalMuscle.FOREARMS)
        ),
        "hammer_curl" to ExerciseMuscleMapping(
            primary = listOf(AnatomicalMuscle.BICEPS, AnatomicalMuscle.FOREARMS),
            secondary = emptyList()
        ),
        "incline_db_curl" to ExerciseMuscleMapping(
            primary = listOf(AnatomicalMuscle.BICEPS),
            secondary = listOf(AnatomicalMuscle.FOREARMS)
        ),
        "preacher_curl" to ExerciseMuscleMapping(
            primary = listOf(AnatomicalMuscle.BICEPS),
            secondary = listOf(AnatomicalMuscle.FOREARMS)
        ),
        "cable_biceps_curl" to ExerciseMuscleMapping(
            primary = listOf(AnatomicalMuscle.BICEPS),
            secondary = listOf(AnatomicalMuscle.FOREARMS)
        ),

        // TRİCEPS (TRICEPS)
        "triceps_pushdown" to ExerciseMuscleMapping(
            primary = listOf(AnatomicalMuscle.TRICEPS),
            secondary = listOf(AnatomicalMuscle.FOREARMS)
        ),
        "skull_crusher" to ExerciseMuscleMapping(
            primary = listOf(AnatomicalMuscle.TRICEPS),
            secondary = listOf(AnatomicalMuscle.FOREARMS)
        ),
        "overhead_triceps_ext" to ExerciseMuscleMapping(
            primary = listOf(AnatomicalMuscle.TRICEPS),
            secondary = emptyList()
        ),
        "close_grip_bench" to ExerciseMuscleMapping(
            primary = listOf(AnatomicalMuscle.TRICEPS),
            secondary = listOf(AnatomicalMuscle.CHEST, AnatomicalMuscle.FRONT_SHOULDERS)
        ),
        "triceps_dips" to ExerciseMuscleMapping(
            primary = listOf(AnatomicalMuscle.TRICEPS),
            secondary = listOf(AnatomicalMuscle.CHEST, AnatomicalMuscle.FRONT_SHOULDERS)
        ),

        // BACAK (LEGS)
        "back_squat" to ExerciseMuscleMapping(
            primary = listOf(AnatomicalMuscle.QUADRICEPS, AnatomicalMuscle.GLUTES),
            secondary = listOf(AnatomicalMuscle.HAMSTRINGS, AnatomicalMuscle.LOWER_BACK, AnatomicalMuscle.ABS)
        ),
        "leg_press" to ExerciseMuscleMapping(
            primary = listOf(AnatomicalMuscle.QUADRICEPS, AnatomicalMuscle.GLUTES),
            secondary = listOf(AnatomicalMuscle.HAMSTRINGS)
        ),
        "romanian_deadlift" to ExerciseMuscleMapping(
            primary = listOf(AnatomicalMuscle.HAMSTRINGS, AnatomicalMuscle.GLUTES),
            secondary = listOf(AnatomicalMuscle.LOWER_BACK, AnatomicalMuscle.FOREARMS)
        ),
        "bulgarian_split_squat" to ExerciseMuscleMapping(
            primary = listOf(AnatomicalMuscle.QUADRICEPS, AnatomicalMuscle.GLUTES),
            secondary = listOf(AnatomicalMuscle.HAMSTRINGS, AnatomicalMuscle.CALVES)
        ),
        "leg_extension" to ExerciseMuscleMapping(
            primary = listOf(AnatomicalMuscle.QUADRICEPS),
            secondary = emptyList()
        ),
        "lying_leg_curl" to ExerciseMuscleMapping(
            primary = listOf(AnatomicalMuscle.HAMSTRINGS),
            secondary = listOf(AnatomicalMuscle.CALVES)
        ),
        "standing_calf_raise" to ExerciseMuscleMapping(
            primary = listOf(AnatomicalMuscle.CALVES),
            secondary = emptyList()
        ),

        // KARIN (ABS)
        "hanging_leg_raise" to ExerciseMuscleMapping(
            primary = listOf(AnatomicalMuscle.ABS),
            secondary = listOf(AnatomicalMuscle.FOREARMS)
        ),
        "cable_crunch" to ExerciseMuscleMapping(
            primary = listOf(AnatomicalMuscle.ABS),
            secondary = emptyList()
        ),
        "plank" to ExerciseMuscleMapping(
            primary = listOf(AnatomicalMuscle.ABS),
            secondary = listOf(AnatomicalMuscle.LOWER_BACK, AnatomicalMuscle.FRONT_SHOULDERS)
        ),
        "russian_twist" to ExerciseMuscleMapping(
            primary = listOf(AnatomicalMuscle.ABS),
            secondary = emptyList()
        ),
        "ab_wheel_rollout" to ExerciseMuscleMapping(
            primary = listOf(AnatomicalMuscle.ABS),
            secondary = listOf(AnatomicalMuscle.LOWER_BACK, AnatomicalMuscle.LATS)
        ),
        "bicycle_crunch" to ExerciseMuscleMapping(
            primary = listOf(AnatomicalMuscle.ABS),
            secondary = emptyList()
        )
    )

    fun mapExercise(exercise: LoggedExercise): ExerciseMuscleMapping {
        builtInMappings[exercise.exerciseId]?.let { return it }
        return inferFromNameAndGroup(exercise.exerciseName, MuscleGroup.fromKey(exercise.muscleGroup))
    }

    private fun inferFromNameAndGroup(rawName: String, group: MuscleGroup): ExerciseMuscleMapping {
        val name = rawName.lowercase(Locale.forLanguageTag("tr-TR"))

        return when {
            name.contains("rear") || name.contains("arka omuz") || name.contains("face pull") ->
                ExerciseMuscleMapping(listOf(AnatomicalMuscle.REAR_SHOULDERS), listOf(AnatomicalMuscle.UPPER_BACK))
            name.contains("lateral") || name.contains("yan omuz") || name.contains("yan açış") ->
                ExerciseMuscleMapping(listOf(AnatomicalMuscle.SIDE_SHOULDERS), listOf(AnatomicalMuscle.UPPER_BACK))
            name.contains("wrist") || name.contains("bilek") || name.contains("forearm") || name.contains("ön kol") || name.contains("farmer") ->
                ExerciseMuscleMapping(listOf(AnatomicalMuscle.FOREARMS))
            name.contains("calf") || name.contains("kalf") || name.contains("baldır") ->
                ExerciseMuscleMapping(listOf(AnatomicalMuscle.CALVES))
            name.contains("hip thrust") || name.contains("glute") || name.contains("kalça") ->
                ExerciseMuscleMapping(listOf(AnatomicalMuscle.GLUTES), listOf(AnatomicalMuscle.HAMSTRINGS))
            name.contains("hamstring") || name.contains("leg curl") || name.contains("arka bacak") || name.contains("rdl") ->
                ExerciseMuscleMapping(listOf(AnatomicalMuscle.HAMSTRINGS), listOf(AnatomicalMuscle.GLUTES))
            name.contains("quad") || name.contains("leg ext") || name.contains("ön bacak") || name.contains("squat") || name.contains("lunge") ->
                ExerciseMuscleMapping(listOf(AnatomicalMuscle.QUADRICEPS), listOf(AnatomicalMuscle.GLUTES))
            name.contains("shrug") || name.contains("trapez") || name.contains("üst sırt") ->
                ExerciseMuscleMapping(listOf(AnatomicalMuscle.UPPER_BACK))
            name.contains("hyperext") || name.contains("back ext") || name.contains("alt sırt") || name.contains("bel") || name.contains("good morning") ->
                ExerciseMuscleMapping(listOf(AnatomicalMuscle.LOWER_BACK), listOf(AnatomicalMuscle.GLUTES, AnatomicalMuscle.HAMSTRINGS))
            name.contains("pulldown") || name.contains("pull-up") || name.contains("pull up") || name.contains("barfiks") || name.contains("kanat") || name.contains("lat") ->
                ExerciseMuscleMapping(listOf(AnatomicalMuscle.LATS), listOf(AnatomicalMuscle.BICEPS, AnatomicalMuscle.FOREARMS))
            else -> when (group) {
                MuscleGroup.CHEST -> ExerciseMuscleMapping(
                    listOf(AnatomicalMuscle.CHEST),
                    listOf(AnatomicalMuscle.FRONT_SHOULDERS, AnatomicalMuscle.TRICEPS)
                )
                MuscleGroup.BACK -> ExerciseMuscleMapping(
                    listOf(AnatomicalMuscle.LATS, AnatomicalMuscle.UPPER_BACK),
                    listOf(AnatomicalMuscle.LOWER_BACK, AnatomicalMuscle.BICEPS)
                )
                MuscleGroup.SHOULDERS -> ExerciseMuscleMapping(
                    listOf(AnatomicalMuscle.FRONT_SHOULDERS, AnatomicalMuscle.SIDE_SHOULDERS),
                    listOf(AnatomicalMuscle.REAR_SHOULDERS)
                )
                MuscleGroup.BICEPS -> ExerciseMuscleMapping(
                    listOf(AnatomicalMuscle.BICEPS),
                    listOf(AnatomicalMuscle.FOREARMS)
                )
                MuscleGroup.TRICEPS -> ExerciseMuscleMapping(
                    listOf(AnatomicalMuscle.TRICEPS),
                    emptyList()
                )
                MuscleGroup.LEGS -> ExerciseMuscleMapping(
                    listOf(AnatomicalMuscle.QUADRICEPS, AnatomicalMuscle.GLUTES),
                    listOf(AnatomicalMuscle.HAMSTRINGS, AnatomicalMuscle.CALVES)
                )
                MuscleGroup.ABS -> ExerciseMuscleMapping(
                    listOf(AnatomicalMuscle.ABS),
                    emptyList()
                )
            }
        }
    }

    fun calculateMuscleStats(
        workouts: List<WorkoutSession>,
        filter: MuscleTimeFilter,
        nowMillis: Long = System.currentTimeMillis()
    ): Map<AnatomicalMuscle, MuscleActivityStats> {
        val cutoffMillis = computeCutoffMillis(filter, nowMillis)
        val filteredWorkouts = workouts.filter { workout ->
            val date = (workout.completedAt ?: workout.createdAt)?.toDate() ?: return@filter false
            if (cutoffMillis == null) true else date.time >= cutoffMillis
        }

        val weeksInPeriod: Double? = when (filter) {
            MuscleTimeFilter.TODAY -> null
            MuscleTimeFilter.DAYS_7 -> 1.0
            MuscleTimeFilter.DAYS_30 -> 30.0 / 7.0
            MuscleTimeFilter.DAYS_90 -> 90.0 / 7.0
            MuscleTimeFilter.ALL_TIME -> {
                val oldest = filteredWorkouts.mapNotNull { (it.completedAt ?: it.createdAt)?.toDate()?.time }.minOrNull()
                if (oldest == null) null
                else max(1.0, (nowMillis - oldest).toDouble() / (7.0 * 24.0 * 3600.0 * 1000.0))
            }
        }

        data class ExerciseAccum(
            val exerciseId: String,
            val exerciseName: String,
            var isPrimary: Boolean,
            var completedSets: Int = 0,
            var totalVolumeKg: Double = 0.0,
            var lastTrainedAt: Timestamp? = null
        )

        val sessionsPerMuscle = mutableMapOf<AnatomicalMuscle, MutableSet<String>>()
        val primarySetsPerMuscle = mutableMapOf<AnatomicalMuscle, Int>()
        val secondarySetsPerMuscle = mutableMapOf<AnatomicalMuscle, Int>()
        val volumePerMuscle = mutableMapOf<AnatomicalMuscle, Double>()
        val lastDatePerMuscle = mutableMapOf<AnatomicalMuscle, Timestamp>()
        val exercisesPerMuscle = mutableMapOf<AnatomicalMuscle, MutableMap<String, ExerciseAccum>>()

        fun record(
            muscle: AnatomicalMuscle,
            workout: WorkoutSession,
            exercise: LoggedExercise,
            completedSets: Int,
            rawVolume: Double,
            isPrimary: Boolean
        ) {
            if (completedSets <= 0) return
            val ts = workout.completedAt ?: workout.createdAt
            sessionsPerMuscle.getOrPut(muscle) { mutableSetOf() }.add(workout.id.ifBlank { workout.hashCode().toString() })
            if (isPrimary) {
                primarySetsPerMuscle[muscle] = (primarySetsPerMuscle[muscle] ?: 0) + completedSets
                volumePerMuscle[muscle] = (volumePerMuscle[muscle] ?: 0.0) + rawVolume
            } else {
                secondarySetsPerMuscle[muscle] = (secondarySetsPerMuscle[muscle] ?: 0) + completedSets
                // Weight secondary muscle volume contribution at 50% for balanced heatmap volume metrics
                volumePerMuscle[muscle] = (volumePerMuscle[muscle] ?: 0.0) + (rawVolume * 0.5)
            }
            val currentLast = lastDatePerMuscle[muscle]
            if (ts != null && (currentLast == null || ts.toDate().time > currentLast.toDate().time)) {
                lastDatePerMuscle[muscle] = ts
            }

            val exKey = exercise.exerciseId.ifBlank { exercise.exerciseName.lowercase(Locale.US) }
            val exMap = exercisesPerMuscle.getOrPut(muscle) { mutableMapOf() }
            val acc = exMap.getOrPut(exKey) {
                ExerciseAccum(
                    exerciseId = exKey,
                    exerciseName = exercise.exerciseName,
                    isPrimary = isPrimary
                )
            }
            if (isPrimary) acc.isPrimary = true
            acc.completedSets += completedSets
            acc.totalVolumeKg += if (isPrimary) rawVolume else rawVolume * 0.5
            if (ts != null && (acc.lastTrainedAt == null || ts.toDate().time > acc.lastTrainedAt!!.toDate().time)) {
                acc.lastTrainedAt = ts
            }
        }

        filteredWorkouts.forEach { workout ->
            workout.exercises.forEach { exercise ->
                val completedSets = exercise.sets.filter { it.completed }
                if (completedSets.isEmpty()) return@forEach
                val setCount = completedSets.size
                val rawVolume = completedSets.sumOf { set -> set.weightKg * set.reps.toDouble() }
                val mapping = mapExercise(exercise)

                mapping.primary.distinct().forEach { muscle ->
                    record(muscle, workout, exercise, setCount, rawVolume, isPrimary = true)
                }
                mapping.secondary.distinct().filter { it !in mapping.primary }.forEach { muscle ->
                    record(muscle, workout, exercise, setCount, rawVolume, isPrimary = false)
                }
            }
        }

        // Determine frequent-training threshold appropriate for the selected window
        val frequentSessionThreshold = when (filter) {
            MuscleTimeFilter.TODAY -> 2
            MuscleTimeFilter.DAYS_7 -> 2
            MuscleTimeFilter.DAYS_30 -> 4
            MuscleTimeFilter.DAYS_90 -> 8
            MuscleTimeFilter.ALL_TIME -> 10
        }
        val frequentSetsThreshold = when (filter) {
            MuscleTimeFilter.TODAY -> 6
            MuscleTimeFilter.DAYS_7 -> 8
            MuscleTimeFilter.DAYS_30 -> 16
            MuscleTimeFilter.DAYS_90 -> 32
            MuscleTimeFilter.ALL_TIME -> 40
        }

        return AnatomicalMuscle.entries.associateWith { muscle ->
            val sessions = sessionsPerMuscle[muscle]?.size ?: 0
            val pSets = primarySetsPerMuscle[muscle] ?: 0
            val sSets = secondarySetsPerMuscle[muscle] ?: 0
            val totalSets = pSets + sSets
            val vol = volumePerMuscle[muscle] ?: 0.0
            val lastTs = lastDatePerMuscle[muscle]

            val level = when {
                sessions == 0 || totalSets == 0 -> MuscleActivityLevel.UNTRAINED
                sessions >= frequentSessionThreshold || pSets >= frequentSetsThreshold -> MuscleActivityLevel.FREQUENT
                else -> MuscleActivityLevel.RECENT
            }

            val freqPerWeek = if (weeksInPeriod != null && sessions > 0) {
                sessions.toDouble() / weeksInPeriod
            } else {
                null
            }

            val exerciseStats = exercisesPerMuscle[muscle]?.values
                ?.map {
                    MuscleExerciseStat(
                        exerciseId = it.exerciseId,
                        exerciseName = it.exerciseName,
                        isPrimary = it.isPrimary,
                        completedSets = it.completedSets,
                        totalVolumeKg = it.totalVolumeKg,
                        lastTrainedAt = it.lastTrainedAt
                    )
                }
                ?.sortedWith(compareByDescending<MuscleExerciseStat> { it.isPrimary }.thenByDescending { it.completedSets })
                ?: emptyList()

            MuscleActivityStats(
                muscle = muscle,
                level = level,
                sessionCount = sessions,
                primarySets = pSets,
                secondarySets = sSets,
                totalVolumeKg = vol,
                lastTrainedAt = lastTs,
                frequencyPerWeek = freqPerWeek,
                exercises = exerciseStats
            )
        }
    }

    fun countWorkoutsInPeriod(
        workouts: List<WorkoutSession>,
        filter: MuscleTimeFilter,
        nowMillis: Long = System.currentTimeMillis()
    ): Int {
        val cutoffMillis = computeCutoffMillis(filter, nowMillis) ?: return workouts.size
        return workouts.count { workout ->
            val date = (workout.completedAt ?: workout.createdAt)?.toDate() ?: return@count false
            date.time >= cutoffMillis
        }
    }

    private fun computeCutoffMillis(filter: MuscleTimeFilter, nowMillis: Long): Long? {
        val days = filter.days ?: return null
        val cal = Calendar.getInstance().apply {
            time = Date(nowMillis)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (days > 0) {
                add(Calendar.DAY_OF_YEAR, -(days - 1))
            }
        }
        return cal.timeInMillis
    }
}
