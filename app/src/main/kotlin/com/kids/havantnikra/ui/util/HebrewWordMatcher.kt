package com.kids.havantnikra.ui.util

import com.kids.havantnikra.domain.model.VocabularyItem

/**
 * Matches surface tokens in Hebrew sentences against a story's vocabulary list,
 * accounting for punctuation, common Hebrew prefixes (ה, ו, ב, ל, מ, כ, ש),
 * and simple plural/feminine inflections (ים, ות, ה).
 */
object HebrewWordMatcher {

    private val prefixes = listOf("וה", "בה", "לה", "מה", "שה", "כה", "ה", "ו", "ב", "ל", "מ", "כ", "ש")
    private val trimChars = charArrayOf(
        '.', ',', '!', '?', ':', ';', '"', '\'', '״', '׳', '(', ')', '[', ']', '–', '-', '—'
    )

    fun cleanToken(rawToken: String): String = rawToken.trim(*trimChars)

    fun findMatchingVocabulary(rawToken: String, vocabulary: List<VocabularyItem>): VocabularyItem? {
        val cleaned = cleanToken(rawToken)
        if (cleaned.length < 2 || vocabulary.isEmpty()) return null

        // 1. Exact match
        vocabulary.firstOrNull { it.word == cleaned }?.let { return it }

        // 2. Strip common Hebrew prefixes from surface word
        val candidateForms = mutableSetOf(cleaned)
        for (p in prefixes) {
            if (cleaned.startsWith(p) && cleaned.length - p.length >= 2) {
                candidateForms.add(cleaned.removePrefix(p))
            }
        }

        for (form in candidateForms) {
            vocabulary.firstOrNull { vocab ->
                val target = vocab.word.trim()
                form == target ||
                    // Plural/inflected forms of vocabulary stem (minimum 3-letter root)
                    (target.length >= 3 && (
                        form == "${target}ים" ||
                            form == "${target}ות" ||
                            form == "${target}ה" ||
                            (target.endsWith("ה") && target.length >= 4 && form.startsWith(target.dropLast(1)))
                        )) ||
                    // Infinitive prefix 'ל' in vocabulary vs conjugated verb in text (e.g. "לפענח" vs "פיענח"/"לפענח")
                    (target.startsWith("ל") && target.length >= 4 && form == target.removePrefix("ל"))
            }?.let { return it }
        }

        return null
    }
}
