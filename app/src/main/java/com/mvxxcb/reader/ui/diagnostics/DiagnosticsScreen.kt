package com.mvxxcb.reader.ui.diagnostics

// 2.4 外壳：诊断与反馈页。仅界面层组装既有 DiagnosticsService（generateFeedback）与
// filesDir/feedback 历史文件（不含书籍内容）；不新增收集/上传等任何业务。

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.content.FileProvider
import androidx.compose.ui.unit.dp
import com.mvxxcb.reader.common.result.AppResult
import com.mvxxcb.reader.di.AppContainer
import com.mvxxcb.reader.ui.components.ArchivePrimaryButton
import com.mvxxcb.reader.ui.components.ErrorText
import com.mvxxcb.reader.ui.components.Hairline
import com.mvxxcb.reader.ui.components.MenuGroup
import com.mvxxcb.reader.ui.components.PageBar
import com.mvxxcb.reader.ui.components.StatusStripe
import com.mvxxcb.reader.ui.components.StripeTone
import com.mvxxcb.reader.ui.components.WindowAdaptiveLayout
import com.mvxxcb.reader.ui.theme.spacing
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class FeedbackFileRow(val file: File, val label: String)

@Composable
fun DiagnosticsScreen(
    container: AppContainer,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var generating by remember { mutableStateOf(false) }
    var feedbackError by remember { mutableStateOf<com.mvxxcb.reader.domain.error.ReaderError?>(null) }
    // 历史文件：生成后刷新（同一 remember key 手控刷新计数）
    var refreshTick by remember { mutableStateOf(0) }
    val files = remember(refreshTick) { loadFeedbackFiles(context) }

    WindowAdaptiveLayout(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = { PageBar(title = "诊断与反馈", onBack = onBack) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MaterialTheme.spacing.screenH, vertical = MaterialTheme.spacing.screenV),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.md),
        ) {
            StatusStripe(
                tone = StripeTone.INFO,
                title = "反馈数据不含书籍内容",
                description = "仅包含设备信息、数据库统计、采集任务、运行日志，用于排查问题。",
                icon = Icons.Outlined.BugReport,
            )

            MenuGroup(header = "生成") {
                Spacer(Modifier.height(MaterialTheme.spacing.sm))
                ArchivePrimaryButton(
                    text = if (generating) "正在生成…" else "生成反馈文件",
                    onClick = {
                        feedbackError = null
                        scope.launch {
                            generating = true
                            val result = container.diagnosticsService.generateFeedback()
                            generating = false
                            when (result) {
                                is AppResult.Success -> {
                                    refreshTick++
                                    snackbarHostState.showSnackbar(
                                        "反馈文件已生成：${result.value.name}",
                                    )
                                    shareFeedbackFile(context, result.value)
                                }

                                is AppResult.Failure -> feedbackError = result.error
                            }
                        }
                    },
                    enabled = !generating,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (generating) {
                    Spacer(Modifier.height(MaterialTheme.spacing.sm))
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                feedbackError?.let {
                    Spacer(Modifier.height(MaterialTheme.spacing.sm))
                    ErrorText(error = it)
                }
                Spacer(Modifier.height(MaterialTheme.spacing.sm))
            }

            MenuGroup(header = "历史反馈文件") {
                if (files.isEmpty()) {
                    Spacer(Modifier.height(MaterialTheme.spacing.sm))
                    Text(
                        text = "暂无反馈文件",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(MaterialTheme.spacing.sm))
                } else {
                    files.forEach { row ->
                        FeedbackFileRowItem(row = row, context = context)
                    }
                }
            }
        }
    }
}

@Composable
private fun FeedbackFileRowItem(row: FeedbackFileRow, context: Context) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = MaterialTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Outlined.Description,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(MaterialTheme.spacing.md))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = row.label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${row.file.length() / 1024} KB · ${mtime(row.file)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(MaterialTheme.spacing.sm))
        com.mvxxcb.reader.ui.components.ArchiveTextAction(
            text = "分享",
            onClick = { shareFeedbackFile(context, row.file) },
        )
    }
    Hairline()
}

private fun loadFeedbackFiles(context: Context): List<FeedbackFileRow> =
    runCatching {
        val dir = File(context.filesDir, "feedback")
        dir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".txt") }
            ?.sortedByDescending { it.lastModified() }
            ?.map { file -> FeedbackFileRow(file, file.name.removeSuffix(".txt")) }
            ?: emptyList()
    }.getOrDefault(emptyList())

private fun shareFeedbackFile(context: Context, file: File) {
    runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, "提交反馈数据"))
    }.onFailure {
        if (it is ActivityNotFoundException) {
            // 无分享目标（极简 ROM）：文件已保留在 feedback 目录，可手动提交
        }
    }
}

private fun mtime(file: File): String =
    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(file.lastModified()))