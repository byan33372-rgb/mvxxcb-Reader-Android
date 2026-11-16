package com.mvxxcb.reader.data.db

import com.mvxxcb.reader.common.result.AppResult
import com.mvxxcb.reader.data.TestSupport
import com.mvxxcb.reader.data.repository.ChapterRepositoryImpl
import com.mvxxcb.reader.domain.model.ContentBlock
import com.mvxxcb.reader.domain.model.ParsedChapterContent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 书内全文搜索仓库级测试（契约 v1.2；Robolectric + Room 内存库） */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SearchInBookTest {

    private lateinit var db: com.mvxxcb.reader.data.db.AppDatabase
    private lateinit var chapterRepo: ChapterRepositoryImpl
    private val logger = TestSupport.FakeLogger()
    private val time = TestSupport.FakeTime()

    @Before
    fun setUp() {
        db = TestSupport.buildDb()
        val merger = TestSupport.newMerger(db, logger)
        chapterRepo = ChapterRepositoryImpl(db, db.chapterDao(), merger, time, logger)
    }

    @After
    fun tearDown() {
        db.close()
    }

    /** 预置一本书 3 章：第1、2章正文含"关键词"，第3章不含；全部已缓存 */
    private suspend fun seedBookWithChapters(): Pair<Long, List<Long>> {
        val bookId = TestSupport.insertBook(db, title = "搜索测试书")
        val chapters = (1..3).map { i ->
            TestSupport.chapterRef(i - 1, "第${i}章", "https://www.example.com/book/1/c$i")
        }
        chapterRepo.replaceCatalog(
            bookId,
            TestSupport.catalogOf(chapters),
        )

        val metas = chapterRepo.observeChapterMetas(bookId).first()
        val ids = metas.map { it.id }
        for ((i, meta) in metas.withIndex()) {
            val blocks: List<ContentBlock> = if (i < 2) {
                listOf(
                    ContentBlock.Paragraph("开头段落"),
                    ContentBlock.Paragraph("这里有关键词出现"),
                    ContentBlock.Paragraph("结尾段落"),
                )
            } else {
                listOf(ContentBlock.Paragraph("普通文本，没有特别内容"))
            }
            chapterRepo.saveContent(
                meta.id,
                ParsedChapterContent(
                    sourceUrl = meta.url,
                    title = meta.title,
                    blocks = blocks,
                    nextPageUrl = null,
                    nextChapterUrl = null,
                    previousChapterUrl = null,
                    isTruncated = false,
                    wordCount = blocks.sumOf {
                        (it as? ContentBlock.Paragraph)?.text?.length ?: 0
                    },
                ),
            )
        }
        return Pair(bookId, ids)
    }

    @Test
    fun `searchInBook_命中已缓存章节并返回片段`() = runTest {
        val (bookId, _) = seedBookWithChapters()

        val result = chapterRepo.searchInBook(bookId, "关键词")

        val hits = (result as AppResult.Success).value
        assertEquals(2, hits.size)
        assertEquals(0, hits[0].chapterIndex)
        assertEquals(1, hits[1].chapterIndex)
        assertTrue(hits[0].snippet.contains("关键词"))
    }

    @Test
    fun `searchInBook_按章序返回且limit生效`() = runTest {
        val (bookId, _) = seedBookWithChapters()

        val hits = (chapterRepo.searchInBook(bookId, "关键词", limit = 1)
            as AppResult.Success).value
        assertEquals(1, hits.size)
        assertEquals(0, hits[0].chapterIndex)
    }

    @Test
    fun `searchInBook_未命中返回空列表`() = runTest {
        val (bookId, _) = seedBookWithChapters()

        val hits = (chapterRepo.searchInBook(bookId, "不存在的词")
            as AppResult.Success).value
        assertTrue(hits.isEmpty())
    }

    @Test
    fun `searchInBook_通配符被转义_不产生误命中`() = runTest {
        val (bookId, _) = seedBookWithChapters()

        val hits = (chapterRepo.searchInBook(bookId, "百%分百")
            as AppResult.Success).value
        assertTrue(hits.isEmpty())
    }

    @Test
    fun `searchInBook_未缓存章节被排除`() = runTest {
        val (bookId, ids) = seedBookWithChapters()
        // 使第1章未缓存
        chapterRepo.deleteContent(ids[0])

        val hits = (chapterRepo.searchInBook(bookId, "关键词")
            as AppResult.Success).value
        assertEquals(1, hits.size)
        assertEquals(1, hits[0].chapterIndex)
    }

    @Test
    fun `searchInBook_空白查询返回空`() = runTest {
        val (bookId, _) = seedBookWithChapters()

        val hits = (chapterRepo.searchInBook(bookId, "   ")
            as AppResult.Success).value
        assertTrue(hits.isEmpty())
    }
}