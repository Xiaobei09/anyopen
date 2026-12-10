package com.rt334.anyopen.data.backup

import org.junit.Assert.assertEquals
import org.junit.Test

class BackupImportSummaryTest {

    @Test
    fun `clean import only reports the imported count`() {
        assertEquals(
            "已导入 3 条规则",
            BackupImportSummary.message(imported = 3, duplicates = 0, invalid = 0)
        )
    }

    @Test
    fun `duplicates are reported separately`() {
        assertEquals(
            "已导入 2 条，跳过 1 条重复",
            BackupImportSummary.message(imported = 2, duplicates = 1, invalid = 0)
        )
    }

    @Test
    fun `invalid entries are reported separately`() {
        assertEquals(
            "已导入 2 条，跳过 4 条无效",
            BackupImportSummary.message(imported = 2, duplicates = 0, invalid = 4)
        )
    }

    @Test
    fun `duplicates and invalid entries are combined`() {
        assertEquals(
            "已导入 1 条，跳过 2 条重复、3 条无效",
            BackupImportSummary.message(imported = 1, duplicates = 2, invalid = 3)
        )
    }

    @Test
    fun `fully skipped import still reports the zero count`() {
        assertEquals(
            "已导入 0 条，跳过 2 条重复、1 条无效",
            BackupImportSummary.message(imported = 0, duplicates = 2, invalid = 1)
        )
    }

    @Test
    fun `restored aliases are appended to the summary`() {
        assertEquals(
            "已导入 3 条规则，恢复 4 个接管入口",
            BackupImportSummary.message(imported = 3, duplicates = 0, invalid = 0, aliasesRestored = 4)
        )
    }

    @Test
    fun `restored aliases follow the skipped counts`() {
        assertEquals(
            "已导入 1 条，跳过 2 条重复、3 条无效，恢复 2 个接管入口",
            BackupImportSummary.message(imported = 1, duplicates = 2, invalid = 3, aliasesRestored = 2)
        )
    }
}
