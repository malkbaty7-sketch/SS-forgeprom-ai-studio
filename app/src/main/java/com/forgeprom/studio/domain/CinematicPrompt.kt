package com.forgeprom.studio.domain

/**
 * R29 — صانع برومبتات الفيديو السينمائي (محلي بالكامل).
 *
 * كل اختيار منظم يحمل تسمية عربية للواجهة وشذرة إنجليزية جاهزة للبرومبت،
 * على نمط [SceneDirection]. لا ترجمة آلية للجمل الحرة: الوصف الإنجليزي
 * يقترحه [CinematicGlossary] من مصطلحات معروفة ويراجعه المستخدم ويحرّره.
 */

enum class AspectRatio(val label: String, val prompt: String, val sizeHint: String) {
    VERTICAL_9_16("عمودي 9:16", "vertical 9:16 composition", "1080x1920"),
    HORIZONTAL_16_9("أفقي 16:9", "widescreen 16:9 composition", "1920x1080"),
    SQUARE_1_1("مربع 1:1", "square 1:1 composition", "1080x1080"),
    CINEMA_21_9("سينمائي 21:9", "cinematic 21:9 ultrawide composition", "2560x1080");

    /** صيغة النسبة المختصرة للوسوم والعناوين، مثل 9:16. */
    val ratio: String get() = label.substringAfter(' ')
}

enum class ClipDuration(val label: String, val seconds: Int) {
    S5("5 ثوانٍ", 5),
    S10("10 ثوانٍ", 10),
    S12("12 ثانية", 12),
    S15("15 ثانية", 15)
}

enum class ShotType(val label: String, val prompt: String) {
    AERIAL("جوية واسعة", "sweeping aerial establishing shot"),
    EXTREME_WIDE("واسعة جدًا", "extreme wide shot"),
    WIDE("واسعة", "wide shot"),
    MEDIUM("متوسطة", "medium shot"),
    CLOSE_UP("قريبة", "close-up shot"),
    EXTREME_CLOSE("قريبة جدًا", "extreme close-up"),
    OVER_SHOULDER("من فوق الكتف", "over-the-shoulder shot"),
    LOW_ANGLE("زاوية منخفضة مهيبة", "low-angle heroic shot"),
    TRACKING_SIDE("جانبية متتبعة", "side tracking shot")
}

enum class CameraMove(val label: String, val prompt: String) {
    STATIC("ثابتة", "locked-off static camera"),
    PUSH_IN("اقتراب بطيء", "slow cinematic push-in"),
    PULL_BACK("ابتعاد كاشف", "slow pull-back reveal"),
    PAN("مسح أفقي", "smooth horizontal pan"),
    TILT_UP("رفع مهيب", "slow tilt up"),
    ORBIT("دوران حول المشهد", "slow orbital arc around the subject"),
    CRANE("رافعة صاعدة", "rising crane shot"),
    HANDHELD("محمولة حية", "subtle handheld documentary movement"),
    DOLLY_TRACK("تتبع أمامي", "forward dolly tracking shot")
}

/** إضاءة بصرية للصورة؛ لا تُعاد تسمية SceneLighting القائم الخاص بكتابة المشهد. */
enum class SceneLight(val label: String, val prompt: String) {
    GOLDEN_HOUR("ساعة ذهبية", "golden-hour sunlight, long warm shadows"),
    DAWN("فجر", "soft dawn light, thin morning mist"),
    MIDDAY("نهار ساطع", "bright midday sun, clear blue sky"),
    DUSK("غسق", "dusk twilight, deep amber and violet sky"),
    NIGHT_TORCH("ليل ومشاعل", "night scene lit by flickering torches and oil lamps"),
    PALACE_INTERIOR("داخلي قصر", "warm palace interior light through carved alabaster windows"),
    OVERCAST("غائم درامي", "dramatic overcast light, soft diffused shadows")
}

enum class EraSetting(val label: String, val prompt: String) {
    ANCIENT_YEMEN(
        "اليمن القديم — سبأ وحمير",
        "ancient South Arabian kingdom of Saba and Himyar, carved stone temples, " +
            "Musnad inscriptions, terraced mountains"
    ),
    MARIB_DAM(
        "سد مأرب والواحات",
        "the great Marib Dam and lush irrigated oases of ancient Yemen, palm groves and canals"
    ),
    ROYAL_PALACE(
        "قصر ملكي",
        "lavish ancient Yemeni royal palace, carved pillars, alabaster windows, incense smoke"
    ),
    DESERT_CARAVAN(
        "صحراء وقوافل",
        "vast Arabian desert, frankincense caravan route, dunes and rocky highlands"
    ),
    ANCIENT_PORT(
        "ميناء وسفن",
        "ancient Red Sea port, wooden sailing ships, merchants and incense sacks"
    ),
    OLD_MARKET(
        "سوق قديم",
        "bustling ancient Arabian market, stone stalls, spices, textiles and pottery"
    ),
    BATTLEFIELD(
        "ميدان جيش",
        "ancient battlefield, banners, cavalry and infantry in period armor"
    ),
    MOUNTAIN_VILLAGE(
        "قرية جبلية حجرية",
        "ancient stone mountain village in the Yemeni highlands, terraced fields"
    ),
    MODERN("عصري", "modern-day setting"),

    /** لا شذرة بيئة؛ الوصف الإنجليزي الذي يحرّره المستخدم يحمل البيئة. */
    CUSTOM("بيئة حرة (من الوصف)", "")
}

enum class SceneMood(val label: String, val prompt: String) {
    EPIC("ملحمي مهيب", "epic, majestic, awe-inspiring atmosphere"),
    SOLEMN("وقور حزين", "solemn, dignified, quietly sorrowful mood"),
    TENSE("متوتر", "tense, suspenseful atmosphere"),
    JOYFUL("احتفالي", "joyful celebratory atmosphere"),
    MYSTERIOUS("غامض", "mysterious, reverent atmosphere"),
    INTIMATE("حميمي دافئ", "intimate, warm, human atmosphere")
}

data class CinematicRequest(
    val ideaAr: String,
    val subjectEn: String,
    val characterNameAr: String = "",
    val characterEn: String = "",
    val aspect: AspectRatio = AspectRatio.VERTICAL_9_16,
    val duration: ClipDuration = ClipDuration.S10,
    val shot: ShotType = ShotType.WIDE,
    val camera: CameraMove = CameraMove.PUSH_IN,
    val light: SceneLight = SceneLight.GOLDEN_HOUR,
    val era: EraSetting = EraSetting.ANCIENT_YEMEN,
    val mood: SceneMood = SceneMood.EPIC,
    val liveMotion: Boolean = true,
    val modestDress: Boolean = true,
    val noOnScreenText: Boolean = true,
    val voiceoverAr: String = ""
) {
    init {
        require(ideaAr.isNotBlank()) { "فكرة المشهد مطلوبة" }
        require(ideaAr.length <= IDEA_LIMIT) { "فكرة المشهد أطول من الحد" }
        require(subjectEn.length <= SUBJECT_LIMIT) { "الوصف الإنجليزي أطول من الحد" }
        require(characterNameAr.length <= CHARACTER_NAME_LIMIT) { "اسم الشخصية أطول من الحد" }
        require(characterEn.length <= CHARACTER_LIMIT) { "وصف الشخصية أطول من الحد" }
        require(voiceoverAr.length <= VOICEOVER_LIMIT) { "سطر التعليق الصوتي أطول من الحد" }
    }

    companion object {
        const val IDEA_LIMIT = 500
        const val SUBJECT_LIMIT = 500
        const val CHARACTER_NAME_LIMIT = 80
        const val CHARACTER_LIMIT = 300
        const val VOICEOVER_LIMIT = 300
    }
}

data class CinematicPack(
    val imagePrompt: String,
    val motionPrompt: String,
    val negativePrompt: String,
    val arabicReview: String,
    /** الحزمة الكاملة بصيغة Markdown للحفظ والتصدير والنسخ. */
    val markdown: String
)
