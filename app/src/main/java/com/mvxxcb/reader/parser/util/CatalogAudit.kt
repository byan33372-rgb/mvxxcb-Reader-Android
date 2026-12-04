package com.mvxxcb.reader.parser.util

import com.mvxxcb.reader.domain.model.ParsedCatalog

/**
 * 2.2.4 采集审核（目录数据关口）。
 *
 * 在目录解析/合并后做一次数据体检，返回问题清单（空 = 通过）。
 * 目标：页首「最新章节」置顶条、混排目录、截断分页这类数据异常**绝不再静默入库**——
 * 发现问题时由调用方强制人工确认（requiresReview）并写入交互轨迹。
 */
object CatalogAudit {

    private val CHAPTER_NUMBER = Regex("第\\s*(\\d+)\\s*章")

    fun auditOrder(catalog: ParsedCatalog): List<String> {
        val issues = mutableListOf<String>()
        val chapters = catalog.chapters
        if (chapters.size < 10) return issues // 样本过小不判定

        val numbers = chapters.map { ref ->
            CHAPTER_NUMBER.find(ref.title)?.groupValues?.getOrNull(1)?.toIntOrNull()
        }
        val parsed = numbers.filterNotNull()
        // 解析率不足（非「第N章」体例）→ 跳过顺序判定，仅保留截断告警
        if (parsed.size.toDouble() / chapters.size >= 0.8) {
            // ①② 顺序类检测仅在「非合法倒序」目录上进行（倒序体例本就递减）
            if (!catalog.isLikelyReversed) {
                // ① 页首置顶块未归位：开头 5 条的最大章号高于其后所有章节的最大章号
                val headMax = numbers.take(5).filterNotNull().maxOrNull()
                val restMax = numbers.drop(5).filterNotNull().maxOrNull()
                if (headMax != null && restMax != null && headMax > restMax) {
                    issues += "疑似页首「最新章节」置顶块未归位（首段第${headMax}章 > 后续最大第${restMax}章）"
                }
                // ② 混排/非单调：相邻章号倒退占比过高
                val descents = (1 until parsed.size).count { parsed[it] < parsed[it - 1] }
                val ratio = descents.toDouble() / (parsed.size - 1)
                if (ratio > 0.1) {
                    issues += "目录顺序异常：${(ratio * 100).toInt()}% 相邻章号倒退（疑似混排）"
                }
            }
            // 备注：站点分卷拆章会合法复用章号（如两个「第694章」），不视为异常、不阻断
        }

        // ④ 分页截断/请求上限：目录不完整
        if (catalog.truncatedByLimit) {
            issues += "目录分页被截断（未取全，建议人工确认后再采集）"
        }
        return issues
    }
}