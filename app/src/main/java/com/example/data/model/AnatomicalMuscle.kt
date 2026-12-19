package com.example.data.model

import com.google.firebase.Timestamp

enum class BodyViewSide {
    FRONT,
    BACK
}

enum class MuscleActivityLevel(val labelTr: String) {
    UNTRAINED("Çalışılmadı"),
    RECENT("Yakın Zamanda"),
    FREQUENT("Sık Çalışıldı")
}

enum class MuscleTimeFilter(val labelTr: String, val days: Int?) {
    TODAY("Bugün", 0),
    DAYS_7("Son 7 Gün", 7),
    DAYS_30("Son 30 Gün", 30),
    DAYS_90("Son 90 Gün", 90),
    ALL_TIME("Tüm Zamanlar", null)
}

enum class AnatomicalMuscle(
    val displayNameTr: String,
    val shortLabelTr: String,
    val anatomicalName: String,
    val descriptionTr: String,
    val primarySide: BodyViewSide,
    val visibleOnFront: Boolean,
    val visibleOnBack: Boolean
) {
    CHEST(
        displayNameTr = "Göğüs",
        shortLabelTr = "Göğüs",
        anatomicalName = "Pectoralis Major",
        descriptionTr = "Yatay ve eğimli itiş hareketlerinde birincil rol oynayan ön gövde kas grubu.",
        primarySide = BodyViewSide.FRONT,
        visibleOnFront = true,
        visibleOnBack = false
    ),
    FRONT_SHOULDERS(
        displayNameTr = "Ön Omuz",
        shortLabelTr = "Ön Omuz",
        anatomicalName = "Anterior Deltoid",
        descriptionTr = "Kolun öne kalkışı ve tüm itiş hareketlerinde aktif olan ön omuz başı.",
        primarySide = BodyViewSide.FRONT,
        visibleOnFront = true,
        visibleOnBack = false
    ),
    SIDE_SHOULDERS(
        displayNameTr = "Yan Omuz",
        shortLabelTr = "Yan Omuz",
        anatomicalName = "Lateral Deltoid",
        descriptionTr = "Omuz genişliği ve yan açış kuvvetini sağlayan orta deltoid başı.",
        primarySide = BodyViewSide.FRONT,
        visibleOnFront = true,
        visibleOnBack = true
    ),
    REAR_SHOULDERS(
        displayNameTr = "Arka Omuz",
        shortLabelTr = "Arka Omuz",
        anatomicalName = "Posterior Deltoid",
        descriptionTr = "Çekiş hareketleri ve omuz dengesi için kritik arka deltoid başı.",
        primarySide = BodyViewSide.BACK,
        visibleOnFront = false,
        visibleOnBack = true
    ),
    BICEPS(
        displayNameTr = "Biceps",
        shortLabelTr = "Biceps",
        anatomicalName = "Biceps Brachii",
        descriptionTr = "Dirsek bükülmesi ve tüm çekiş hareketlerinde aktif olan ön kol üst kası.",
        primarySide = BodyViewSide.FRONT,
        visibleOnFront = true,
        visibleOnBack = false
    ),
    TRICEPS(
        displayNameTr = "Triceps",
        shortLabelTr = "Triceps",
        anatomicalName = "Triceps Brachii",
        descriptionTr = "Kolun düzleştirilmesini ve itiş kilitlemesini sağlayan arka kol kası.",
        primarySide = BodyViewSide.BACK,
        visibleOnFront = false,
        visibleOnBack = true
    ),
    FOREARMS(
        displayNameTr = "Ön Kol",
        shortLabelTr = "Ön Kol",
        anatomicalName = "Brachioradialis & Fleksörler",
        descriptionTr = "Kavrama gücü, bilek stabilitesi ve çekiş dayanıklılığını belirleyen kaslar.",
        primarySide = BodyViewSide.FRONT,
        visibleOnFront = true,
        visibleOnBack = true
    ),
    UPPER_BACK(
        displayNameTr = "Üst Sırt",
        shortLabelTr = "Üst Sırt",
        anatomicalName = "Trapezius & Rhomboids",
        descriptionTr = "Kürek kemiklerinin kontrolü, postür ve sırt kalınlığını sağlayan kaslar.",
        primarySide = BodyViewSide.BACK,
        visibleOnFront = false,
        visibleOnBack = true
    ),
    LATS(
        displayNameTr = "Kanat (Lat)",
        shortLabelTr = "Kanat",
        anatomicalName = "Latissimus Dorsi",
        descriptionTr = "Sırt genişliğini (V-form) ve dikey/yatay çekiş gücünü veren ana sırt kası.",
        primarySide = BodyViewSide.BACK,
        visibleOnFront = false,
        visibleOnBack = true
    ),
    LOWER_BACK(
        displayNameTr = "Bel (Alt Sırt)",
        shortLabelTr = "Bel",
        anatomicalName = "Erector Spinae",
        descriptionTr = "Omurga stabilitesi ve deadlift/squat gibi yük taşımalarda koruyucu kas grubu.",
        primarySide = BodyViewSide.BACK,
        visibleOnFront = false,
        visibleOnBack = true
    ),
    QUADRICEPS(
        displayNameTr = "Ön Bacak",
        shortLabelTr = "Ön Bacak",
        anatomicalName = "Quadriceps Femoris",
        descriptionTr = "Diz açılması, çömelme ve bacak itiş kuvvetinden sorumlu dört başlı kas.",
        primarySide = BodyViewSide.FRONT,
        visibleOnFront = true,
        visibleOnBack = false
    ),
    HAMSTRINGS(
        displayNameTr = "Arka Bacak",
        shortLabelTr = "Arka Bacak",
        anatomicalName = "Biceps Femoris & Semitendinosus",
        descriptionTr = "Kalça menteşesi, hız ve diz sağlığı için temel arka uyluk kas grubu.",
        primarySide = BodyViewSide.BACK,
        visibleOnFront = false,
        visibleOnBack = true
    ),
    GLUTES(
        displayNameTr = "Kalça",
        shortLabelTr = "Kalça",
        anatomicalName = "Gluteus Maximus & Medius",
        descriptionTr = "Kalça itiş gücü, pelvik denge ve alt vücut patlayıcılığını yöneten kaslar.",
        primarySide = BodyViewSide.BACK,
        visibleOnFront = false,
        visibleOnBack = true
    ),
    CALVES(
        displayNameTr = "Baldır (Kalf)",
        shortLabelTr = "Baldır",
        anatomicalName = "Gastrocnemius & Soleus",
        descriptionTr = "Ayak bileği itişi, denge ve koşu/sıçrama performansını sağlayan alt bacak kası.",
        primarySide = BodyViewSide.BACK,
        visibleOnFront = true,
        visibleOnBack = true
    ),
    ABS(
        displayNameTr = "Karın",
        shortLabelTr = "Karın",
        anatomicalName = "Rectus Abdominis & Obliques",
        descriptionTr = "Gövde stabilitesi, omurga fleksiyonu ve nefes/güç aktarım merkezi.",
        primarySide = BodyViewSide.FRONT,
        visibleOnFront = true,
        visibleOnBack = false
    )
}

data class ExerciseMuscleMapping(
    val primary: List<AnatomicalMuscle>,
    val secondary: List<AnatomicalMuscle> = emptyList()
)

data class MuscleExerciseStat(
    val exerciseId: String,
    val exerciseName: String,
    val isPrimary: Boolean,
    val completedSets: Int,
    val totalVolumeKg: Double,
    val lastTrainedAt: Timestamp?
)

data class MuscleActivityStats(
    val muscle: AnatomicalMuscle,
    val level: MuscleActivityLevel,
    val sessionCount: Int,
    val primarySets: Int,
    val secondarySets: Int,
    val totalVolumeKg: Double,
    val lastTrainedAt: Timestamp?,
    val frequencyPerWeek: Double?,
    val exercises: List<MuscleExerciseStat>
) {
    val totalSets: Int get() = primarySets + secondarySets
    val isTrained: Boolean get() = sessionCount > 0 && totalSets > 0
}
