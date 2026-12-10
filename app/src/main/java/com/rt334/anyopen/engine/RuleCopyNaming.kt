package com.rt334.anyopen.engine

/**
 * Builds a display name for a duplicated rule.
 *
 * The first copy becomes `原名 副本`; further copies get a numeric suffix so the
 * list never shows two identical names. Names are compared exactly because rule
 * names are free-form and case may be meaningful to the user.
 */
object RuleCopyNaming {

    private const val COPY_SUFFIX = " 副本"
    private const val FALLBACK_NAME = "未命名规则"

    fun nextCopyName(baseName: String, existingNames: Collection<String>): String {
        val base = baseName.trim().ifEmpty { FALLBACK_NAME }
        val existing = existingNames.toSet()
        val root = "$base$COPY_SUFFIX"
        if (root !in existing) return root

        var index = 2
        while ("$root $index" in existing) {
            index++
        }
        return "$root $index"
    }
}
