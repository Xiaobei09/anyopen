package com.rt334.anyopen.engine

/**
 * Detects pattern tokens that can never match their category.
 *
 * MIME matching accepts concrete type/subtype pairs, the universal wildcard
 * and wildcard subtypes; a bare token like `image` silently never matches.
 * Extension and URL tokens stay intentionally permissive because the app exists
 * to route arbitrary suffixes, hosts and custom schemes.
 */
object RulePatternValidation {

    fun unmatchableMimeTokens(pattern: String): List<String> =
        MatchPatternTokens.parse(pattern).filter { token ->
            token != "*" && token != "*/*" && '/' !in token
        }
}
