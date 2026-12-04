package com.mvxxcb.reader.data.repository

import com.mvxxcb.reader.domain.model.ChapterRef
import org.junit.Assert.assertEquals
import org.junit.Test

/** 2.2.2：目录去重保留正文列表位置（严格遵从原站顺序，不重排） */
class CatalogDedupeTest {

    private fun ref(order: Int, title: String, url: String) =
        ChapterRef(order = order, title = title, url = url)

    @Test
    fun `页首最新章节块_保留正文列表中的位置`() {
        // 站点页序：页首置顶块（第3章重复）→ 正文目录 第1/2/3章
        val refs = listOf(
            ref(0, "第3章 丙", "https://x/c3"),
            ref(1, "第1章 甲", "https://x/c1"),
            ref(2, "第2章 乙", "https://x/c2"),
            ref(3, "第3章 丙", "https://x/c3"),
        )
        val deduped = dedupeKeepLastByUrl(refs)
        assertEquals(listOf("https://x/c1", "https://x/c2", "https://x/c3"), deduped.map { it.url })
        assertEquals(listOf("第1章 甲", "第2章 乙", "第3章 丙"), deduped.map { it.title })
    }

    @Test
    fun `无重复时顺序完全不变`() {
        val refs = listOf(
            ref(0, "第1章", "https://x/c1"),
            ref(1, "第2章", "https://x/c2"),
        )
        assertEquals(refs, dedupeKeepLastByUrl(refs))
    }
}
