package com.rt334.anyopen.engine

import android.content.Intent

/**
 * URI permission policy for forwarded intents.
 *
 * Only an explicit EDIT request may write to the shared URI. VIEW and SEND hand the
 * content to a reader, so granting write access there would be broader than needed.
 */
object ForwardPermissions {

    fun grantsWritePermission(action: String?): Boolean = action == Intent.ACTION_EDIT
}
