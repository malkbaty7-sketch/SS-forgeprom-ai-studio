package com.forgeprom.studio.domain


/**
 * Local lexical retrieval over the currently visible story notes.
 *
 * R21: normalization is shared with project search (Alef variants, diacritics,
 * taa marbuta, tatweel), ranking rewards term frequency and proximity, and
 * passages are returned with their source order for deterministic output.
 */
object StoryContext {
    private val words = Regex("[\\p{L}\\p{N}]+")
    private val marks = Regex("[\\p{M}ـ]")
    private val punctuation = Regex("[\\n.!؟؟؛;]+")
    private val stopWords = setOf(
        "من", "في", "على", "الى", "عن", "مع", "هذا", "هذه", "ذلك", "التي", "الذي",
        "كان", "كانت", "بعد", "قبل", "ثم", "لكن", "او", "ان", "لا", "ما", "كل",
        "the", "and", "for", "with", "that", "this", "from", "was", "were"
    ).map(ArabicSearch::normalize).toSet()

    data class RankedPassage(
        val sourceIndex: Int,
        val text: String,
        val score: Double
    )

    private fun tokens(text: String): List<String> = words.findAll(
        marks.replace(ArabicSearch.normalize(text), "")
    ).map { it.value }
        .filter { it.length >= 2 && it !in stopWords && it !in setOf("ال", "وال", "بال", "كال", "fal") }
        .toList()

    fun retrieve(brief: String, notes: String): String = rank(brief, notes)
        .joinToString("\n") { it.text }
        .take(MAX_CONTEXT_CHARS)

    fun rank(brief: String, notes: String, limit: Int = 3): List<RankedPassage> {
        val query = tokens(brief).distinct()
        if (query.isEmpty()) return emptyList()
        // v2.2 — مقاطع شبه مكررة لا تملأ خانات السياق بنفس المعلومة.
        val seenTokenSets = mutableSetOf<Set<String>>()
        val passages = notes.split(punctuation)
            .map(String::trim)
            .filter(String::isNotEmpty)
            .distinct()
            .filter { passage ->
                val key = tokens(passage).toSet()
                key.isEmpty() || seenTokenSets.add(key)
            }
        if (passages.isEmpty()) return emptyList()

        val documentFrequency = query.associateWith { term ->
            passages.count { passage -> tokens(passage).contains(term) }
        }
        val querySet = query.toSet()
        val ranked = passages.mapIndexedNotNull { index, passage ->
            val passageTokens = tokens(passage)
            if (passageTokens.isEmpty()) return@mapIndexedNotNull null
            val counts = passageTokens.groupingBy { it }.eachCount()
            var score = 0.0
            for (term in query) {
                val frequency = counts[term] ?: 0
                if (frequency == 0) continue
                // Rare terms matter more; repeated terms still help but saturate.
                val rarity = 1.0 + kotlin.math.ln((passages.size + 1.0) / (1.0 + (documentFrequency[term] ?: 0)))
                score += rarity * (1.0 + kotlin.math.ln(frequency.toDouble()))
            }
            if (score <= 0.0) return@mapIndexedNotNull null
            val positions = passageTokens.mapIndexedNotNull { position, token ->
                if (token in querySet) position else null
            }
            if (positions.size >= 2) {
                val span = positions.max() - positions.min() + 1
                score += 1.5 * positions.size / span
            }
            // Explicit user notes often start with a heading; give a small bonus
            // to passages containing a larger fraction of query terms.
            score += querySet.intersect(passageTokens.toSet()).size.toDouble() / querySet.size
            RankedPassage(index, passage, score)
        }
        return ranked
            .sortedWith(compareByDescending<RankedPassage> { it.score }.thenBy { it.sourceIndex })
            .take(limit)
            .sortedBy { it.sourceIndex }
    }

    const val MAX_CONTEXT_CHARS = 900
}
