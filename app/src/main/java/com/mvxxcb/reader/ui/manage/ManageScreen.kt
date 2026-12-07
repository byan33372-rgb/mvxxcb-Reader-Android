package com.mvxxcb.reader.ui.manage

// 2.4 外壳：管理页（工具箱 hub）。只做入口与分组，全部指向既有功能页面；
// 不做任何新业务（无批量操作/存储统计等），版本信息来自系统包信息。

import android.content.pm.PackageManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Rule
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.mvxxcb.reader.di.AppContainer
import com.mvxxcb.reader.ui.components.MenuGroup
import com.mvxxcb.reader.ui.components.MenuRow
import com.mvxxcb.reader.ui.components.PageHeader
import com.mvxxcb.reader.ui.components.WindowAdaptiveLayout
import com.mvxxcb.reader.ui.theme.spacing

@Composable
fun ManageScreen(
    container: AppContainer,
    onOpenCrawlCenter: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val versionName = rememberVersionName(context)

    WindowAdaptiveLayout(modifier = modifier) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = MaterialTheme.spacing.screenH, vertical = MaterialTheme.spacing.screenV),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.md),
        ) {
            PageHeader(
                kicker = "工具箱",
                title = "管理",
            )
            MenuGroup(header = "书籍与数据") {
                MenuRow(
                    icon = Icons.Outlined.CloudDownload,
                    title = "采集中心",
                    subtitle = "整本下载任务：进度 / 暂停 / 重试 / TXT 导出",
                    onClick = onOpenCrawlCenter,
                )
            }
            MenuGroup(header = "来源规则") {
                MenuRow(
                    icon = Icons.Outlined.Rule,
                    title = "站点规则管理",
                    subtitle = "站点解析规则：新建 / 编辑 / 导入导出",
                    onClick = onOpenRules,
                )
            }
            MenuGroup(header = "故障诊断") {
                MenuRow(
                    icon = Icons.Outlined.BugReport,
                    title = "诊断与反馈",
                    subtitle = "一键生成诊断文件（设备/数据库/任务/日志）",
                    onClick = onOpenDiagnostics,
                )
            }
            Text(
                text = "简阅 v$versionName",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun rememberVersionName(context: android.content.Context): String =
    androidx.compose.runtime.remember(context) {
        runCatching {
            context.packageManager
                .getPackageInfo(context.packageName, 0)
                .versionName
        }.getOrNull() ?: "2.4.0"
    }