package com.mvxxcb.reader.data.repository

import com.mvxxcb.reader.domain.model.ContentBlock

/**
 * 书内全文搜索的匹配与片段计算（纯函数，可 JVM 单测；契约 v1.2）。
 *
 * charOffset 口径与连续阅读锚点一致：段落 = 文本长度、图片 = 1 字符，
 * 因此命中结果可直接作为 ReaderViewModel 的恢复锚点跳转目标。
 */
internal object SearchSnippets {

    /** 命中：块序号 / 块内偏移 / 章内累计字符偏移 / 展示片段 */
    data class Match(
        val blockIndex: Int,
        val charInBlock: Int,
        val charOffset: Int,
        val snippet: String,
    )

    private const val CONTEXT_CHARS = 30
    private const val MAX_SNIPPET_CHARS = 120

    /** 在内容块中找第一个包含 [query] 的段落（忽略大小写；图片按 1 字符计入累计偏移） */
    fun firstMatch(blocks: List<ContentBlock>, query: String): Match? {
        val q = query.trim()
        if (q.isEmpty()) return null
        var cumulative = 0
        for ((index, block) in blocks.withIndex()) {
            when (block) {
                is ContentBlock.Paragraph -> {
                    val pos = indexOfIgnoreCase(block.text, q)
                    if (pos >= 0) {
                        return Match(
                            blockIndex = index,
                            charInBlock = pos,
                            charOffset = cumulative + pos,
                            snippet = buildSnippet(block.text, pos, q.length),
                        )
                    }
                    cumulative += block.text.length
                }
                is ContentBlock.Image -> cumulative += 1
            }
        }
        return null
    }

    /** SQL LIKE 通配符转义（% _ \），配合 DAO 查询的 ESCAPE '\' 使用 */
    fun escapeForLike(query: String): String =
        query.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")

    /** 精确索引定位（保留原文本大小写与索引；忽略大小写比较） */
    private fun indexOfIgnoreCase(text: String, query: String): Int {
        if (text.length < query.length) return -1
        for (i in 0..text.length - query.length) {
            if (text.regionMatches(i, query, 0, query.length, ignoreCase = true)) return i
        }
        return -1
    }

    private fun buildSnippet(text: String, pos: Int, queryLen: Int): String {
        val start = maxOf(0, pos - CONTEXT_CHARS)
        val end = minOf(text.length, pos + queryLen + CONTEXT_CHARS)
        val head = if (start > 0) "…" else ""
        val tail = if (end < text.length) "…" else ""
        val body = text.substring(start, minOf(end, start + MAX_SNIPPET_CHARS))
        return head + body + tail
    }
}