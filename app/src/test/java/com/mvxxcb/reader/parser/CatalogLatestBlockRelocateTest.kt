package com.mvxxcb.reader.parser

import com.mvxxcb.reader.domain.model.ChapterRef
import com.mvxxcb.reader.parser.pipeline.relocateLeadingLatestBlock
import org.junit.Assert.assertEquals
import org.junit.Test

/** 2.2.3：页首「最新章节」条归位到列表末尾（其余顺序不动） */
class CatalogLatestBlockRelocateTest {

    private fun ref(order: Int, title: String) =
        ChapterRef(order = order, title = title, url = "https://x/$order")

    private fun n(ref: ChapterRef): Int =
        Regex("第\\s*(\\d+)\\s*章").find(ref.title)!!.groupValues[1].toInt()

    @Test
    fun `页首倒序新章条移到末尾并按站点正序排列`() {
        // 站点页序：置顶条 1040,1039,1038（倒序）→ 正文 第1..1037（正序）
        val input = listOf(ref(0, "第1040章 甲"), ref(1, "第1039章 乙"), ref(2, "第1038章 丙")) +
            (1..1037).map { n -> ref(n + 2, "第${n}章 正文") }
        val output = relocateLeadingLatestBlock(input)
        assertEquals((1..1040).toList(), output.map { n(it) })
    }

    @Test
    fun `正常正序目录不受影响`() {
        val input = (1..10).map { n -> ref(n - 1, "第${n}章 X") }
        assertEquals(input, relocateLeadingLatestBlock(input))
    }

    @Test
    fun `整页倒序目录不处理`() {
        val input = (10 downTo 1).map { n -> ref(10 - n, "第${n}章 X") }
        assertEquals(input, relocateLeadingLatestBlock(input))
    }
}
