package com.example.data.analysis

data class AppFeatureSpec(
    val route: String,
    val titleTr: String,
    val titleEn: String,
    val category: String,
    val summaryTr: String,
    val summaryEn: String,
    val howToStepsTr: List<String>,
    val keyComponents: List<String>,
    val keywords: List<String>,
    val supportsDirectNav: Boolean = true
)

data class MissingFeatureSpec(
    val nameTr: String,
    val nameEn: String,
    val notesTr: String
)

/**
 * Authoritative, grounded registry of every implemented feature, route, setting,
 * and known missing capability in Gym Tracker. Used both for Gemini function calling
 * (`get_app_feature_info`) and to keep the system instruction 100% honest.
 */
object AppKnowledgeRegistry {

    val features: List<AppFeatureSpec> = listOf(
        AppFeatureSpec(
            route = "dashboard",
            titleTr = "Panel",
            titleEn = "Dashboard",
            category = "core",
            summaryTr = "Günlük/haftalık/aylık antrenman özeti, toplam hacim, son kişisel rekorlar, hızlı antrenman başlatma ve Akıllı Analiz / Program / Kas Sıklığı kısayolları.",
            summaryEn = "Daily, weekly, and monthly workout summary, total volume, recent personal records, quick start workout, and shortcuts to Smart Analysis, Smart Program, and Muscle Frequency.",
            howToStepsTr = listOf(
                "Alt çubuktan Panel sekmesine dokunun.",
                "Hızlı Başlat ile yeni antrenman oluşturabilir veya yarım kalan antrenmana devam edebilirsiniz.",
                "Rekorlar, Tüm Antrenmanlar, Akıllı Analiz ve Kas Sıklığı kartlarına dokunarak detaylara gidin."
            ),
            keyComponents = listOf("DashboardScreen", "GymViewModel.dashboardSummary", "ROUTE_DASHBOARD"),
            keywords = listOf("panel", "ana sayfa", "özet", "dashboard", "home", "haftalık", "hacim", "volume", "başlat")
        ),
        AppFeatureSpec(
            route = "workout",
            titleTr = "Antrenman",
            titleEn = "Workout",
            category = "core",
            summaryTr = "Aktif antrenman kaydı, set/ağırlık/tekrar takibi, otomatik dinlenme sayacı, önceki ağırlıkları uygulama, buluta otomatik taslak kaydetme, şablonla başlatma ve Sesli Antrenman Asistanı kontrolleri.",
            summaryEn = "Live workout logging, sets/weights/reps tracking, automatic rest timer, apply previous weights, auto-saved resumable cloud draft, templates, and Voice Workout Assistant controls.",
            howToStepsTr = listOf(
                "Alt çubuktan Antrenman sekmesini açın.",
                "Egzersiz ekleyin veya şablon / Programlarım üzerinden bir gün başlatın.",
                "Set tamamladığınızda dinlenme sayacı ve sesli asistan otomatik tetiklenir.",
                "Bitince Kaydet düğmesine basın; antrenman Firestore'a işlenir ve PR/rozet kontrolü yapılır."
            ),
            keyComponents = listOf("WorkoutScreen", "WorkoutCreationScreen", "VoiceWorkoutService", "GymRepository"),
            keywords = listOf("antrenman", "workout", "set", "tekrar", "dinlenme", "timer", "sayaç", "sesli", "voice", "taslak", "draft", "şablon")
        ),
        AppFeatureSpec(
            route = "my_programs",
            titleTr = "Programlarım (Özel Program Oluşturucu)",
            titleEn = "My Programs (Custom Workout & Exercise Builder)",
            category = "planning",
            summaryTr = "Sınırsız özel haftalık antrenman programı oluşturma (Pzt–Paz), düzenleme, kopyalama, arşivleme, silme, aktif plan seçme, özel egzersiz oluşturma, sürükle-bırak sıralama, süperset gruplama ve günler arası kopyalama.",
            summaryEn = "Create unlimited custom weekly programs (Mon–Sun), edit, duplicate, archive, delete, set active plan, build custom exercises, drag-and-drop reorder, superset grouping, and copy exercises between days.",
            howToStepsTr = listOf(
                "Alt çubuktan Programlarım sekmesini açın.",
                "Yeni Program ile haftalık plan oluşturun; Pzt–Paz günlerini seçip egzersiz ekleyin.",
                "Uzun basarak sürükle-bırak ile sıralayın, zincir simgesiyle süperset bağlayın veya günler arası kopyalayın.",
                "Bir program gününden Başlat dediğinizde orijinal program bozulmadan yeni bir antrenman açılır."
            ),
            keyComponents = listOf("MyProgramsScreen", "CustomProgramEditorScreen", "CustomExerciseBuilderDialog", "CustomProgramRepository", "CustomProgramController"),
            keywords = listOf("program", "programlarım", "my programs", "split", "push", "pull", "legs", "süperset", "superset", "özel program", "arşiv", "sırala", "drag", "haftalık plan")
        ),
        AppFeatureSpec(
            route = "exercises",
            titleTr = "Egzersizler",
            titleEn = "Exercises",
            category = "core",
            summaryTr = "Kas grubuna ve ekipmana göre filtrelenebilir egzersiz kütüphanesi, form ipuçları, egzersiz bazlı geçmiş grafiği, rekorlar ve özel egzersiz ekleme/silme.",
            summaryEn = "Searchable exercise library filtered by muscle group and equipment, form tips, per-exercise history chart, PRs, and custom exercise creation/deletion.",
            howToStepsTr = listOf(
                "Alt çubuktan Egzersizler sekmesine dokunun.",
                "Arama kutusu veya kas grubu filtrelerini kullanın.",
                "Özel egzersiz oluşturmak için Ekle (+) düğmesini kullanın; ikincil kas, set, tekrar, dinlenme ve not tanımlayabilirsiniz."
            ),
            keyComponents = listOf("ExercisesScreen", "ExerciseCatalog", "CustomExercise", "GymRepository"),
            keywords = listOf("egzersiz", "exercise", "kütüphane", "library", "özel egzersiz", "custom exercise", "form", "ekipman")
        ),
        AppFeatureSpec(
            route = "muscle_map",
            titleTr = "Kas Haritası",
            titleEn = "Muscle Map",
            category = "analytics",
            summaryTr = "Ön ve arka vücut kas haritası üzerinde çalışma yoğunluğunu görselleştirir ve Kas Sıklığı analizine bağlanır.",
            summaryEn = "Visualizes muscle group training emphasis across front/back body maps and links to Muscle Frequency analytics.",
            howToStepsTr = listOf(
                "Alt çubuktan Kas Haritası sekmesini açın.",
                "Her kas bölgesine dokunarak ilgili antrenman istatistiklerini ve Kas Sıklığı ekranını açın."
            ),
            keyComponents = listOf("MuscleMapScreen", "MuscleFrequencyEngine"),
            keywords = listOf("kas haritası", "muscle map", "anatomi", "vücut", "bölge", "kas")
        ),
        AppFeatureSpec(
            route = "muscle_frequency",
            titleTr = "Kas Grubu Çalışma Sıklığı",
            titleEn = "Muscle Group Frequency",
            category = "analytics",
            summaryTr = "15 bağımsız kas grubu için antrenman günü sayısı, toplam set, tekrar, hacim (kg), ortalama gün aralığı, son tarih ve haftalık sıklık (7g/14g/30g/90g/6ay/Tümü filtreli).",
            summaryEn = "Tracks 15 muscle groups independently: training days, total sets, reps, volume (kg), average days between sessions, last date, and weekly frequency with 7d/14d/30d/90d/6m/All filters.",
            howToStepsTr = listOf(
                "Panel, Kas Haritası veya Akıllı Analiz içinden Kas Sıklığı ekranını açın.",
                "Üstteki zaman filtresini (7g–Tümü) seçerek kartları inceleyin."
            ),
            keyComponents = listOf("MuscleFrequencyScreen", "MuscleFrequencyEngine"),
            keywords = listOf("kas sıklığı", "frequency", "haftalık set", "az çalışılan", "undertrained", "15 kas")
        ),
        AppFeatureSpec(
            route = "ai_analysis",
            titleTr = "Akıllı Analiz",
            titleEn = "Smart Analysis",
            category = "ai",
            summaryTr = "Performans özeti, egzersiz karşılaştırması, kas analizi ve Gemini (Firebase AI Logic) destekli kişiselleştirilmiş haftalık/aylık/egzersiz/kas grubu/istikrar Türkçe koçluk raporları.",
            summaryEn = "Performance overview, exercise comparison, muscle analysis, and Gemini-powered personalized Turkish reports (Weekly, Monthly, Exercise, Muscle Group, Consistency).",
            howToStepsTr = listOf(
                "Alt çubuktan Akıllı Analiz sekmesini açın.",
                "Rapor türünü seçip Rapor Oluştur düğmesine dokunun; sonuçlar Firestore'da önbelleğe alınır."
            ),
            keyComponents = listOf("SmartAnalysisScreen", "AiCoachService", "AiReportRepository", "WorkoutAnalyticsEngine"),
            keywords = listOf("akıllı analiz", "smart analysis", "rapor", "report", "koç", "ai koç", "analiz", "plato")
        ),
        AppFeatureSpec(
            route = "smart_program",
            titleTr = "Akıllı Program Oluşturucu",
            titleEn = "Smart Program Generator",
            category = "ai",
            summaryTr = "Kullanıcı profili ve gerçek antrenman geçmişine göre Gemini ile kişiselleştirilmiş haftalık program üretimi, gün tamamlama/kaydırma, egzersiz değiştirme, ilerleme önerileri ve program koç sohbeti.",
            summaryEn = "Generates personalized weekly programs via Gemini using profile and workout history, plus day completion/rescheduling, exercise swaps, progression suggestions, and program coach chat.",
            howToStepsTr = listOf(
                "Panel veya Profil ekranından Akıllı Program Oluşturucu'yu açın.",
                "Profilinizde yaş, boy, kilo, seviye, gün ve ekipman bilgilerini tamamlayıp program üretin."
            ),
            keyComponents = listOf("SmartProgramScreen", "SmartProgramAiService", "SmartProgramRepository", "ProgramProgressionEngine"),
            keywords = listOf("akıllı program", "smart program", "program oluşturucu", "kişiselleştirilmiş program", "ai program")
        ),
        AppFeatureSpec(
            route = "performance_comparison",
            titleTr = "Performans Karşılaştırması",
            titleEn = "Performance Comparison",
            category = "analytics",
            summaryTr = "Bu hafta vs geçen hafta karşılaştırması, egzersiz bazlı önceki/son performans, en iyi 5 gelişim, çoklu seans plato tespiti ve haftalık/aylık grafikler.",
            summaryEn = "Current vs previous week comparison, per-exercise previous vs latest stats, top 5 improvements, multi-session plateau detection, and weekly/monthly charts.",
            howToStepsTr = listOf(
                "Alt çubuktan Performans sekmesine dokunun.",
                "Haftalık kıyas, En İyi 5 Gelişim ve Plato kartlarını inceleyin."
            ),
            keyComponents = listOf("PerformanceComparisonScreen", "PerformanceComparisonEngine"),
            keywords = listOf("performans", "karşılaştırma", "comparison", "plato", "plateau", "gelişim", "improvement", "top 5")
        ),
        AppFeatureSpec(
            route = "recovery",
            titleTr = "Akıllı Dinlenme ve Toparlanma",
            titleEn = "Smart Recovery & Readiness",
            category = "wellness",
            summaryTr = "Gerçek antrenman hacmi, sıklığı ve günlük uyku/yorgunluk/ağrı girişlerine dayalı tahmini kas toparlanma göstergeleri (Yeşil/Turuncu/Kırmızı). Tıbbi ölçüm değildir.",
            summaryEn = "Estimated muscle recovery indicators (Green/Orange/Red) based on recorded workout volume, frequency, and manual readiness/sleep logs. Not a medical measurement.",
            howToStepsTr = listOf(
                "Alt çubuktan Toparlanma sekmesini açın.",
                "Günlük uyku, yorgunluk, ağrı ve enerji durumunuzu kaydedin."
            ),
            keyComponents = listOf("RecoveryScreen", "RecoveryEngine", "ReadinessRepository"),
            keywords = listOf("toparlanma", "recovery", "dinlenme", "uyku", "sleep", "yorgunluk", "ağrı", "hazırlık", "readiness")
        ),
        AppFeatureSpec(
            route = "nutrition",
            titleTr = "Beslenme ve Makro Takibi",
            titleEn = "Nutrition & Macro Tracking",
            category = "wellness",
            summaryTr = "Günlük kalori, protein, karbonhidrat, yağ, lif ve su takibi; 4 öğün kategorisi, aranabilir besin veritabanı, özel besinler, kayıtlı öğünler, beslenme AI koçu ve AI Yemek Analizi bağlantısı.",
            summaryEn = "Daily calories, protein, carbs, fat, fiber, and water tracking; 4 meal categories, searchable food database, custom foods, saved meals, nutrition AI coach, and link to AI Meal Photo Analysis.",
            howToStepsTr = listOf(
                "Alt çubuktan Beslenme sekmesini açın.",
                "Öğünlere besin ekleyin, su miktarını güncelleyin veya hedeflerinizi düzenleyin."
            ),
            keyComponents = listOf("NutritionScreen", "NutritionRepository", "NutritionAiService", "NutritionAnalyticsEngine"),
            keywords = listOf("beslenme", "nutrition", "kalori", "makro", "macro", "protein", "su", "water", "öğün", "diyet")
        ),
        AppFeatureSpec(
            route = "ai_meal_analysis",
            titleTr = "AI Yemek Analizi",
            titleEn = "AI Meal Photo Analysis",
            category = "ai",
            summaryTr = "Kamera veya galeriden yemek fotoğrafı yükleyerek Gemini Vision ile tahmini porsiyon ve makro değerleri çıkarır; kaydetmeden önce her değeri düzenlemenize izin verir.",
            summaryEn = "Analyzes food photos from camera or gallery using Gemini Vision to estimate portions and macros; all values are editable estimates before saving.",
            howToStepsTr = listOf(
                "Beslenme ekranından AI Yemek Analizi düğmesine dokunun.",
                "Kamera veya galeri seçip fotoğrafı analiz edin, gerekirse porsiyonları düzeltip öğüne kaydedin."
            ),
            keyComponents = listOf("AiMealAnalysisScreen", "MealPhotoAiService", "AiMealRepository"),
            keywords = listOf("yemek analizi", "fotoğraf", "photo", "camera", "kamera", "meal analysis", "vision", "kalori tahmin")
        ),
        AppFeatureSpec(
            route = "progress",
            titleTr = "Gelişim (İstatistikler, Rekorlar, Geçmiş & Ölçümler)",
            titleEn = "Progress (Charts, Records, History & Measurements)",
            category = "analytics",
            summaryTr = "Vücut ölçümleri (kilo, yağ oranı, göğüs, bel, kol, uyluk), kişisel rekorlar listesi, geçmiş antrenmanlar ve egzersiz bazlı ilerleme grafikleri.",
            summaryEn = "Body measurements (weight, body fat, chest, waist, arm, thigh), personal records list, workout history, and exercise progression charts.",
            howToStepsTr = listOf(
                "Alt çubuktan Gelişim sekmesini açın.",
                "Üst sekmelerden Özet/Grafikler, Rekorlar, Geçmiş veya Vücut Ölçümleri bölümlerine geçin."
            ),
            keyComponents = listOf("ProgressScreen", "GymRepository"),
            keywords = listOf("gelişim", "progress", "istatistik", "statistics", "rekor", "pr", "ölçüm", "measurement", "geçmiş", "history", "grafik", "chart")
        ),
        AppFeatureSpec(
            route = "achievements",
            titleTr = "Rozetler ve Başarımlar",
            titleEn = "Badges & Achievements",
            category = "engagement",
            summaryTr = "Gerçek antrenman kayıtlarına bağlı 17 başarım rozeti (antrenman sayısı, haftalık hedef, kas tutarlılığı, PR ve seri). Açık rozetler renkli, kilitli rozetler gri tonlu görünür; yeni rozette kutlama animasyonu gösterilir.",
            summaryEn = "17 badges unlocked solely from real workouts (workout counts, weekly goals, muscle consistency, PRs, streaks). Unlocked in color, locked in grayscale, with celebratory overlay.",
            howToStepsTr = listOf(
                "Profil ekranındaki Başarımlar / Rozetler kartına dokunun."
            ),
            keyComponents = listOf("AchievementsScreen", "BadgeEngine", "AchievementRepository", "AchievementController"),
            keywords = listOf("rozet", "badge", "başarım", "achievement", "seri", "streak", "kupa")
        ),
        AppFeatureSpec(
            route = "profile",
            titleTr = "Profil ve Ayarlar",
            titleEn = "Profile & Settings",
            category = "settings",
            summaryTr = "Görünen ad, haftalık hedef gün, ağırlık birimi (kg/lb), varsayılan dinlenme süresi, antrenman profili (yaş/boy/kilo/seviye/ekipman/sakatlık), Sesli Asistan ayarları (TR/EN, hız, sessiz mod), beslenme hedefleri, rozetler ve Huawei Health izin tercihleri.",
            summaryEn = "Display name, weekly goal days, unit (kg/lb), default rest timer, training profile (age/height/weight/experience/equipment/injuries), Voice Assistant settings (TR/EN, speed, silent mode), nutrition targets, badges, and Huawei Health scope preferences.",
            howToStepsTr = listOf(
                "Alt çubuktan Profil sekmesini açın.",
                "Tercihler, Antrenman Profili, Sesli Asistan, Beslenme Hedefleri veya Huawei Health bölümlerini güncelleyin."
            ),
            keyComponents = listOf("ProfileScreen", "VoiceSettingsStore", "HuaweiHealthRepository", "GymRepository"),
            keywords = listOf("profil", "profile", "ayar", "settings", "birim", "unit", "kg", "lb", "dinlenme", "hedef", "goal", "huawei", "sesli asistan", "çıkış", "logout")
        ),
        AppFeatureSpec(
            route = "ai_assistant",
            titleTr = "AI Asistan",
            titleEn = "AI App Assistant",
            category = "ai",
            summaryTr = "Uygulamanın tüm özelliklerini bilen, Türkçe ve İngilizce sesli/yazılı sohbet eden, ekranlara doğrudan yönlendiren, ayar değişikliği öncesi onay isteyen ve gelecek özellik fikirleri / AI Studio geliştirme promptları üreten etkileşimli rehber.",
            summaryEn = "Interactive bilingual (TR/EN) AI guide with voice/text input, direct screen navigation, confirmation before changing settings, and feature brainstorming / AI Studio prompt generation.",
            howToStepsTr = listOf(
                "Alt çubuktan AI Asistan sekmesini açın.",
                "Soru yazın veya mikrofon simgesiyle konuşun; sohbet geçmişiniz Firestore ile senkronize edilir."
            ),
            keyComponents = listOf("AppAssistantScreen", "AppAssistantAiService", "AssistantRepository", "AppAssistantController"),
            keywords = listOf("ai asistan", "assistant", "asistan", "yardım", "help", "rehber", "prompt", "sohbet", "chat")
        )
    )

    val missingOrLimitedFeatures: List<MissingFeatureSpec> = listOf(
        MissingFeatureSpec(
            "Huawei Health gerçek veri senkronizasyonu",
            "Live Huawei Health sync",
            "Yalnızca izin tercihleri ve ortam tanılama mevcut; canlı senkronizasyon Huawei geliştirici onayı ve SDK entegrasyonu gerektiriyor."
        ),
        MissingFeatureSpec(
            "Gelişmiş interval / EMOM / Tabata / AMRAP zamanlayıcı",
            "Advanced EMOM/Tabata/AMRAP timer",
            "Şu an yalnızca set arası geri sayım dinlenme sayacı bulunuyor."
        ),
        MissingFeatureSpec(
            "Sosyal özellikler, arkadaş ekleme ve liderlik tablosu",
            "Social feed, friends & leaderboards",
            "Mevcut değil; tüm kullanıcı verileri gizli ve yalnızca hesap sahibine izole."
        ),
        MissingFeatureSpec(
            "Barkod okuyucu ile besin ekleme",
            "Barcode scanner for food logging",
            "Mevcut değil; manuel arama, özel besin ve AI fotoğraf analizi destekleniyor."
        ),
        MissingFeatureSpec(
            "Plaka hesaplayıcı (barbell plate calculator)",
            "Barbell plate calculator",
            "Mevcut değil."
        ),
        MissingFeatureSpec(
            "Egzersiz video/GIF gösterimleri",
            "Exercise demo videos/GIFs",
            "Mevcut değil; metin açıklamaları ve form ipuçları yer alıyor."
        ),
        MissingFeatureSpec(
            "Wear OS / akıllı saat uygulaması",
            "Wear OS companion app",
            "Mevcut değil."
        ),
        MissingFeatureSpec(
            "Kas Haritası üzerinde canlı toparlanma ısı haritası (renkli yorgunluk katmanı)",
            "Live recovery heatmap on Muscle Map",
            "Toparlanma ve Kas Haritası şu an ayrı ekranlarda; doğrudan tek haritada birleştirme henüz yok."
        ),
        MissingFeatureSpec(
            "Veri dışa aktarma (CSV / PDF) & bulut yedek indirme",
            "CSV/PDF data export",
            "Mevcut değil."
        ),
        MissingFeatureSpec(
            "Çevrimdışı AI yanıtları",
            "Offline AI inference",
            "Tüm AI modülleri (Akıllı Analiz, AI Yemek, Akıllı Program, AI Asistan) internet ve Firebase AI Logic gerektirir."
        )
    )

    val validNavigationRoutes: Set<String> = features.filter { it.supportsDirectNav }.map { it.route }.toSet()

    fun screenTitle(route: String, english: Boolean = false): String {
        val spec = features.firstOrNull { it.route == route }
        return if (spec != null) (if (english) spec.titleEn else spec.titleTr) else "Gym Tracker"
    }

    fun searchFeatures(query: String): List<AppFeatureSpec> {
        val q = query.trim().lowercase()
        if (q.isBlank()) return features
        val tokens = q.split(Regex("\\s+")).filter { it.length >= 2 }
        return features.mapNotNull { spec ->
            val haystack = (
                spec.route + " " + spec.titleTr + " " + spec.titleEn + " " +
                    spec.summaryTr + " " + spec.summaryEn + " " + spec.keywords.joinToString(" ")
                ).lowercase()
            val score = if (q in haystack) 10 else tokens.count { it in haystack }
            if (score > 0) score to spec else null
        }.sortedByDescending { it.first }.map { it.second }.take(5)
    }

    fun buildCompactKnowledgePrompt(): String = buildString {
        appendLine("MEVCUT (UYGULANMIŞ) ÖZELLİKLER VE ROTALAR:")
        features.forEach { f ->
            appendLine("- route=`${f.route}` | ${f.titleTr} (${f.titleEn}): ${f.summaryTr} [Bileşenler: ${f.keyComponents.joinToString(", ")}]")
        }
        appendLine()
        appendLine("HENÜZ MEVCUT OLMAYAN / KISITLI ÖZELLİKLER (ASLA VAR GİBİ DAVRANMA):")
        missingOrLimitedFeatures.forEach { m ->
            appendLine("- ${m.nameTr} (${m.nameEn}): ${m.notesTr}")
        }
    }

    fun suggestedQuestionsForRoute(route: String): List<String> = when (route) {
        "workout" -> listOf(
            "Dinlenme süresini nasıl değiştirebilirim?",
            "Sesli antrenman asistanını nasıl kullanırım?",
            "EMOM / Tabata zamanlayıcı ekleyebilir miyiz? Prompt yaz",
            "Why is my workout saving as a draft?"
        )
        "my_programs" -> listOf(
            "Süperset nasıl oluşturulur?",
            "Bir günü başka bir güne nasıl kopyalarım?",
            "Programı aktif yapınca eski antrenmanlarım silinir mi?",
            "Özel egzersiz ekleme adımları neler?"
        )
        "muscle_map", "muscle_frequency" -> listOf(
            "Kas sıklığı analizi nerede?",
            "Daha gelişmiş bir kas haritası nasıl yapabiliriz?",
            "Toparlanma verilerini haritaya bağlamak için AI Studio promptu yaz",
            "Which muscle groups can I track?"
        )
        "ai_analysis", "performance_comparison", "progress" -> listOf(
            "İstatistiklerimi özetle",
            "Performans platosu nasıl tespit ediliyor?",
            "İstatistik sayfasını nasıl geliştirebiliriz?",
            "CSV/PDF dışa aktarma özelliği mevcut mu?"
        )
        "nutrition", "ai_meal_analysis" -> listOf(
            "AI Yemek Analizi ne kadar doğru?",
            "Barkod okuyucu var mı, nasıl ekleyebiliriz?",
            "Bugünkü beslenme özetimi göster",
            "Su hedefimi nasıl değiştiririm?"
        )
        "recovery" -> listOf(
            "Toparlanma renkleri ne anlama geliyor?",
            "Huawei Health uyku senkronizasyonu neden çalışmıyor?",
            "Hangi verilerle toparlanma tahmini yapılıyor?",
            "How can I log my sleep manually?"
        )
        "profile" -> listOf(
            "Ağırlık birimini lb yap",
            "Haftalık hedefimi 5 güne çıkar",
            "Eksik olan özellikler neler?",
            "What settings can I customize?"
        )
        else -> listOf(
            "Uygulamadaki tüm özellikleri özetle",
            "Özel program ve süperset nasıl oluştururum?",
            "Hangi özellikler şu an eksik?",
            "İstatistiklerimi göster ve öneri ver",
            "Can we add a new workout timer? Write a prompt"
        )
    }
}
