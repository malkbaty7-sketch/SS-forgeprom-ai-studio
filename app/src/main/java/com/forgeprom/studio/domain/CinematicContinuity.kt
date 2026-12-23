package com.forgeprom.studio.domain

/**
 * v2.2 — فحص استمرارية لوحة الحلقة قبل توليد اللقطات خارجيًا:
 * زمن لا يطابق الهدف، لقطات بلا تعليق صوتي، شخصية مختارة غير
 * موجودة في البطاقات، أفكار مكررة حرفيًا، وانتقالات غائبة بين
 * اللقطات. تحذيرات عربية قابلة للعرض، لا منع ولا تعديل صامت.
 */
object CinematicContinuity {

    data class Report(
        val warnings: List<String>,
        val totalSeconds: Int,
        val targetSeconds: Int,
        val shotsWithoutVoiceover: List<String>,
        val ready: Boolean
    )

    fun check(board: EpisodeBoard): Report {
        val warnings = mutableListOf<String>()
        val codes = board.shots.indices.map { board.shotCode(it) }
        if (board.shots.isEmpty()) {
            warnings += "اللوحة بلا لقطات بعد."
        }
        if (board.shots.isNotEmpty() && board.totalSeconds != board.targetSeconds) {
            val diff = board.targetSeconds - board.totalSeconds
            warnings += if (diff > 0) {
                "زمن اللقطات ${board.totalSeconds} ثانية، ينقص $diff ثانية عن الهدف ${board.targetSeconds}."
            } else {
                "زمن اللقطات ${board.totalSeconds} ثانية، يزيد ${-diff} ثانية عن الهدف ${board.targetSeconds}."
            }
        }
        val noVoice = board.shots.mapIndexedNotNull { i, shot ->
            if (shot.voiceoverAr.isBlank()) codes[i] else null
        }
        if (noVoice.isNotEmpty() && board.shots.isNotEmpty()) {
            warnings += "لقطات بلا تعليق صوتي: ${noVoice.joinToString("، ")}."
        }
        board.shots.forEachIndexed { i, shot ->
            if (shot.characterCardId != 0L && board.characterFor(shot) == null) {
                warnings += "${codes[i]}: بطاقة الشخصية المختارة غير موجودة في اللوحة؛ سيُبنى الوصف دونها."
            }
            if (shot.subjectEn.isBlank()) {
                warnings += "${codes[i]}: بلا وصف إنجليزي؛ سيعتمد المولّد على الفكرة العربية وحدها."
            }
        }
        val duplicateIdeas = board.shots.groupBy { ArabicSearch.normalize(it.ideaAr.trim()) }
            .filterValues { it.size > 1 }.keys
        if (duplicateIdeas.isNotEmpty()) {
            warnings += "أفكار لقطات مكررة حرفيًا (${duplicateIdeas.size})؛ راجعها قبل التوليد."
        }
        val missingTransitions = board.shots.dropLast(1)
            .count { it.transitionAr.isBlank() }
        if (board.shots.size > 1 && missingTransitions > 0) {
            warnings += "$missingTransitions انتقالًا بين اللقطات بلا وصف؛ سيُفترض قطع مباشر."
        }
        val usedCharacterIds = board.shots.map { it.characterCardId }.toSet()
        val unused = board.characters.filter { it.id != 0L && it.id !in usedCharacterIds }
        if (unused.isNotEmpty()) {
            warnings += "بطاقات شخصيات غير مستخدمة في أي لقطة: " +
                unused.joinToString("، ") { it.nameAr } + "."
        }
        return Report(
            warnings = warnings,
            totalSeconds = board.totalSeconds,
            targetSeconds = board.targetSeconds,
            shotsWithoutVoiceover = noVoice,
            ready = board.shots.isNotEmpty() && board.totalSeconds == board.targetSeconds &&
                board.shots.all { it.characterCardId == 0L || board.characterFor(it) != null }
        )
    }
}
