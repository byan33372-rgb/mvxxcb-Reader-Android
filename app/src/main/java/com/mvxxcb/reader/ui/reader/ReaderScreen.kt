package com.mvxxcb.reader.ui.reader

// WP-U（04 §4）：阅读器主屏。核心交互（04 §4 DoD 2 / 01 §5）：
//  - 点击屏幕中央显隐工具栏；上下滚动 + 模拟翻页双模式
//  - 设置变更 → TextPager 重算 → 按 inChapterFraction 映射恢复位置（契约 02 §8.6 注）
//  - ON_STOP 调 forceSaveProgress；临近章尾预取（VM 内）
//  - 亮度遮罩 / 系统或自定义亮度 / 常亮 / 沉浸全屏
//  - 上下章切换、目录跳转、简版书签入口

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.mvxxcb.reader.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mvxxcb.reader.di.AppContainer
import com.mvxxcb.reader.domain.model.BrightnessMode
import com.mvxxcb.reader.domain.model.ReaderSettings
import com.mvxxcb.reader.domain.model.ReadingMode
import com.mvxxcb.reader.presentation.reader.ReaderContentState
import com.mvxxcb.reader.presentation.reader.ReaderEvent
import com.mvxxcb.reader.presentation.reader.ReaderViewModel
import com.mvxxcb.reader.reader.theme.ReaderThemes
import com.mvxxcb.reader.ui.components.ErrorText
import com.mvxxcb.reader.ui.components.LoadingState
import com.mvxxcb.reader.ui.components.toUserMessage
import com.mvxxcb.reader.ui.theme.spacing

@Composable
fun ReaderScreen(
    container: AppContainer,
    bookId: Long,
    initialChapterIndex: Int,
    onBack: () -> Unit,
    onOpenCatalog: (bookId: Long) -> Unit,
    onOpenReaderSettings: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val viewModel: ReaderViewModel = viewModel(
        key = "reader_${bookId}_$initialChapterIndex",
        factory = ReaderViewModel.factory(container, bookId, initialChapterIndex),
    )
    val state by viewModel.uiState.collectAsState()
    val pagination by viewModel.pagination.collectAsState()
    val bookmarks by viewModel.bookmarks.collectAsState()
    // 2.0 连续阅读（07 §5）：窗口流与恢复/跳章目标
    val chapterWindow by viewModel.chapterWindow.collectAsState()
    val continuousRestoreTarget by viewModel.continuousRestoreTarget.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()
    val searchResultsLoading by viewModel.searching.collectAsState()
    val continuousJumpTarget by viewModel.continuousJumpTarget.collectAsState()

    val theme = ReaderThemes.of(state.settings.backgroundTheme)
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val activity = context.findActivity()

    // —— 状态 HUD 计时（2.1.9）：时间 + 电量，30s 刷新；UI 层计时，不进 ViewModel 单测链路 ——
    var systemTime by remember { mutableStateOf(formatSystemTime()) }
    var batteryPercent by remember { mutableStateOf(readBatteryPercent(context)) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            systemTime = formatSystemTime()
            batteryPercent = readBatteryPercent(context)
        }
    }

    var showSettingsSheet by remember { mutableStateOf(false) }
    var showBookmarkSheet by remember { mutableStateOf(false) }
    var showSearchSheet by remember { mutableStateOf(false) }

    // —— 一次性事件 → 弱提示（契约 02 §8.6 ReaderEvent） ——
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is ReaderEvent.BookmarkAdded -> snackbarHostState.showSnackbar("书签已添加")
                is ReaderEvent.ShowMessage -> {
                    val text = event.error?.toUserMessage(context) ?: "操作完成"
                    snackbarHostState.showSnackbar(text)
                }
            }
        }
    }

    // —— 主布局 ——
    val density = LocalDensity.current
    val settingsState = rememberUpdatedState(state.settings)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(theme.background))
            .onGloballyPositioned { coords ->
                // 视口上报（宽度扣除左右边距 = 分页内容宽；契约 02 §9：调用方换算 sp/dp→px 的依据）
                val padPx = (settingsState.value.horizontalPaddingDp * 2).coerceAtLeast(0)
                viewModel.onViewportChanged(
                    widthPx = (coords.size.width - padPx).coerceAtLeast(1),
                    heightPx = coords.size.height.coerceAtLeast(1),
                    density = density.density,
                    fontScale = density.fontScale,
                )
            },
    ) {
        // —— 内容区 ——
        // 2.0（07 §5.3）：CONTINUOUS → ReaderContinuousHost（窗口驱动，与单章 contentState 解耦，
        // 加载/失败以行内占位呈现，网络慢不阻塞已渲染内容）；SCROLL/PAGE_SIMULATED 既有分支零改动。
        if (state.settings.readingMode == ReadingMode.CONTINUOUS) {
            ReaderContinuousHost(
                entries = chapterWindow,
                settings = state.settings,
                theme = theme,
                restoreTarget = continuousRestoreTarget,
                jumpTarget = continuousJumpTarget,
                onAnchorChanged = viewModel::onContinuousAnchorChanged,
                onNearWindowEnd = viewModel::onContinuousNearWindowEnd,
                onNearWindowStart = viewModel::onContinuousNearWindowStart,
                onRetryChapter = viewModel::retryContinuousChapter,
                onRestoreConsumed = viewModel::consumeContinuousRestoreTarget,
                onScrollStateChanged = viewModel::onContinuousScrollStateChanged,
                onJumpConsumed = viewModel::consumeContinuousJumpTarget,
                onToggleToolbar = viewModel::toggleToolbar,
            )
        } else when (val contentState = state.contentState) {
            is ReaderContentState.Loading -> LoadingState(text = "正在加载章节…")

            is ReaderContentState.Failed -> Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    // 错误态下点击错误卡片同样显隐工具栏（阅读器核心交互在 Failed 态保持可用，
                    // 避免工具栏被隐藏时用户卡死在错误页；重试/读缓存按钮自消费点击不受影响）
                    .clickable { viewModel.toggleToolbar() }
                    .padding(MaterialTheme.spacing.lg),
            ) {
                Text("章节加载失败", style = MaterialTheme.typography.titleMedium)
                ErrorText(
                    error = contentState.error,
                    modifier = Modifier.padding(vertical = MaterialTheme.spacing.sm),
                )
                Row(modifier = Modifier.padding(top = MaterialTheme.spacing.sm)) {
                    // canRetry 语义：Network（含 OFFLINE）等可重试错误渲染「重试」；
                    // Security 等不可重试错误不渲染（契约 02 §10 行为，验收确认项）
                    if (contentState.canRetry) {
                        Button(onClick = { viewModel.retryLoad() }) { Text("重试") }
                    }
                    if (contentState.cachedAvailable) {
                        OutlinedButton(
                            onClick = { viewModel.loadCachedVersion() },
                            modifier = Modifier.padding(start = MaterialTheme.spacing.sm),
                        ) { Text("读已缓存章节") }
                    }
                }
            }

            is ReaderContentState.Ready -> when (state.settings.readingMode) {
                // 2.0：CONTINUOUS 由上方外层分支处理（此处不可达，保持 when 穷尽）
                ReadingMode.CONTINUOUS -> Unit

                ReadingMode.SCROLL -> ReaderScrollHost(
                    content = contentState.content,
                    settings = state.settings,
                    theme = theme,
                    pagination = pagination,
                    restoreFraction = state.scrollFraction,
                    onScrolled = viewModel::onScrolled,
                    onToggleToolbar = viewModel::toggleToolbar,
                )

                ReadingMode.PAGE_SIMULATED -> ReaderPageHost(
                    content = contentState.content,
                    settings = state.settings,
                    theme = theme,
                    pagination = pagination,
                    restorePage = state.currentPage,
                    onPageChanged = viewModel::onPageChanged,
                    onToggleToolbar = viewModel::toggleToolbar,
                    onPrevChapter = viewModel::goToPreviousChapter,
                    onNextChapter = viewModel::goToNextChapter,
                )
            }
        }

        // —— 自定义亮度遮罩（内容之上、工具栏之下；纯背景不拦截点击） ——
        if (state.settings.brightnessMode == BrightnessMode.CUSTOM) {
            val maskAlpha = ((1f - state.settings.brightness) * 0.6f).coerceIn(0f, 0.6f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = maskAlpha)),
            )
        }

        // —— 阅读状态 HUD（2.1.9）：上排 左=章节 / 右=电量+时间；下中 = 章进度·总进度 ——
        // 常驻显示（工具栏展开时被其覆盖）；内容区上下留白由 Host contentPadding 保证不压字
        // 2.1.11：HUD 标识使用内置雅黑 Bold + 纯黑（浅色主题），标识与正文风格区分
        val hudStyle = MaterialTheme.typography.labelMedium.copy(
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily(Font(R.font.msyh_bold, weight = FontWeight.Bold)),
        )
        val hudColor = if (theme.isDark) Color(theme.textPrimary) else Color.Black
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .statusBarsPadding()
                // 2.3：沉浸态顶部预留裁切区余量，避免 HUD 贴边被裁
                .padding(
                    start = MaterialTheme.spacing.md,
                    end = MaterialTheme.spacing.md,
                    top = 14.dp,
                    bottom = MaterialTheme.spacing.sm,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "第${state.chapterIndex + 1}章",
                style = hudStyle,
                color = hudColor,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = (batteryPercent?.let { "$it%  " } ?: "") + systemTime,
                style = hudStyle,
                color = hudColor,
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = MaterialTheme.spacing.md, vertical = MaterialTheme.spacing.sm),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "本章 ${(state.inChapterFraction * 100).roundToInt()}% · 全书 ${state.overallProgress.roundToInt()}%",
                style = hudStyle,
                color = hudColor,
            )
        }

        // —— 工具栏（覆盖层） ——
        ReaderTopBar(
            visible = state.toolbarVisible,
            bookTitle = state.bookTitle,
            chapterTitle = state.chapterTitle,
            theme = theme,
            onBack = onBack,
            onToggleBookmarkSheet = { showBookmarkSheet = true },
        )
        Box(modifier = Modifier.align(Alignment.BottomCenter)) {
            ReaderBottomBar(
                visible = state.toolbarVisible,
                progressText = "本章 ${(state.inChapterFraction * 100).toInt()}% · 全书 " +
                    "${"%.1f".format(state.overallProgress)}%",
                theme = theme,
                hasPrevious = state.hasPrevious,
                hasNext = state.hasNext,
                isPrefetchingNext = state.isPrefetchingNext,
                savingProgressHint = state.savingProgressHint,
                onPrevChapter = viewModel::goToPreviousChapter,
                onNextChapter = viewModel::goToNextChapter,
                onOpenCatalog = { onOpenCatalog(state.bookId) },
                onOpenSearch = { showSearchSheet = true },
                onOpenSettings = { showSettingsSheet = true },
            )

        // —— 书内全文搜索（契约 v1.2）——
        SearchSheet(
            visible = showSearchSheet,
            searching = searchResultsLoading,
            results = searchResults,
            onDismiss = {
                showSearchSheet = false
                viewModel.clearSearch()
            },
            onSearch = viewModel::searchInBook,
            onHitSelected = { hit ->
                showSearchSheet = false
                viewModel.onSearchHitSelected(hit)
            },
        )
        }

        // —— 提示 ——
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding(),
        )
    }

    // —— 系统亮度（CUSTOM 时接管 window.screenBrightness） ——
    DisposableEffect(activity, state.settings.brightnessMode, state.settings.brightness) {
        val window = activity?.window
        if (window != null && state.settings.brightnessMode == BrightnessMode.CUSTOM) {
            val attrs = window.attributes
            attrs.screenBrightness = state.settings.brightness.toFloat().coerceIn(0.01f, 1f)
            window.attributes = attrs
        }
        onDispose {
            if (window != null) {
                val attrs = window.attributes
                attrs.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                window.attributes = attrs
            }
        }
    }

    // —— 屏幕常亮 ——
    DisposableEffect(activity, state.settings.keepScreenOn) {
        val window = activity?.window
        if (window != null && state.settings.keepScreenOn) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // —— 沉浸全屏：工具栏隐藏时收起系统栏；展开时系统栏图标明暗跟随「阅读主题」（2.4.2） ——
    val view = LocalView.current
    // 离开阅读器时恢复 App 主题口径的状态栏图标（阅读器内可能是米色纸面 + 深色图标）
    val appUiDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    DisposableEffect(activity, view, state.toolbarVisible, theme.isDark) {
        val window = activity?.window
        val controller = if (window != null) {
            WindowCompat.getInsetsController(window, view)
        } else {
            null
        }
        controller?.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (controller != null) {
            if (state.toolbarVisible) {
                controller.isAppearanceLightStatusBars = !theme.isDark
                controller.isAppearanceLightNavigationBars = !theme.isDark
                controller.show(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.hide(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose { }
    }

    // —— 退出恢复安全区（07 §6.2 新增）：离开阅读器（含返回/切页/Activity 重建）时强制 show(systemBars)，防卡沉浸 ——
    // 独立于上方 toolbarVisible 驱动的 effect，避免显隐切换时 show→hide 闪烁。
    DisposableEffect(activity, view, appUiDark) {
        onDispose {
            activity?.window?.let { window ->
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !appUiDark
                controller.isAppearanceLightNavigationBars = !appUiDark
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // —— ON_STOP 强制保存进度（契约 02 §8.6：Screen 必须调用） ——
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                viewModel.forceSaveProgress()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // —— 快捷设置面板 ——
    ReaderSettingsSheet(
        visible = showSettingsSheet,
        settings = state.settings,
        onDismiss = { showSettingsSheet = false },
        onSettingsChange = { transform -> viewModel.updateSettings(transform) },
        onOpenFullSettings = {
            showSettingsSheet = false
            onOpenReaderSettings()
        },
    )

    // —— 简版书签面板（主 Agent 裁定 2） ——
    BookmarkSheet(
        visible = showBookmarkSheet,
        bookmarks = bookmarks,
        chapterTitle = state.chapterTitle,
        currentChapterIndex = state.chapterIndex,
        onDismiss = { showBookmarkSheet = false },
        onAddBookmark = { viewModel.addBookmark(selectedText = null) },
        onRemoveBookmark = { id -> viewModel.removeBookmark(id) },
        onJumpToBookmark = { bookmark ->
            showBookmarkSheet = false
            if (bookmark.chapterIndex != state.chapterIndex) {
                viewModel.jumpToChapter(bookmark.chapterIndex)
            }
        },
    )
}

private fun Context.findActivity(): Activity? {
    var ctx: Context = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

/** 系统时间 HH:mm（右下角状态指示，30s 刷新） */
private fun formatSystemTime(): String =
    java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date())

/** 电池电量百分比（0..100）；取不到返回 null */
private fun readBatteryPercent(context: Context): Int? =
    (context.getSystemService(Context.BATTERY_SERVICE) as? android.os.BatteryManager)
        ?.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY)
        ?.takeIf { it in 0..100 }
