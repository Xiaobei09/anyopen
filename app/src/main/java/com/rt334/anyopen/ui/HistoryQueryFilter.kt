package com.rt334.anyopen.ui

import com.rt334.anyopen.data.model.OpenHistoryEntity
import java.util.Locale

/**
 * Pure search filter for the open-history list.
 *
 * Every whitespace-separated token must match at least one searchable field:
 * display name, original URI, source action, MIME type actually used, target
 * app/package, or the matched rule name. A blank query returns the input
 * untouched, so the history header and row actions compose without branching.
 */
object HistoryQueryFilter {

    fun filter(entries: List<OpenHistoryEntity>, query: String): List<OpenHistoryEntity> {
        val tokens = query.trim()
            .lowercase(Locale.ROOT)
            .split(WHITESPACE)
            .filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return entries

        return entries.filter { entry ->
            val haystacks = listOf(
                entry.displayName,
                entry.uriString,
                entry.sourceAction,
                entry.mimeType,
                entry.overrideMimeUsed,
                entry.targetAppName,
                entry.targetPackageName,
                entry.matchedRuleName
            ).map { it.lowercase(Locale.ROOT) }

            tokens.all { token -> haystacks.any { it.contains(token) } }
        }
    }

    private val WHITESPACE = Regex("\\s+")
}
