package com.mvxxcb.reader.ui.components

// Editorial Literary Archive —— 共享视觉组件（2.3 / 全面视觉重构）
//
// 设计纪律：
//  - 用细分隔线组织内容，而不是不断堆叠圆角卡片；
//  - 按钮为矩形微圆角（8dp），不做胶囊；
//  - 眉题（eyebrow）用短横线 + 宽字距小标签，形成杂志栏目感；
//  - 所有触控目标 ≥ 48dp。

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mvxxcb.reader.ui.theme.spacing

/** 细分隔线（出版物规则线；strong = 稍重，用于区块分隔） */
@Composable
fun Hairline(
    modifier: Modifier = Modifier,
    strong: Boolean = false,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(
                if (strong) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outlineVariant,
            ),
    )
}

/** 眉题：短横线 + 宽字距小标签（"栏目名"语言） */
@Composable
fun EyebrowLabel(
    text: String,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(width = 14.dp, height = 1.dp)
                .background(tint),
        )
        Spacer(Modifier.width(MaterialTheme.spacing.sm))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = tint,
        )
    }
}

/** 纸面容器：1dp 细边框 + 12dp 圆角 + 无阴影（克制、非卡片墙） */
@Composable
fun ArchiveSurface(
    modifier: Modifier = Modifier,
    container: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .background(container)
            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), MaterialTheme.shapes.large),
    ) {
        content()
    }
}

/** 主操作按钮：赭棕实底、8dp 微圆角、无胶囊 */
@Composable
fun ArchivePrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.defaultMinSize(minHeight = 48.dp),
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

/** 次操作按钮：细边框矩形（非胶囊） */
@Composable
fun ArchiveOutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.defaultMinSize(minHeight = 48.dp),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

/** 文字操作（赭棕 ink，无背景） */
@Composable
fun ArchiveTextAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.defaultMinSize(minHeight = 48.dp),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** 文本筛选标签（下划线指示的编辑式 tab，替代胶囊 chip） */
@Composable
fun ArchiveTextTab(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = MaterialTheme.spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            color = if (selected) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
        Spacer(Modifier.height(MaterialTheme.spacing.xs))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent),
        )
    }
}

/** 字排封面标题：仅当破折号后的内容出现作者名时，判定为站点后缀并裁掉（显示层启发式，不改数据） */
private fun typographicTitle(title: String, author: String?): String {
    val t = title.trim()
    val dash = t.indexOf('-')
    if (dash > 2 && !author.isNullOrBlank() && t.substring(dash).contains(author)) {
        return t.substring(0, dash).trim()
    }
    return t
}

/**
 * 字排封面（无远端封面时的统一替代）：书名为主、作者为脚注、细线为版记。
 * 不伪造图片、不用首字代替书名；同一套规则用于书架与详情，保证跨页一致。
 */
@Composable
fun TypographicCover(
    title: String,
    author: String?,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant)
            .padding(if (compact) 5.dp else 10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(width = if (compact) 12.dp else 18.dp, height = 1.dp)
                .background(MaterialTheme.colorScheme.outline),
        )
        Spacer(Modifier.height(if (compact) 4.dp else 8.dp))
        Text(
            text = typographicTitle(title, author).ifBlank { "未命名" },
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = FontFamily.Serif,
                fontSize = if (compact) 9.sp else 15.sp,
                lineHeight = if (compact) 11.sp else 19.sp,
                letterSpacing = 0.sp,
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = if (compact) 3 else 5,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = author?.takeIf { it.isNotBlank() } ?: "佚名",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = if (compact) 7.5.sp else 10.sp,
                letterSpacing = 0.5.sp,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
