package com.forgeprom.studio.domain

/**
 * v2.0 — بحث كلمات محلي داخل كتاب بسياق وترتيب صلة.
 *
 * تطبيع عربي خفيف (تشكيل وتطويل وهمزات وألفات) مع خريطة مواضع تعيد
 * المقتطف من النص الأصلي كما هو، لا من المطبّع. الترتيب: تكرار
 * المطابقة أولًا ثم قرب المصطلحات. كله على الجهاز؛ لا فهرسة سحابية.
 */
object BookSearch {

    data class Hit(
        val partIndex: Int,
        val occurrences: Int,
        val snippet: String,
        /** موضع أول مطابقة داخل [snippet] لتمييزها في الواجهة. */
        val matchStartInSnippet: Int,
        val matchLength: Int,
        val score: Int
    )

    private const val CONTEXT_CHARS = 90
    const val MAX_HITS = 50
    const val MAX_QUERY_CHARS = 200

    fun search(parts: List<String>, query: String, maxHits: Int = MAX_HITS): List<Hit> {
        val terms = normalize(query.trim().take(MAX_QUERY_CHARS))
            .split(Regex("\\s+")).filter { it.length >= 2 }.distinct()
        if (terms.isEmpty()) return emptyList()
        val hits = mutableListOf<Hit>()
        parts.forEachIndexed { partIndex, content ->
            val (normalized, map) = normalizeWithMap(content)
            var occurrences = 0
            var termsFound = 0
            var firstAt = -1
            var firstTerm = ""
            var lastAt = -1
            for (term in terms) {
                var from = 0
                var termFound = false
                while (true) {
                    val at = normalized.indexOf(term, from)
                    if (at < 0) break
                    occurrences++
                    termFound = true
                    if (firstAt < 0 || at < firstAt) { firstAt = at; firstTerm = term }
                    if (at > lastAt) lastAt = at
                    from = at + term.length
                }
                if (termFound) termsFound++
            }
            if (occurrences == 0 || firstAt < 0) return@forEachIndexed
            val originalStart = map.getOrElse(firstAt) { 0 }
            val originalEnd = map.getOrElse(firstAt + firstTerm.length - 1) { originalStart } + 1
            val snippetStart = (originalStart - CONTEXT_CHARS).coerceAtLeast(0)
            val snippetEnd = (originalEnd + CONTEXT_CHARS).coerceAtMost(content.length)
            val span = if (lastAt > firstAt) lastAt - firstAt else 0
            val proximityBonus = if (terms.size > 1 && span in 1..400) 20 else 0
            // v2.2 — جزء يحوي كل المصطلحات يتقدم على جزء يكرر مصطلحًا
            // واحدًا كثيرًا، والتكرار نفسه مسقوف حتى لا يهيمن جزء ضخم.
            val allTermsBonus = if (terms.size > 1 && termsFound == terms.size) 100 else 0
            val cappedOccurrences = minOf(occurrences, 20)
            hits += Hit(
                partIndex = partIndex,
                occurrences = occurrences,
                snippet = content.substring(snippetStart, snippetEnd).replace('\n', ' '),
                matchStartInSnippet = originalStart - snippetStart,
                matchLength = (originalEnd - originalStart).coerceAtLeast(1),
                score = cappedOccurrences * 10 + proximityBonus + allTermsBonus + termsFound * 15 - partIndex / 100
            )
        }
        return hits.sortedWith(
            compareByDescending<Hit> { it.score }.thenBy { it.partIndex }
        ).take(maxHits.coerceIn(1, MAX_HITS))
    }

    fun normalize(text: String): String = normalizeWithMap(text).first

    /**
     * تطبيع مع خريطة: كل حرف ناتج يقابله موضعه في الأصل، كي يبقى
     * المقتطف والتمييز صادقين رغم حذف التشكيل والتطويل.
     */
    internal fun normalizeWithMap(text: String): Pair<String, IntArray> {
        val out = StringBuilder(text.length)
        val map = mutableListOf<Int>()
        text.forEachIndexed { index, ch ->
            val mapped: Char? = when {
                ch in '\u064B'..'\u0652' || ch == '\u0670' || ch == '\u0640' -> null
                ch == 'إ' || ch == 'أ' || ch == 'آ' || ch == 'ٱ' -> 'ا'
                ch == 'ى' || ch == 'ئ' -> 'ي'
                ch == 'ؤ' -> 'و'
                ch == 'ة' -> 'ه'
                else -> ch.lowercaseChar()
            }
            if (mapped != null) {
                out.append(mapped)
                map += index
            }
        }
        return out.toString() to map.toIntArray()
    }
}
