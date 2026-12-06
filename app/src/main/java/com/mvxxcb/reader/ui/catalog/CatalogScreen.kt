package com.mvxxcb.reader.ui.catalog

// WP-U（04 §4）：目录。正倒序切换/搜索/定位当前章/缓存标记/200 条窗口分页加载；
// refreshCatalog + requiresReview 人工确认；缺章（isMissing）置灰展示。

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import com.mvxxcb.reader.di.AppContainer
import com.mvxxcb.reader.domain.model.ChapterMeta
import com.mvxxcb.reader.presentation.catalog.CatalogEvent
import com.mvxxcb.reader.presentation.catalog.CatalogSort
import com.mvxxcb.reader.presentation.catalog.CatalogViewModel
import com.mvxxcb.reader.ui.components.EmptyState
import com.mvxxcb.reader.ui.components.ErrorBanner
import com.mvxxcb.reader.ui.components.LoadingState
import com.mvxxcb.reader.ui.components.WindowAdaptiveLayout
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.mvxxcb.reader.ui.theme.StateTokens
import com.mvxxcb.reader.ui.theme.spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreen(
    container: AppContainer,
    bookId: Long,
    focusChapterId: Long?,
    onBack: () -> Unit,
    onOpenReader: ((bookId: Long, chapterIndex: Int) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val viewModel: CatalogViewModel = viewModel(
        key = "catalog_$bookId",
        factory = CatalogViewModel.factory(container, bookId),
    )
    val state by viewModel.uiState.collectAsState()
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // 2.1.11：刷新结果提示（新增章节 → 提供“采集新章”直达操作）
    LaunchedEffect(state.refreshMessage) {
        val msg = state.refreshMessage ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = msg,
            actionLabel = if (Regex("新增\\s*\\d+\\s*章").containsMatchIn(msg)) "采集新章" else null,
        )
        if (result == SnackbarResult.ActionPerformed) viewModel.downloadNewChapters()
        viewModel.consumeRefreshMessage()
    }

    // 接近列表底部 → 自动 loadMore（200 条窗口，01 §8）
    val shouldLoadMore by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            info.totalItemsCount > 0 && lastVisible >= info.totalItemsCount - 10
        }
    }
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) viewModel.loadMore()
    }

    // 定位当前章 / focusChapterId：窗口加载到位后滚动定位
    val targetChapterId = focusChapterId ?: state.currentChapterId
    LaunchedEffect(targetChapterId, state.chapters.size, state.sort) {
        if (targetChapterId == null) return@LaunchedEffect
        val index = state.chapters.indexOfFirst { it.id == targetChapterId }
        if (index >= 0 && state.chapters.size > index) {
            listState.scrollToItem(index)
        }
    }

    // WP-INS（07 §6.2）：AdaptiveScaffold 接入；搜索框输入由 imePadding 顶起（scaffold 已排除 ime，无重复 insets）
    WindowAdaptiveLayout(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            state.bookTitle.ifEmpty { "目录" },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "共 ${state.totalCount} 章" + (state.lastCatalogUpdatedAt?.let {
                                " · 更新于 " + SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(it))
                            } ?: ""),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.toggleSort() }) {
                        Icon(Icons.Filled.SwapVert, contentDescription = if (state.sort == CatalogSort.ASC) "切换倒序" else "切换正序")
                    }
                    IconButton(
                        onClick = {
                            if (!isNetworkAvailable(context)) {
                                scope.launch { snackbarHostState.showSnackbar("需要联网才能更新目录") }
                            } else {
                                viewModel.refreshCatalog()
                            }
                        },
                        enabled = !state.isRefreshing,
                    ) {
                        if (state.isRefreshing) {
                            CircularProgressIndicator(modifier = Modifier.size(MaterialTheme.spacing.iconMd))
                        } else {
                            Icon(Icons.Filled.Refresh, contentDescription = "更新目录")
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding(),
        ) {
            // 搜索框（Editorial：下划线输入，非圆角填充）
            androidx.compose.material3.TextField(
                value = state.searchQuery,
                onValueChange = viewModel::onSearchChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MaterialTheme.spacing.screenH),
                placeholder = {
                    Text(
                        "搜索章节",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                leadingIcon = {
                    Icon(
                        Icons.Filled.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(MaterialTheme.spacing.iconSm),
                    )
                },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        TextButton(onClick = { viewModel.clearSearch() }) { Text("清除") }
                    }
                },
                singleLine = true,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(0.dp),
                colors = androidx.compose.material3.TextFieldDefaults.colors(
                    focusedContainerColor = androidx.compose.ui.graphics.Color.Transparent,
                    unfocusedContainerColor = androidx.compose.ui.graphics.Color.Transparent,
                    focusedIndicatorColor = MaterialTheme.colorScheme.primary,
                    unfocusedIndicatorColor = MaterialTheme.colorScheme.outline,
                ),
            )

            // requiresReview 人工确认（契约 02 §8.5：matchedRatio < 0.6）
            if (state.requiresReview) {
                ErrorBanner(
                    error = com.mvxxcb.reader.domain.error.ReaderError.Parse(
                        failure = com.mvxxcb.reader.domain.error.ParseFailure.DUPLICATE_CHAPTER_CONFLICT,
                    ),
                    secondaryText = "我已核对",
                    onSecondary = { viewModel.confirmReview() },
                    modifier = Modifier.padding(MaterialTheme.spacing.md),
                )
            }

            if (state.error != null) {
                ErrorBanner(
                    error = state.error!!,
                    onRetry = { viewModel.refreshCatalog() },
                    modifier = Modifier.padding(MaterialTheme.spacing.md),
                )
            }

            when {
                state.isLoading -> LoadingState(text = "正在加载目录…")

                state.totalCount == 0 -> EmptyState(
                    title = "目录为空",
                    description = "可尝试更新目录或重新导入",
                    actionText = "更新目录",
                    onAction = { viewModel.refreshCatalog() },
                )

                else -> {
                    // WP-PERF：currentChapterId 上提为局部值，item 作用域不再订阅整个 uiState
                    // （loadMore 换窗口列表实例时可见行不因无关状态变化整行重执行）
                    val displayList = state.searchResults ?: state.chapters
                    val currentId = state.currentChapterId
                    // 已读判定（轻量、不改数据层）：进度之前的章节视为已读，视觉降权
                    val currentIndex = displayList.firstOrNull { it.id == currentId }?.chapterIndex
                    val openChapter = viewModel::openChapter
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(
                            count = displayList.size,
                            key = { displayList[it].id },
                            contentType = { "catalog-chapter" },
                        ) { index ->
                            val chapter = displayList[index]
                            CatalogChapterItem(
                                chapter = chapter,
                                isCurrent = chapter.id == currentId,
                                currentChapterIndex = currentIndex,
                                onOpenChapter = openChapter,
                            )
                        }
                        if (state.searchResults == null && state.chapters.size < state.totalCount) {
                            item(key = "load_more_hint", contentType = "load-more") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(MaterialTheme.spacing.md),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        "上滑加载更多（${state.chapters.size}/${state.totalCount}）",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // 章节跳转事件（契约 02 §8.5）
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is CatalogEvent.NavigateToReader -> {
                    // 由宿主传入的跳转回调处理
                    onOpenReader?.invoke(event.bookId, event.chapterIndex)
                }
            }
        }
    }
}

@Composable
private fun CatalogChapterItem(
    chapter: ChapterMeta,
    isCurrent: Boolean,
    currentChapterIndex: Int?,
    onOpenChapter: (Int) -> Unit,
) {
    // Editorial：章节行为"目录条目"——章号/章名分栏，左栏线 + 柔和底色标记当前章，细线分隔
    val isRead = !isCurrent && currentChapterIndex != null && chapter.chapterIndex < currentChapterIndex
    val (chapterNumber, chapterName) = splitChapterTitle(chapter.title)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (isCurrent) MaterialTheme.colorScheme.surfaceContainerLow else Color.Transparent,
            )
            .clickable(onClick = { onOpenChapter(chapter.chapterIndex) }),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(2.dp)
                .height(56.dp)
                .background(
                    if (isCurrent) MaterialTheme.colorScheme.secondary else Color.Transparent,
                ),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = MaterialTheme.spacing.md, top = MaterialTheme.spacing.sm, bottom = MaterialTheme.spacing.sm),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (chapterNumber.isNotEmpty()) {
                    // 章号：弱标签（无衬线小字），与章名的主次分开
                    Text(
                        text = chapterNumber,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isCurrent) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.width(64.dp),
                    )
                }
                Text(
                    text = chapterName.ifEmpty { "（无标题）" },
                    style = MaterialTheme.typography.titleMedium,
                    color = when {
                        chapter.isMissing -> MaterialTheme.colorScheme.onSurfaceVariant
                        isRead -> MaterialTheme.colorScheme.onSurfaceVariant
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                val meta = when {
                    isCurrent -> "当前阅读"
                    chapter.isMissing -> "站点已缺失"
                    isRead && chapter.wordCount > 0 -> "已读 · 约 ${chapter.wordCount} 字"
                    isRead -> "已读"
                    chapter.wordCount > 0 -> "约 ${chapter.wordCount} 字"
                    else -> null
                }
                if (meta != null) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isCurrent) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
        }
        if (!chapter.isCached) {
            Text(
                text = "未缓存",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = MaterialTheme.spacing.md),
            )
        }
    }
    com.mvxxcb.reader.ui.components.Hairline()
}

/** 章号/章名拆分：仅当标题以「第…章」开头且编号合法时拆分，拆不开则整条作章名 */
private fun splitChapterTitle(title: String): Pair<String, String> {
    val t = title.trim()
    if (!t.startsWith("第")) return "" to t
    val idx = t.indexOf('章')
    if (idx <= 1 || idx > 9) return "" to t
    val core = t.substring(1, idx)
    val numeral = "零一二三四五六七八九十百千万两〇"
    if (core.any { !it.isDigit() && it !in numeral }) return "" to t
    val name = t.substring(idx + 1).trimStart(' ', '·', '、', ',', '，', ':', '：', '.', '．', '-', '—')
    return t.substring(0, idx + 1) to name
}

/** 2.1.11：当前是否有可用网络（刷新目录仅联网时可用） */
private fun isNetworkAvailable(context: android.content.Context): Boolean {
    val cm = context.getSystemService(android.content.Context.CONNECTIVITY_SERVICE)
        as? android.net.ConnectivityManager ?: return false
    val net = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(net) ?: return false
    return caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
}
