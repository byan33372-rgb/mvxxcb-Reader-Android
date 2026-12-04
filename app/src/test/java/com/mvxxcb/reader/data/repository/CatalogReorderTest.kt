package com.mvxxcb.reader.data.repository

import com.mvxxcb.reader.domain.model.ChapterRef
import org.junit.Assert.assertEquals
import org.junit.Test

/** 2.1.12：目录「最新章节置顶」块的编号重排（刷新合并顺序修复） */
class CatalogReorderTest {

    private fun ref(order: Int, title: String) =
        ChapterRef(order = order, title = title, url = "https://example.com/$order")

    private fun numbers(refs: List<ChapterRef>): List<Int> =
        refs.map { Regex("第\\s*(\\d+)\\s*章").find(it.title)!!.groupValues[1].toInt() }

    @Test
    fun `置顶新章块按编号升序重排`() {
        // 站点页序：先 1040..1033（置顶倒序块），再 1..4（正序正文列表）
        val refs = (1040 downTo 1033).mapIndexed { i, n -> ref(i, "第${n}章 某标题") } +
            (1..4).mapIndexed { i, n -> ref(8 + i, "第${n}章 旧标题") }
        val sorted = reorderRefsByChapterNumber(refs)
        assertEquals(
            (listOf(1, 2, 3, 4) + (1033..1040).toList()),
            numbers(sorted),
        )
    }

    @Test
    fun `未编号目录保持原顺序`() {
        val refs = listOf(ref(0, "开始"), ref(1, "中间"), ref(2, "结尾"))
        assertEquals(refs, reorderRefsByChapterNumber(refs))
    }

    @Test
    fun `已正序目录不改变`() {
        val refs = (1..5).map { n -> ref(n - 1, "第${n}章 内容") }
        assertEquals(refs, reorderRefsByChapterNumber(refs))
    }
}