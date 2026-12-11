package com.rt334.anyopen.data.backup

import org.junit.Assert.assertEquals
import org.junit.Test

class BackupImportPreviewTest {

    @Test
    fun `clean backup only mentions the importable count`() {
        assertEquals(
            "将导入 3 条规则（追加为自定义规则，不覆盖现有规则）。",
            BackupImportPreview.summary(
                importable = 3,
                duplicates = 0,
                invalid = 0,
                aliasesToRestore = 0
            )
        )
    }

    @Test
    fun `duplicates invalid entries and aliases are all reported`() {
        assertEquals(
            "将导入 3 条规则（追加为自定义规则，不覆盖现有规则）；跳过 2 条重复、1 条无效；同时恢复 4 个接管入口。",
            BackupImportPreview.summary(
                importable = 3,
                duplicates = 2,
                invalid = 1,
                aliasesToRestore = 4
            )
        )
    }

    @Test
    fun `all duplicate backup says there is nothing new`() {
        assertEquals(
            "备份中的规则均已存在或重复；跳过 1 条无效。",
            BackupImportPreview.summary(
                importable = 0,
                duplicates = 2,
                invalid = 1,
                aliasesToRestore = 0
            )
        )
    }

    @Test
    fun `only invalid entries are reported`() {
        assertEquals(
            "没有可导入的规则；跳过 2 条无效。",
            BackupImportPreview.summary(
                importable = 0,
                duplicates = 0,
                invalid = 2,
                aliasesToRestore = 0
            )
        )
    }

    @Test
    fun `aliases can be confirmed without rules`() {
        assertEquals(
            "没有可导入的规则；同时恢复 4 个接管入口。",
            BackupImportPreview.summary(
                importable = 0,
                duplicates = 0,
                invalid = 0,
                aliasesToRestore = 4
            )
        )
    }
}
