package com.rt334.anyopen.ui

import androidx.compose.runtime.saveable.listSaver
import com.rt334.anyopen.data.model.MatchCategory
import com.rt334.anyopen.data.model.OpenHistoryEntity

/**
 * Saveable starting state for the rule editor.
 *
 * The preselected app or history entry cannot be stored in a Bundle directly,
 * so the editor keeps only what it needs after a rotation or process restore:
 * the initial draft fields and the package to attach once the rule is saved.
 */
data class RuleEditorSeed(
    val name: String = "",
    val category: MatchCategory = MatchCategory.EXTENSION,
    val pattern: String = "",
    val targetPackage: String? = null
) {
    companion object {
        fun forApp(label: String, packageName: String) = RuleEditorSeed(
            name = "$label 专属打开方式",
            targetPackage = packageName.takeIf { it.isNotBlank() }
        )

        fun forHistory(entry: OpenHistoryEntity): RuleEditorSeed {
            val draft = HistoryRuleDraftBuilder.from(entry)
            return RuleEditorSeed(
                name = draft?.name.orEmpty(),
                category = draft?.category ?: MatchCategory.EXTENSION,
                pattern = draft?.pattern.orEmpty(),
                targetPackage = entry.targetPackageName.takeIf { it.isNotBlank() }
            )
        }
    }
}

/** Stores [RuleEditorSeed] as plain strings so it can cross a saved-state restore. */
val RuleEditorSeedSaver = listSaver<RuleEditorSeed, String>(
    save = { seed ->
        listOf(seed.name, seed.category.name, seed.pattern, seed.targetPackage.orEmpty())
    },
    restore = { values ->
        RuleEditorSeed(
            name = values[0],
            category = MatchCategory.valueOf(values[1]),
            pattern = values[2],
            targetPackage = values[3].takeIf { it.isNotEmpty() }
        )
    }
)
