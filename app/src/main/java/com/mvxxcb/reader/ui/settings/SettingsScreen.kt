package com.mvxxcb.reader.ui.settings

// WP-U（04 §4）：我的。应用明暗三态（接 AppPreferences）；阅读设置 / 采集中心 / 规则管理 /
// 诊断反馈入口。真实 UiState。2.4 外壳：PageHeader + 分组条目（无卡片墙）。

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Rule
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mvxxcb.reader.di.AppContainer
import com.mvxxcb.reader.domain.model.ThemeMode
import com.mvxxcb.reader.domain.model.ThemePalette
import com.mvxxcb.reader.presentation.settings.AppSettingsViewModel
import com.mvxxcb.reader.ui.components.Hairline
import com.mvxxcb.reader.ui.components.LoadingState
import com.mvxxcb.reader.ui.components.MenuGroup
import com.mvxxcb.reader.ui.components.MenuRow
import com.mvxxcb.reader.ui.components.PageHeader
import com.mvxxcb.reader.ui.components.WindowAdaptiveLayout
import com.mvxxcb.reader.ui.theme.spacing

@Composable
fun SettingsScreen(
    container: AppContainer,
    onOpenReaderSettings: () -> Unit,
    onOpenRuleManager: () -> Unit,
    onOpenCrawlCenter: () -> Unit = {},
    onOpenDiagnostics: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val viewModel: AppSettingsViewModel = viewModel(factory = AppSettingsViewModel.factory(container))
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    WindowAdaptiveLayout(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        if (state.isLoading) {
            LoadingState(modifier = Modifier.padding(padding))
            return@WindowAdaptiveLayout
        }
        val preferences = state.preferences
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MaterialTheme.spacing.screenH, vertical = MaterialTheme.spacing.screenV),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.md),
        ) {
            PageHeader(
                kicker = "个人设置",
                title = "我的",
            )

            // —— 外观 ——（2.4.1：配色方案 + 明暗三态；动态取色不再覆盖调色板）
            MenuGroup(header = "外观") {
                Spacer(Modifier.height(MaterialTheme.spacing.xs))
                Row(horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.sm)) {
                    ThemePalette.entries.forEach { palette ->
                        com.mvxxcb.reader.ui.components.ArchiveTextTab(
                            text = paletteLabel(palette),
                            selected = preferences.themePalette == palette,
                            onClick = { viewModel.update { it.copy(themePalette = palette) } },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(Modifier.height(MaterialTheme.spacing.sm))
                ThemeMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = MaterialTheme.spacing.touchTarget)
                            .clickable { viewModel.update { it.copy(themeMode = mode) } },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = preferences.themeMode == mode,
                            onClick = { viewModel.update { it.copy(themeMode = mode) } },
                        )
                        Text(
                            text = when (mode) {
                                ThemeMode.SYSTEM -> "跟随系统"
                                ThemeMode.LIGHT -> "浅色"
                                ThemeMode.DARK -> "深色"
                            },
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                if (preferences.themeMode == ThemeMode.SYSTEM) {
                    Text(
                        text = if (androidx.compose.foundation.isSystemInDarkTheme()) {
                            "跟随系统 · 当前已同步为深色"
                        } else {
                            "跟随系统 · 当前已同步为浅色"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
                Text(
                    text = "纸白 / 水墨 / 藏青三套配色 · 明暗随手机系统即时切换",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(MaterialTheme.spacing.sm))
            }

            // —— 阅读 ——
            MenuGroup(header = "阅读") {
                MenuRow(
                    icon = Icons.AutoMirrored.Outlined.MenuBook,
                    title = "阅读设置",
                    subtitle = "字体 / 主题 / 翻页模式 / 亮度",
                    onClick = onOpenReaderSettings,
                )
            }

            // —— 工具 ——
            MenuGroup(header = "工具") {
                MenuRow(
                    icon = Icons.Outlined.CloudDownload,
                    title = "采集中心",
                    subtitle = "整本下载任务：进度 / 暂停 / 重试 / TXT 导出",
                    onClick = onOpenCrawlCenter,
                )
                MenuRow(
                    icon = Icons.Outlined.Rule,
                    title = "站点规则管理",
                    subtitle = "站点解析规则：新建 / 编辑 / 导入导出",
                    onClick = onOpenRuleManager,
                )
                MenuRow(
                    icon = Icons.Outlined.BugReport,
                    title = "诊断与反馈",
                    subtitle = "一键生成诊断文件（设备 / 数据库 / 任务 / 日志）",
                    onClick = onOpenDiagnostics,
                )
            }
        }
    }
}

/** 配色方案显示名（2.4.1） */
private fun paletteLabel(palette: ThemePalette): String = when (palette) {
    ThemePalette.BRAND -> "纸白"
    ThemePalette.INK -> "水墨"
    ThemePalette.NAVY -> "藏青"
}
