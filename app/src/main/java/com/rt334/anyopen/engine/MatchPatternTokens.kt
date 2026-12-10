package com.rt334.anyopen.engine

import java.util.Locale

/**
 * Normalizes a rule match pattern into the tokens consumed by the engine.
 *
 * Splits on commas, semicolons and any whitespace, lowercases everything,
 * removes a leading dot (`".md"` and `"md"` describe the same extension) and
 * drops empty entries. Matching, duplicate detection and the rule test bench
 * share this parser so their tokenization cannot drift apart.
 */
object MatchPatternTokens {

    fun parse(pattern: String): List<String> =
        pattern.split(SEPARATOR)
            .map { it.trim().lowercase(Locale.ROOT).removePrefix(".") }
            .filter { it.isNotEmpty() }

    fun first(pattern: String): String = parse(pattern).firstOrNull().orEmpty()

    private val SEPARATOR = Regex("[,;\\s]+")
}
