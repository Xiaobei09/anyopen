package com.rt334.anyopen.engine

import com.rt334.anyopen.data.model.MatchCategory

/**
 * Detects pattern tokens that can never match their category.
 *
 * MIME matching (used by both MIME type rules and system-share rules) accepts
 * concrete type/subtype pairs, the universal wildcard and wildcard subtypes; a
 * bare token like `image` silently never matches.
 *
 * Extension matching compares the token with the lowercased substring after the
 * final dot of the file name, which is limited to 1-10 letters or digits. A
 * compound suffix like `tar.gz` therefore never matches, nor does a token that
 * carries punctuation. URL tokens stay intentionally permissive because the app
 * exists to route arbitrary hosts, schemes and link keywords.
 */
object RulePatternValidation {

    /** True when the category's matcher can never accept any of the decoded tokens. */
    fun isPatternUnmatchable(category: MatchCategory, pattern: String): Boolean =
        when (category) {
            MatchCategory.MIME_TYPE, MatchCategory.SHARE_ACTION ->
                unmatchableMimeTokens(pattern).isNotEmpty()
            MatchCategory.EXTENSION ->
                unmatchableExtensionTokens(pattern).isNotEmpty()
            else -> false
        }

    fun unmatchableMimeTokens(pattern: String): List<String> =
        MatchPatternTokens.parse(pattern).filter { token ->
            token != "*" && token != "*/*" && '/' !in token
        }

    fun unmatchableExtensionTokens(pattern: String): List<String> =
        MatchPatternTokens.parse(pattern).filter { token ->
            token != "*" && (token.length > MAX_EXTENSION_LENGTH || token.any { !it.isLetterOrDigit() })
        }

    private const val MAX_EXTENSION_LENGTH = 10
}
