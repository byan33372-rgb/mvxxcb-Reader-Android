package com.mvxxcb.reader.ui.shelf

// WP-U（04 §4）→ 2.0 WP-L（07 §6.2 / B3）五分组升级 → 2.4 外壳（Modern Editorial Chrome）：
// 顶级 PageHeader（品牌眉题 + 大标题 + 搜索/排序）、视图层搜索（书名/作者过滤，不动数据层）、
// LazyVerticalGrid 封面陈列（自适应列数：书架 = 藏书房，非后台列表）、下载态小徽记 TagBadge。
// 全部保留：五分组过滤 / 排序 / 长按删除（级联说明）/ 继续阅读 / 封面 Coil / 空·加载·错误三态。

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SortByAlpha
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.mvxxcb.reader.R
import com.mvxxcb.reader.di.AppContainer
import com.mvxxcb.reader.domain.model.Book
import com.mvxxcb.reader.presentation.shelf.ShelfDownloadBadge
import com.mvxxcb.reader.presentation.shelf.ShelfGroup
import com.mvxxcb.reader.presentation.shelf.ShelfViewModel
import com.mvxxcb.reader.ui.components.ArchiveTextTab
import com.mvxxcb.reader.ui.components.ConfirmDialog
import com.mvxxcb.reader.ui.components.EmptyState
import com.mvxxcb.reader.ui.components.ErrorBanner
import com.mvxxcb.reader.ui.components.LoadingState
import com.mvxxcb.reader.ui.components.PageHeader
import com.mvxxcb.reader.ui.components.TagBadge
import com.mvxxcb.reader.ui.components.TypographicCover
import com.mvxxcb.reader.ui.components.WindowAdaptiveLayout
import com.mvxxcb.reader.ui.components.listContentPadding
import com.mvxxcb.reader.ui.theme.spacing
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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

    var sortExpanded by remember { mutableStateOf(false) }
    var sortOption by remember { mutableStateOf(ShelfSortOption.RECENT) }
    var selectedGroup by remember { mutableStateOf(ShelfGroup.ALL) }
    var searchActive by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<Book?>(null) }

    WindowAdaptiveLayout(modifier = modifier) { padding ->
        Box(modifier = Modifier.fillMaxSize()) {
            when {
                state.isLoading -> LoadingState(
                    text = "正在整理书架…",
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
                    val filtered = remember(
                        state.books, state.downloadBadges, selectedGroup, searchQuery, sortOption,
                    ) {
                        filterBooksInGroup(state.books, state.downloadBadges, selectedGroup)
                            .filter { book ->
                                val q = searchQuery.trim()
                                q.isEmpty() || book.title.contains(q, ignoreCase = true) ||
                                    book.author?.contains(q, ignoreCase = true) == true
                            }
                            .sortedWith(comparatorFor(sortOption))
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 112.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = listContentPadding(
                            scaffoldPadding = padding,
                            horizontal = MaterialTheme.spacing.screenH,
                            vertical = MaterialTheme.spacing.screenV,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.md),
                        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.lg),
                    ) {
                        // 品牌眉题区（随内容滚动；搜索栏在眉题下方展开）
                        item(key = "shelf-header", span = { GridItemSpan(maxLineSpan) }) {
                            PageHeader(
                                kicker = "藏书",
                                title = "简阅",
                                actions = {
                                    IconButton(onClick = {
                                        searchActive = !searchActive
                                        if (!searchActive) searchQuery = ""
                                    }) {
                                        Icon(
                                            imageVector = if (searchActive) Icons.Outlined.Close
                                            else Icons.Outlined.Search,
                                            contentDescription = if (searchActive) "收起搜索" else "搜索",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Box {
                                        IconButton(onClick = { sortExpanded = true }) {
                                            Icon(
                                                Icons.Outlined.SortByAlpha,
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
                                },
                            )
                        }
                        if (searchActive) {
                            item(key = "shelf-search", span = { GridItemSpan(maxLineSpan) }) {
                                TextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    placeholder = {
                                        Text(
                                            "搜索书名或作者",
                                            style = MaterialTheme.typography.bodyMedium,
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Outlined.Search,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    },
                                    singleLine = true,
                                    shape = androidx.compose.foundation.shape.RoundedCornerShape(0.dp),
                                    colors = TextFieldDefaults.colors(
                                        focusedContainerColor = Color.Transparent,
                                        unfocusedContainerColor = Color.Transparent,
                                        focusedIndicatorColor = MaterialTheme.colorScheme.primary,
                                        unfocusedIndicatorColor = MaterialTheme.colorScheme.outline,
                                        cursorColor = MaterialTheme.colorScheme.primary,
                                    ),
                                )
                            }
                        }
                        // 五分组过滤（sticky：选中下划线文本 tab）
                        item(key = "shelf-groups", span = { GridItemSpan(maxLineSpan) }) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.background)
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.md),
                            ) {
                                ShelfGroup.entries.forEach { group ->
                                    ArchiveTextTab(
                                        text = group.label,
                                        selected = selectedGroup == group,
                                        onClick = { selectedGroup = group },
                                    )
                                }
                            }
                        }
                        if (filtered.isEmpty()) {
                            item(key = "shelf-empty", span = { GridItemSpan(maxLineSpan) }) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = MaterialTheme.spacing.xl, bottom = MaterialTheme.spacing.xl),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        text = if (searchQuery.isNotBlank()) {
                                            "没有匹配「${searchQuery.trim()}」的书"
                                        } else {
                                            groupEmptyTitle(selectedGroup)
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    )
                                    Spacer(Modifier.height(MaterialTheme.spacing.xs))
                                    Text(
                                        text = if (searchQuery.isNotBlank()) {
                                            "换个关键词，或清空搜索查看分组内容"
                                        } else {
                                            groupEmptyHint(selectedGroup)
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    )
                                }
                            }
                        }
                        val badges = state.downloadBadges
                        items(filtered, key = { it.id }, contentType = { "shelf-cover" }) { book ->
                            ShelfCoverCard(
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

/** 视图层排序：最近阅读 / 加入时间 / 书名（真实数据重排，不动数据层） */
private fun comparatorFor(option: ShelfSortOption): Comparator<Book> = when (option) {
    ShelfSortOption.RECENT -> compareByDescending<Book> { it.lastReadAt ?: it.updatedAt }
    ShelfSortOption.ADDED -> compareByDescending { it.createdAt }
    ShelfSortOption.TITLE -> compareBy { it.title }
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
    ShelfGroup.ONLINE -> "在「发现」粘贴网址，加入书架在线阅读"
    ShelfGroup.DOWNLOADING -> "在书籍详情页选择「下载整本小说」"
    ShelfGroup.DOWNLOADED -> "整本下载完成后会自动归入此处"
    ShelfGroup.LOCAL -> "在「发现」选择 TXT 文件导入本地书"
}

private fun badgeLabel(badge: ShelfDownloadBadge): String = when (badge) {
    ShelfDownloadBadge.DOWNLOADING -> "下载中"
    ShelfDownloadBadge.DOWNLOADED -> "已下载"
    ShelfDownloadBadge.PARTIAL -> "部分"
    ShelfDownloadBadge.LOCAL -> "本地"
}

@Composable
private fun badgeTone(badge: ShelfDownloadBadge): Color = when (badge) {
    ShelfDownloadBadge.DOWNLOADING -> MaterialTheme.colorScheme.primary
    ShelfDownloadBadge.DOWNLOADED -> MaterialTheme.colorScheme.secondary
    ShelfDownloadBadge.PARTIAL -> MaterialTheme.colorScheme.error
    ShelfDownloadBadge.LOCAL -> MaterialTheme.colorScheme.secondary
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ShelfCoverCard(
    book: Book,
    badge: ShelfDownloadBadge?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    // 封面陈列：封面为主体 + 书名/作者/状态按层级收在下沿
    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.72f)
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        ) {
            if (book.coverUrl.isNullOrBlank()) {
                TypographicCover(
                    title = book.title,
                    author = book.author,
                    compact = false,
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
            // 继续阅读角标（左上，赭棕）
            if (book.lastReadAt != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp),
                ) {
                    TagBadge(text = "在读", tone = MaterialTheme.colorScheme.primary)
                }
            }
            // 下载态角标（右上）
            badge?.let {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp),
                ) {
                    TagBadge(text = badgeLabel(it), tone = badgeTone(it))
                }
            }
        }
        Spacer(Modifier.height(MaterialTheme.spacing.xs))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick),
        ) {
            Text(
                text = book.title.ifEmpty { "（未识别书名）" },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = book.author?.takeIf { it.isNotBlank() } ?: "作者未知",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = when {
                    book.totalChapters > 0 -> "共 ${book.totalChapters} 章"
                    else -> "尚无目录"
                } + (book.lastReadAt?.let { " · ${formatTime(it)}" } ?: ""),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun formatTime(epochMillis: Long): String = remember(epochMillis) {
    val sdf = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
    sdf.format(Date(epochMillis))
}

/**
 * WP-PERF：封面解码尺寸 = 容器物理像素（网格列宽 ~112dp，Crop 按目标宽高解码）。
 * 网络地址仍走 Coil 内存/磁盘缓存与请求去重（默认 ImageLoader），仅限制解码尺寸避免
 * 大图按原尺寸解码进内存。
 */
private fun buildCoverRequest(
    context: android.content.Context,
    coverUrl: String?,
    density: androidx.compose.ui.unit.Density,
): coil.request.ImageRequest {
    val widthPx = with(density) { 128.dp.roundToPx() }
    val heightPx = (widthPx / 0.72f).toInt()
    return coil.request.ImageRequest.Builder(context)
        .data(coverUrl)
        .size(widthPx, heightPx)
        .crossfade(false)
        .build()
}