package com.mvxxcb.reader.ui.components

// Modern Editorial Chrome —— 第二阶段「外壳」设计系统（2.4）
//
// 设计定位：现代数字出版物式软件。分层与规则：
//  - 页面分两类壳：顶级 Tab 页用 PageHeader（品牌眉题+大标题），子页用 PageBar（返回+标题+动作）；
//  - 列表条目统一 MenuRow（图标/标题/说明/尾标），分组用 SectionHeader（眉题语言）；
//  - 状态统一 StatusStripe（成功/进行/警告/错误共享一套语汇），小徽记用 TagBadge（矩形微角，非胶囊）；
//  - 图标清一色 Outlined（导航选中态除外），触达 ≥ 48dp；
//  - 少用分隔线：靠间距与层级组织，仅分组边界用一支细线；
//  - 阅读器（ReaderScreen/ReaderToolbar/ReaderSettingsSheet 等）不接入本套件，保持原样。

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mvxxcb.reader.ui.theme.extendedColors
import com.mvxxcb.reader.ui.theme.spacing

/* ------------------------------------------------------------------ */
/* 页眉                                                                 */
/* ------------------------------------------------------------------ */

/** 顶级 Tab 页眉：品牌眉题 + 衬线大标题 + 右槽动作（书架/发现/管理/我的） */
@Composable
fun PageHeader(
    kicker: String,
    title: String,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = MaterialTheme.spacing.md),
        verticalAlignment = Alignment.Top,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = kicker,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(MaterialTheme.spacing.xs))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        Row(
            modifier = Modifier.padding(top = MaterialTheme.spacing.sm),
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.xs),
            content = actions,
        )
    }
}

/** 子页返回栏：返回 + 衬线标题 + 右槽动作（替代 M3 TopAppBar 的外壳版本） */
@Composable
fun PageBar(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = MaterialTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "返回",
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
            Spacer(Modifier.width(MaterialTheme.spacing.xs))
        } else {
            Spacer(Modifier.width(MaterialTheme.spacing.md))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.xs),
            content = actions,
        )
        Spacer(Modifier.width(MaterialTheme.spacing.xs))
    }
}

/* ------------------------------------------------------------------ */
/* 分组与条目                                                           */
/* ------------------------------------------------------------------ */

/** 分组眉题：细线 + 宽字距小标签（栏目语言；全应用统一入口分组） */
@Composable
fun SectionHeader(
    text: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 32.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(width = 12.dp, height = 2.dp)
                .background(MaterialTheme.colorScheme.primary),
        )
        Spacer(Modifier.width(MaterialTheme.spacing.sm))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** 入口条目：图标（Outlined 22dp）/ 标题 / 说明 / 尾标或右箭头 */
@Composable
fun MenuRow(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: String? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clickable(onClick = onClick)
            .padding(vertical = MaterialTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(MaterialTheme.spacing.md))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(MaterialTheme.spacing.sm))
        }
        Text(
            text = "›",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** 分组容器：眉题 + 内容 + 底部一支细线（全屏页统一结构；不叠卡片） */
@Composable
fun MenuGroup(
    header: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        header?.let {
            SectionHeader(text = it)
            Spacer(Modifier.height(MaterialTheme.spacing.xs))
        }
        content()
        Spacer(Modifier.height(MaterialTheme.spacing.sm))
        Hairline()
    }
}

/* ------------------------------------------------------------------ */
/* 状态与徽记                                                           */
/* ------------------------------------------------------------------ */

enum class StripeTone { INFO, WORKING, SUCCESS, WARNING, ERROR }

/** 统一状态条：解析中/成功/失败/警告共用一套结构（替换散落的 Card 提示块） */
@Composable
fun StatusStripe(
    tone: StripeTone,
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    icon: ImageVector? = null,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val container = when (tone) {
        StripeTone.INFO -> MaterialTheme.colorScheme.secondaryContainer
        StripeTone.WORKING -> MaterialTheme.colorScheme.primaryContainer
        StripeTone.SUCCESS -> MaterialTheme.extendedColors.successContainer
        StripeTone.WARNING -> MaterialTheme.extendedColors.warningContainer
        StripeTone.ERROR -> MaterialTheme.colorScheme.errorContainer
    }
    val contentColor = when (tone) {
        StripeTone.INFO -> MaterialTheme.colorScheme.onSecondaryContainer
        StripeTone.WORKING -> MaterialTheme.colorScheme.onPrimaryContainer
        StripeTone.SUCCESS -> MaterialTheme.extendedColors.onSuccessContainer
        StripeTone.WARNING -> MaterialTheme.extendedColors.onWarningContainer
        StripeTone.ERROR -> MaterialTheme.colorScheme.onErrorContainer
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(container)
            .padding(horizontal = MaterialTheme.spacing.md, vertical = MaterialTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let {
            Icon(
                imageVector = it,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(MaterialTheme.spacing.sm))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = contentColor,
            )
            if (description != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor,
                )
            }
        }
        if (actionText != null && onAction != null) {
            Spacer(Modifier.width(MaterialTheme.spacing.sm))
            Text(
                text = actionText,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = MaterialTheme.spacing.sm, vertical = 10.dp),
            )
        }
    }
}

/** 徽记：矩形微角小标签（下载态/任务态/规则启用态；非胶囊） */
@Composable
fun TagBadge(
    text: String,
    tone: Color,
    modifier: Modifier = Modifier,
    container: Color? = null,
) {
    val cc = container ?: tone.copy(alpha = 0.12f)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(cc)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = tone,
        )
    }
}