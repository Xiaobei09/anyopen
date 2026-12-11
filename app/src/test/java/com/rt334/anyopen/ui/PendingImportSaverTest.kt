package com.rt334.anyopen.ui

import androidx.compose.runtime.saveable.SaverScope
import com.rt334.anyopen.data.backup.RuleBackupCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PendingImportSaverTest {

    private val scope = object : SaverScope {
        override fun canBeSaved(value: Any) = true
    }

    private val payload = """
        {
          "version": 1,
          "aliases": {"share": true, "view": false},
          "rules": [
            {"name": "Markdown", "category": "EXTENSION", "pattern": "md", "targets": []},
            {"name": "", "pattern": "bad"}
          ]
        }
    """.trimIndent()

    @Test
    fun `saved preview rebuilds the same decoded backup after a restore`() {
        val decoded = RuleBackupCodec.decodeWithReport(payload)!!
        val pending = PendingImport(decoded = decoded, duplicates = 2, payload = payload)

        val saved = PendingImportSaver.run { scope.save(pending) }
        val restored = PendingImportSaver.restore(saved!!)

        assertEquals(pending, restored)
        assertEquals(1, restored!!.decoded.skippedEntries)
        assertEquals(2, restored.duplicates)
    }

    @Test
    fun `missing preview saves nothing`() {
        assertNull(PendingImportSaver.run { scope.save(null) })
    }

    @Test
    fun `corrupt saved payload restores no preview`() {
        assertNull(PendingImportSaver.restore(listOf<Any>("not a backup", 1)))
    }

    @Test
    fun `wrong saved shape restores no preview`() {
        assertNull(PendingImportSaver.restore(listOf<Any>("{\"version\":1,\"rules\":[]}")))
    }
}
