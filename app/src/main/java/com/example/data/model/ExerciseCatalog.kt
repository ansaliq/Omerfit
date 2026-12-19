package com.example.data.model

object ExerciseCatalog {

    val builtInExercises: List<ExerciseCatalogItem> = listOf(
        // GÖĞÜS (CHEST)
        ExerciseCatalogItem(
            id = "bench_press",
            name = "Barbell Bench Press",
            muscleGroup = MuscleGroup.CHEST,
            equipment = "Halter & Sehpa",
            targetMuscles = "Orta göğüs, ön omuz, triceps",
            description = "Düz sehpada temel itiş hareketi. Genel göğüs kütlesi ve maksimum üst vücut kuvveti geliştirir.",
            formTips = "Kürek kemiklerini geriye sıkıştır, ayakları yere sağlam bas ve barı kontrollü şekilde göğüs orta çizgisine indir."
        ),
        ExerciseCatalogItem(
            id = "incline_db_press",
            name = "Incline Dumbbell Press",
            muscleGroup = MuscleGroup.CHEST,
            equipment = "Dambıl & Eğimli Sehpa",
            targetMuscles = "Üst göğüs, ön omuz, triceps",
            description = "30–45 derece eğimli sehpada yapılan üst göğüs odaklı itiş hareketi. Göğüs dolgunluğunu artırır.",
            formTips = "Dirsekleri vücuda yaklaşık 45 derece açıda tutarak dambılları yukarıda birbirine kontrollü yaklaştır."
        ),
        ExerciseCatalogItem(
            id = "incline_barbell_press",
            name = "Incline Barbell Press",
            muscleGroup = MuscleGroup.CHEST,
            equipment = "Halter & Eğimli Sehpa",
            targetMuscles = "Üst göğüs, ön deltoid",
            description = "Ağır yüklerle üst göğüs liflerini hedefleyen bileşik kuvvet egzersizi.",
            formTips = "Barı köprücük kemiğinin hemen altına indir ve sırt boşluğunu kontrollü koru."
        ),
        ExerciseCatalogItem(
            id = "dumbbell_fly",
            name = "Dumbbell Chest Fly",
            muscleGroup = MuscleGroup.CHEST,
            equipment = "Dambıl & Sehpa",
            targetMuscles = "Göğüs lifleri (izolasyon)",
            description = "Geniş açılışla göğüs kaslarını esneten ve orta hatta sıkıştıran izolasyon hareketi.",
            formTips = "Dirseklerde hafif bükülmeyi sabit tut, omuzları zorlayacak kadar derine inme."
        ),
        ExerciseCatalogItem(
            id = "cable_crossover",
            name = "Cable Crossover",
            muscleGroup = MuscleGroup.CHEST,
            equipment = "Kablo İstasyonu",
            targetMuscles = "İç ve alt göğüs",
            description = "Tüm hareket aralığında sürekli gerilim sağlayan kablo sıkıştırma hareketi.",
            formTips = "Hareketin en alt noktasında 1 saniye sıkıştırıp göğüs kasılmasını maksimuma çıkar."
        ),
        ExerciseCatalogItem(
            id = "chest_dips",
            name = "Chest Dips",
            muscleGroup = MuscleGroup.CHEST,
            equipment = "Paralel Bar",
            targetMuscles = "Alt göğüs, triceps, ön omuz",
            description = "Gövdeyi hafif öne eğerek yapılan güçlü vücut ağırlığı itiş egzersizi.",
            formTips = "Gövdeyi 15–20 derece öne eğ, omuzları kulaklardan uzak tutarak kontrollü yüksel."
        ),
        ExerciseCatalogItem(
            id = "push_up",
            name = "Şınav (Push-Up)",
            muscleGroup = MuscleGroup.CHEST,
            equipment = "Vücut Ağırlığı",
            targetMuscles = "Göğüs, core, triceps",
            description = "Isınma, dayanıklılık ve bitirici setler için temel vücut ağırlığı hareketi.",
            formTips = "Kalça ve omuzları düz bir çizgide tut, göğüs yere yaklaşana kadar in."
        ),

        // SIRT (BACK)
        ExerciseCatalogItem(
            id = "deadlift",
            name = "Barbell Deadlift",
            muscleGroup = MuscleGroup.BACK,
            equipment = "Halter",
            targetMuscles = "Alt sırt, trapez, kalça, arka bacak",
            description = "Tüm arka zinciri ve sırt kalınlığını geliştiren en kapsamlı kuvvet hareketi.",
            formTips = "Sırtı nötr tut, barı bacaklara yakın sürükle ve kalça itişiyle kilitlen."
        ),
        ExerciseCatalogItem(
            id = "lat_pulldown",
            name = "Lat Pulldown",
            muscleGroup = MuscleGroup.BACK,
            equipment = "Kablo İstasyonu",
            targetMuscles = "Latissimus dorsi, biceps",
            description = "Sırt genişliği (V-şekil) kazanmak için üstten çekiş hareketi.",
            formTips = "Önce omuzları aşağı bastır, barı göğüs üst kısmına çekerken geriye aşırı yaslanma."
        ),
        ExerciseCatalogItem(
            id = "barbell_row",
            name = "Barbell Bent-Over Row",
            muscleGroup = MuscleGroup.BACK,
            equipment = "Halter",
            targetMuscles = "Orta sırt, lat, rhomboid",
            description = "Sırt yoğunluğu ve çekiş gücü inşa eden temel serbest ağırlık hareketi.",
            formTips = "Gövdeyi yaklaşık 45 derece sabit tut, barı alt göğüs/karın bölgesine doğru çek."
        ),
        ExerciseCatalogItem(
            id = "seated_cable_row",
            name = "Seated Cable Row",
            muscleGroup = MuscleGroup.BACK,
            equipment = "Kablo İstasyonu",
            targetMuscles = "Orta sırt, lat, arka omuz",
            description = "Oturarak yapılan sürekli gerilimli yatay çekiş hareketi.",
            formTips = "Çekiş sonunda kürek kemiklerini birbirine yaklaştır, öne aşırı sarkma."
        ),
        ExerciseCatalogItem(
            id = "pull_up",
            name = "Barfiks (Pull-Up)",
            muscleGroup = MuscleGroup.BACK,
            equipment = "Barfiks Demiri",
            targetMuscles = "Geniş sırt, biceps, core",
            description = "Üst vücut göreceli kuvvetinin temel göstergesi olan dikey çekiş egzersizi.",
            formTips = "Tam asılı pozisyondan çeneni bar hizasına çıkar, sallanmadan kontrollü in."
        ),
        ExerciseCatalogItem(
            id = "single_arm_db_row",
            name = "One-Arm Dumbbell Row",
            muscleGroup = MuscleGroup.BACK,
            equipment = "Dambıl & Sehpa",
            targetMuscles = "Lat, orta sırt, core",
            description = "Sağ ve sol sırt simetrisini dengeleyen tek kol çekiş egzersizi.",
            formTips = "Dirseği kalça hizasına doğru çek, gövde rotasyonunu minimumda tut."
        ),
        ExerciseCatalogItem(
            id = "face_pull",
            name = "Face Pull",
            muscleGroup = MuscleGroup.BACK,
            equipment = "Kablo & Halat",
            targetMuscles = "Üst sırt, arka omuz, rotator cuff",
            description = "Postür düzeltme ve omuz sağlığı için kritik üst sırt çekişi.",
            formTips = "Halatı yüz hizasına çekerken dışa doğru açıp elleri şakak yanına getir."
        ),

        // OMUZ (SHOULDERS)
        ExerciseCatalogItem(
            id = "overhead_press",
            name = "Barbell Overhead Press",
            muscleGroup = MuscleGroup.SHOULDERS,
            equipment = "Halter",
            targetMuscles = "Ön ve yan omuz, triceps, core",
            description = "Ayakta yapılan temel dikey itiş hareketi; omuz kuvveti ve core stabilitesi kazandırır.",
            formTips = "Kalça ve karın kaslarını sıkı tut, bar baş hizasını geçince hafif öne yerleş."
        ),
        ExerciseCatalogItem(
            id = "db_shoulder_press",
            name = "Seated Dumbbell Press",
            muscleGroup = MuscleGroup.SHOULDERS,
            equipment = "Dambıl & Sehpa",
            targetMuscles = "Ön ve yan deltoid, triceps",
            description = "Omuz eklemi için doğal hareket açısı sunan oturarak itiş hareketi.",
            formTips = "Bel boşluğunu aşırı artırma, dambılları yukarıda çarpmadan kontrolle durdur."
        ),
        ExerciseCatalogItem(
            id = "lateral_raise",
            name = "Dumbbell Lateral Raise",
            muscleGroup = MuscleGroup.SHOULDERS,
            equipment = "Dambıl",
            targetMuscles = "Yan omuz (lateral deltoid)",
            description = "Geniş ve dolgun omuz görünümü için vazgeçilmez izolasyon egzersizi.",
            formTips = "Trapezleri devreye sokmadan ağırlıkları yana doğru omuz hizasına kaldır."
        ),
        ExerciseCatalogItem(
            id = "cable_lateral_raise",
            name = "Cable Lateral Raise",
            muscleGroup = MuscleGroup.SHOULDERS,
            equipment = "Kablo İstasyonu",
            targetMuscles = "Yan omuz",
            description = "Alt pozisyondan tepe noktasına kadar kesintisiz gerilim veren yan açış.",
            formTips = "Tek kolla yavaş negatif faz uygula ve tepe noktasında kısa bekle."
        ),
        ExerciseCatalogItem(
            id = "rear_delt_fly",
            name = "Rear Delt Fly",
            muscleGroup = MuscleGroup.SHOULDERS,
            equipment = "Dambıl veya Makine",
            targetMuscles = "Arka omuz (posterior deltoid)",
            description = "Üç boyutlu omuz dengesi ve sağlam duruş için arka omuz izolasyonu.",
            formTips = "Ağırlıktan çok kas hissine odaklan, kolları omuz hizasında dışa aç."
        ),
        ExerciseCatalogItem(
            id = "arnold_press",
            name = "Arnold Press",
            muscleGroup = MuscleGroup.SHOULDERS,
            equipment = "Dambıl & Sehpa",
            targetMuscles = "Ön ve yan deltoid",
            description = "Bilek rotasyonuyla ön ve yan omuz başlarını aynı anda çalıştıran itiş varyasyonu.",
            formTips = "Dönüş hareketini akıcı ve kontrollü yap, hızlı ivme kullanma."
        ),
        ExerciseCatalogItem(
            id = "upright_row",
            name = "EZ-Bar Upright Row",
            muscleGroup = MuscleGroup.SHOULDERS,
            equipment = "EZ Bar",
            targetMuscles = "Yan omuz, üst trapez",
            description = "Omuz genişliğinden tutuşla trapez ve yan omuzları güçlendiren çekiş.",
            formTips = "Barı göğüs üst çizgisini geçmeyecek şekilde çek, dirsekleri yukarı yönlendir."
        ),

        // BİCEPS (BICEPS)
        ExerciseCatalogItem(
            id = "barbell_curl",
            name = "Barbell Biceps Curl",
            muscleGroup = MuscleGroup.BICEPS,
            equipment = "Halter",
            targetMuscles = "Biceps brachii, ön kol",
            description = "Pazı kütlesi ve kuvveti için klasik temel bükülme egzersizi.",
            formTips = "Dirsekleri gövde yanında sabit tut, belden güç almadan kontrollü kaldır."
        ),
        ExerciseCatalogItem(
            id = "hammer_curl",
            name = "Dumbbell Hammer Curl",
            muscleGroup = MuscleGroup.BICEPS,
            equipment = "Dambıl",
            targetMuscles = "Brachialis, brachioradialis, biceps",
            description = "Nötr tutuşla kol kalınlığını ve ön kol gücünü artıran egzersiz.",
            formTips = "Avuç içleri birbirine bakacak şekilde dambılları omuz hizasına kaldır."
        ),
        ExerciseCatalogItem(
            id = "incline_db_curl",
            name = "Incline Dumbbell Curl",
            muscleGroup = MuscleGroup.BICEPS,
            equipment = "Dambıl & Eğimli Sehpa",
            targetMuscles = "Biceps uzun baş",
            description = "Eğimli pozisyonda biceps kasını maksimum esneme aralığında çalıştırır.",
            formTips = "Omuzları sehpaya yaslı tut, indiriş fazını 2–3 saniyede tamamla."
        ),
        ExerciseCatalogItem(
            id = "preacher_curl",
            name = "Preacher Curl",
            muscleGroup = MuscleGroup.BICEPS,
            equipment = "EZ Bar / Dambıl & Sehpa",
            targetMuscles = "Biceps kısa baş",
            description = "Momentum kullanımını sıfırlayarak izole biceps kasılması sağlar.",
            formTips = "Dirsekleri sehpaya tam oturt, en alt noktada kontrollü gerginlik bırak."
        ),
        ExerciseCatalogItem(
            id = "cable_biceps_curl",
            name = "Cable Biceps Curl",
            muscleGroup = MuscleGroup.BICEPS,
            equipment = "Kablo İstasyonu",
            targetMuscles = "Biceps brachii",
            description = "Hareket boyunca sürekli gerilim sağlayan kablo pazı bükülmesi.",
            formTips = "Tepe noktasında 1 saniye sıkıştırıp kontrollü indir."
        ),

        // TRİCEPS (TRICEPS)
        ExerciseCatalogItem(
            id = "triceps_pushdown",
            name = "Cable Triceps Pushdown",
            muscleGroup = MuscleGroup.TRICEPS,
            equipment = "Kablo & Halat/Bar",
            targetMuscles = "Triceps lateral ve medial baş",
            description = "Arka kol için yüksek kontrollü izolasyon ve sıkıştırma hareketi.",
            formTips = "Dirsekleri gövdeye sabitle, aşağıda kolları tamamen açarak halatı yanlara ayır."
        ),
        ExerciseCatalogItem(
            id = "skull_crusher",
            name = "EZ-Bar Skull Crusher",
            muscleGroup = MuscleGroup.TRICEPS,
            equipment = "EZ Bar & Sehpa",
            targetMuscles = "Triceps uzun baş",
            description = "Arka kol kütlesini belirgin şekilde artıran uzanarak itiş hareketi.",
            formTips = "Barı alın veya baş üstü hizasına kontrollü indir, dirsekleri aşırı açma."
        ),
        ExerciseCatalogItem(
            id = "overhead_triceps_ext",
            name = "Overhead Cable Extension",
            muscleGroup = MuscleGroup.TRICEPS,
            equipment = "Kablo & Halat",
            targetMuscles = "Triceps uzun baş",
            description = "Omuz üstü esneme pozisyonuyla arka kol hacmini maksimize eder.",
            formTips = "Kaburgaları dışa fırlatma, core kaslarını sıkı tutarak dirseklerden aç."
        ),
        ExerciseCatalogItem(
            id = "close_grip_bench",
            name = "Close-Grip Bench Press",
            muscleGroup = MuscleGroup.TRICEPS,
            equipment = "Halter & Sehpa",
            targetMuscles = "Triceps, iç göğüs",
            description = "Ağır yükle arka kol kuvveti geliştiren bileşik itiş hareketi.",
            formTips = "Elleri omuz genişliğinde tut, dirsekleri gövdeye yakın indir."
        ),
        ExerciseCatalogItem(
            id = "triceps_dips",
            name = "Bench / Parallel Triceps Dips",
            muscleGroup = MuscleGroup.TRICEPS,
            equipment = "Paralel Bar / Sehpa",
            targetMuscles = "Triceps, ön omuz",
            description = "Gövdeyi dik tutarak yapılan güçlü arka kol vücut ağırlığı egzersizi.",
            formTips = "Dirsekleri geriye yönlendir ve omuzları aşağıda sabit tut."
        ),

        // BACAK (LEGS)
        ExerciseCatalogItem(
            id = "back_squat",
            name = "Barbell Back Squat",
            muscleGroup = MuscleGroup.LEGS,
            equipment = "Halter & Rack",
            targetMuscles = "Quadriceps, kalça, hamstring, core",
            description = "Alt vücut kuvvetinin ve metabolik gelişimin temel direği olan çömelme hareketi.",
            formTips = "Göğsü dik tut, dizleri ayak parmak yönünde aç ve paralel altına kontrollü in."
        ),
        ExerciseCatalogItem(
            id = "leg_press",
            name = "Leg Press",
            muscleGroup = MuscleGroup.LEGS,
            equipment = "Leg Press Makinesi",
            targetMuscles = "Quadriceps, kalça",
            description = "Bel yükünü azaltarak bacaklarda yüksek hacim ve ağırlık çalışması sağlar.",
            formTips = "En alt noktada kalçanın sehpadan kalkmasına izin verme, dizleri yukarıda kilitleme."
        ),
        ExerciseCatalogItem(
            id = "romanian_deadlift",
            name = "Romanian Deadlift (RDL)",
            muscleGroup = MuscleGroup.LEGS,
            equipment = "Halter veya Dambıl",
            targetMuscles = "Arka bacak (hamstring), kalça",
            description = "Kalça menteşesi mekaniğiyle arka bacak esnekliğini ve kütlesini geliştirir.",
            formTips = "Dizleri hafif bükülü sabitle, kalçayı geriye iterek barı kaval kemiğine yakın indir."
        ),
        ExerciseCatalogItem(
            id = "bulgarian_split_squat",
            name = "Bulgarian Split Squat",
            muscleGroup = MuscleGroup.LEGS,
            equipment = "Dambıl & Sehpa",
            targetMuscles = "Quadriceps, kalça, denge",
            description = "Tek bacak kuvvet dengesini ve kalça gelişimini üst seviyeye taşır.",
            formTips = "Ön ayak tabanının tamamıyla itiş yap, gövdeyi kontrollü dik tut."
        ),
        ExerciseCatalogItem(
            id = "leg_extension",
            name = "Leg Extension",
            muscleGroup = MuscleGroup.LEGS,
            equipment = "Makine",
            targetMuscles = "Quadriceps (izolasyon)",
            description = "Ön bacak kaslarını izole ederek belirginlik ve dayanıklılık kazandırır.",
            formTips = "Tepe noktasında 1 saniye sıkıştırıp kontrollü negatif faz uygula."
        ),
        ExerciseCatalogItem(
            id = "lying_leg_curl",
            name = "Lying Leg Curl",
            muscleGroup = MuscleGroup.LEGS,
            equipment = "Makine",
            targetMuscles = "Arka bacak (hamstring)",
            description = "Diz eklemi bükülmesiyle arka bacak liflerini doğrudan hedefleyen izolasyon.",
            formTips = "Kalçayı mindere bastırarak topukları kontrollü şekilde kalçaya çek."
        ),
        ExerciseCatalogItem(
            id = "standing_calf_raise",
            name = "Standing Calf Raise",
            muscleGroup = MuscleGroup.LEGS,
            equipment = "Makine / Dambıl",
            targetMuscles = "Gastrocnemius (kalf)",
            description = "Baldır kaslarını tam esneme ve tepe kasılmasıyla güçlendiren hareket.",
            formTips = "Alt noktada 1 saniye esnet, yukarıda ayak ucunda tam yükselip bekle."
        ),

        // KARIN (ABS)
        ExerciseCatalogItem(
            id = "hanging_leg_raise",
            name = "Hanging Leg Raise",
            muscleGroup = MuscleGroup.ABS,
            equipment = "Barfiks Demiri",
            targetMuscles = "Alt karın, kalça fleksörleri, core",
            description = "Asılı kalarak yapılan en etkili alt karın ve core kontrol egzersizi.",
            formTips = "Sallanmayı durdur, pelvisi yukarı kıvırarak bacakları kontrollü kaldır."
        ),
        ExerciseCatalogItem(
            id = "cable_crunch",
            name = "Cable Crunch",
            muscleGroup = MuscleGroup.ABS,
            equipment = "Kablo & Halat",
            targetMuscles = "Rectus abdominis",
            description = "Ağırlık artırımı yapılabilen en iyi karın kası hipertrofi egzersizi.",
            formTips = "Kalçayı sabit tutup omurgayı kıvırarak dirsekleri dizlere yaklaştır."
        ),
        ExerciseCatalogItem(
            id = "plank",
            name = "Plank",
            muscleGroup = MuscleGroup.ABS,
            equipment = "Vücut Ağırlığı",
            targetMuscles = "Derin core, transversus abdominis",
            description = "Omurga stabilitesi ve izometrik karın dayanıklılığı için temel egzersiz.",
            formTips = "Kalçayı düşürme veya yükseltme; nefesini düzenli tutarak tüm gövdeyi sık."
        ),
        ExerciseCatalogItem(
            id = "russian_twist",
            name = "Russian Twist",
            muscleGroup = MuscleGroup.ABS,
            equipment = "Ağırlık Plakası / Vücut Ağırlığı",
            targetMuscles = "Oblik (yan karın), core",
            description = "Dönüşlü core gücü ve yan karın belirginliği için dinamik egzersiz.",
            formTips = "Sırtı düz tut, yalnızca kolları değil göğüs kafesini sağa ve sola döndür."
        ),
        ExerciseCatalogItem(
            id = "ab_wheel_rollout",
            name = "Ab Wheel Rollout",
            muscleGroup = MuscleGroup.ABS,
            equipment = "Karın Tekerleği",
            targetMuscles = "Tüm core, alt sırt stabilitesi",
            description = "Yüksek gerilimli anti-ekstansiyon core güçlendirme egzersizi.",
            formTips = "Bel çukurlaşmadan gidebildiğin kadar açıl, karın kaslarıyla geri çek."
        ),
        ExerciseCatalogItem(
            id = "bicycle_crunch",
            name = "Bicycle Crunch",
            muscleGroup = MuscleGroup.ABS,
            equipment = "Vücut Ağırlığı",
            targetMuscles = "Üst/alt karın ve oblikler",
            description = "Akıcı ritimde çapraz karın kaslarını aktive eden bitirici egzersiz.",
            formTips = "Hızlı değil yavaş ve kontrollü uygulayarak her tekrarda omuzu yerden kes."
        )
    )

    val quickTemplates: List<WorkoutTemplate> = listOf(
        WorkoutTemplate(
            id = "push_day",
            title = "İtiş (Göğüs, Omuz, Triceps)",
            subtitle = "5 egzersiz · Güç ve hacim odaklı",
            muscleGroups = listOf(MuscleGroup.CHEST, MuscleGroup.SHOULDERS, MuscleGroup.TRICEPS),
            exerciseIds = listOf("bench_press", "incline_db_press", "lateral_raise", "cable_crossover", "triceps_pushdown")
        ),
        WorkoutTemplate(
            id = "pull_day",
            title = "Çekiş (Sırt, Biceps)",
            subtitle = "5 egzersiz · Genişlik ve kalınlık",
            muscleGroups = listOf(MuscleGroup.BACK, MuscleGroup.BICEPS),
            exerciseIds = listOf("lat_pulldown", "barbell_row", "seated_cable_row", "face_pull", "barbell_curl")
        ),
        WorkoutTemplate(
            id = "leg_day",
            title = "Bacak & Karın",
            subtitle = "5 egzersiz · Alt vücut kuvveti",
            muscleGroups = listOf(MuscleGroup.LEGS, MuscleGroup.ABS),
            exerciseIds = listOf("back_squat", "romanian_deadlift", "leg_press", "lying_leg_curl", "hanging_leg_raise")
        ),
        WorkoutTemplate(
            id = "full_body",
            title = "Tüm Vücut (Full Body)",
            subtitle = "5 egzersiz · Dengeli temel program",
            muscleGroups = listOf(MuscleGroup.CHEST, MuscleGroup.BACK, MuscleGroup.LEGS, MuscleGroup.SHOULDERS, MuscleGroup.ABS),
            exerciseIds = listOf("back_squat", "bench_press", "barbell_row", "overhead_press", "plank")
        )
    )

    fun findById(id: String): ExerciseCatalogItem? =
        builtInExercises.firstOrNull { it.id == id }
}
