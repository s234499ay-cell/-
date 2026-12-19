package com.example.data

import com.example.model.AppConfig
import com.example.model.AyahEntry
import com.example.model.CityOption
import com.example.model.DhikrCategory
import com.example.model.DhikrItem
import com.example.model.DhikrSubcategory
import com.example.model.FeaturedItem
import com.example.model.PrayerRuling
import com.example.model.QuranCatalogItem
import com.example.model.SurahEntry

object DefaultIslamicContent {

    val defaultHomeConfig = AppConfig(
        id = "home",
        configType = "home",
        titleAr = "يقين",
        titleEn = "يقين",
        bodyAr = "تطبيق إسلامي شامل يجمع القرآن الكريم والأذكار وأحكام الصلاة والقبلة.",
        bodyEn = "A comprehensive Islamic companion for Quran, Adhkar, Prayer Rulings, and Qibla.",
        dailyDhikrText = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ",
        dailyDhikrSource = "متفق عليه",
        sectionOrder = listOf("quran", "adhkar", "prayer_rulings", "qibla"),
        hiddenSections = emptyList()
    )

    val defaultAboutConfig = AppConfig(
        id = "about",
        configType = "about",
        titleAr = "يقين",
        titleEn = "يقين",
        titleFr = "يقين",
        titleTr = "يقين",
        titleId = "يقين",
        titleUr = "يقين",
        bodyAr = "تطبيق «يقين» هو تطبيق إسلامي شامل مصمم بواجهة عصرية وهادئة ومنظمة، يجمع أهم ما يحتاج إليه المسلم في يومه من القرآن الكريم والأذكار وأحكام الصلاة وبوصلة القبلة الدقيقة والإشعارات الدينية.",
        bodyEn = "Yaqeen is a comprehensive Islamic application designed with a calm, modern, and clutter-free interface, bringing together the Noble Quran, daily Adhkar, prayer rulings, accurate Qibla compass, and prayer notifications.",
        bodyFr = "Yaqeen est une application islamique complète conçue avec une interface calme et moderne réunissant le Coran, les Adhkar, les règles de prière et la Qibla.",
        bodyTr = "Yaqeen, Kur'an-ı Kerim, günlük zikirler, namaz hükümleri ve hassas Kıble pusulasını sakin ve düzenli bir arayüzde birleştiren kapsamlı bir İslami uygulamadır.",
        bodyId = "Yaqeen adalah aplikasi Islami terpadu dengan antarmuka tenang yang menghimpun Al-Qur'an, Dzikir, hukum shalat, dan kompas Kiblat akurat.",
        bodyUr = "یقین ایک جامع اسلامی ایپ ہے جو قرآنِ مجید، روزمرہ اذکار، نماز کے احکام اور درست سمتِ قبلہ کو پرسکون انداز میں یکجا کرتی ہے۔",
        goalAr = "تسهيل وصول المسلم إلى العبادة اليومية والمحتوى الشرعي الموثوق بعيداً عن التعقيد والزحام البصري، مع تمكين التخصيص وتعدد اللغات لجميع المستخدمين.",
        goalEn = "To provide Muslims with serene, distraction-free access to daily worship and verified Islamic guidance across multiple languages.",
        copyrightAr = "جميع حقوق التطبيق والمحتوى والتصميم محفوظة لتطبيق يقين © 2026. المصادر المستخدمة: نصوص القرآن الكريم برواية حفص عن عاصم، والأذكار الصحيحة من حصن المسلم، وحسابات المواقيت والقبلة الفلكية.",
        copyrightEn = "All application, content, and design rights reserved to Yaqeen © 2026. Sources: Noble Quran (Hafs), authentic Adhkar from Hisn al-Muslim, and astronomical Qibla/prayer calculations.",
        version = "1.0.0",
        contactEmail = "support@yaqeen.app"
    )

    val defaultFeaturedItems = listOf(
        FeaturedItem(
            id = "feat_morning_adhkar",
            titleAr = "أذكار الصباح والمساء",
            titleEn = "Morning & Evening Adhkar",
            titleFr = "Adhkar du matin et du soir",
            titleTr = "Sabah ve Akşam Zikirleri",
            titleId = "Dzikir Pagi & Petang",
            titleUr = "صبح و شام کے اذکار",
            summaryAr = "حصنك اليومي من الأذكار النبوية الصحيحة",
            summaryEn = "Your daily fortress of authentic prophetic remembrances",
            targetSection = "adhkar",
            sortOrder = 1L,
            visible = true
        ),
        FeaturedItem(
            id = "feat_surah_mulk",
            titleAr = "قراءة سورة الملك",
            titleEn = "Read Surah Al-Mulk",
            titleFr = "Lire Sourate Al-Mulk",
            titleTr = "Mülk Suresini Oku",
            titleId = "Baca Surah Al-Mulk",
            titleUr = "سورۃ الملک کی تلاوت",
            summaryAr = "المانعة من عذاب القبر — 30 آية",
            summaryEn = "30 Ayahs — Recommended every night",
            targetSection = "quran",
            sortOrder = 2L,
            visible = true
        )
    )

    val defaultQuranCatalog = listOf(
        QuranCatalogItem(
            id = "mushaf_hafs",
            titleAr = "مصحف المدينة برواية حفص",
            titleEn = "Madinah Mushaf (Hafs)",
            descriptionAr = "عرض السور والآيات بخط واضح مريح للعين",
            descriptionEn = "Clear, legible Uthmani-style Quran reading view",
            surahNumber = 1L,
            ayahCount = 114L,
            revelationType = "mushaf",
            sortOrder = 1L,
            visible = true
        ),
        QuranCatalogItem(
            id = "mushaf_juz_amma",
            titleAr = "جزء عمّ وقصار السور",
            titleEn = "Juz Amma & Short Surahs",
            descriptionAr = "وصول سريع للسور القصيرة للحفظ والمراجعة اليومية",
            descriptionEn = "Quick access to short Surahs for daily recitation and memorization",
            surahNumber = 112L,
            ayahCount = 37L,
            revelationType = "mushaf",
            sortOrder = 2L,
            visible = true
        )
    )

    val defaultDhikrCategories = listOf(
        DhikrCategory(
            id = "cat_morning_evening",
            titleAr = "أذكار الصباح والمساء",
            titleEn = "Morning & Evening",
            titleFr = "Matin & Soir",
            titleTr = "Sabah & Akşam",
            titleId = "Pagi & Petang",
            titleUr = "صبح و شام کے اذکار",
            iconKey = "sun",
            sortOrder = 1L,
            visible = true
        ),
        DhikrCategory(
            id = "cat_prayer_adhkar",
            titleAr = "أذكار بعد الصلاة",
            titleEn = "After Prayer Adhkar",
            titleFr = "Après la prière",
            titleTr = "Namaz Sonrası Zikirler",
            titleId = "Dzikir Setelah Shalat",
            titleUr = "نماز کے بعد کے اذکار",
            iconKey = "tasbih",
            sortOrder = 2L,
            visible = true
        ),
        DhikrCategory(
            id = "cat_sleep_wake",
            titleAr = "أذكار النوم والاستيقاظ",
            titleEn = "Sleep & Waking",
            titleFr = "Sommeil & Réveil",
            titleTr = "Uyku & Uyanma",
            titleId = "Tidur & Bangun",
            titleUr = "سونے اور جاگنے کے اذکار",
            iconKey = "moon",
            sortOrder = 3L,
            visible = true
        ),
        DhikrCategory(
            id = "cat_tasbih",
            titleAr = "التسابيح والاستغفار",
            titleEn = "Tasbih & Istighfar",
            titleFr = "Tasbih & Istighfar",
            titleTr = "Tesbih & İstiğfar",
            titleId = "Tasbih & Istighfar",
            titleUr = "تسبیح اور استغفار",
            iconKey = "heart",
            sortOrder = 4L,
            visible = true
        )
    )

    val defaultDhikrSubcategories = listOf(
        DhikrSubcategory(
            id = "sub_morning",
            categoryId = "cat_morning_evening",
            titleAr = "أذكار الصباح",
            titleEn = "Morning Remembrances",
            titleFr = "Adhkar du matin",
            titleTr = "Sabah Zikirleri",
            titleId = "Dzikir Pagi",
            titleUr = "صبح کے اذکار",
            sortOrder = 1L
        ),
        DhikrSubcategory(
            id = "sub_evening",
            categoryId = "cat_morning_evening",
            titleAr = "أذكار المساء",
            titleEn = "Evening Remembrances",
            titleFr = "Adhkar du soir",
            titleTr = "Akşam Zikirleri",
            titleId = "Dzikir Petang",
            titleUr = "شام کے اذکار",
            sortOrder = 2L
        ),
        DhikrSubcategory(
            id = "sub_after_salam",
            categoryId = "cat_prayer_adhkar",
            titleAr = "أذكار التسليم",
            titleEn = "Immediately After Salam",
            titleFr = "Après le Salam",
            titleTr = "Selam Sonrası",
            titleId = "Setelah Salam",
            titleUr = "سلام کے فوراً بعد",
            sortOrder = 1L
        ),
        DhikrSubcategory(
            id = "sub_before_sleep",
            categoryId = "cat_sleep_wake",
            titleAr = "قبل النوم",
            titleEn = "Before Sleep",
            titleFr = "Avant de dormir",
            titleTr = "Uyumadan Önce",
            titleId = "Sebelum Tidur",
            titleUr = "سونے سے پہلے",
            sortOrder = 1L
        ),
        DhikrSubcategory(
            id = "sub_daily_tasbih",
            categoryId = "cat_tasbih",
            titleAr = "الباقيات الصالحات",
            titleEn = "Daily Tasbih",
            titleFr = "Tasbih quotidien",
            titleTr = "Günlük Tesbih",
            titleId = "Tasbih Harian",
            titleUr = "روزمرہ تسبیحات",
            sortOrder = 1L
        )
    )

    val defaultDhikrItems = listOf(
        DhikrItem(
            id = "dhikr_sayyid_istighfar",
            categoryId = "cat_morning_evening",
            subcategoryId = "sub_morning",
            arabicText = "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ",
            translationEn = "O Allah, You are my Lord, none has the right to be worshipped except You. You created me and I am Your servant...",
            reference = "رواه البخاري",
            hasCounter = false,
            targetCount = 1L,
            sortOrder = 1L
        ),
        DhikrItem(
            id = "dhikr_subhanallah_morning",
            categoryId = "cat_morning_evening",
            subcategoryId = "sub_morning",
            arabicText = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
            translationEn = "Glory be to Allah and praise Him.",
            reference = "رواه مسلم — 100 مرة",
            hasCounter = true,
            targetCount = 100L,
            sortOrder = 2L
        ),
        DhikrItem(
            id = "dhikr_bismillah_morning",
            categoryId = "cat_morning_evening",
            subcategoryId = "sub_morning",
            arabicText = "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ",
            translationEn = "In the name of Allah with whose name nothing on earth or in heaven can harm, and He is the All-Hearing, All-Knowing.",
            reference = "أبو داود والترمذي — 3 مرات",
            hasCounter = true,
            targetCount = 3L,
            sortOrder = 3L
        ),
        DhikrItem(
            id = "dhikr_evening_amsayna",
            categoryId = "cat_morning_evening",
            subcategoryId = "sub_evening",
            arabicText = "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ",
            translationEn = "We have reached the evening and at this very time all sovereignty belongs to Allah, and all praise is for Allah.",
            reference = "رواه مسلم",
            hasCounter = false,
            targetCount = 1L,
            sortOrder = 1L
        ),
        DhikrItem(
            id = "dhikr_after_prayer_istighfar",
            categoryId = "cat_prayer_adhkar",
            subcategoryId = "sub_after_salam",
            arabicText = "أَسْتَغْفِرُ اللَّهَ (ثلاثاً)، اللَّهُمَّ أَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ، تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْإِكْرَامِ",
            translationEn = "I seek Allah's forgiveness (3x). O Allah, You are Peace and from You comes peace.",
            reference = "رواه مسلم",
            hasCounter = true,
            targetCount = 3L,
            sortOrder = 1L
        ),
        DhikrItem(
            id = "dhikr_after_prayer_tasbih_33",
            categoryId = "cat_prayer_adhkar",
            subcategoryId = "sub_after_salam",
            arabicText = "سُبْحَانَ اللَّهِ، وَالْحَمْدُ لِلَّهِ، وَاللَّهُ أَكْبَرُ",
            translationEn = "Glory be to Allah, praise be to Allah, Allah is the Greatest (33 times each).",
            reference = "رواه مسلم",
            hasCounter = true,
            targetCount = 33L,
            sortOrder = 2L
        ),
        DhikrItem(
            id = "dhikr_sleep_bismika",
            categoryId = "cat_sleep_wake",
            subcategoryId = "sub_before_sleep",
            arabicText = "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا",
            translationEn = "In Your name, O Allah, I die and I live.",
            reference = "رواه البخاري",
            hasCounter = false,
            targetCount = 1L,
            sortOrder = 1L
        ),
        DhikrItem(
            id = "dhikr_salawat_10",
            categoryId = "cat_tasbih",
            subcategoryId = "sub_daily_tasbih",
            arabicText = "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ",
            translationEn = "O Allah, send prayers and peace upon our Prophet Muhammad.",
            reference = "صحيح مسلم",
            hasCounter = true,
            targetCount = 10L,
            sortOrder = 1L
        )
    )

    val defaultPrayerRulings = listOf(
        // Conditions
        PrayerRuling(
            id = "cond_taharah",
            category = "conditions",
            titleAr = "الطهارة من الحدث والنجاسة",
            titleEn = "Purification (Wudu & Cleanliness)",
            titleFr = "Pureté rituelle",
            titleTr = "Abdest ve Temizlik",
            titleId = "Suci dari Hadats & Najis",
            titleUr = "طہارت و پاکیزگی",
            bodyAr = "يشترط لصحة الصلاة رفع الحدث بالوضوء أو الغسل، وطهارة البدن والثوب والمكان من النجاسة.",
            bodyEn = "Valid prayer requires ritual purity (Wudu/Ghusl) and cleanliness of body, clothes, and place.",
            evidence = "«لا يقبل الله صلاة بغير طهور» — رواه مسلم",
            sortOrder = 1L
        ),
        PrayerRuling(
            id = "cond_time",
            category = "conditions",
            titleAr = "دخول الوقت",
            titleEn = "Entry of Prayer Time",
            titleFr = "Entrée de l'heure",
            titleTr = "Vaktin Girmesi",
            titleId = "Masuk Waktu Shalat",
            titleUr = "نماز کا وقت داخل ہونا",
            bodyAr = "لا تصح الصلاة المفروضة قبل دخول وقتها المحدد شرعاً.",
            bodyEn = "Obligatory prayers are only valid once their prescribed time begins.",
            evidence = "﴿إِنَّ الصَّلَاةَ كَانَتْ عَلَى الْمُؤْمِنِينَ كِتَابًا مَّوْقُوتًا﴾",
            sortOrder = 2L
        ),
        PrayerRuling(
            id = "cond_qibla",
            category = "conditions",
            titleAr = "استقبال القبلة",
            titleEn = "Facing the Qibla",
            titleFr = "Direction de la Qibla",
            titleTr = "Kıbleye Yönelmek",
            titleId = "Menghadap Kiblat",
            titleUr = "استقبالِ قبلہ",
            bodyAr = "التوجه نحو الكعبة المشرفة عند القدرة، ويستثنى العاجز أو صلاة النافلة على الراحلة في السفر.",
            bodyEn = "Facing the Kaaba in Makkah whenever able.",
            evidence = "﴿فَوَلِّ وَجْهَكَ شَطْرَ الْمَسْجِدِ الْحَرَامِ﴾",
            sortOrder = 3L
        ),
        // Pillars
        PrayerRuling(
            id = "pillar_niyyah_takbir",
            category = "pillars",
            titleAr = "تكبيرة الإحرام والقيام",
            titleEn = "Opening Takbir & Standing",
            titleFr = "Takbir d'ouverture et station debout",
            titleTr = "İftitah Tekbiri ve Kıyam",
            titleId = "Takbiratul Ihram & Berdiri",
            titleUr = "تکبیر تحریمہ اور قیام",
            bodyAr = "قول «الله أكبر» عند افتتاح الصلاة، والقيام في الفرض لمن استطاع.",
            bodyEn = "Saying 'Allahu Akbar' to begin prayer and standing in obligatory prayer if able.",
            evidence = "«تحريمها التكبير وتحليلها التسليم»",
            sortOrder = 1L
        ),
        PrayerRuling(
            id = "pillar_fatihah",
            category = "pillars",
            titleAr = "قراءة الفاتحة",
            titleEn = "Reciting Al-Fatihah",
            titleFr = "Récitation d'Al-Fatihah",
            titleTr = "Fatiha Okumak",
            titleId = "Membaca Al-Fatihah",
            titleUr = "سورۃ فاتحہ کی قراءت",
            bodyAr = "قراءة سورة الفاتحة في كل ركعة ركن لا تصح الصلاة بدونه.",
            bodyEn = "Reciting Surah Al-Fatihah in every rak'ah.",
            evidence = "«لا صلاة لمن لم يقرأ بفاتحة الكتاب» — متفق عليه",
            sortOrder = 2L
        ),
        PrayerRuling(
            id = "pillar_ruku_sujud",
            category = "pillars",
            titleAr = "الركوع والسجود والطمأنينة",
            titleEn = "Ruku, Sujud & Tranquility",
            titleFr = "Inclinaison, Prosternation et Sérénité",
            titleTr = "Rükû, Secde ve Tadil-i Erkân",
            titleId = "Ruku, Sujud & Tuma'ninah",
            titleUr = "رکوع، سجود اور اطمینان",
            bodyAr = "الركوع، والاعتدال منه، والسجود على الأعضاء السبعة، والجلوس بين السجدتين مع الطمأنينة في كل ركن.",
            bodyEn = "Bowing, standing straight, prostrating on seven bones, and pausing calmly in every posture.",
            evidence = "حديث المسيء صلاته — متفق عليه",
            sortOrder = 3L
        ),
        // Obligations
        PrayerRuling(
            id = "oblig_tasbih",
            category = "obligations",
            titleAr = "التسبيح في الركوع والسجود",
            titleEn = "Tasbih in Ruku & Sujud",
            titleFr = "Tasbih en Ruku et Sujud",
            titleTr = "Rükû ve Secde Tesbihleri",
            titleId = "Tasbih Ruku & Sujud",
            titleUr = "رکوع و سجود کی تسبیحات",
            bodyAr = "قول «سبحان ربي العظيم» في الركوع، و«سبحان ربي الأعلى» في السجود، و«رب اغفر لي» بين السجدتين.",
            bodyEn = "Saying 'Subhana Rabbiyal-Azim' in Ruku, 'Subhana Rabbiyal-A'la' in Sujud, and 'Rabbighfir li' between prostrations.",
            sortOrder = 1L
        ),
        PrayerRuling(
            id = "oblig_tashahhud_first",
            category = "obligations",
            titleAr = "التشهد الأول والجلوس له",
            titleEn = "First Tashahhud",
            titleFr = "Premier Tashahhud",
            titleTr = "İlk Oturuş (Teşehhüd)",
            titleId = "Tasyahud Awal",
            titleUr = "پہلا تشہد",
            bodyAr = "الجلوس للتشهد الأول وقراءته في الصلاة الثلاثية والرباعية، ويجبر تركه سهواً بسجود السهو.",
            bodyEn = "Sitting for and reciting the first Tashahhud in 3- and 4-rak'ah prayers.",
            sortOrder = 2L
        ),
        // Sunnah Sayings
        PrayerRuling(
            id = "sunnah_s_istiftah",
            category = "sunnah_sayings",
            titleAr = "دعاء الاستفتاح",
            titleEn = "Opening Supplication (Istiftah)",
            titleFr = "Invocation d'ouverture",
            titleTr = "Sübhaneke (İftitah Duası)",
            titleId = "Doa Iftitah",
            titleUr = "دعائے استفتاح",
            bodyAr = "قراءة دعاء الاستفتاح سراً بعد تكبيرة الإحرام وقبل الفاتحة، مثل: «سبحانك اللهم وبحمدك وتبارك اسمك وتعالى جدك ولا إله غيرك».",
            bodyEn = "Reciting the opening supplication quietly after Takbiratul Ihram and before Al-Fatihah.",
            sortOrder = 1L
        ),
        PrayerRuling(
            id = "sunnah_s_surah",
            category = "sunnah_sayings",
            titleAr = "قراءة سورة بعد الفاتحة",
            titleEn = "Reciting a Surah after Al-Fatihah",
            titleFr = "Réciter une sourate après Al-Fatihah",
            titleTr = "Fatiha'dan Sonra Sure Okumak",
            titleId = "Membaca Surah Setelah Al-Fatihah",
            titleUr = "فاتحہ کے بعد سورۃ ملانا",
            bodyAr = "قراءة ما تيسر من القرآن الكريم بعد الفاتحة في الركعتين الأوليين.",
            bodyEn = "Reciting verses or a Surah from the Quran after Al-Fatihah in the first two rak'ahs.",
            sortOrder = 2L
        ),
        // Sunnah Actions
        PrayerRuling(
            id = "sunnah_a_raf",
            category = "sunnah_actions",
            titleAr = "رفع اليدين عند التكبير",
            titleEn = "Raising Hands with Takbir",
            titleFr = "Lever les mains lors du Takbir",
            titleTr = "Tekbirlerde Elleri Kaldırmak",
            titleId = "Mengangkat Tangan Saat Takbir",
            titleUr = "رفع الیدین کرنا",
            bodyAr = "رفع اليدين حذو المنكبين أو الأذنين عند تكبيرة الإحرام وعند الركوع والرفع منه وعند القيام من التشهد الأول.",
            bodyEn = "Raising both hands to shoulder or ear level at opening Takbir, bowing, rising from bowing, and standing from first Tashahhud.",
            sortOrder = 1L
        ),
        PrayerRuling(
            id = "sunnah_a_qabd",
            category = "sunnah_actions",
            titleAr = "وضع اليمنى على اليسرى",
            titleEn = "Placing Right Hand Over Left",
            titleFr = "Placer la main droite sur la gauche",
            titleTr = "Sağ Eli Sol El Üzerine Koymak",
            titleId = "Meletakkan Tangan Kanan di Atas Kiri",
            titleUr = "دائیں ہاتھ کو بائیں پر رکھنا",
            bodyAr = "وضع كف اليد اليمنى على ظهر كف اليد اليسرى أو الرسغ حال القيام في الصلاة.",
            bodyEn = "Placing the right hand over the left hand/wrist while standing in prayer.",
            sortOrder = 2L
        )
    )

    val surahList: List<SurahEntry> = listOf(
        SurahEntry(
            number = 1,
            nameAr = "الفاتحة",
            nameEn = "Al-Fatihah",
            ayahCount = 7,
            isMeccan = true,
            ayahs = listOf(
                AyahEntry(1, "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", "In the name of Allah, the Entirely Merciful, the Especially Merciful."),
                AyahEntry(2, "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ", "All praise is due to Allah, Lord of the worlds."),
                AyahEntry(3, "الرَّحْمَٰنِ الرَّحِيمِ", "The Entirely Merciful, the Especially Merciful."),
                AyahEntry(4, "مَالِكِ يَوْمِ الدِّينِ", "Sovereign of the Day of Recompense."),
                AyahEntry(5, "إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ", "It is You we worship and You we ask for help."),
                AyahEntry(6, "اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ", "Guide us to the straight path."),
                AyahEntry(7, "صِرَاطَ الَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ الْمَغْضُوبِ عَلَيْهِمْ وَلَا الضَّالِّينَ", "The path of those upon whom You have bestowed favor, not of those who have evoked anger or of those who are astray.")
            )
        ),
        SurahEntry(
            number = 2,
            nameAr = "البقرة (آية الكرسي والخواتيم)",
            nameEn = "Al-Baqarah (Selected)",
            ayahCount = 286,
            isMeccan = false,
            ayahs = listOf(
                AyahEntry(255, "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَن ذَا الَّذِي يَشْفَعُ عِندَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِّنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ", "Allah — there is no deity except Him, the Ever-Living, the Sustainer of all existence."),
                AyahEntry(285, "آمَنَ الرَّسُولُ بِمَا أُنزِلَ إِلَيْهِ مِن رَّبِّهِ وَالْمُؤْمِنُونَ ۚ كُلٌّ آمَنَ بِاللَّهِ وَمَلَائِكَتِهِ وَكُتُبِهِ وَرُسُلِهِ لَا نُفَرِّقُ بَيْنَ أَحَدٍ مِّن رُّسُلِهِ ۚ وَقَالُوا سَمِعْنَا وَأَطَعْنَا ۖ غُفْرَانَكَ رَبَّنَا وَإِلَيْكَ الْمَصِيرُ", "The Messenger has believed in what was revealed to him from his Lord, and so have the believers."),
                AyahEntry(286, "لَا يُكَلِّفُ اللَّهُ نَفْسًا إِلَّا وُسْعَهَا ۚ لَهَا مَا كَسَبَتْ وَعَلَيْهَا مَا اكْتَسَبَتْ ۗ رَبَّنَا لَا تُؤَاخِذْنَا إِن نَّسِينَا أَوْ أَخْطَأْنَا ۚ رَبَّنَا وَلَا تَحْمِلْ عَلَيْنَا إِصْرًا كَمَا حَمَلْتَهُ عَلَى الَّذِينَ مِن قَبْلِنَا ۚ رَبَّنَا وَلَا تُحَمِّلْنَا مَا لَا طَاقَةَ لَنَا بِهِ ۖ وَاعْفُ عَنَّا وَاغْفِرْ لَنَا وَارْحَمْنَا ۚ أَنتَ مَوْلَانَا فَانصُرْنَا عَلَى الْقَوْمِ الْكَافِرِينَ", "Allah does not charge a soul except with that within its capacity.")
            )
        ),
        SurahEntry(
            number = 18,
            nameAr = "الكهف (فواتح السورة)",
            nameEn = "Al-Kahf (Opening)",
            ayahCount = 110,
            isMeccan = true,
            ayahs = listOf(
                AyahEntry(1, "الْحَمْدُ لِلَّهِ الَّذِي أَنزَلَ عَلَىٰ عَبْدِهِ الْكِتَابَ وَلَمْ يَجْعَل لَّهُ عِوَجَا", "All praise is due to Allah, who has sent down upon His Servant the Book and has not made therein any deviance."),
                AyahEntry(2, "قَيِّمًا لِّيُنذِرَ بَأْسًا شَدِيدًا مِّن لَّدُنْهُ وَيُبَشِّرَ الْمُؤْمِنِينَ الَّذِينَ يَعْمَلُونَ الصَّالِحَاتِ أَنَّ لَهُمْ أَجْرًا حَسَنًا", "Straight, to warn of severe punishment from Him and to give good tidings to the believers."),
                AyahEntry(10, "إِذْ أَوَى الْفِتْيَةُ إِلَى الْكَهْفِ فَقَالُوا رَبَّنَا آتِنَا مِن لَّدُنكَ رَحْمَةً وَهَيِّئْ لَنَا مِنْ أَمْرِنَا رَشَدًا", "Our Lord, grant us from Yourself mercy and prepare for us from our affair right guidance.")
            )
        ),
        SurahEntry(
            number = 67,
            nameAr = "الملك",
            nameEn = "Al-Mulk",
            ayahCount = 30,
            isMeccan = true,
            ayahs = listOf(
                AyahEntry(1, "تَبَارَكَ الَّذِي بِيَدِهِ الْمُلْكُ وَهُوَ عَلَىٰ كُلِّ شَيْءٍ قَدِيرٌ", "Blessed is He in whose hand is dominion, and He is over all things competent."),
                AyahEntry(2, "الَّذِي خَلَقَ الْمَوْتَ وَالْحَيَاةَ لِيَبْلُوَكُمْ أَيُّكُمْ أَحْسَنُ عَمَلًا ۚ وَهُوَ الْعَزِيزُ الْغَفُورُ", "He who created death and life to test you as to which of you is best in deed."),
                AyahEntry(3, "الَّذِي خَلَقَ سَبْعَ سَمَاوَاتٍ طِبَاقًا ۖ مَّا تَرَىٰ فِي خَلْقِ الرَّحْمَٰنِ مِن تَفَاوُتٍ ۖ فَارْجِعِ الْبَصَرَ هَلْ تَرَىٰ مِن فُطُورٍ", "And who created seven heavens in layers. You do not see in the creation of the Most Merciful any inconsistency.")
            )
        ),
        SurahEntry(
            number = 87,
            nameAr = "الأعلى",
            nameEn = "Al-A'la",
            ayahCount = 19,
            isMeccan = true,
            ayahs = listOf(
                AyahEntry(1, "سَبِّحِ اسْمَ رَبِّكَ الْأَعْلَى", "Exalt the name of your Lord, the Most High."),
                AyahEntry(2, "الَّذِي خَلَقَ فَسَوَّىٰ", "Who created and proportioned."),
                AyahEntry(3, "وَالَّذِي قَدَّرَ فَهَدَىٰ", "And who destined and then guided.")
            )
        ),
        SurahEntry(
            number = 103,
            nameAr = "العصر",
            nameEn = "Al-Asr",
            ayahCount = 3,
            isMeccan = true,
            ayahs = listOf(
                AyahEntry(1, "وَالْعَصْرِ", "By time,"),
                AyahEntry(2, "إِنَّ الْإِنسَانَ لَفِي خُسْرٍ", "Indeed, mankind is in loss,"),
                AyahEntry(3, "إِلَّا الَّذِينَ آمَنُوا وَعَمِلُوا الصَّالِحَاتِ وَتَوَاصَوْا بِالْحَقِّ وَتَوَاصَوْا بِالصَّبْرِ", "Except for those who have believed and done righteous deeds and advised each other to truth and advised each other to patience.")
            )
        ),
        SurahEntry(
            number = 108,
            nameAr = "الكوثر",
            nameEn = "Al-Kawthar",
            ayahCount = 3,
            isMeccan = true,
            ayahs = listOf(
                AyahEntry(1, "إِنَّا أَعْطَيْنَاكَ الْكَوْثَرَ", "Indeed, We have granted you, [O Muhammad], al-Kawthar."),
                AyahEntry(2, "فَصَلِّ لِرَبِّكَ وَانْحَرْ", "So pray to your Lord and sacrifice [to Him alone]."),
                AyahEntry(3, "إِنَّ شَانِئَكَ هُوَ الْأَبْتَرُ", "Indeed, your enemy is the one cut off.")
            )
        ),
        SurahEntry(
            number = 109,
            nameAr = "الكافرون",
            nameEn = "Al-Kafirun",
            ayahCount = 6,
            isMeccan = true,
            ayahs = listOf(
                AyahEntry(1, "قُلْ يَا أَيُّهَا الْكَافِرُونَ", "Say, 'O disbelievers,"),
                AyahEntry(2, "لَا أَعْبُدُ مَا تَعْبُدُونَ", "I do not worship what you worship."),
                AyahEntry(3, "وَلَا أَنتُمْ عَابِدُونَ مَا أَعْبُدُ", "Nor are you worshippers of what I worship."),
                AyahEntry(4, "وَلَا أَنَا عَابِدٌ مَّا عَبَدتُّمْ", "Nor will I be a worshipper of what you worship."),
                AyahEntry(5, "وَلَا أَنتُمْ عَابِدُونَ مَا أَعْبُدُ", "Nor will you be worshippers of what I worship."),
                AyahEntry(6, "لَكُمْ دِينُكُمْ وَلِيَ دِينِ", "For you is your religion, and for me is my religion.'")
            )
        ),
        SurahEntry(
            number = 110,
            nameAr = "النصر",
            nameEn = "An-Nasr",
            ayahCount = 3,
            isMeccan = false,
            ayahs = listOf(
                AyahEntry(1, "إِذَا جَاءَ نَصْرُ اللَّهِ وَالْفَتْحُ", "When the victory of Allah has come and the conquest,"),
                AyahEntry(2, "وَرَأَيْتَ النَّاسَ يَدْخُلُونَ فِي دِينِ اللَّهِ أَفْوَاجًا", "And you see the people entering into the religion of Allah in multitudes,"),
                AyahEntry(3, "فَسَبِّحْ بِحَمْدِ رَبِّكَ وَاسْتَغْفِرْهُ ۚ إِنَّهُ كَانَ تَوَّابًا", "Then exalt Him with praise of your Lord and ask forgiveness of Him. Indeed, He is ever Accepting of repentance.")
            )
        ),
        SurahEntry(
            number = 112,
            nameAr = "الإخلاص",
            nameEn = "Al-Ikhlas",
            ayahCount = 4,
            isMeccan = true,
            ayahs = listOf(
                AyahEntry(1, "قُلْ هُوَ اللَّهُ أَحَدٌ", "Say, 'He is Allah, [who is] One,"),
                AyahEntry(2, "اللَّهُ الصَّمَدُ", "Allah, the Eternal Refuge."),
                AyahEntry(3, "لَمْ يَلِدْ وَلَمْ يُولَدْ", "He neither begets nor is born,"),
                AyahEntry(4, "وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ", "Nor is there to Him any equivalent.'")
            )
        ),
        SurahEntry(
            number = 113,
            nameAr = "الفلق",
            nameEn = "Al-Falaq",
            ayahCount = 5,
            isMeccan = true,
            ayahs = listOf(
                AyahEntry(1, "قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ", "Say, 'I seek refuge in the Lord of daybreak"),
                AyahEntry(2, "مِن شَرِّ مَا خَلَقَ", "From the evil of that which He created"),
                AyahEntry(3, "وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ", "And from the evil of darkness when it settles"),
                AyahEntry(4, "وَمِن شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ", "And from the evil of the blowers in knots"),
                AyahEntry(5, "وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ", "And from the evil of an envier when he envies.'")
            )
        ),
        SurahEntry(
            number = 114,
            nameAr = "الناس",
            nameEn = "An-Nas",
            ayahCount = 6,
            isMeccan = true,
            ayahs = listOf(
                AyahEntry(1, "قُلْ أَعُوذُ بِرَبِّ النَّاسِ", "Say, 'I seek refuge in the Lord of mankind,"),
                AyahEntry(2, "مَلِكِ النَّاسِ", "The Sovereign of mankind,"),
                AyahEntry(3, "إِلَٰهِ النَّاسِ", "The God of mankind,"),
                AyahEntry(4, "مِن شَرِّ الْوَسْوَاسِ الْخَنَّاسِ", "From the evil of the retreating whisperer"),
                AyahEntry(5, "الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ", "Who whispers into the breasts of mankind"),
                AyahEntry(6, "مِنَ الْجِنَّةِ وَالنَّاسِ", "From among the jinn and mankind.'")
            )
        )
    )

    val cities: List<CityOption> = listOf(
        CityOption("makkah", "مكة المكرمة", "Makkah", "السعودية", "Saudi Arabia", 21.4225, 39.8262, 3.0),
        CityOption("madinah", "المدينة المنورة", "Madinah", "السعودية", "Saudi Arabia", 24.4672, 39.6111, 3.0),
        CityOption("riyadh", "الرياض", "Riyadh", "السعودية", "Saudi Arabia", 24.7136, 46.6753, 3.0),
        CityOption("jeddah", "جدة", "Jeddah", "السعودية", "Saudi Arabia", 21.4858, 39.1925, 3.0),
        CityOption("dammam", "الدمام", "Dammam", "السعودية", "Saudi Arabia", 26.4207, 50.0888, 3.0),
        CityOption("cairo", "القاهرة", "Cairo", "مصر", "Egypt", 30.0444, 31.2357, 2.0),
        CityOption("alexandria", "الإسكندرية", "Alexandria", "مصر", "Egypt", 31.2001, 29.9187, 2.0),
        CityOption("dubai", "دبي", "Dubai", "الإمارات", "UAE", 25.2048, 55.2708, 4.0),
        CityOption("abudhabi", "أبوظبي", "Abu Dhabi", "الإمارات", "UAE", 24.4539, 54.3773, 4.0),
        CityOption("doha", "الدوحة", "Doha", "قطر", "Qatar", 25.2854, 51.5310, 3.0),
        CityOption("kuwait", "الكويت", "Kuwait City", "الكويت", "Kuwait", 29.3759, 47.9774, 3.0),
        CityOption("amman", "عمّان", "Amman", "الأردن", "Jordan", 31.9454, 35.9284, 3.0),
        CityOption("jerusalem", "القدس", "Jerusalem", "فلسطين", "Palestine", 31.7683, 35.2137, 2.0),
        CityOption("baghdad", "بغداد", "Baghdad", "العراق", "Iraq", 33.3152, 44.3661, 3.0),
        CityOption("damascus", "دمشق", "Damascus", "سوريا", "Syria", 33.5138, 36.2765, 3.0),
        CityOption("rabat", "الرباط", "Rabat", "المغرب", "Morocco", 34.0209, -6.8416, 1.0),
        CityOption("casablanca", "الدار البيضاء", "Casablanca", "المغرب", "Morocco", 33.5731, -7.5898, 1.0),
        CityOption("algiers", "الجزائر", "Algiers", "الجزائر", "Algeria", 36.7538, 3.0588, 1.0),
        CityOption("tunis", "تونس", "Tunis", "تونس", "Tunisia", 36.8065, 10.1815, 1.0),
        CityOption("istanbul", "إسطنبول", "Istanbul", "تركيا", "Turkey", 41.0082, 28.9784, 3.0),
        CityOption("ankara", "أنقرة", "Ankara", "تركيا", "Turkey", 39.9334, 32.8597, 3.0),
        CityOption("jakarta", "جاكرتا", "Jakarta", "إندونيسيا", "Indonesia", -6.2088, 106.8456, 7.0),
        CityOption("kualalumpur", "كوالالمبور", "Kuala Lumpur", "ماليزيا", "Malaysia", 3.1390, 101.6869, 8.0),
        CityOption("karachi", "كراتشي", "Karachi", "باكستان", "Pakistan", 24.8607, 67.0011, 5.0),
        CityOption("lahore", "لاهور", "Lahore", "باكستان", "Pakistan", 31.5204, 74.3587, 5.0),
        CityOption("islamabad", "إسلام آباد", "Islamabad", "باكستان", "Pakistan", 33.6844, 73.0479, 5.0),
        CityOption("paris", "باريس", "Paris", "فرنسا", "France", 48.8566, 2.3522, 1.0),
        CityOption("london", "لندن", "London", "المملكة المتحدة", "UK", 51.5074, -0.1278, 0.0),
        CityOption("newyork", "نيويورك", "New York", "الولايات المتحدة", "USA", 40.7128, -74.0060, -5.0),
        CityOption("toronto", "تورونتو", "Toronto", "كندا", "Canada", 43.6532, -79.3832, -5.0)
    )
}
