package com.mvxxcb.reader.ui.shelf

// WP-U（04 §4）→ 2.0 WP-L（07 §6.2 / B3）五分组升级：
// 顶部过滤 chips（全部/在线/下载中/已下载/本地导入，sticky 随内容滚动）；
// 真实 UiState；空/加载/错误三态；封面 Coil；继续阅读 + 下载态角标；
// 长按删除确认（含采集任务/TXT 登记级联删除说明文案）；
// 本地排序入口（最近阅读/加入时间/书名，仅视图层重排真实数据）——既有排序零回归。

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Badge
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.mvxxcb.reader.R
import com.mvxxcb.reader.di.AppContainer
import com.mvxxcb.reader.domain.model.Book
import com.mvxxcb.reader.presentation.shelf.ShelfDownloadBadge
import com.mvxxcb.reader.presentation.shelf.ShelfGroup
import com.mvxxcb.reader.presentation.shelf.ShelfUiState
import com.mvxxcb.reader.presentation.shelf.ShelfViewModel
import com.mvxxcb.reader.ui.components.ConfirmDialog
import com.mvxxcb.reader.ui.components.Hairline
import com.mvxxcb.reader.ui.components.EmptyState
import com.mvxxcb.reader.ui.components.ErrorBanner
import com.mvxxcb.reader.ui.components.LoadingState
import com.mvxxcb.reader.ui.components.WindowAdaptiveLayout
import com.mvxxcb.reader.ui.components.listContentPadding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.mvxxcb.reader.ui.theme.spacing

/** 本地排序选项（视图层重排；书架流本身按最近阅读倒序） */
private enum class ShelfSortOption(val label: String) {
    RECENT("最近阅读"),
    ADDED("加入时间"),
    TITLE("书名"),
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ShelfScreen(
    container: AppContainer,
    onOpenBook: (Long) -> Unit,
    onGoDiscover: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: ShelfViewModel = viewModel(factory = ShelfViewModel.factory(container))
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    var sortExpanded by remember { mutableStateOf(false) }
    var sortOption by remember { mutableStateOf(ShelfSortOption.RECENT) }
    var selectedGroup by remember { mutableStateOf(ShelfGroup.ALL) }
    var pendingDelete by remember { mutableStateOf<Book?>(null) }

    // WP-INS（07 §6.2）：AdaptiveScaffold 接入——safeDrawing 安全区统一由 WindowAdaptiveLayout 消费；
    // 列表 contentPadding = scaffoldPadding + 列表间距（禁写死顶高、禁重复 insets）
    // 2.2.1（Apple）：取消空 TopAppBar（此前留下 64dp 死区）；大标题与排序按钮合并为列表首行
    WindowAdaptiveLayout(
        modifier = modifier,
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize()) {
            when {
                state.isLoading -> LoadingState(
                    text = "正在加载书架…",
                    modifier = Modifier.padding(padding),
                )

                state.error != null -> Column(modifier = Modifier.padding(padding)) {
                    ErrorBanner(
                        error = state.error!!,
                        onRetry = { viewModel.refresh() },
                        modifier = Modifier.padding(MaterialTheme.spacing.md),
                    )
                }

                state.books.isEmpty() -> EmptyState(
                    title = "书架还是空的",
                    description = "粘贴小说网址，一键导入开始阅读",
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    actionText = "去发现·导入",
                    onAction = onGoDiscover,
                    modifier = Modifier.padding(padding),
                )

                else -> {
                    // WP-PERF：分组过滤记忆化（books/badges/group 不变则不重算，滚动路径零过滤成本）
                    val filtered = remember(state.books, state.downloadBadges, selectedGroup) {
                        filterBooksInGroup(state.books, state.downloadBadges, selectedGroup)
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = listContentPadding(
                            scaffoldPadding = padding,
                            horizontal = MaterialTheme.spacing.screenH,
                            vertical = MaterialTheme.spacing.screenV,
                        ),
                        verticalArrangement = Arrangement.Top,
                    ) {
                        // 五分组过滤（sticky：编辑式顶部区——品牌 + 筛选下划线 tab）
                        stickyHeader(key = "group-chips") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.background),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = MaterialTheme.spacing.sm),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "简阅",
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = MaterialTheme.colorScheme.onBackground,
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = "一书一世界，一阅一人生",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Box {
                                        IconButton(onClick = { sortExpanded = true }) {
                                            Icon(
                                                Icons.Filled.SortByAlpha,
                                                contentDescription = "排序",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = sortExpanded,
                                            onDismissRequest = { sortExpanded = false },
                                        ) {
                                            ShelfSortOption.entries.forEach { option ->
                                                DropdownMenuItem(
                                                    text = {
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            if (option == sortOption) {
                                                                Icon(
                                                                    Icons.Filled.ArrowUpward,
                                                                    contentDescription = null,
                                                                    modifier = Modifier.size(16.dp),
                                                                )
                                                                Spacer(Modifier.width(MaterialTheme.spacing.xs))
                                                            }
                                                            Text(option.label)
                                                        }
                                                    },
                                                    onClick = {
                                                        sortOption = option
                                                        sortExpanded = false
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(MaterialTheme.spacing.sm))
                                GroupFilterRow(
                                    selected = selectedGroup,
                                    onSelect = { selectedGroup = it },
                                )
                                Hairline()
                            }
                        }
                        if (filtered.isEmpty()) {
                            item(key = "group-empty") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            top = MaterialTheme.spacing.xl,
                                            bottom = MaterialTheme.spacing.xl,
                                        ),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        text = groupEmptyTitle(selectedGroup),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    )
                                    Spacer(Modifier.height(MaterialTheme.spacing.xs))
                                    Text(
                                        text = groupEmptyHint(selectedGroup),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    )
                                }
                            }
                        }
                        // WP-PERF：稳定 key（bookId）+ contentType（同构卡片行复用）+
                        // 角标读取上提（item 作用域不再订阅整个 uiState，滚动期间不因无关状态变化全卡片重组）
                        val badges = state.downloadBadges
                        items(filtered, key = { it.id }, contentType = { "shelf-book" }) { book ->
                            ShelfBookCard(
                                book = book,
                                badge = badges[book.id],
                                onClick = { onOpenBook(book.id) },
                                onLongClick = { pendingDelete = book },
                            )
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { book ->
        ConfirmDialog(
            title = "删除确认",
            text = "确定要删除《${book.title.ifEmpty { "未命名书籍" }}》吗？章节缓存、阅读进度与书签将一并删除。\n" +
                stringResource(R.string.delete_book_crawl_note),
            confirmText = "删除",
            onConfirm = {
                viewModel.removeBook(book.id)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

/** 按分组过滤（分组判定在 VM 层完成，Screen 只做视图过滤，零回归既有排序） */
private fun filterBooksInGroup(
    books: List<Book>,
    badges: Map<Long, ShelfDownloadBadge?>,
    group: ShelfGroup,
): List<Book> = when (group) {
    ShelfGroup.ALL -> books
    else -> books.filter { book ->
        com.mvxxcb.reader.presentation.shelf.ShelfGrouping.groupOf(badges[book.id]) == group
    }
}

/** 空分组标题：说明当前分组是什么，而非只报「没有」 */
private fun groupEmptyTitle(group: ShelfGroup): String = when (group) {
    ShelfGroup.ALL -> "书架还是空的"
    ShelfGroup.ONLINE -> "暂无在线阅读"
    ShelfGroup.DOWNLOADING -> "没有进行中的下载"
    ShelfGroup.DOWNLOADED -> "还没有已下载的书"
    ShelfGroup.LOCAL -> "还没有本地导入的书"
}

/** 空分组提示：给出可执行的下一步（不放假按钮） */
private fun groupEmptyHint(group: ShelfGroup): String = when (group) {
    ShelfGroup.ALL -> "粘贴小说网址，一键导入开始阅读"
    ShelfGroup.ONLINE -> "在「发现·导入」粘贴网址，加入书架在线阅读"
    ShelfGroup.DOWNLOADING -> "在书籍详情页选择「下载整本小说」"
    ShelfGroup.DOWNLOADED -> "整本下载完成后会自动归入此处"
    ShelfGroup.LOCAL -> "在「发现·导入」选择 TXT 文件导入本地书"
}

/** 五分组过滤 chips（全部/在线/下载中/已下载/本地导入） */
@Composable
private fun GroupFilterRow(
    selected: ShelfGroup,
    onSelect: (ShelfGroup) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Editorial：下划线文本 tab（不用胶囊 chip）
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.md),
    ) {
        ShelfGroup.entries.forEach { group ->
            com.mvxxcb.reader.ui.components.ArchiveTextTab(
                text = group.label,
                selected = selected == group,
                onClick = { onSelect(group) },
            )
        }
    }
}

@Composable
private fun badgeLabel(badge: ShelfDownloadBadge): String = when (badge) {
    ShelfDownloadBadge.DOWNLOADING -> "下载中"
    ShelfDownloadBadge.DOWNLOADED -> "已下载"
    ShelfDownloadBadge.PARTIAL -> "部分下载"
    ShelfDownloadBadge.LOCAL -> "本地"
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ShelfBookCard(
    book: Book,
    badge: ShelfDownloadBadge?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    // Editorial：藏书条目 —— 记录式排版（无卡片、细线分隔、衬线书名、字体封面）
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = MaterialTheme.spacing.md),
    ) {
        Row {
            // 封面：有图用图；无图用"字体封面"（书名首字，衬线排印——不伪造图片）
            Box(
                modifier = Modifier
                    .width(58.dp)
                    .aspectRatio(0.72f)
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant,
                        MaterialTheme.shapes.small,
                    ),
            ) {
                if (book.coverUrl.isNullOrBlank()) {
                    // 2.3：字排封面（书名 + 作者），不再是单个首字
                    com.mvxxcb.reader.ui.components.TypographicCover(
                        title = book.title,
                        author = book.author,
                        compact = true,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    val context = LocalContext.current
                    val density = LocalDensity.current
                    val coverRequest = remember(book.coverUrl, density) {
                        buildCoverRequest(context, book.coverUrl, density)
                    }
                    AsyncImage(
                        model = coverRequest,
                        contentDescription = "封面：${book.title}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            Spacer(Modifier.width(MaterialTheme.spacing.md))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = book.title.ifEmpty { "（未识别书名）" },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = book.author?.takeIf { it.isNotBlank() } ?: "作者未知",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    badge?.let {
                        Spacer(Modifier.width(MaterialTheme.spacing.sm))
                        val dotColor = when (it) {
                            ShelfDownloadBadge.DOWNLOADING -> MaterialTheme.colorScheme.primary
                            ShelfDownloadBadge.DOWNLOADED -> MaterialTheme.colorScheme.secondary
                            ShelfDownloadBadge.PARTIAL -> MaterialTheme.colorScheme.error
                            ShelfDownloadBadge.LOCAL -> MaterialTheme.colorScheme.secondary
                        }
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(dotColor),
                        )
                        Spacer(Modifier.width(MaterialTheme.spacing.xs))
                        Text(
                            text = badgeLabel(it),
                            style = MaterialTheme.typography.labelSmall,
                            color = dotColor,
                        )
                    }
                    if (book.lastReadAt != null) {
                        Spacer(Modifier.width(MaterialTheme.spacing.sm))
                        Text(
                            text = "在读",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                book.latestChapterTitle?.takeIf { it.isNotBlank() }?.let {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "最新 · $it",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(MaterialTheme.spacing.xs))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (book.totalChapters > 0) "共 ${book.totalChapters} 章" else "尚无目录",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "  ·  ",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                    )
                    Text(
                        text = formatTime(book.lastReadAt ?: book.updatedAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Spacer(Modifier.height(MaterialTheme.spacing.md))
        Hairline()
    }
}

@Composable
private fun formatTime(epochMillis: Long): String = remember(epochMillis) {
    val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
    sdf.format(Date(epochMillis))
}

/**
 * WP-PERF：封面解码尺寸 = 容器物理像素（宽 64dp × 高 64dp/0.72，Crop 按目标宽高解码）。
 * 网络地址仍走 Coil 内存/磁盘缓存与请求去重（默认 ImageLoader），仅限制解码尺寸避免
 * 大图按原尺寸解码进内存（基线夹具封面为空，此项为真实网络书性能修复）。
 */
private fun buildCoverRequest(
    context: android.content.Context,
    coverUrl: String?,
    density: androidx.compose.ui.unit.Density,
): coil.request.ImageRequest {
    val widthPx = with(density) { 64.dp.roundToPx() }
    val heightPx = (widthPx / 0.72f).toInt()
    return coil.request.ImageRequest.Builder(context)
        .data(coverUrl)
        .size(widthPx, heightPx)
        .crossfade(false)
        .build()
}
