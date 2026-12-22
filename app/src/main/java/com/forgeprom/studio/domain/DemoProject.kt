package com.forgeprom.studio.domain

import com.forgeprom.studio.core.settings.PromptLanguage

/**
 * v1.8 — مشروع تجريبي موجّه عند أول تشغيل: يصل المستخدم الجديد إلى أول
 * موجّه محفوظ ولوحة سينمائية دون شرح خارجي. كل المحتوى يولَّد محليًا
 * بالمحرك القاعدي نفسه، ولا يُنشأ إلا بضغطة صريحة ولا يتكرر.
 */
object DemoProject {
    const val PROJECT_NAME = "مشروع تجريبي — متجر عسل يمني"
    const val PROJECT_DESCRIPTION =
        "مثال موجّه: فكرة عربية حُلّلت محليًا وحُفظت موجّهًا، مع لوحة لقطات " +
            "سينمائية وبطاقة شخصية. عدّله أو احذفه متى شئت."
    const val PROJECT_TAGS = "تجريبي,متجر"
    const val IDEA =
        "متجر إلكتروني لبيع العسل اليمني مع سلة شراء ودفع عند الاستلام وبحث في المنتجات"

    val stepsAr: List<String> = listOf(
        "افتح المشروع التجريبي واقرأ الموجّه المحفوظ بأقسامه الاثني عشر.",
        "جرّب «توليد» بفكرتك: راجع الأسئلة المؤثرة واختر حزمة منصة إن أردت.",
        "افتح صانع برومبتات الفيديو: ستجد لوحة حلقة وبطاقة شخصية جاهزتين للتجربة.",
        "كل شيء محلي دون إنترنت؛ السحابة لا تعمل إلا بموافقتك الصريحة من المحركات."
    )

    /** موجّه المثال مولّد بالمحرك المحلي الحقيقي، لا نصًا مكتوبًا يدويًا. */
    fun promptContent(): String {
        val draft = IdeaAnalyzer.analyze(IDEA, "غير متأكد", "اقترح لي")
        return PromptBuilder.build(draft, "اقترح لي", PromptLanguage.AR, isImageInspired = false)
    }

    fun promptQuality(): Int {
        val draft = IdeaAnalyzer.analyze(IDEA, "غير متأكد", "اقترح لي")
        return QualityChecker.check(promptContent(), draft, isImageInspired = false).score
    }

    /** لوحة مثال قصيرة: 3 لقطات × 10 ثوانٍ وبطاقة شخصية واحدة. */
    fun episodeBoard(characterId: Long): EpisodeBoard = EpisodeBoard(
        title = "حلقة تجريبية — سد مأرب",
        aspect = AspectRatio.VERTICAL_9_16,
        targetSeconds = 200,
        shots = listOf(
            StoryboardShot(
                ideaAr = "افتتاحية جوية فوق سد مأرب وحدائقه",
                subjectEn = "the great Marib Dam and lush irrigated oases",
                characterCardId = characterId,
                duration = ClipDuration.S10,
                shot = ShotType.AERIAL,
                camera = CameraMove.PUSH_IN,
                voiceoverAr = "هنا قامت أرض الجنتين",
                transitionAr = "قطع إلى المجلس"
            ),
            StoryboardShot(
                ideaAr = "الملكة في مجلسها تنظر إلى الواحات",
                subjectEn = "a dignified ancient queen in a royal council hall",
                characterCardId = characterId,
                duration = ClipDuration.S10,
                shot = ShotType.MEDIUM,
                camera = CameraMove.ORBIT,
                era = EraSetting.ROYAL_PALACE,
                light = SceneLight.PALACE_INTERIOR,
                voiceoverAr = "وفي المجلس وُلد القرار",
                transitionAr = "ذوبان إلى القافلة"
            ),
            StoryboardShot(
                ideaAr = "قافلة لبان تعبر الصحراء عند الغروب",
                subjectEn = "a camel caravan crossing golden dunes at sunset",
                duration = ClipDuration.S10,
                shot = ShotType.WIDE,
                camera = CameraMove.TRACKING_SIDE,
                era = EraSetting.DESERT_CARAVAN,
                light = SceneLight.DUSK,
                voiceoverAr = "وحملت القوافل اسم اليمن إلى العالم"
            )
        )
    )

    fun characterCard(): CharacterCard = CharacterCard(
        nameAr = "الملكة (تجريبي)",
        descriptionEn = "a dignified ancient South Arabian queen in her thirties, " +
            "dark braided hair, calm confident expression",
        wardrobeEn = "a long-sleeved high-neckline royal gown with gold embroidery",
        modestDress = true,
        visualReference = "مثال وصفي فقط — استبدله بوصف شخصيتك"
    )
}
