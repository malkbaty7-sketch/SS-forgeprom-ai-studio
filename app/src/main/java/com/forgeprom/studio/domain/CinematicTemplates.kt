package com.forgeprom.studio.domain

/** قالب سينمائي جاهز يملأ كل الحقول دفعة واحدة، وكلها قابلة للتعديل بعده. */
data class CinematicTemplate(
    val id: String,
    val title: String,
    val request: CinematicRequest
)

/**
 * R29 — قوالب مشاهد تاريخية عربية جاهزة.
 * شخصيات القوالب أمثلة فنية للاستمرارية لا حقائق تاريخية موثقة،
 * ولا ادعاءات محسومة في مواضع الخلاف.
 */
object CinematicTemplates {

    val all: List<CinematicTemplate> = listOf(
        CinematicTemplate(
            id = "marib-dam-aerial",
            title = "سد مأرب من الجو",
            request = CinematicRequest(
                ideaAr = "سد مأرب العظيم يحبس بحيرة لامعة بين واحات نخيل خضراء وصحراء ذهبية، " +
                    "وقنوات ماء تسقي المزارع في ساعة ذهبية",
                subjectEn = "the great Marib Dam holding back a shining lake between green palm " +
                    "oases and golden desert, water flowing through ancient canals, " +
                    "birds crossing the golden sky",
                aspect = AspectRatio.VERTICAL_9_16,
                duration = ClipDuration.S10,
                shot = ShotType.AERIAL,
                camera = CameraMove.CRANE,
                light = SceneLight.GOLDEN_HOUR,
                era = EraSetting.MARIB_DAM,
                mood = SceneMood.EPIC
            )
        ),
        CinematicTemplate(
            id = "king-council",
            title = "مجلس الملك والملأ",
            request = CinematicRequest(
                ideaAr = "الملك يجلس على عرشه في مجلس مهيب يستمع إلى كبار الملأ، " +
                    "ودخان البخور يتصاعد بين الأعمدة المنقوشة",
                subjectEn = "a majestic ancient king seated on an ornate throne listening to his " +
                    "council of elders, incense smoke rising between carved pillars",
                characterNameAr = "الملك",
                characterEn = "a dignified king in his fifties with a short grey-streaked beard, " +
                    "wearing a golden crown and a deep crimson royal cloak over a white robe",
                aspect = AspectRatio.HORIZONTAL_16_9,
                duration = ClipDuration.S12,
                shot = ShotType.WIDE,
                camera = CameraMove.PUSH_IN,
                light = SceneLight.PALACE_INTERIOR,
                era = EraSetting.ROYAL_PALACE,
                mood = SceneMood.SOLEMN
            )
        ),
        CinematicTemplate(
            id = "queen-palace",
            title = "الملكة في قصرها",
            request = CinematicRequest(
                ideaAr = "ملكة وقورة في قصرها الفخم تنظر من نافذة مرمرية إلى حدائق القصر، " +
                    "بثوب ملكي محتشم وعباءة طويلة وتاج ذهبي",
                subjectEn = "a dignified ancient queen gazing through a carved alabaster window " +
                    "over palace gardens, wearing a modest long-sleeved royal gown with a high " +
                    "neckline, a flowing cloak and a golden crown",
                characterNameAr = "الملكة",
                characterEn = "a dignified queen with long dark braided hair, wearing a modest " +
                    "long-sleeved high-neckline royal gown, a flowing cloak and a golden crown",
                aspect = AspectRatio.VERTICAL_9_16,
                duration = ClipDuration.S10,
                shot = ShotType.MEDIUM,
                camera = CameraMove.ORBIT,
                light = SceneLight.PALACE_INTERIOR,
                era = EraSetting.ROYAL_PALACE,
                mood = SceneMood.INTIMATE,
                modestDress = true
            )
        ),
        CinematicTemplate(
            id = "king-portrait",
            title = "بورتريه ملك للتعليق",
            request = CinematicRequest(
                ideaAr = "وجه ملك مهيب في لقطة قريبة عند الغسق، عيناه تنظران إلى الأفق " +
                    "وتاجه يلمع في ضوء الغروب",
                subjectEn = "the majestic face of an ancient king at dusk, eyes fixed on the " +
                    "horizon, golden crown catching the last light",
                characterNameAr = "الملك",
                characterEn = "a dignified king in his fifties with a short grey-streaked beard, " +
                    "wearing a golden crown and a deep crimson royal cloak over a white robe",
                aspect = AspectRatio.HORIZONTAL_16_9,
                duration = ClipDuration.S5,
                shot = ShotType.CLOSE_UP,
                camera = CameraMove.PUSH_IN,
                light = SceneLight.DUSK,
                era = EraSetting.ANCIENT_YEMEN,
                mood = SceneMood.EPIC
            )
        ),
        CinematicTemplate(
            id = "army-march",
            title = "زحف الجيش",
            request = CinematicRequest(
                ideaAr = "جيش عظيم يزحف عند الفجر بين الجبال، راياته تخفق وفرسانه في المقدمة " +
                    "وغبار الطريق يتصاعد خلفه",
                subjectEn = "a vast ancient army marching at dawn between mountains, banners " +
                    "fluttering, cavalry in front, dust rising behind the columns",
                aspect = AspectRatio.HORIZONTAL_16_9,
                duration = ClipDuration.S12,
                shot = ShotType.LOW_ANGLE,
                camera = CameraMove.DOLLY_TRACK,
                light = SceneLight.DAWN,
                era = EraSetting.BATTLEFIELD,
                mood = SceneMood.TENSE
            )
        ),
        CinematicTemplate(
            id = "incense-caravan",
            title = "قافلة البخور",
            request = CinematicRequest(
                ideaAr = "قافلة جمال محملة بالبخور تعبر كثبان الصحراء الذهبية في ساعة ذهبية، " +
                    "والتجار يمشون بجانبها نحو مدينة بعيدة",
                subjectEn = "a camel caravan loaded with frankincense sacks crossing golden " +
                    "desert dunes, merchants walking beside it toward a distant ancient city",
                aspect = AspectRatio.VERTICAL_9_16,
                duration = ClipDuration.S10,
                shot = ShotType.TRACKING_SIDE,
                camera = CameraMove.PAN,
                light = SceneLight.GOLDEN_HOUR,
                era = EraSetting.DESERT_CARAVAN,
                mood = SceneMood.MYSTERIOUS
            )
        ),
        CinematicTemplate(
            id = "old-market",
            title = "سوق قديم حي",
            request = CinematicRequest(
                ideaAr = "سوق قديم نابض بالحياة: تجار يعرضون التوابل والبخور والأقمشة، " +
                    "وأطفال يركضون بين الأكشاك الحجرية",
                subjectEn = "a lively ancient market with merchants displaying spices, " +
                    "frankincense and textiles, children running between stone stalls",
                aspect = AspectRatio.VERTICAL_9_16,
                duration = ClipDuration.S10,
                shot = ShotType.MEDIUM,
                camera = CameraMove.HANDHELD,
                light = SceneLight.MIDDAY,
                era = EraSetting.OLD_MARKET,
                mood = SceneMood.JOYFUL
            )
        ),
        CinematicTemplate(
            id = "port-ships",
            title = "ميناء السفن",
            request = CinematicRequest(
                ideaAr = "سفن خشبية بأشرعة بيضاء ترسو في ميناء قديم عند الغسق، " +
                    "وعمال يحملون أكياس البخور على ظهورهم",
                subjectEn = "wooden sailing ships with white sails anchored in an ancient port " +
                    "at dusk, workers carrying frankincense sacks on their shoulders",
                aspect = AspectRatio.HORIZONTAL_16_9,
                duration = ClipDuration.S10,
                shot = ShotType.EXTREME_WIDE,
                camera = CameraMove.PULL_BACK,
                light = SceneLight.DUSK,
                era = EraSetting.ANCIENT_PORT,
                mood = SceneMood.EPIC
            )
        )
    )

    fun byId(id: String): CinematicTemplate? = all.firstOrNull { it.id == id }
}
