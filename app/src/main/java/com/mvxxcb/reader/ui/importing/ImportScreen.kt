package com.mvxxcb.reader.ui.importing

// WP-U（04 §4）：发现·导入。真实 UiState；输入 + 显式粘贴按钮（禁止后台读剪贴板）；
// 系统分享进入（onSharedText）；ImportPhase 进度；结果预览含空字段如实展示；
// 低置信度警示；错误 + 恢复按钮（RETRY / EDIT_RULE / READ_AS_TEMPORARY）；mergedExistingBookId 提示。
// 2.4 外壳：PageHeader + StatusStripe（识别/进度/警示统一语汇）+ 预览分组（字排封面），去掉卡片墙。

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.mvxxcb.reader.di.AppContainer
import com.mvxxcb.reader.domain.model.Confidence
import com.mvxxcb.reader.domain.model.DetailField
import com.mvxxcb.reader.domain.model.ParsedBookDetail
import com.mvxxcb.reader.domain.model.PageKind
import com.mvxxcb.reader.domain.service.ImportPhase
import com.mvxxcb.reader.domain.service.RecoveryAction
import com.mvxxcb.reader.presentation.importing.ImportEvent
import com.mvxxcb.reader.presentation.importing.ImportViewModel
import com.mvxxcb.reader.ui.components.ArchiveOutlineButton
import com.mvxxcb.reader.ui.components.ArchivePrimaryButton
import com.mvxxcb.reader.ui.components.ArchiveTextAction
import com.mvxxcb.reader.ui.components.ErrorBanner
import com.mvxxcb.reader.ui.components.Hairline
import com.mvxxcb.reader.ui.components.InlineLoadingBar
import com.mvxxcb.reader.ui.components.MenuGroup
import com.mvxxcb.reader.ui.components.PageHeader
import com.mvxxcb.reader.ui.components.StatusStripe
import com.mvxxcb.reader.ui.components.StripeTone
import com.mvxxcb.reader.ui.components.TypographicCover
import com.mvxxcb.reader.ui.components.WindowAdaptiveLayout
import com.mvxxcb.reader.ui.theme.spacing
import java.net.URI

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ImportScreen(
    container: AppContainer,
    onOpenRules: (domain: String?) -> Unit,
    onOpenBook: (Long) -> Unit,
    onOpenReader: (bookId: Long, chapterIndex: Int) -> Unit,
    initialSharedText: String? = null,
    modifier: Modifier = Modifier,
) {
    val viewModel: ImportViewModel = viewModel(factory = ImportViewModel.factory(container))
    val state by viewModel.uiState.collectAsState()

    // 系统分享进入（MainActivity 转发 intent 文本）
    LaunchedEffect(initialSharedText) {
        if (!initialSharedText.isNullOrBlank()) viewModel.onSharedText(initialSharedText)
    }

    WindowAdaptiveLayout(modifier = modifier) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MaterialTheme.spacing.screenH, vertical = MaterialTheme.spacing.screenV),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.md),
        ) {
            PageHeader(
                kicker = "书房入口",
                title = "发现",
            )

            // —— 输入区 ——（下划线输入 + 主/次操作分层）
            Text(
                text = "粘贴书籍详情页 / 目录页 / 章节页链接，或导入 TXT",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextField(
                value = state.inputText,
                onValueChange = viewModel::onInputChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("https://…") },
                singleLine = true,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(0.dp),
                colors = androidx.compose.material3.TextFieldDefaults.colors(
                    focusedContainerColor = androidx.compose.ui.graphics.Color.Transparent,
                    unfocusedContainerColor = androidx.compose.ui.graphics.Color.Transparent,
                    focusedIndicatorColor = MaterialTheme.colorScheme.primary,
                    unfocusedIndicatorColor = MaterialTheme.colorScheme.outline,
                    cursorColor = MaterialTheme.colorScheme.primary,
                ),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.sm)) {
                ArchiveOutlineButton(
                    text = "粘贴",
                    onClick = { viewModel.readClipboard() },
                )
                ArchivePrimaryButton(
                    text = if (state.phase == ImportPhase.IDLE) "开始解析" else "重新解析",
                    onClick = { viewModel.submit() },
                    enabled = state.inputText.isNotBlank(),
                )
                if (state.phase != ImportPhase.IDLE && state.phase != ImportPhase.SUCCESS && state.phase != ImportPhase.FAILED) {
                    ArchiveTextAction(
                        text = "取消",
                        onClick = { viewModel.cancel() },
                    )
                }
                if (state.inputText.isNotEmpty()) {
                    ArchiveTextAction(
                        text = "清空",
                        onClick = { viewModel.clearInput() },
                    )
                }
            }

            // 剪贴板建议（显式触发后出现）
            state.clipboardSuggestion?.let { suggestion ->
                StatusStripe(
                    tone = StripeTone.INFO,
                    title = "检测到链接：${suggestion.take(48)}${if (suggestion.length > 48) "…" else ""}",
                    icon = Icons.Outlined.Info,
                    actionText = "使用",
                    onAction = { viewModel.acceptClipboardSuggestion() },
                )
            }

            // —— 进度区 ——（进行中独立语汇）
            when (state.phase) {
                ImportPhase.CLASSIFYING -> InlineLoadingBar(text = "正在识别网址类型…")
                ImportPhase.PARSING_DETAIL -> InlineLoadingBar(text = "正在解析书籍详情…")
                ImportPhase.PARSING_CATALOG -> InlineLoadingBar(text = "正在解析章节目录…")
                ImportPhase.PARSING_CONTENT -> InlineLoadingBar(text = "正在解析正文…")
                ImportPhase.SAVING -> InlineLoadingBar(text = "正在保存…")
                else -> Unit
            }

            // —— 分类结果 ——
            state.classification?.let { classification ->
                MenuGroup(header = "识别结果") {
                    Spacer(Modifier.height(MaterialTheme.spacing.xs))
                    InfoLine(
                        label = "网址类型",
                        value = kindLabel(classification.kind),
                        extra = "置信度：${confidenceLabel(classification.confidence)}",
                    )
                    classification.matchedRuleId?.let { ruleId ->
                        InfoLine(label = "命中规则", value = ruleId)
                    }
                    classification.notes.forEach { note ->
                        InfoLine(label = "备注", value = note)
                    }
                    Spacer(Modifier.height(MaterialTheme.spacing.sm))
                }
            }

            // —— 低置信度警示 ——
            if (state.confidenceWarning) {
                StatusStripe(
                    tone = StripeTone.WARNING,
                    title = "识别结果可信度较低，字段可能不完整",
                    icon = Icons.Outlined.Warning,
                    actionText = "编辑规则",
                    onAction = {
                        val domain = state.classification?.normalizedUrl?.let { hostOf(it) }
                        onOpenRules(domain)
                    },
                )
            }

            // —— 结果预览（含空字段如实展示；禁止伪造） ——
            state.detail?.let { detail ->
                ResultPreview(detail = detail, catalogSize = state.catalogSize)
            }

            // —— mergedExistingBookId 提示 ——
            if (state.mergedExistingBookId != null) {
                StatusStripe(
                    tone = StripeTone.SUCCESS,
                    title = "书架中已有此书（按网址去重合并）",
                    icon = Icons.AutoMirrored.Outlined.MenuBook,
                    actionText = "打开",
                    onAction = { viewModel.openExistingBook() },
                )
            }

            // —— 错误 + 恢复按钮（契约 02 §10） ——
            if (state.error != null && state.phase == ImportPhase.FAILED) {
                ErrorBanner(
                    error = state.error!!,
                    onRetry = if (state.recovery.contains(RecoveryAction.RETRY)) {
                        { viewModel.retry() }
                    } else {
                        null
                    },
                )
                val recovery = state.recovery
                // 2.1（M1）：FlowRow —— 恢复按钮多时换行，不再横向溢出
                FlowRow(horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.sm)) {
                    if (recovery.contains(RecoveryAction.EDIT_RULE)) {
                        ArchiveOutlineButton(
                            text = "编辑规则",
                            onClick = {
                                val domain = state.classification?.normalizedUrl?.let { hostOf(it) }
                                onOpenRules(domain)
                            },
                        )
                    }
                    if (recovery.contains(RecoveryAction.READ_AS_TEMPORARY)) {
                        ArchiveOutlineButton(text = "临时阅读", onClick = { viewModel.readAsTemporary() })
                    }
                    // OPEN_CATALOG_IF_EXISTS：失败结果未携带 bookId，无法定位目录 —— 一期不渲染，
                    // 由「书架已有此书」提示兜底（详见汇报偏差项）。
                }
            }
        }
    }

    // —— 一次性导航事件（契约 02 §8.3：成功跳详情 / 临时阅读跳阅读器） ——
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is ImportEvent.NavigateToBook -> onOpenBook(event.bookId)
                is ImportEvent.NavigateToReader -> onOpenReader(event.bookId, event.chapterIndex)
                is ImportEvent.NavigateToCatalog -> onOpenBook(event.bookId)
            }
        }
    }
}

/** 「标签 + 值」信息行（识别结果/备注；非交互） */
@Composable
private fun InfoLine(label: String, value: String?, extra: String? = null) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(64.dp),
        )
        Text(
            text = value ?: "—",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        extra?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ResultPreview(detail: ParsedBookDetail, catalogSize: Int?) {
    MenuGroup(header = "解析结果预览") {
        Spacer(Modifier.height(MaterialTheme.spacing.xs))
        Row {
            // 字排封面（与书架/详情同一规则）或真实封面
            Box(
                modifier = Modifier
                    .width(84.dp)
                    .aspectRatio(0.72f)
                    .clip(MaterialTheme.shapes.small),
            ) {
                if (detail.coverUrl.isNullOrBlank()) {
                    TypographicCover(
                        title = detail.title ?: "",
                        author = detail.author,
                        compact = true,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    AsyncImage(
                        model = detail.coverUrl,
                        contentDescription = "封面",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            Spacer(Modifier.width(MaterialTheme.spacing.md))
            Column(modifier = Modifier.weight(1f)) {
                PreviewField("书名", detail.title, lowConfidence = detail.fieldConfidence[DetailField.TITLE] == Confidence.LOW)
                PreviewField("作者", detail.author, lowConfidence = detail.fieldConfidence[DetailField.AUTHOR] == Confidence.LOW)
                PreviewField("简介", detail.description, lowConfidence = detail.fieldConfidence[DetailField.DESCRIPTION] == Confidence.LOW)
                Text(
                    text = catalogSize?.let { "目录：${it}章" } ?: "目录：未解析",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(MaterialTheme.spacing.sm))
        Hairline()
    }
}

@Composable
private fun PreviewField(label: String, value: String?, lowConfidence: Boolean) {
    val display = value?.takeIf { it.isNotBlank() } ?: "（未识别）"
    Row {
        Text(
            text = "$label：",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = display,
            style = MaterialTheme.typography.bodySmall,
            color = if (value.isNullOrBlank() || lowConfidence) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

private fun kindLabel(kind: PageKind): String = when (kind) {
    PageKind.BOOK_DETAIL -> "书籍详情页"
    PageKind.CATALOG -> "目录页"
    PageKind.CHAPTER -> "章节页"
    PageKind.UNKNOWN -> "未知页面"
}

private fun confidenceLabel(confidence: Confidence): String = when (confidence) {
    Confidence.HIGH -> "高"
    Confidence.MEDIUM -> "中"
    Confidence.LOW -> "低"
}

/** 从 URL 提取 host（规则编辑预填用；解析失败返回 null） */
internal fun hostOf(url: String): String? = runCatching { URI(url).host }.getOrNull()