package com.example.data.model

object BadgeCatalog {
    val allBadges: List<BadgeDefinition> = listOf(
        // --- Workout Count Milestones ---
        BadgeDefinition(
            id = "first_workout",
            nameTr = "İlk Adım",
            descriptionTr = "Fitness yolculuğunda ilk gerçek antrenmanını tamamladın!",
            requirementTr = "1 antrenman tamamla",
            category = BadgeCategory.WORKOUT_COUNT,
            targetValue = 1,
            iconKey = BadgeIconKey.FIRST_STEP,
            rarityColor = BadgeRarityColor.CRIMSON
        ),
        BadgeDefinition(
            id = "workouts_10",
            nameTr = "Isınma Tamam",
            descriptionTr = "Düzenli çalışma alışkanlığı kazanmaya başladın.",
            requirementTr = "10 farklı antrenman tamamla",
            category = BadgeCategory.WORKOUT_COUNT,
            targetValue = 10,
            iconKey = BadgeIconKey.MEDAL_10,
            rarityColor = BadgeRarityColor.AMBER
        ),
        BadgeDefinition(
            id = "workouts_25",
            nameTr = "Düzenli Sporcu",
            descriptionTr = "25 antrenmanlık kararlılık ve gelişim birikimi.",
            requirementTr = "25 farklı antrenman tamamla",
            category = BadgeCategory.WORKOUT_COUNT,
            targetValue = 25,
            iconKey = BadgeIconKey.MEDAL_25,
            rarityColor = BadgeRarityColor.BLUE
        ),
        BadgeDefinition(
            id = "workouts_50",
            nameTr = "Demir Disiplin",
            descriptionTr = "50 antrenmanla gerçek bir disiplin seviyesi yakaladın.",
            requirementTr = "50 farklı antrenman tamamla",
            category = BadgeCategory.WORKOUT_COUNT,
            targetValue = 50,
            iconKey = BadgeIconKey.MEDAL_50,
            rarityColor = BadgeRarityColor.EMERALD
        ),
        BadgeDefinition(
            id = "workouts_100",
            nameTr = "Yüzlük Kulüp",
            descriptionTr = "100 antrenman tamamlayan seçkin sporcular arasına girdin!",
            requirementTr = "100 farklı antrenman tamamla",
            category = BadgeCategory.WORKOUT_COUNT,
            targetValue = 100,
            iconKey = BadgeIconKey.CROWN_100,
            rarityColor = BadgeRarityColor.GOLD
        ),

        // --- Weekly Workout Goal ---
        BadgeDefinition(
            id = "weekly_goal_first",
            nameTr = "Haftalık Hedef",
            descriptionTr = "Bir takvim haftasında belirlediğin antrenman hedefine ulaştın.",
            requirementTr = "1 haftalık antrenman hedefini tamamla",
            category = BadgeCategory.WEEKLY_GOAL,
            targetValue = 1,
            iconKey = BadgeIconKey.WEEKLY_TARGET,
            rarityColor = BadgeRarityColor.EMERALD
        ),
        BadgeDefinition(
            id = "weekly_goal_4_weeks",
            nameTr = "Hedef Makinesi",
            descriptionTr = "Tam 4 farklı haftada haftalık antrenman hedefine ulaştın.",
            requirementTr = "4 farklı haftada haftalık hedefini tamamla",
            category = BadgeCategory.WEEKLY_GOAL,
            targetValue = 4,
            iconKey = BadgeIconKey.WEEKLY_STREAK,
            rarityColor = BadgeRarityColor.GOLD
        ),

        // --- Muscle Group Consistency ---
        BadgeDefinition(
            id = "muscle_3_groups",
            nameTr = "Çok Yönlü",
            descriptionTr = "Antrenmanlarında farklı kas gruplarına yer veriyorsun.",
            requirementTr = "En az 3 farklı ana kas grubunu çalıştır",
            category = BadgeCategory.MUSCLE_CONSISTENCY,
            targetValue = 3,
            iconKey = BadgeIconKey.MUSCLE_3,
            rarityColor = BadgeRarityColor.BLUE
        ),
        BadgeDefinition(
            id = "muscle_6_groups",
            nameTr = "Dengeli Fizik",
            descriptionTr = "Vücudunun neredeyse tüm ana kas gruplarını düzenli çalıştırdın.",
            requirementTr = "6 farklı ana kas grubunu çalıştır",
            category = BadgeCategory.MUSCLE_CONSISTENCY,
            targetValue = 6,
            iconKey = BadgeIconKey.MUSCLE_6,
            rarityColor = BadgeRarityColor.AMBER
        ),
        BadgeDefinition(
            id = "muscle_all_7_groups",
            nameTr = "Tam Vücut Ustası",
            descriptionTr = "Göğüs, Sırt, Omuz, Biceps, Triceps, Bacak ve Karın — hepsi tamam!",
            requirementTr = "7 ana kas grubunun tamamını çalıştır",
            category = BadgeCategory.MUSCLE_CONSISTENCY,
            targetValue = 7,
            iconKey = BadgeIconKey.FULL_BODY,
            rarityColor = BadgeRarityColor.GOLD
        ),
        BadgeDefinition(
            id = "muscle_balanced_month",
            nameTr = "Aylık Denge",
            descriptionTr = "Son 30 günde kas gruplarını dengeli ve düzenli çalıştırdın.",
            requirementTr = "Son 30 günde 5 kas grubunu en az 2'şer kez çalıştır",
            category = BadgeCategory.MUSCLE_CONSISTENCY,
            targetValue = 5,
            iconKey = BadgeIconKey.BALANCED_MONTH,
            rarityColor = BadgeRarityColor.CRIMSON
        ),

        // --- Personal Records ---
        BadgeDefinition(
            id = "pr_first",
            nameTr = "İlk Rekor",
            descriptionTr = "Kendi sınırını ilk kez aşarak kişisel rekor kırdın!",
            requirementTr = "1 egzersizde kişisel rekor (PR) kaydet",
            category = BadgeCategory.PERSONAL_RECORDS,
            targetValue = 1,
            iconKey = BadgeIconKey.PR_FIRST,
            rarityColor = BadgeRarityColor.AMBER
        ),
        BadgeDefinition(
            id = "pr_5",
            nameTr = "Rekor Avcısı",
            descriptionTr = "Gücün ve performansın istikrarlı şekilde yükseliyor.",
            requirementTr = "5 farklı egzersizde kişisel rekor kaydet",
            category = BadgeCategory.PERSONAL_RECORDS,
            targetValue = 5,
            iconKey = BadgeIconKey.PR_5,
            rarityColor = BadgeRarityColor.CRIMSON
        ),
        BadgeDefinition(
            id = "pr_15",
            nameTr = "Sınır Tanımayan",
            descriptionTr = "15 farklı egzersizde kişisel rekor kırarak zirveye çıktın!",
            requirementTr = "15 farklı egzersizde kişisel rekor kaydet",
            category = BadgeCategory.PERSONAL_RECORDS,
            targetValue = 15,
            iconKey = BadgeIconKey.PR_15,
            rarityColor = BadgeRarityColor.GOLD
        ),

        // --- Streaks & Consistency ---
        BadgeDefinition(
            id = "streak_3_days",
            nameTr = "3 Günlük Seri",
            descriptionTr = "Arka arkaya 3 gün spor salonunda ter döktün.",
            requirementTr = "Art arda 3 gün antrenman yap",
            category = BadgeCategory.STREAK_CONSISTENCY,
            targetValue = 3,
            iconKey = BadgeIconKey.STREAK_3,
            rarityColor = BadgeRarityColor.AMBER
        ),
        BadgeDefinition(
            id = "streak_7_days",
            nameTr = "Ateşten Seri",
            descriptionTr = "Kesintisiz 7 günlük antrenman serisiyle efsanevi kararlılık!",
            requirementTr = "Art arda 7 gün antrenman yap",
            category = BadgeCategory.STREAK_CONSISTENCY,
            targetValue = 7,
            iconKey = BadgeIconKey.STREAK_7,
            rarityColor = BadgeRarityColor.CRIMSON
        ),
        BadgeDefinition(
            id = "active_weeks_4",
            nameTr = "Dört Hafta İstikrar",
            descriptionTr = "4 ardışık takvim haftasında hiç ara vermeden çalıştın.",
            requirementTr = "Art arda 4 farklı haftada en az 1 antrenman yap",
            category = BadgeCategory.STREAK_CONSISTENCY,
            targetValue = 4,
            iconKey = BadgeIconKey.ACTIVE_WEEKS_4,
            rarityColor = BadgeRarityColor.EMERALD
        )
    )

    fun findById(id: String): BadgeDefinition? = allBadges.firstOrNull { it.id == id }
}
