package com.mvxxcb.reader.ui.reader

// WP-CR（07 §5，2.0 B2）：连续阅读宿主。LazyColumn 渲染 ReaderItem 流：
//  - 章间 ChapterDivider（简洁分隔样式）+ 段落/图片块（复用 ReaderBlock，与滚动模式同口径）
//  - 章尾倒数 3 项可见 → 自动扩展窗口加载下一章；窗口顶 2 项内 → 向前扩展上一章
//  - 滚动锚点（首可见段落块）节流上报 → VM 推导 charOffset 主锚点 + 500ms 防抖保存
//  - charOffset/fraction 恢复目标 → scrollToItem 定位（章内偏移附近 item）
//  - ChapterLoading/ChapterFailed（可重试）/BookEnd 占位；网络慢不阻塞已渲染内容

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mvxxcb.reader.R
import com.mvxxcb.reader.core.InteractionJournal
import com.mvxxcb.reader.domain.model.ContentBlock
import com.mvxxcb.reader.domain.model.ReaderSettings
import com.mvxxcb.reader.presentation.reader.ChapterWindowEntry
import com.mvxxcb.reader.presentation.reader.ContinuousRestoreTarget
import com.mvxxcb.reader.presentation.reader.ReaderItem
import com.mvxxcb.reader.reader.theme.ReaderTheme
import com.mvxxcb.reader.ui.components.ErrorText
import com.mvxxcb.reader.ui.theme.StateTokens
import com.mvxxcb.reader.ui.theme.spacing
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first

/** 章尾自动加载触发阈值：倒数 3 项可见（07 §5.2 末章倒数 3 屏语义，按 item 计） */
private const val NEAR_END_ITEMS = 3

/** 顶部向前扩展触发阈值：窗口顶 2 项内（07 §5.2 回溯 ≤1 章/次） */
private const val NEAR_START_ITEMS = 1

@Composable
fun ReaderContinuousHost(
    entries: List<ChapterWindowEntry>,
    settings: ReaderSettings,
    theme: ReaderTheme,
    restoreTarget: ContinuousRestoreTarget?,
    jumpTarget: Int?,
    onAnchorChanged: (chapterIndex: Int, blockIndex: Int) -> Unit,
    onNearWindowEnd: () -> Unit,
    onNearWindowStart: () -> Unit,
    onRetryChapter: (chapterIndex: Int) -> Unit,
    onRestoreConsumed: () -> Unit,
    onScrollStateChanged: (Boolean) -> Unit = {},
    onJumpConsumed: () -> Unit,
    onToggleToolbar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    // 扁平渲染列表：PENDING（窗口外/已裁剪）条目 items 为空，天然不驻留内存
    val items = remember(entries) { entries.flatMap { entry -> entry.items } }

    if (items.isEmpty()) {
        // 初始窗口尚未就绪（元数据/首章加载中）
        Box(
            modifier = modifier
                .fillMaxSize()
                .clickable(onClick = onToggleToolbar),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.reader_continuous_loading),
                style = MaterialTheme.typography.bodyMedium,
                color = Color(theme.textSecondary),
            )
        }
        return
    }

    // —— 恢复定位（charOffset 主锚点 → 块序号 → item；07 §5.4）——
    // 2.1.1：目标条目尚未进入窗口（PENDING 裁剪/加载中）时等待窗口刷新后重试，命中才消费目标
    val currentItems by rememberUpdatedState(items)
    val scrollAnchor = remember { ContinuousScrollAnchor() }
    LaunchedEffect(restoreTarget) {
        val target = restoreTarget ?: return@LaunchedEffect
        // 先取目标 key（用同一份当前列表原子求解，避免索引在列表替换后失效）
        val key = snapshotFlow {
            // 2.1.12：优先精确块；该块被跳过（正文重复标题去重）时落同章其后的最近内容块
            val exact = currentItems.indexOfFirst {
                it is ReaderItem.Paragraph &&
                    it.chapterIndex == target.chapterIndex &&
                    it.blockIndex == target.blockIndex
            }
            val idx = if (exact >= 0) {
                exact
            } else {
                // 联合类型无智能转换：用 when 取章号与块号比较
                currentItems.indexOfFirst {
                    val sameChapter = when (it) {
                        is ReaderItem.Paragraph -> it.chapterIndex == target.chapterIndex
                        is ReaderItem.Image -> it.chapterIndex == target.chapterIndex
                        else -> false
                    }
                    val blockAfter = when (it) {
                        is ReaderItem.Paragraph -> it.blockIndex
                        is ReaderItem.Image -> it.blockIndex
                        else -> -1
                    }
                    sameChapter && blockAfter > target.blockIndex
                }
            }
            currentItems.getOrNull(idx)?.lazyKey()
        }.first { it != null }
        val index = currentItems.indexOfFirst { it.lazyKey() == key }
        if (index < 0) {
            onRestoreConsumed()
            return@LaunchedEffect
        }
        scrollAnchor.key = key
        InteractionJournal.record("HOST", "restore scroll idx=$index ch=${target.chapterIndex} block=${target.blockIndex}")
        listState.scrollToItem(index)
        onRestoreConsumed()
    }

    // —— 跳章定位（上一/下一章、目录、书签 → 该章 Divider）：目标章未入窗口时等到 Divider 出现 ——
    LaunchedEffect(jumpTarget) {
        val target = jumpTarget ?: return@LaunchedEffect
        val key = snapshotFlow {
            val idx = currentItems.indexOfFirst { it is ReaderItem.ChapterDivider && it.chapterIndex == target }
            currentItems.getOrNull(idx)?.lazyKey()
        }.first { it != null }
        val index = currentItems.indexOfFirst { it.lazyKey() == key }
        if (index < 0) {
            onJumpConsumed()
            return@LaunchedEffect
        }
        scrollAnchor.key = key
        InteractionJournal.record("HOST", "jump scroll idx=$index target=$target")
        listState.scrollToItem(index)
        onJumpConsumed()
    }

    // —— 目标锚定（2.1.3/2.1.4）：跳章/恢复落位后，相邻章加载造成的前插不得移动视口 ——
    // 以「目标条目 key」为持久锚：每次列表变化按新索引重钉；用户拖动（DragInteraction）才释放。
    // 2.1.5：无钉住锚点（普通滚动）时退化为“被动锚定”——按变化前的首可见条目 key 还原视觉位置，
    //        抵消 LRU 裁剪移除视口上方条目导致的“瞬间顶到后几章”（以及回溯前插）。
    val passiveAnchor = remember { ContinuousPassiveAnchor() }
    LaunchedEffect(items) {
        val pinned = scrollAnchor.key
        if (pinned != null) {
            val index = items.indexOfFirst { it.lazyKey() == pinned }
            if (index >= 0 && listState.firstVisibleItemIndex != index) {
                InteractionJournal.record(
                    "HOST",
                    "anchor repin key=$pinned idx ${listState.firstVisibleItemIndex}->$index",
                )
                listState.scrollToItem(index)
            }
            return@LaunchedEffect
        }
        val key = passiveAnchor.key ?: return@LaunchedEffect
        // 2.1.6：滑动中不做被动纠正——scrollToItem 会打断手势/产生肉眼可见的"拉回"抖动
        if (listState.isScrollInProgress) return@LaunchedEffect
        val index = items.indexOfFirst { it.lazyKey() == key }
        if (index >= 0 && index != passiveAnchor.index) {
            InteractionJournal.record(
                "HOST",
                "anchor passive key=$key idx ${passiveAnchor.index}->$index",
            )
            listState.scrollToItem(index, passiveAnchor.offset)
        }
    }
    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start && scrollAnchor.key != null) {
                InteractionJournal.record("HOST", "anchor released by user drag")
                scrollAnchor.key = null
            }
        }
    }

    // —— 可见性上报：章内锚点（节流）+ 窗口两端扩展触发 ——
    LaunchedEffect(listState, items) {
        var lastEmitAt = 0L
        snapshotFlow {
            val first = listState.firstVisibleItemIndex
            val offset = listState.firstVisibleItemScrollOffset
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: first
            val firstItem = items.getOrNull(first)
            // 被动锚点跟踪（列表变化时按此还原视觉位置；钉住锚点存在时不生效）
            if (firstItem != null) {
                passiveAnchor.key = firstItem.lazyKey()
                passiveAnchor.index = first
                passiveAnchor.offset = offset
            }
            // 首项章号（联合类型 is 分支无智能转换，先显式提取）
            val firstChapter = when (firstItem) {
                is ReaderItem.Paragraph -> firstItem.chapterIndex
                is ReaderItem.Image -> firstItem.chapterIndex
                is ReaderItem.ChapterDivider -> firstItem.chapterIndex
                is ReaderItem.ChapterLoading -> firstItem.chapterIndex
                is ReaderItem.ChapterFailed -> firstItem.chapterIndex
                else -> -1
            }
            // 章内锚点（章序, 块序）；无内容锚点（BookEnd/null）时为 null
            var anchorChapter = -1
            var anchorBlock = 0
            when (firstItem) {
                is ReaderItem.Paragraph -> {
                    anchorChapter = firstChapter
                    anchorBlock = firstItem.blockIndex
                }
                is ReaderItem.Image -> {
                    anchorChapter = firstChapter
                    anchorBlock = firstItem.blockIndex
                }
                // 分隔符/占位：未完全置顶（offset>0）时上一章内容仍在视口内 →
                // 锚点保持上一章，防止可见章误前移（误前移会造成下一章按钮/裁剪基准链式跳章）
                is ReaderItem.ChapterDivider,
                is ReaderItem.ChapterLoading,
                is ReaderItem.ChapterFailed -> {
                    val prev = if (offset > 0) items.getOrNull(first - 1) else null
                    when (prev) {
                        is ReaderItem.Paragraph -> {
                            anchorChapter = prev.chapterIndex
                            anchorBlock = prev.blockIndex
                        }
                        is ReaderItem.Image -> {
                            anchorChapter = prev.chapterIndex
                            anchorBlock = prev.blockIndex
                        }
                        else -> anchorChapter = firstChapter
                    }
                }
                else -> Unit
            }
            ContinuousScrollReport(first, last, listState.layoutInfo.totalItemsCount, anchorChapter, anchorBlock)
        }.collectLatest { report ->
            val now = System.currentTimeMillis()
            if (now - lastEmitAt >= SCROLL_REPORT_THROTTLE_MS) {
                lastEmitAt = now
                if (report.anchorChapter >= 0) onAnchorChanged(report.anchorChapter, report.anchorBlock)
            }
            if (report.totalItems - (report.lastVisible + 1) <= NEAR_END_ITEMS) {
                onNearWindowEnd()
            }
            if (report.firstVisible <= NEAR_START_ITEMS) {
                onNearWindowStart()
            }
        }
    }

    LazyColumn(
        state = listState,
        // 2.1.10：阅读视口固定内缩到 HUD 之间（文字不会滚到状态信息下方）
        modifier = modifier
            .fillMaxSize()
            .padding(
                top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 44.dp,
                bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 36.dp,
            ),
        contentPadding = PaddingValues(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(settings.paragraphSpacingDp.dp),
    ) {
        items(items, key = { it.lazyKey() }, contentType = { it.contentType() }) { item ->
            when (item) {
                is ReaderItem.ChapterDivider -> ContinuousChapterDivider(
                    title = item.title,
                    settings = settings,
                    theme = theme,
                    onClick = onToggleToolbar,
                )

                is ReaderItem.Paragraph -> ReaderBlock(
                    block = ContentBlock.Paragraph(item.text),
                    settings = settings,
                    theme = theme,
                    onClick = onToggleToolbar,
                    modifier = Modifier.padding(horizontal = settings.horizontalPaddingDp.dp),
                )

                is ReaderItem.Image -> ReaderBlock(
                    block = ContentBlock.Image(item.url, item.alt),
                    settings = settings,
                    theme = theme,
                    onClick = onToggleToolbar,
                    modifier = Modifier.padding(horizontal = settings.horizontalPaddingDp.dp),
                )

                is ReaderItem.ChapterLoading -> ContinuousChapterLoadingItem(
                    theme = theme,
                    onClick = onToggleToolbar,
                )

                is ReaderItem.ChapterFailed -> ContinuousChapterFailedItem(
                    item = item,
                    onRetryChapter = onRetryChapter,
                    onToggleToolbar = onToggleToolbar,
                )

                ReaderItem.BookEnd -> ContinuousBookEndItem(
                    theme = theme,
                    onClick = onToggleToolbar,
                )
            }
        }
        // 尾部留白（与滚动模式一致）
        item(key = "continuous_tail_spacer") {
            Spacer(modifier = Modifier.padding(bottom = 48.dp))
        }
    }
}

/** 章间分隔（简洁样式）：细分隔线 + 章标题（次级色） */
@Composable
private fun ContinuousChapterDivider(
    title: String,
    settings: ReaderSettings,
    theme: ReaderTheme,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = settings.horizontalPaddingDp.dp)
            .padding(top = 40.dp, bottom = 4.dp),
    ) {
        // Editorial：章节分隔 = 细线 + 居中衬线章名（杂志栏目语言）
        HorizontalDivider(
            color = Color(theme.textSecondary).copy(alpha = StateTokens.SubtleDivider),
            thickness = 0.5.dp,
        )
        Text(
            text = title,
            style = androidx.compose.ui.text.TextStyle(
                fontFamily = androidx.compose.ui.text.font.FontFamily.Serif,
                fontSize = 15.sp,
                letterSpacing = 2.sp,
            ),
            color = Color(theme.textSecondary),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp, bottom = 10.dp),
        )
    }
}

@Composable
private fun ContinuousChapterLoadingItem(theme: ReaderTheme, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            strokeWidth = 2.dp,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.reader_continuous_loading_next),
            style = MaterialTheme.typography.bodySmall,
            color = Color(theme.textSecondary),
        )
    }
}

@Composable
private fun ContinuousChapterFailedItem(
    item: ReaderItem.ChapterFailed,
    onRetryChapter: (Int) -> Unit,
    onToggleToolbar: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggleToolbar)
            .padding(horizontal = 0.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.reader_continuous_chapter_failed),
            style = MaterialTheme.typography.titleSmall,
        )
        ErrorText(error = item.error)
        if (item.canRetry) {
            TextButton(onClick = { onRetryChapter(item.chapterIndex) }) {
                Text(stringResource(R.string.action_retry))
            }
        }
    }
}

@Composable
private fun ContinuousBookEndItem(theme: ReaderTheme, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.reader_book_end),
            style = MaterialTheme.typography.titleSmall,
            color = Color(theme.textSecondary),
        )
    }
}

/** LazyColumn 稳定 key：章节/块身份不随窗口增删漂移（位置保锚的必要条件） */
private fun ReaderItem.lazyKey(): String = when (this) {
    is ReaderItem.ChapterDivider -> "c_div_$chapterIndex"
    is ReaderItem.Paragraph -> "c_${chapterIndex}_p_$blockIndex"
    is ReaderItem.Image -> "c_${chapterIndex}_img_$blockIndex"
    is ReaderItem.ChapterLoading -> "c_${chapterIndex}_loading"
    is ReaderItem.ChapterFailed -> "c_${chapterIndex}_failed"
    ReaderItem.BookEnd -> "c_book_end"
}

/** snapshotFlow 滚动上报载体（含章内锚点与窗口两端扩展信号；anchorChapter<0 = 无内容锚点） */
private data class ContinuousScrollReport(
    val firstVisible: Int,
    val lastVisible: Int,
    val totalItems: Int,
    val anchorChapter: Int,
    val anchorBlock: Int,
)

/** 被动锚点（2.1.5）：最近一次上报的首可见条目 key/索引/偏移（普通滚动的列表变化补偿） */
private class ContinuousPassiveAnchor {
    var key: String? = null
    var index: Int = 0
    var offset: Int = 0
}

/** 目标锚点（2.1.3）：跳章/恢复落位后的目标条目 key；列表前插时按此重钉，用户拖动才释放 */
private class ContinuousScrollAnchor {
    var key: String? = null
}

/** WP-PERF：异构行 contentType（段落/图片/分隔/占位复用各自组合槽，跨项复用不混淆类型） */
private fun ReaderItem.contentType(): String = when (this) {
    is ReaderItem.ChapterDivider -> "chapter-divider"
    is ReaderItem.Paragraph -> "paragraph"
    is ReaderItem.Image -> "image"
    is ReaderItem.ChapterLoading -> "chapter-loading"
    is ReaderItem.ChapterFailed -> "chapter-failed"
    ReaderItem.BookEnd -> "book-end"
}
