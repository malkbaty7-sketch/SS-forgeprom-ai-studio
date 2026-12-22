package com.forgeprom.studio.domain

import com.forgeprom.studio.core.backup.SimpleJson

/**
 * v1.8 — لوحة لقطات سينمائية SH01..SH20 وبطاقات شخصيات محفوظة وحزمة حلقة.
 *
 * منطق محلي نقي: تجميع برومبتات وترميز JSON/Markdown بلا شبكة وبلا مفاتيح.
 * الحزمة تُصدَّر وتُستورد كملف واحد وتدخل النسخ الاحتياطي؛ ثبات الشخصية
 * توجيه نصي يرفع الاحتمال ولا يضمنه مولّد خارجي.
 */

/** بطاقة شخصية ثابتة تُعاد حرفيًا في كل لقطة تختارها. */
data class CharacterCard(
    val id: Long = 0,
    val nameAr: String,
    val descriptionEn: String,
    val wardrobeEn: String = "",
    val modestDress: Boolean = true,
    /** وصف مرجع بصري نصي (لا صورة مرفقة في هذه النسخة). */
    val visualReference: String = "",
    val version: Int = 1,
    val createdAt: Long = 0,
    val updatedAt: Long = 0
) {
    init {
        require(nameAr.isNotBlank() && nameAr.length <= NAME_LIMIT) { "اسم الشخصية مطلوب ومحدود" }
        require(descriptionEn.length <= DESCRIPTION_LIMIT) { "وصف الشخصية أطول من الحد" }
        require(wardrobeEn.length <= WARDROBE_LIMIT) { "وصف الملابس أطول من الحد" }
        require(visualReference.length <= REFERENCE_LIMIT) { "المرجع البصري أطول من الحد" }
        require(version >= 1) { "إصدار البطاقة يبدأ من 1" }
    }

    /** الوصف الحرفي الكامل الذي يدخل كل برومبت. */
    val promptClause: String
        get() = listOf(descriptionEn.trim(), wardrobeEn.trim())
            .filter { it.isNotEmpty() }.joinToString(", wearing ")

    companion object {
        const val NAME_LIMIT = 80
        const val DESCRIPTION_LIMIT = 300
        const val WARDROBE_LIMIT = 200
        const val REFERENCE_LIMIT = 300
    }
}

/** لقطة واحدة في اللوحة؛ موضعها يحدد رمزها SH01..SH20. */
data class StoryboardShot(
    val ideaAr: String,
    val subjectEn: String = "",
    val characterCardId: Long = 0,
    val duration: ClipDuration = ClipDuration.S10,
    val shot: ShotType = ShotType.WIDE,
    val camera: CameraMove = CameraMove.PUSH_IN,
    val light: SceneLight = SceneLight.GOLDEN_HOUR,
    val era: EraSetting = EraSetting.ANCIENT_YEMEN,
    val mood: SceneMood = SceneMood.EPIC,
    val liveMotion: Boolean = true,
    val modestDress: Boolean = true,
    val noOnScreenText: Boolean = true,
    val voiceoverAr: String = "",
    /** انتقال إلى اللقطة التالية بوصف عربي حر (قطع/ذوبان/مسح...). */
    val transitionAr: String = ""
) {
    init {
        require(ideaAr.isNotBlank() && ideaAr.length <= CinematicRequest.IDEA_LIMIT) {
            "فكرة اللقطة مطلوبة ومحدودة"
        }
        require(subjectEn.length <= CinematicRequest.SUBJECT_LIMIT) { "الوصف الإنجليزي أطول من الحد" }
        require(voiceoverAr.length <= CinematicRequest.VOICEOVER_LIMIT) { "التعليق الصوتي أطول من الحد" }
        require(transitionAr.length <= TRANSITION_LIMIT) { "وصف الانتقال أطول من الحد" }
    }

    fun toRequest(aspect: AspectRatio, character: CharacterCard?): CinematicRequest =
        CinematicRequest(
            ideaAr = ideaAr,
            subjectEn = subjectEn,
            characterNameAr = character?.nameAr.orEmpty(),
            characterEn = character?.promptClause.orEmpty().take(CinematicRequest.CHARACTER_LIMIT),
            aspect = aspect,
            duration = duration,
            shot = shot,
            camera = camera,
            light = light,
            era = era,
            mood = mood,
            liveMotion = liveMotion,
            modestDress = modestDress && (character?.modestDress ?: true),
            noOnScreenText = noOnScreenText,
            voiceoverAr = voiceoverAr
        )

    companion object {
        const val TRANSITION_LIMIT = 120
    }
}

/** حلقة كاملة: عنوان ونسبة وزمن مستهدف (افتراضيًا 200 ثانية) ولقطات وشخصيات. */
data class EpisodeBoard(
    val title: String,
    val aspect: AspectRatio = AspectRatio.VERTICAL_9_16,
    val targetSeconds: Int = DEFAULT_TARGET_SECONDS,
    val shots: List<StoryboardShot> = emptyList(),
    val characters: List<CharacterCard> = emptyList(),
    val createdAt: Long = 0,
    val updatedAt: Long = 0
) {
    init {
        require(title.isNotBlank() && title.length <= TITLE_LIMIT) { "عنوان الحلقة مطلوب ومحدود" }
        require(targetSeconds in 10..3600) { "الزمن المستهدف خارج النطاق" }
        require(shots.size <= MAX_SHOTS) { "اللوحة بحد أقصى $MAX_SHOTS لقطة" }
        require(characters.size <= MAX_CHARACTERS) { "بطاقات الشخصيات أكثر من الحد" }
    }

    val totalSeconds: Int get() = shots.sumOf { it.duration.seconds }
    val remainingSeconds: Int get() = targetSeconds - totalSeconds
    val isComplete: Boolean get() = shots.isNotEmpty() && totalSeconds == targetSeconds

    fun shotCode(index: Int): String = "SH" + (index + 1).toString().padStart(2, '0')

    fun characterFor(shot: StoryboardShot): CharacterCard? =
        characters.firstOrNull { it.id != 0L && it.id == shot.characterCardId }

    companion object {
        const val MAX_SHOTS = 20
        const val MAX_CHARACTERS = 20
        const val TITLE_LIMIT = 120
        const val DEFAULT_TARGET_SECONDS = 200
    }
}

/** ترميز حزمة الحلقة JSON للتصدير/الاستيراد، وMarkdown للقراءة والنسخ. */
object EpisodePackCodec {
    const val FORMAT = "forgeprom.episode"
    const val VERSION = 1
    const val MAX_FILE_BYTES = 512 * 1024

    fun toJson(board: EpisodeBoard): String = SimpleJson.stringifyLimited(
        linkedMapOf<String, Any?>(
            "format" to FORMAT,
            "version" to VERSION,
            "title" to board.title,
            "aspect" to board.aspect.name,
            "targetSeconds" to board.targetSeconds,
            "createdAt" to board.createdAt,
            "updatedAt" to board.updatedAt,
            "characters" to board.characters.map { card ->
                linkedMapOf<String, Any?>(
                    "id" to card.id, "nameAr" to card.nameAr,
                    "descriptionEn" to card.descriptionEn, "wardrobeEn" to card.wardrobeEn,
                    "modestDress" to card.modestDress, "visualReference" to card.visualReference,
                    "version" to card.version, "createdAt" to card.createdAt,
                    "updatedAt" to card.updatedAt
                )
            },
            "shots" to board.shots.map { shot ->
                linkedMapOf<String, Any?>(
                    "ideaAr" to shot.ideaAr, "subjectEn" to shot.subjectEn,
                    "characterCardId" to shot.characterCardId,
                    "duration" to shot.duration.name, "shot" to shot.shot.name,
                    "camera" to shot.camera.name, "light" to shot.light.name,
                    "era" to shot.era.name, "mood" to shot.mood.name,
                    "liveMotion" to shot.liveMotion, "modestDress" to shot.modestDress,
                    "noOnScreenText" to shot.noOnScreenText,
                    "voiceoverAr" to shot.voiceoverAr, "transitionAr" to shot.transitionAr
                )
            }
        ),
        MAX_FILE_BYTES
    )

    fun fromJson(text: String): EpisodeBoard {
        require(SimpleJson.utf8Length(text) <= MAX_FILE_BYTES) { "حزمة الحلقة أكبر من الحد" }
        val root = SimpleJson.parse(text) as? Map<*, *>
            ?: throw IllegalArgumentException("حزمة الحلقة يجب أن تكون كائن JSON")
        require(root["format"] == FORMAT) { "ليست حزمة حلقة Forgeprom" }
        val version = (root["version"] as? Number)?.toLong() ?: 0L
        require(version == VERSION.toLong()) { "إصدار حزمة حلقة غير مدعوم: $version" }
        val charactersRaw = root.listField("characters")
        val shotsRaw = root.listField("shots")
        require(charactersRaw.size <= EpisodeBoard.MAX_CHARACTERS) { "بطاقات أكثر من الحد" }
        require(shotsRaw.size <= EpisodeBoard.MAX_SHOTS) { "لقطات أكثر من الحد" }
        return EpisodeBoard(
            title = root.textField("title", EpisodeBoard.TITLE_LIMIT),
            aspect = enumOr(root.textField("aspect", 32), AspectRatio.VERTICAL_9_16),
            targetSeconds = root.longField("targetSeconds", 200L).toInt(),
            createdAt = root.longField("createdAt", 0L),
            updatedAt = root.longField("updatedAt", 0L),
            characters = charactersRaw.map { item ->
                val m = item.objectField()
                CharacterCard(
                    id = m.longField("id", 0L),
                    nameAr = m.textField("nameAr", CharacterCard.NAME_LIMIT),
                    descriptionEn = m.textField("descriptionEn", CharacterCard.DESCRIPTION_LIMIT),
                    wardrobeEn = m.textField("wardrobeEn", CharacterCard.WARDROBE_LIMIT),
                    modestDress = m.boolField("modestDress", true),
                    visualReference = m.textField("visualReference", CharacterCard.REFERENCE_LIMIT),
                    version = m.longField("version", 1L).toInt().coerceAtLeast(1),
                    createdAt = m.longField("createdAt", 0L),
                    updatedAt = m.longField("updatedAt", 0L)
                )
            },
            shots = shotsRaw.map { item ->
                val m = item.objectField()
                StoryboardShot(
                    ideaAr = m.textField("ideaAr", CinematicRequest.IDEA_LIMIT),
                    subjectEn = m.textField("subjectEn", CinematicRequest.SUBJECT_LIMIT),
                    characterCardId = m.longField("characterCardId", 0L),
                    duration = enumOr(m.textField("duration", 32), ClipDuration.S10),
                    shot = enumOr(m.textField("shot", 32), ShotType.WIDE),
                    camera = enumOr(m.textField("camera", 32), CameraMove.PUSH_IN),
                    light = enumOr(m.textField("light", 32), SceneLight.GOLDEN_HOUR),
                    era = enumOr(m.textField("era", 32), EraSetting.ANCIENT_YEMEN),
                    mood = enumOr(m.textField("mood", 32), SceneMood.EPIC),
                    liveMotion = m.boolField("liveMotion", true),
                    modestDress = m.boolField("modestDress", true),
                    noOnScreenText = m.boolField("noOnScreenText", true),
                    voiceoverAr = m.textField("voiceoverAr", CinematicRequest.VOICEOVER_LIMIT),
                    transitionAr = m.textField("transitionAr", StoryboardShot.TRANSITION_LIMIT)
                )
            }
        )
    }

    /** حزمة Markdown كاملة: كل لقطة ببرومبتاتها الثلاثة وتعليقها وانتقالها. */
    fun toMarkdown(board: EpisodeBoard): String {
        val out = StringBuilder()
        out.appendLine("# حزمة حلقة سينمائية — ${board.title}")
        out.appendLine(
            "- النسبة: ${board.aspect.ratio} (${board.aspect.sizeHint}) · " +
                "اللقطات: ${board.shots.size} · الزمن: ${board.totalSeconds} من " +
                "${board.targetSeconds} ثانية" +
                if (board.isComplete) " (مكتمل)" else " (متبقٍ ${board.remainingSeconds} ثانية)"
        )
        if (board.characters.isNotEmpty()) {
            out.appendLine()
            out.appendLine("## بطاقات الشخصيات الثابتة")
            board.characters.forEach { card ->
                out.appendLine(
                    "- ${card.nameAr} (إصدار ${card.version}): ${card.promptClause}" +
                        if (card.visualReference.isNotBlank()) " · مرجع: ${card.visualReference}" else ""
                )
            }
        }
        board.shots.forEachIndexed { index, shot ->
            val pack = CinematicPromptBuilder.build(shot.toRequest(board.aspect, board.characterFor(shot)))
            out.appendLine()
            out.appendLine("## ${board.shotCode(index)} — ${shot.ideaAr.trim().take(60)} (${shot.duration.seconds} ثوانٍ)")
            out.appendLine("### برومبت الصورة (EN)")
            out.appendLine(pack.imagePrompt)
            out.appendLine("### برومبت حركة الفيديو (EN)")
            out.appendLine(pack.motionPrompt)
            out.appendLine("### البرومبت السلبي (EN)")
            out.appendLine(pack.negativePrompt)
            if (shot.voiceoverAr.isNotBlank()) {
                out.appendLine("### التعليق الصوتي")
                out.appendLine(shot.voiceoverAr.trim())
            }
            if (shot.transitionAr.isNotBlank()) {
                out.appendLine("### الانتقال للتالية")
                out.appendLine(shot.transitionAr.trim())
            }
        }
        out.appendLine()
        out.appendLine(
            "تنبيه صادق: المدد وصفية في البرومبت ويضبطها مولّد الفيديو الخارجي، " +
                "وعبارة ثبات الشخصية ترفع احتمال الاستمرارية ولا تضمنها."
        )
        return out.toString().trimEnd()
    }

    private inline fun <reified T : Enum<T>> enumOr(name: String, fallback: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: fallback

    private fun Map<*, *>.listField(key: String): List<Any?> {
        val value = this[key] ?: return emptyList()
        return value as? List<*> ?: throw IllegalArgumentException("'$key' يجب أن تكون مصفوفة")
    }

    private fun Any?.objectField(): Map<*, *> =
        this as? Map<*, *> ?: throw IllegalArgumentException("عنصر الحزمة يجب أن يكون كائنًا")

    private fun Map<*, *>.textField(key: String, max: Int): String {
        val value = this[key] ?: return ""
        val text = value as? String ?: throw IllegalArgumentException("'$key' يجب أن تكون نصًا")
        require(text.length <= max) { "'$key' أطول من الحد" }
        return text
    }

    private fun Map<*, *>.longField(key: String, default: Long): Long {
        val value = this[key] ?: return default
        val number = value as? Number ?: throw IllegalArgumentException("'$key' يجب أن تكون رقمًا")
        return number.toLong()
    }

    private fun Map<*, *>.boolField(key: String, default: Boolean): Boolean {
        val value = this[key] ?: return default
        return value as? Boolean ?: throw IllegalArgumentException("'$key' يجب أن تكون منطقية")
    }
}

/** تحويل نص مشهد مكتوب إلى تعبئة أولية للصانع السينمائي دون فقد النص. */
data class CinematicPrefill(
    val ideaAr: String,
    val subjectEn: String,
    val characterNameAr: String = "",
    val voiceoverAr: String = ""
)

object SceneToCinematic {
    /**
     * يأخذ أول فقرة وصفية من المشهد فكرةً، ويقترح الوصف الإنجليزي من
     * القاموس، ويبقي النص الأصلي في المحرر كما هو — انتقال بلا فقد.
     */
    fun fromScene(title: String, sceneText: String): CinematicPrefill {
        val clean = sceneText.trim()
        val firstParagraph = clean.lineSequence()
            .map { it.trim() }
            .firstOrNull { it.length >= 12 }
            ?: title.trim()
        val idea = firstParagraph.take(CinematicRequest.IDEA_LIMIT)
        return CinematicPrefill(
            ideaAr = idea,
            subjectEn = CinematicGlossary.suggest(idea)
        )
    }
}
