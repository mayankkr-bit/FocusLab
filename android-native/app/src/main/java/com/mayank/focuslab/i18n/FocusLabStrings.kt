package com.mayank.focuslab.i18n

data class LangOption(
    val code: String,
    val nativeName: String,
    val isRtl: Boolean = false,
)

/**
 * Exact 13 languages & core translation table ported verbatim from www/index.html L7919-7932
 * (plus Login/Settings phrases from LOGIN_I18N L15386+).
 */
object FocusLabStrings {
    val LANGUAGES: List<LangOption> = listOf(
        LangOption("en", "English"),
        LangOption("es", "Español"),
        LangOption("hi", "हिन्दी"),
        LangOption("ar", "العربية", isRtl = true),
        LangOption("pt", "Português"),
        LangOption("fr", "Français"),
        LangOption("de", "Deutsch"),
        LangOption("zh", "简体中文"),
        LangOption("ja", "日本語"),
        LangOption("ko", "한국어"),
        LangOption("ru", "Русский"),
        LangOption("id", "Bahasa Indonesia"),
        LangOption("tr", "Türkçe"),
    )

    private val KEYS: List<String> = listOf(
        "Concentration", "Reflex", "Memory", "Insights", "Today",
        "Focus & Brain Trainer", "Start →", "Daily 3-Min Warmup", "Train →",
        "{n} Crests", "{n}d Streak", "{n} Cleared", "{n} / {m} Daily",
        "Done ✓", "Shield: Off", "Shield: On", "3-Pillar Circuit ({n}/3)",
        "Step {n}/3 →", "Good morning", "Good afternoon", "Good evening",
        "Today's Workout", "Begin workout", "Workout complete", "Coach's pick",
        "Eye rest · 60s", "Language", "Stage {n}",
    )

    private val TABLE: Map<String, List<String>> = mapOf(
        "es" to listOf("Concentración", "Reflejos", "Memoria", "Análisis", "Hoy", "Entrenador de enfoque y mente", "Empezar →", "Calentamiento diario de 3 min", "Entrenar →", "{n} Insignias", "Racha de {n} d", "{n} superados", "{n} / {m} diarios", "Hecho ✓", "Escudo: No", "Escudo: Sí", "Circuito de 3 pilares ({n}/3)", "Paso {n}/3 →", "Buenos días", "Buenas tardes", "Buenas noches", "Entrenamiento de hoy", "Empezar entrenamiento", "¡Entrenamiento completado!", "Recomendación del coach", "Descanso visual · 60 s", "Idioma", "Nivel {n}"),
        "hi" to listOf("एकाग्रता", "रिफ्लेक्स", "याददाश्त", "इनसाइट्स", "आज", "फोकस और ब्रेन ट्रेनर", "शुरू करें →", "रोज़ाना 3 मिनट वॉर्मअप", "ट्रेन करें →", "{n} क्रेस्ट", "{n} दिन की स्ट्रीक", "{n} पूरे", "{n} / {m} रोज़ाना", "हो गया ✓", "शील्ड: बंद", "शील्ड: चालू", "3-स्तंभ सर्किट ({n}/3)", "चरण {n}/3 →", "सुप्रभात", "शुभ दोपहर", "शुभ संध्या", "आज की वर्कआउट", "वर्कआउट शुरू करें", "वर्कआउट पूरा!", "कोच की पसंद", "आँखों का आराम · 60 सेकंड", "भाषा", "स्टेज {n}"),
        "ar" to listOf("التركيز", "ردود الفعل", "الذاكرة", "التحليلات", "اليوم", "مدرّب التركيز والدماغ", "ابدأ →", "إحماء يومي 3 دقائق", "تدرّب →", "{n} أوسمة", "سلسلة {n} يوم", "{n} مكتملة", "{n} / {m} يوميًا", "تم ✓", "الدرع: متوقف", "الدرع: يعمل", "دائرة الركائز الثلاث ({n}/3)", "الخطوة {n}/3 →", "صباح الخير", "نهارك سعيد", "مساء الخير", "تمرين اليوم", "ابدأ التمرين", "اكتمل التمرين!", "اختيار المدرّب", "راحة العين · 60 ثانية", "اللغة", "المرحلة {n}"),
        "pt" to listOf("Concentração", "Reflexos", "Memória", "Análises", "Hoje", "Treino de foco e mente", "Começar →", "Aquecimento diário de 3 min", "Treinar →", "{n} Brasões", "Sequência de {n} d", "{n} concluídos", "{n} / {m} diários", "Feito ✓", "Escudo: Desl.", "Escudo: Lig.", "Circuito de 3 pilares ({n}/3)", "Etapa {n}/3 →", "Bom dia", "Boa tarde", "Boa noite", "Treino de hoje", "Iniciar treino", "Treino concluído!", "Sugestão do coach", "Descanso visual · 60 s", "Idioma", "Fase {n}"),
        "fr" to listOf("Concentration", "Réflexes", "Mémoire", "Analyses", "Aujourd'hui", "Entraînement mental et concentration", "Commencer →", "Échauffement quotidien de 3 min", "S'entraîner →", "{n} Blasons", "Série de {n} j", "{n} réussis", "{n} / {m} par jour", "Terminé ✓", "Bouclier : non", "Bouclier : oui", "Circuit des 3 piliers ({n}/3)", "Étape {n}/3 →", "Bonjour", "Bon après-midi", "Bonsoir", "Séance du jour", "Lancer la séance", "Séance terminée !", "Choix du coach", "Repos des yeux · 60 s", "Langue", "Niveau {n}"),
        "de" to listOf("Konzentration", "Reflexe", "Gedächtnis", "Statistik", "Heute", "Fokus- & Gehirntraining", "Start →", "Tägliches 3-Min-Warm-up", "Trainieren →", "{n} Wappen", "Tage in Folge: {n}", "{n} geschafft", "{n} / {m} täglich", "Erledigt ✓", "Schild: Aus", "Schild: An", "3-Säulen-Zirkel ({n}/3)", "Schritt {n}/3 →", "Guten Morgen", "Guten Tag", "Guten Abend", "Heutiges Training", "Training starten", "Training abgeschlossen!", "Tipp des Coachs", "Augenpause · 60 s", "Sprache", "Stufe {n}"),
        "zh" to listOf("专注", "反应", "记忆", "洞察", "今天", "专注力与大脑训练", "开始 →", "每日3分钟热身", "训练 →", "{n} 枚徽章", "连续 {n} 天", "已通关 {n}", "今日 {n} / {m}", "完成 ✓", "护盾：关", "护盾：开", "三支柱循环 ({n}/3)", "第 {n}/3 步 →", "早上好", "下午好", "晚上好", "今日训练", "开始训练", "训练完成！", "教练推荐", "眼睛休息 · 60秒", "语言", "第 {n} 关"),
        "ja" to listOf("集中力", "反射", "記憶", "インサイト", "今日", "集中力＆脳トレーナー", "スタート →", "毎日3分ウォームアップ", "トレーニング →", "紋章 {n}個", "{n}日連続", "{n} クリア", "今日 {n} / {m}", "完了 ✓", "シールド：オフ", "シールド：オン", "3本柱サーキット ({n}/3)", "ステップ {n}/3 →", "おはようございます", "こんにちは", "こんばんは", "今日のワークアウト", "ワークアウト開始", "ワークアウト完了！", "コーチのおすすめ", "目を休める · 60秒", "言語", "ステージ {n}"),
        "ko" to listOf("집중력", "반응속도", "기억력", "인사이트", "오늘", "집중력 & 두뇌 트레이너", "시작 →", "매일 3분 워밍업", "훈련 →", "문장 {n}개", "{n}일 연속", "{n}개 클리어", "오늘 {n} / {m}", "완료 ✓", "실드: 꺼짐", "실드: 켜짐", "3대 영역 서킷 ({n}/3)", "{n}/3 단계 →", "좋은 아침이에요", "좋은 오후예요", "좋은 저녁이에요", "오늘의 운동", "운동 시작", "운동 완료!", "코치 추천", "눈 휴식 · 60초", "언어", "스테이지 {n}"),
        "ru" to listOf("Концентрация", "Реакция", "Память", "Аналитика", "Сегодня", "Тренер фокуса и мозга", "Старт →", "Ежедневная 3-минутная разминка", "Тренировка →", "Знаков: {n}", "Серия: {n} дн.", "Пройдено: {n}", "{n} / {m} за день", "Готово ✓", "Щит: выкл.", "Щит: вкл.", "Круг из 3 направлений ({n}/3)", "Шаг {n}/3 →", "Доброе утро", "Добрый день", "Добрый вечер", "Тренировка на сегодня", "Начать тренировку", "Тренировка завершена!", "Выбор тренера", "Отдых для глаз · 60 с", "Язык", "Этап {n}"),
        "id" to listOf("Konsentrasi", "Refleks", "Memori", "Wawasan", "Hari Ini", "Pelatih Fokus & Otak", "Mulai →", "Pemanasan 3 Menit Harian", "Latih →", "{n} Lencana", "Beruntun {n} hari", "{n} Selesai", "{n} / {m} Harian", "Selesai ✓", "Perisai: Mati", "Perisai: Aktif", "Sirkuit 3 Pilar ({n}/3)", "Langkah {n}/3 →", "Selamat pagi", "Selamat siang", "Selamat malam", "Latihan Hari Ini", "Mulai latihan", "Latihan selesai!", "Pilihan pelatih", "Istirahat mata · 60 dtk", "Bahasa", "Tahap {n}"),
        "tr" to listOf("Konsantrasyon", "Refleks", "Hafıza", "Analizler", "Bugün", "Odak ve Beyin Antrenörü", "Başla →", "Günlük 3 Dk Isınma", "Antrenman →", "{n} Rozet", "{n} gün seri", "{n} Tamamlandı", "{n} / {m} Günlük", "Bitti ✓", "Kalkan: Kapalı", "Kalkan: Açık", "3 Sütun Devresi ({n}/3)", "Adım {n}/3 →", "Günaydın", "İyi günler", "İyi akşamlar", "Bugünün Antrenmanı", "Antrenmana başla", "Antrenman tamamlandı!", "Koçun seçimi", "Göz dinlendirme · 60 sn", "Dil", "Aşama {n}"),
    )

    private val EXTRA_PHRASES: Map<String, Map<String, String>> = mapOf(
        "Continue as Guest →" to mapOf(
            "es" to "Continuar como invitado →", "hi" to "अतिथि के रूप में जारी रखें →", "ar" to "المتابعة كضيف →",
            "pt" to "Continuar como convidado →", "fr" to "Continuer en tant qu'invité →", "de" to "Als Gast fortfahren →",
            "zh" to "以游客身份继续 →", "ja" to "ゲストとして続ける →", "ko" to "게스트로 계속하기 →",
            "ru" to "Продолжить как гость →", "id" to "Lanjutkan sebagai Tamu →", "tr" to "Misafir olarak devam et →",
        ),
        "Continue with Google" to mapOf(
            "es" to "Continuar con Google", "hi" to "Google के साथ जारी रखें", "ar" to "المتابعة باستخدام Google",
            "pt" to "Continuar com o Google", "fr" to "Continuer avec Google", "de" to "Mit Google fortfahren",
            "zh" to "使用 Google 继续", "ja" to "Google で続ける", "ko" to "Google로 계속하기",
            "ru" to "Войти через Google", "id" to "Lanjutkan dengan Google", "tr" to "Google ile devam et",
        ),
        "Secure sign-in powered by Google Firebase" to mapOf(
            "es" to "Inicio de sesión seguro con Google Firebase",
            "hi" to "Google Firebase द्वारा सुरक्षित साइन-इन",
            "ar" to "تسجيل دخول آمن بدعم من Google Firebase",
            "pt" to "Login seguro com tecnologia Google Firebase",
            "fr" to "Connexion sécurisée par Google Firebase",
            "de" to "Sichere Anmeldung mit Google Firebase",
            "zh" to "由 Google Firebase 提供安全登录支持",
            "ja" to "Google Firebase による安全なサインイン",
            "ko" to "Google Firebase 기반 보안 로그인",
            "ru" to "Безопасный вход через Google Firebase",
            "id" to "Masuk aman didukung oleh Google Firebase",
            "tr" to "Google Firebase ile güvenli giriş",
        ),
    )

    fun t(key: String, lang: String, n: Int? = null, m: Int? = null): String {
        val raw = if (lang == "en") {
            key
        } else {
            val idx = KEYS.indexOf(key)
            if (idx >= 0) TABLE[lang]?.getOrNull(idx) ?: key
            else EXTRA_PHRASES[key]?.get(lang) ?: key
        }
        return raw
            .let { if (n != null) it.replace("{n}", n.toString()) else it }
            .let { if (m != null) it.replace("{m}", m.toString()) else it }
    }
}
