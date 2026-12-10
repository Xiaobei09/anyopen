package com.rt334.anyopen.engine

import java.security.MessageDigest

/**
 * Stable fingerprint for one open/share request.
 *
 * The router re-parses its Intent after Activity recreation, so the Activity request
 * counter cannot tell restored chooser selections apart from a new request. The
 * content fields below stay identical across recreation and change when the user
 * opens or shares different content. Hash them instead of saving the payload itself:
 * a shared text can be large and saved instance state is Binder-limited.
 */
object RouterRequestIdentity {

    fun keyOf(incoming: IncomingIntentInfo): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.updateField(incoming.action)
        digest.updateField(incoming.primaryUri?.toString().orEmpty())
        digest.updateField(incoming.extraUris.size.toString())
        incoming.extraUris.forEach { digest.updateField(it.toString()) }
        digest.updateField(incoming.sharedText.orEmpty())
        digest.updateField(incoming.mimeType)
        return digest.digest().joinToString("") { byte ->
            (byte.toInt() and 0xff).toString(16).padStart(2, '0')
        }
    }

    private fun MessageDigest.updateField(value: String) {
        val bytes = value.toByteArray(Charsets.UTF_8)
        update(bytes.size.toString().toByteArray(Charsets.US_ASCII))
        update(':'.code.toByte())
        update(bytes)
    }
}
