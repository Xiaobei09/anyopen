package com.rt334.anyopen.engine

import android.content.Intent
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ForwardPermissionsTest {

    @Test
    fun `edit requests may write`() {
        assertTrue(ForwardPermissions.grantsWritePermission(Intent.ACTION_EDIT))
    }

    @Test
    fun `view requests do not write`() {
        // Regression for 3b852af (introduced by 1be7351): write access was granted
        // too broadly; a viewer only needs read access.
        assertFalse(ForwardPermissions.grantsWritePermission(Intent.ACTION_VIEW))
    }

    @Test
    fun `send requests do not write`() {
        assertFalse(ForwardPermissions.grantsWritePermission(Intent.ACTION_SEND))
        assertFalse(ForwardPermissions.grantsWritePermission(Intent.ACTION_SEND_MULTIPLE))
    }

    @Test
    fun `missing action does not write`() {
        assertFalse(ForwardPermissions.grantsWritePermission(null))
    }
}
