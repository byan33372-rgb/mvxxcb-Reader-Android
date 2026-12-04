package com.mvxxcb.reader.parser

import com.mvxxcb.reader.domain.model.ChapterRef
import com.mvxxcb.reader.domain.model.ParsedCatalog
import com.mvxxcb.reader.parser.util.CatalogAudit
import org.junit.Assert.assertTrue
import org.junit.Test

/** 2.2.4：采集审核（目录顺序/置顶块/截断） */
class CatalogAuditTest {

    private fun ref(order: Int, title: String) =
        ChapterRef(order = order, title = title, url = "https://x/$order")

    private fun catalog(
        chapters: List<ChapterRef>,
        reversed: Boolean = false,
        truncated: Boolean = false,
    ) = ParsedCatalog(
        sourceUrl = "https://x/catalog",
        chapters = chapters,
        isLikelyReversed = reversed,
        paginationTraversed = 1,
        truncatedByLimit = truncated,
    )

    @Test
    fun `页首置顶块未归位_审核拦截`() {
        // 现场事故形态：[1040,1039,1038] + [1..1037]
        val chapters = listOf(ref(0, "第1040章 A"), ref(1, "第1039章 B"), ref(2, "第1038章 C")) +
            (1..1037).map { n -> ref(n + 2, "第${n}章 X") }
        val issues = CatalogAudit.auditOrder(catalog(chapters))
        assertTrue("应识别置顶块", issues.any { it.contains("置顶块") })
    }

    @Test
    fun `正常正序目录_审核通过`() {
        val chapters = (1..100).map { n -> ref(n - 1, "第${n}章 X") }
        assertTrue(CatalogAudit.auditOrder(catalog(chapters)).isEmpty())
    }

    @Test
    fun `合法倒序目录_不告警`() {
        val chapters = (100 downTo 1).map { n -> ref(100 - n, "第${n}章 X") }
        assertTrue(CatalogAudit.auditOrder(catalog(chapters, reversed = true)).isEmpty())
    }

    @Test
    fun `目录截断_审核告警`() {
        val chapters = (1..100).map { n -> ref(n - 1, "第${n}章 X") }
        val issues = CatalogAudit.auditOrder(catalog(chapters, truncated = true))
        assertTrue(issues.any { it.contains("截断") })
    }
}
