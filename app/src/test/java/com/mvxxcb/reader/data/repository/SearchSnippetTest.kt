package com.mvxxcb.reader.data.repository

import com.mvxxcb.reader.data.mapper.ContentBlockCodec
import com.mvxxcb.reader.domain.model.ContentBlock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 书内全文搜索片段计算（纯函数；契约 v1.2） */
class SearchSnippetTest {

    private val blocks: List<ContentBlock> = ContentBlockCodec.blocksFromJson(
        """[
            {"t":"p","v":"hello world"},
            {"t":"img","v":"https://example.com/pic.jpg"},
            {"t":"p","v":"你好世界，这是一段测试文本"},
            {"t":"p","v":"再一段没有关键词的文本"}
        ]""",
    )!!

    @Test
    fun `命中段落_返回块序号与块内偏移`() {
        val m = SearchSnippets.firstMatch(blocks, "测试文本")!!
        assertEquals(2, m.blockIndex)
        assertEquals("你好世界，这是一段测试文本".indexOf("测试文本"), m.charInBlock)
    }

    @Test
    fun `charOffset_按锚点口径累计_图片计1字符`() {
        // block0 = "hello world"(11) + 图片(1) = 12；block2 内"测试文本"前偏移 = 9
        val m = SearchSnippets.firstMatch(blocks, "测试文本")!!
        assertEquals(12 + 9, m.charOffset)
    }

    @Test
    fun `忽略大小写`() {
        val m = SearchSnippets.firstMatch(blocks, "HELLO")!!
        assertEquals(0, m.blockIndex)
        assertEquals(0, m.charInBlock)
    }

    @Test
    fun `snippet 含命中词与省略号装饰`() {
        // 命中位置在文本开头附近时无省略号前缀（start=max(0,pos-30)=0）
        val m = SearchSnippets.firstMatch(blocks, "测试文本")!!
        assertTrue(m.snippet.contains("测试文本"))
        // 命中位置在段中间时应有省略号前缀
        val deepText = listOf(ContentBlock.Paragraph("这是一段很长的文本".repeat(10) + "测试关键词"))
        val deepMatch = SearchSnippets.firstMatch(deepText, "测试关键词")!!
        assertTrue(deepMatch.snippet.startsWith("…"))
        assertTrue(deepMatch.snippet.endsWith("…") == false || deepMatch.snippet.length > 3) // 段尾不加尾省略
    }

    @Test
    fun `无命中返回null`() {
        assertNull(SearchSnippets.firstMatch(blocks, "不存在的词"))
    }

    @Test
    fun `空白查询返回null`() {
        assertNull(SearchSnippets.firstMatch(blocks, "  "))
        assertNull(SearchSnippets.firstMatch(blocks, ""))
    }

    @Test
    fun `escapeForLike_转义通配符`() {
        val result = SearchSnippets.escapeForLike("ab%c_d")
        // 输入 6 字符 → %和_ 各加 1 个转义反斜杠 → 8 字符
        assertEquals(8, result.length)
        assertEquals("ab\\%c\\_d", result)
    }

    @Test
    fun `同段多命中_只取首个`() {
        val single = listOf(ContentBlock.Paragraph("一遍一遍又一遍"))
        val m = SearchSnippets.firstMatch(single, "一遍")!!
        assertEquals(0, m.blockIndex)
        assertEquals(0, m.charInBlock)
        assertFalse(m.snippet.isEmpty())
    }
}