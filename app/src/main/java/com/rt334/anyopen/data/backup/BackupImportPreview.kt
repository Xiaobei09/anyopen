package com.rt334.anyopen.data.backup

/** Builds the confirmation copy shown before a decoded backup is applied. */
object BackupImportPreview {

    fun summary(
        importable: Int,
        duplicates: Int,
        invalid: Int,
        aliasesToRestore: Int
    ): String {
        val head = when {
            importable > 0 ->
                "将导入 $importable 条规则（追加为自定义规则，不覆盖现有规则）"
            duplicates > 0 -> "备份中的规则均已存在或重复"
            else -> "没有可导入的规则"
        }
        val skipped = buildList {
            if (importable > 0 && duplicates > 0) add("$duplicates 条重复")
            if (invalid > 0) add("$invalid 条无效")
        }
        return buildString {
            append(head)
            if (skipped.isNotEmpty()) append("；跳过 ${skipped.joinToString("、")}")
            if (aliasesToRestore > 0) append("；同时恢复 $aliasesToRestore 个接管入口")
            append("。")
        }
    }
}
