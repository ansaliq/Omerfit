package com.example.data.model

/**
 * Yerleşik aranabilir besin veri tabanı (100 gram başına yaklaşık standart referans değerler).
 * Tüm kayıtlar açıkça [FoodSourceType.REFERENCE_DB] olarak işaretlenir; kullanıcının eklediği
 * özel besinler ise [FoodSourceType.USER_ESTIMATE] olarak ayrıştırılır.
 */
object FoodDatabaseCatalog {

    val builtInFoods: List<FoodItem> = listOf(
        // --- Protein Kaynakları ---
        ref("chicken_breast_cooked", "Tavuk Göğsü (Pişmiş)", "Protein", 165.0, 31.0, 0.0, 3.6, 0.0, 150.0),
        ref("chicken_thigh_cooked", "Tavuk But (Derisiz, Pişmiş)", "Protein", 177.0, 24.0, 0.0, 8.2, 0.0, 150.0),
        ref("turkey_breast_cooked", "Hindi Göğsü (Pişmiş)", "Protein", 147.0, 30.0, 0.0, 2.0, 0.0, 150.0),
        ref("beef_lean_cooked", "Dana Kıyma (%5-10 Yağ, Pişmiş)", "Protein", 190.0, 26.0, 0.0, 9.0, 0.0, 150.0),
        ref("beef_steak_lean", "Dana Biftek (Yağsız, Pişmiş)", "Protein", 183.0, 28.0, 0.0, 7.5, 0.0, 180.0),
        ref("salmon_cooked", "Somon (Izgara/Fırın)", "Protein", 206.0, 22.0, 0.0, 12.4, 0.0, 150.0),
        ref("tuna_water", "Ton Balığı (Suda, Süzülmüş)", "Protein", 116.0, 26.0, 0.0, 1.0, 0.0, 120.0),
        ref("seabass_cooked", "Levrek (Pişmiş)", "Protein", 124.0, 23.6, 0.0, 2.6, 0.0, 180.0),
        ref("egg_whole", "Yumurta (Bütün, Haşlanmış)", "Protein", 155.0, 13.0, 1.1, 10.6, 0.0, 55.0),
        ref("egg_white", "Yumurta Akı", "Protein", 52.0, 10.9, 0.7, 0.2, 0.0, 100.0),
        ref("whey_protein", "Whey Protein Tozu", "Protein", 400.0, 80.0, 6.0, 5.0, 0.5, 30.0),
        ref("casein_protein", "Kazein Protein Tozu", "Protein", 370.0, 78.0, 6.0, 2.0, 0.5, 30.0),

        // --- Süt Ürünleri ---
        ref("yogurt_plain", "Yoğurt (Tam Yağlı, Ev Tipi)", "Süt Ürünleri", 61.0, 3.5, 4.7, 3.3, 0.0, 200.0),
        ref("yogurt_strained", "Süzme Yoğurt", "Süt Ürünleri", 120.0, 8.0, 4.0, 8.0, 0.0, 150.0),
        ref("yogurt_light", "Yağsız Yoğurt", "Süt Ürünleri", 56.0, 5.7, 7.7, 0.2, 0.0, 200.0),
        ref("lor_cheese", "Lor Peyniri (Yağsız)", "Süt Ürünleri", 98.0, 17.0, 3.5, 1.5, 0.0, 100.0),
        ref("white_cheese", "Beyaz Peynir (Tam Yağlı)", "Süt Ürünleri", 289.0, 17.5, 2.5, 23.0, 0.0, 40.0),
        ref("kasar_cheese", "Kaşar Peyniri", "Süt Ürünleri", 337.0, 25.0, 1.5, 25.5, 0.0, 30.0),
        ref("milk_semi", "Süt (Yarım Yağlı)", "Süt Ürünleri", 46.0, 3.3, 4.8, 1.5, 0.0, 250.0),
        ref("kefir_plain", "Kefir (Sade)", "Süt Ürünleri", 52.0, 3.4, 4.2, 2.3, 0.0, 250.0),

        // --- Tahıl ve Karbonhidratlar ---
        ref("oats_dry", "Yulaf Ezmesi (Kuru)", "Karbonhidrat", 389.0, 16.9, 66.3, 6.9, 10.6, 50.0),
        ref("rice_white_cooked", "Pirinç Pilavı (Haşlanmış, Sade)", "Karbonhidrat", 130.0, 2.7, 28.2, 0.3, 0.4, 180.0),
        ref("rice_basmati_dry", "Basmati Pirinç (Çiğ)", "Karbonhidrat", 356.0, 7.5, 78.0, 0.6, 1.0, 75.0),
        ref("bulgur_cooked", "Bulgur Pilavı (Haşlanmış, Sade)", "Karbonhidrat", 83.0, 3.1, 18.6, 0.2, 4.5, 180.0),
        ref("bulgur_dry", "Bulgur (Kuru)", "Karbonhidrat", 342.0, 12.3, 75.9, 1.3, 12.5, 75.0),
        ref("whole_wheat_pasta_cooked", "Tam Buğday Makarna (Haşlanmış)", "Karbonhidrat", 124.0, 5.3, 26.5, 0.5, 3.9, 180.0),
        ref("whole_wheat_bread", "Tam Buğday Ekmeği", "Karbonhidrat", 247.0, 13.0, 41.3, 3.4, 6.8, 60.0),
        ref("sourdough_bread", "Ekşi Mayalı Ekmek", "Karbonhidrat", 260.0, 9.0, 50.0, 1.8, 3.0, 60.0),
        ref("potato_boiled", "Patates (Haşlanmış)", "Karbonhidrat", 87.0, 1.9, 20.1, 0.1, 1.8, 200.0),
        ref("sweet_potato_baked", "Tatlı Patates (Fırın)", "Karbonhidrat", 90.0, 2.0, 20.7, 0.2, 3.3, 180.0),
        ref("quinoa_cooked", "Kinoa (Haşlanmış)", "Karbonhidrat", 120.0, 4.4, 21.3, 1.9, 2.8, 150.0),

        // --- Baklagiller ---
        ref("red_lentil_cooked", "Kırmızı Mercimek (Haşlanmış)", "Baklagil", 116.0, 9.0, 20.1, 0.4, 7.9, 180.0),
        ref("chickpea_cooked", "Nohut (Haşlanmış)", "Baklagil", 164.0, 8.9, 27.4, 2.6, 7.6, 150.0),
        ref("white_bean_cooked", "Kuru Fasulye (Haşlanmış)", "Baklagil", 127.0, 8.7, 22.8, 0.5, 6.4, 150.0),

        // --- Sağlıklı Yağlar ve Kuruyemişler ---
        ref("olive_oil", "Zeytinyağı", "Yağ & Kuruyemiş", 884.0, 0.0, 0.0, 100.0, 0.0, 10.0),
        ref("butter", "Tereyağı", "Yağ & Kuruyemiş", 717.0, 0.9, 0.1, 81.1, 0.0, 10.0),
        ref("avocado", "Avokado", "Yağ & Kuruyemiş", 160.0, 2.0, 8.5, 14.7, 6.7, 100.0),
        ref("almonds", "Badem (Çiğ)", "Yağ & Kuruyemiş", 579.0, 21.2, 21.6, 49.9, 12.5, 30.0),
        ref("walnuts", "Ceviz İçi", "Yağ & Kuruyemiş", 654.0, 15.2, 13.7, 65.2, 6.7, 30.0),
        ref("hazelnuts", "Fındık (Çiğ)", "Yağ & Kuruyemiş", 628.0, 15.0, 16.7, 60.8, 9.7, 30.0),
        ref("peanut_butter", "Fıstık Ezmesi (Şekersiz)", "Yağ & Kuruyemiş", 588.0, 25.0, 20.0, 50.0, 6.0, 20.0),
        ref("chia_seeds", "Chia Tohumu", "Yağ & Kuruyemiş", 486.0, 16.5, 42.1, 30.7, 34.4, 15.0),
        ref("olives_green", "Yeşil/Siyah Zeytin", "Yağ & Kuruyemiş", 145.0, 1.0, 3.8, 15.3, 3.3, 30.0),

        // --- Meyveler ---
        ref("banana", "Muz", "Meyve", 89.0, 1.1, 22.8, 0.3, 2.6, 120.0),
        ref("apple", "Elma", "Meyve", 52.0, 0.3, 13.8, 0.2, 2.4, 150.0),
        ref("orange", "Portakal", "Meyve", 47.0, 0.9, 11.8, 0.1, 2.4, 150.0),
        ref("strawberry", "Çilek", "Meyve", 32.0, 0.7, 7.7, 0.3, 2.0, 150.0),
        ref("blueberry", "Yaban Mersini", "Meyve", 57.0, 0.7, 14.5, 0.3, 2.4, 100.0),
        ref("dates_medjool", "Hurma", "Meyve", 277.0, 1.8, 75.0, 0.2, 6.7, 40.0),

        // --- Sebzeler ---
        ref("broccoli", "Brokoli", "Sebze", 34.0, 2.8, 6.6, 0.4, 2.6, 150.0),
        ref("spinach", "Ispanak", "Sebze", 23.0, 2.9, 3.6, 0.4, 2.2, 100.0),
        ref("cucumber", "Salatalık", "Sebze", 15.0, 0.7, 3.6, 0.1, 0.5, 120.0),
        ref("tomato", "Domates", "Sebze", 18.0, 0.9, 3.9, 0.2, 1.2, 120.0),
        ref("pepper_green", "Yeşil Biber", "Sebze", 20.0, 0.9, 4.6, 0.2, 1.7, 100.0),
        ref("zucchini", "Kabak", "Sebze", 17.0, 1.2, 3.1, 0.3, 1.0, 150.0),
        ref("carrot", "Havuç", "Sebze", 41.0, 0.9, 9.6, 0.2, 2.8, 100.0),
        ref("mushroom", "Mantar", "Sebze", 22.0, 3.1, 3.3, 0.3, 1.0, 100.0),

        // --- Diğer ---
        ref("honey", "Bal", "Diğer", 304.0, 0.3, 82.4, 0.0, 0.2, 15.0),
        ref("dark_chocolate_70", "Bitter Çikolata (%70)", "Diğer", 598.0, 7.8, 45.9, 42.6, 10.9, 20.0)
    )

    val categories: List<String> = listOf(
        "Tümü", "Protein", "Süt Ürünleri", "Karbonhidrat", "Baklagil", "Yağ & Kuruyemiş", "Meyve", "Sebze", "Özel"
    )

    private fun ref(
        id: String,
        name: String,
        category: String,
        kcal: Double,
        protein: Double,
        carbs: Double,
        fat: Double,
        fiber: Double,
        servingHint: Double
    ) = FoodItem(
        id = id,
        name = name,
        category = category,
        kcalPer100g = kcal,
        proteinPer100g = protein,
        carbsPer100g = carbs,
        fatPer100g = fat,
        fiberPer100g = fiber,
        sourceType = FoodSourceType.REFERENCE_DB,
        servingHintGrams = servingHint,
        isCustom = false
    )
}
