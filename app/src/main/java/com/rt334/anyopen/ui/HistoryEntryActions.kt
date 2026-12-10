package com.rt334.anyopen.ui

import com.rt334.anyopen.data.model.OpenHistoryEntity
import java.util.Locale

/**
 * Pure policy for the quick actions offered on an open-history row.
 *
 * History stores the full primary URI in [OpenHistoryEntity.uriString]. Text-only
 * shares fall back to the first 120 characters of the shared text, so they must
 * not be presented as a copyable URI or re-opened as a link.
 */
object HistoryEntryActions {

    private const val EMPTY_URI_PLACEHOLDER = "无附加 URI"

    /** One URI with no whitespace, e.g. `content://`, `https://` or `magnet:?xt=...`. */
    private val URI_LIKE = Regex("^[A-Za-z][A-Za-z0-9+.-]*:\\S+$")

    /**
     * Schemes that can be handed back to the chooser without a live URI grant.
     * `content://` is intentionally absent: the one-shot read grant from the
     * original open request is gone, so a re-open would only fail downstream.
     */
    private val REOPENABLE_SCHEMES = setOf(
        "http", "https", "ftp", "magnet", "tel", "sms", "smsto", "mailto", "geo", "market"
    )

    /** Text to put on the clipboard, or null when the row has no original URI. */
    fun copyText(entry: OpenHistoryEntity): String? =
        entry.uriString.trim().takeIf {
            it != EMPTY_URI_PLACEHOLDER && URI_LIKE.matches(it)
        }

    /** Original VIEW URI that can safely go through the chooser again. */
    fun reopenUri(entry: OpenHistoryEntity): String? {
        if (entry.sourceAction != "VIEW") return null
        val uri = copyText(entry) ?: return null
        val scheme = uri.substringBefore(':').lowercase(Locale.ROOT)
        return uri.takeIf { scheme in REOPENABLE_SCHEMES }
    }
}
