package com.rt334.anyopen.ui

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import com.rt334.anyopen.data.backup.BackupDecodeResult
import com.rt334.anyopen.data.backup.RuleBackupCodec

/**
 * A decoded backup waiting for the user to confirm the import preview.
 *
 * The raw payload is kept so a rotation or process restore can rebuild the same
 * decoded rules and preview counts instead of silently dropping the dialog.
 */
data class PendingImport(
    val decoded: BackupDecodeResult,
    val duplicates: Int,
    val payload: String
)

/** Stores [PendingImport] as the raw backup text plus the preview duplicate count. */
val PendingImportSaver: Saver<PendingImport?, Any> = listSaver(
    save = { pending ->
        if (pending == null) {
            emptyList()
        } else {
            listOf<Any>(pending.payload, pending.duplicates)
        }
    },
    restore = { values ->
        if (values.size != 2) return@listSaver null
        val payload = values[0] as? String ?: return@listSaver null
        val duplicates = values[1] as? Int ?: return@listSaver null
        RuleBackupCodec.decodeWithReport(payload)?.let { decoded ->
            PendingImport(decoded = decoded, duplicates = duplicates, payload = payload)
        }
    }
)
