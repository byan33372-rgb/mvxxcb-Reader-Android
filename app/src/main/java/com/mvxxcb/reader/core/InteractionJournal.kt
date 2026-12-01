package com.mvxxcb.reader.core

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 交互轨迹环形日志（2.1.2）。
 *
 * 记录点击 / 导航 / 跳章 / 落位 / 锚点等关键交互，由诊断反馈文件携带完整链路，
 * 用于定位"从目录点击到阅读器落位"类跨层问题（点击章号 → 导航参数 → VM 建窗 → 滚动落位 → 可见锚点）。
 *
 * 约束：仅内存驻留（上限 [CAPACITY] 条），不落磁盘；不记录正文内容与完整 URL。
 */
object InteractionJournal {
    private const val CAPACITY = 400
    private val entries = ArrayDeque<String>()
    private val timeFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)

    /** 追加一条轨迹（线程安全；超出容量丢弃最旧） */
    @Synchronized
    fun record(tag: String, detail: String) {
        entries.addLast("${timeFormat.format(Date())} [$tag] $detail")
        while (entries.size > CAPACITY) entries.removeFirst()
    }

    /** 导出全部轨迹（旧→新） */
    @Synchronized
    fun dump(): List<String> = entries.toList()

    /** 清空（测试/重置用） */
    @Synchronized
    fun clear() = entries.clear()
}