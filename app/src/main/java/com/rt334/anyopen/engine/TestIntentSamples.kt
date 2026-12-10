package com.rt334.anyopen.engine

import android.webkit.MimeTypeMap

/**
 * Builds sample intents for the rule test bench.
 *
 * The bench used to fabricate `file:///storage/...` paths and to prefix every
 * input with `https://`, so extension rules failed with
 * [android.os.FileUriExposedException] and custom schemes such as `magnet:`
 * never matched their own rule. Keep the string manipulation here so the
 * behaviour is covered by JVM tests instead of living only inside the Activity.
 */
object TestIntentSamples {

    private val NON_HIERARCHICAL_SCHEMES = setOf(
        "http", "https", "ftp", "file", "content",
        "magnet", "tel", "sms", "smsto", "mailto", "geo", "market", "intent"
    )

    /**
     * Normalizes what the user typed into the URL test bench.
     *
     * Bare hosts (and host:port pairs) become `https://...`, while known custom
     * schemes and `scheme:opaque` URIs are preserved verbatim.
     */
    fun normalizeUrlInput(input: String): String {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return ""
        if (trimmed.contains("://")) return trimmed

        val colon = trimmed.indexOf(':')
        if (colon <= 0) return "https://$trimmed"

        val scheme = trimmed.substring(0, colon)
        val rest = trimmed.substring(colon + 1)
        val knownScheme = scheme.lowercase() in NON_HIERARCHICAL_SCHEMES
        // A valid custom scheme has no dot and is followed by opaque data
        // ("spotify:track:..."). host:port has an all-digit tail and stays a URL.
        val looksLikeCustomScheme = scheme.all { it.isLetterOrDigit() || it in "+-." } &&
            !scheme.contains('.') &&
            rest.isNotEmpty() &&
            !rest.all { it.isDigit() }

        return if (knownScheme || looksLikeCustomScheme) trimmed else "https://$trimmed"
    }

    /**
     * Returns a sample URI that actually matches [rawToken] when it is used as a
     * URL-scheme rule pattern (for example `magnet` or `github.com`).
     */
    fun sampleUrlForScheme(rawToken: String): String {
        val token = rawToken.trim()
        if (token.isEmpty()) return "https://example.com"
        if (token.contains("://")) return token

        val colon = token.indexOf(':')
        val scheme = if (colon > 0) token.substring(0, colon).lowercase() else token.lowercase()
        val builtInSample = when (scheme) {
            "http" -> "http://example.com"
            "https" -> "https://example.com"
            "ftp" -> "ftp://example.com/sample.txt"
            "magnet" -> "magnet:?xt=urn:btih:0123456789abcdef0123456789abcdef01234567"
            "tel" -> "tel:10086"
            "sms", "smsto" -> "sms:10086"
            "mailto" -> "mailto:test@example.com"
            "geo" -> "geo:39.9042,116.4074"
            "market" -> "market://details?id=com.rt334.anyopen"
            else -> null
        }

        // Keep user-provided parameters when the pattern already carries them.
        if (builtInSample != null) {
            return if (colon > 0 && colon < token.lastIndex) token else builtInSample
        }
        if (token.contains('.')) return "https://$token"
        return "$token://example.com"
    }

    /**
     * Picks a plausible file extension for a MIME sample. Wildcards map to a
     * representative container so the generated file still has a useful name.
     */
    fun sampleExtensionForMime(mime: String): String {
        val normalized = mime.trim().lowercase()
        if (normalized.isEmpty() || normalized == "*/*") return "bin"
        if (normalized.endsWith("/*")) {
            return when (normalized.substringBefore('/')) {
                "image" -> "png"
                "video" -> "mp4"
                "audio" -> "mp3"
                "text" -> "txt"
                else -> "bin"
            }
        }
        return MimeTypeMap.getSingleton().getExtensionFromMimeType(normalized) ?: "bin"
    }
}
