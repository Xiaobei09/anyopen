package com.rt334.anyopen.data.backup

/** Builds the user-facing result text shown after importing a backup file. */
object BackupImportSummary {

    fun message(imported: Int, duplicates: Int, invalid: Int, aliasesRestored: Int = 0): String {
        val skipped = buildList {
            if (duplicates > 0) add("$duplicates 条重复")
            if (invalid > 0) add("$invalid 条无效")
        }
        val base = if (skipped.isEmpty()) {
            "已导入 $imported 条规则"
        } else {
            "已导入 $imported 条，跳过 ${skipped.joinToString("、")}"
        }
        return if (aliasesRestored > 0) "$base，恢复 $aliasesRestored 个接管入口" else base
    }
}
