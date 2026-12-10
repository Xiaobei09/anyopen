package com.rt334.anyopen.engine

import android.content.Intent
import android.net.Uri
import com.rt334.anyopen.testing.incoming
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RouterRequestIdentityTest {

    @Test
    fun `same request keeps the same identity`() {
        val first = incoming(uri = Uri.parse("content://docs/notes.md"))
        val second = incoming(uri = Uri.parse("content://docs/notes.md"))

        assertEquals(RouterRequestIdentity.keyOf(first), RouterRequestIdentity.keyOf(second))
    }

    @Test
    fun `different uri changes the identity`() {
        assertNotEquals(
            RouterRequestIdentity.keyOf(incoming(uri = Uri.parse("content://docs/a.md"))),
            RouterRequestIdentity.keyOf(incoming(uri = Uri.parse("content://docs/b.md")))
        )
    }

    @Test
    fun `different action changes the identity`() {
        assertNotEquals(
            RouterRequestIdentity.keyOf(incoming(action = Intent.ACTION_VIEW)),
            RouterRequestIdentity.keyOf(incoming(action = Intent.ACTION_EDIT))
        )
    }

    @Test
    fun `attachments are part of the identity in order`() {
        val a = Uri.parse("content://docs/a.md")
        val b = Uri.parse("content://docs/b.md")

        assertNotEquals(
            RouterRequestIdentity.keyOf(
                incoming(action = Intent.ACTION_SEND_MULTIPLE, uri = a, extraUris = listOf(b))
            ),
            RouterRequestIdentity.keyOf(
                incoming(action = Intent.ACTION_SEND_MULTIPLE, uri = b, extraUris = listOf(a))
            )
        )
    }

    @Test
    fun `shared text is part of the identity`() {
        assertNotEquals(
            RouterRequestIdentity.keyOf(incoming(uri = null, sharedText = "first")),
            RouterRequestIdentity.keyOf(incoming(uri = null, sharedText = "second"))
        )
    }
}
