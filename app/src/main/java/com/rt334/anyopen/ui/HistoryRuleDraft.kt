package com.rt334.anyopen.ui

import com.rt334.anyopen.data.model.MatchCategory
import com.rt334.anyopen.data.model.OpenHistoryEntity
import java.util.Locale

/**
 * Pre-filled rule values derived from one open-history entry.
 *
 * The history row already knows what was opened, which action delivered it and
 * which MIME type the system reported. Turning that into a rule keeps the user
 * from re-typing the host/scheme/extension after a one-off manual open.
 */
data class HistoryRuleDraft(
    val name: String,
    val category: MatchCategory,
    val pattern: String
)

object HistoryRuleDraftBuilder {

    private const val EMPTY_URI_PLACEHOLDER = "无附加 URI"

    private val SCHEME = Regex("^[a-z][a-z0-9+.-]*$")
    private val HOST = Regex("^[a-z0-9]([a-z0-9.-]*[a-z0-9])?$")
    private val MIME = Regex("^[a-z0-9][a-z0-9!#\$&^_.+-]*/[a-z0-9][a-z0-9!#\$&^_.+*-]*\$")

    private val WEB_SCHEMES = setOf("http", "https", "ftp", "ftps")
    private val FILE_SCHEMES = setOf("content", "file")
    private val SHARE_ACTIONS = setOf("SEND", "SEND_MULTI")

    /**
     * Returns null when the entry carries no usable pattern (for example a
     * text-only share with no concrete MIME type and no file extension).
     */
    fun from(entry: OpenHistoryEntity): HistoryRuleDraft? {
        val mime = entry.mimeType.substringBefore(';').trim().lowercase(Locale.ROOT)
        val extension = extensionOf(entry.displayName)
            .ifEmpty { extensionOf(entry.uriString) }
        val action = entry.sourceAction.trim().uppercase(Locale.ROOT)

        return if (action in SHARE_ACTIONS) {
            shareDraft(mime, extension)
        } else {
            viewDraft(entry.uriString, mime, extension)
        }
    }

    private fun shareDraft(mime: String, extension: String): HistoryRuleDraft? {
        if (isConcreteMime(mime)) {
            return HistoryRuleDraft(
                name = "分享 $mime 内容",
                category = MatchCategory.SHARE_ACTION,
                pattern = mime
            )
        }
        if (extension.isNotEmpty()) {
            return HistoryRuleDraft(
                name = "分享 .$extension 文件",
                category = MatchCategory.EXTENSION,
                pattern = extension
            )
        }
        return null
    }

    private fun viewDraft(
        uriString: String,
        mime: String,
        extension: String
    ): HistoryRuleDraft? {
        val uri = uriString.trim()
        if (uri.isEmpty() || uri == EMPTY_URI_PLACEHOLDER) {
            return fileDraft(mime, extension)
        }

        val scheme = uri.substringBefore(':').lowercase(Locale.ROOT)
        if (!SCHEME.matches(scheme)) {
            return fileDraft(mime, extension)
        }

        if (scheme in WEB_SCHEMES) {
            val host = hostOf(uri)
            return if (host != null) {
                HistoryRuleDraft(
                    name = "打开 $host 链接",
                    category = MatchCategory.URL_SCHEME,
                    pattern = host
                )
            } else {
                HistoryRuleDraft(
                    name = "打开 $scheme 链接",
                    category = MatchCategory.URL_SCHEME,
                    pattern = scheme
                )
            }
        }

        // magnet:, tel:, market: and other custom schemes match by scheme token.
        if (scheme !in FILE_SCHEMES) {
            return HistoryRuleDraft(
                name = "打开 $scheme: 链接",
                category = MatchCategory.URL_SCHEME,
                pattern = scheme
            )
        }

        return fileDraft(mime, extension)
    }

    private fun fileDraft(mime: String, extension: String): HistoryRuleDraft? {
        if (extension.isNotEmpty()) {
            return HistoryRuleDraft(
                name = "打开 .$extension 文件",
                category = MatchCategory.EXTENSION,
                pattern = extension
            )
        }
        if (isConcreteMime(mime)) {
            return HistoryRuleDraft(
                name = "打开 $mime 文件",
                category = MatchCategory.MIME_TYPE,
                pattern = mime
            )
        }
        return null
    }

    private fun isConcreteMime(mime: String): Boolean =
        mime != "*/*" && mime != "text/uri-list" && MIME.matches(mime)

    /** Lowercase host without userinfo, port or IPv6 brackets. */
    private fun hostOf(uri: String): String? {
        val authority = uri.substringAfter(':', "")
            .takeIf { it.startsWith("//") }
            ?.removePrefix("//")
            ?.substringBefore('/')
            ?.substringBefore('?')
            ?.substringBefore('#')
            ?.substringAfterLast('@')
            ?: return null
        val host = if (authority.startsWith("[")) {
            authority.substringAfter('[').substringBefore(']')
        } else {
            authority.substringBefore(':')
        }
        return host.lowercase(Locale.ROOT).takeIf { HOST.matches(it) }
    }

    private fun extensionOf(value: String): String {
        val candidate = value.substringBefore('?')
            .substringBefore('#')
            .substringAfterLast('/')
        val dot = candidate.lastIndexOf('.')
        if (dot <= 0 || dot == candidate.lastIndex) return ""
        val extension = candidate.substring(dot + 1).lowercase(Locale.ROOT)
        return extension.takeIf {
            it.length in 1..10 && it.all { c -> c.isLetterOrDigit() }
        }.orEmpty()
    }
}
