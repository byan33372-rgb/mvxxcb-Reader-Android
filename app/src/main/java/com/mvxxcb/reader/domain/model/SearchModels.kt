package com.mvxxcb.reader.domain.model

/**
 * 书内全文搜索单条命中（契约 v1.2）。
 *
 * [blockIndex] = 命中段落在章节内容块序列中的序号；
 * [charInBlock] = 命中位置在命中段落文本内的字符偏移；
 * [charOffset]  = 章内累计字符偏移（连续阅读恢复锚点口径：段落=文本长度、图片=1），
 *                 可直接作为 ReaderViewModel 的恢复锚点跳转目标。
 * [snippet]     = 命中上下文片段（含省略号装饰，供结果列表展示）。
 */
data class SearchHit(
    val chapterId: Long,
    val chapterIndex: Int,
    val chapterTitle: String,
    val blockIndex: Int,
    val charInBlock: Int,
    val charOffset: Int,
    val snippet: String,
)