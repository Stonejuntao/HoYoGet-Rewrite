package com.stonejuntao.hoyoget

import com.stonejuntao.hoyoget.core.MarkdownText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 更新弹窗的说明文案：GitHub Release 返回的是 Markdown，展示前必须去掉标记符号。 */
class MarkdownTextTest {

    @Test
    fun stripsHeadingsBoldAndCodeTicks() {
        val md = """
            # 标题一

            ## 更新内容

            - **一键下载**：弹窗内直接下载 `apk`
            - 版本 `2.5.3` / `2005003`
        """.trimIndent()
        val plain = MarkdownText.toPlain(md)
        assertTrue(plain.contains("标题一"))
        assertTrue(plain.contains("更新内容"))
        assertTrue(plain.contains("一键下载：弹窗内直接下载 apk"))
        assertTrue(plain.contains("· 版本 2.5.3 / 2005003"))
        assertFalse(plain.contains("#"))
        assertFalse(plain.contains("**"))
        assertFalse(plain.contains("`"))
    }

    @Test
    fun convertsLinksAndDividers() {
        val md = """
            详情见 [仓库说明](https://github.com/Stonejuntao/HoYoGet-Rewrite)

            ---

            > 提示：先验证再上传
        """.trimIndent()
        val plain = MarkdownText.toPlain(md)
        assertTrue(plain.contains("仓库说明（https://github.com/Stonejuntao/HoYoGet-Rewrite）"))
        assertTrue(plain.contains("提示：先验证再上传"))
        assertFalse(plain.contains("---"))
        assertFalse(plain.contains("]("))
    }

    @Test
    fun keepsParagraphSpacingAndDropsCodeFence() {
        val md = """
            第一段

            ```
            raw code line
            ```

            第二段
        """.trimIndent()
        val plain = MarkdownText.toPlain(md)
        assertTrue(plain.contains("第一段"))
        assertTrue(plain.contains("raw code line"))
        assertTrue(plain.contains("第二段"))
        assertFalse(plain.contains("```"))
        assertTrue(plain.split("\n\n").size >= 2)
    }

    @Test
    fun summaryUsesFirstMeaningfulLine() {
        val md = "# 标题\n\n修复了失效链接，并给更新弹窗加一键下载"
        assertEquals("标题", MarkdownText.summary(md))
        assertEquals("", MarkdownText.summary(""))
    }
}
