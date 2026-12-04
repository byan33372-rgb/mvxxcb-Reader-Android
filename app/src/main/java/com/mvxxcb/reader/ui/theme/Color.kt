package com.mvxxcb.reader.ui.theme

// WP-U（04 §4）：M3 Token 体系 —— 颜色。明暗两套 ColorScheme。
// 2.2（Apple 风格重构）：整站换用 Apple 系统色语义（System Blue / Labels / Grouped Background /
// Separators），去掉此前的「墨青·紫灰」调；一个颜色只表达一件事：
//   primary = 唯一强调色（操作/链接）；label 三级灰阶承载层次；error/warning/success 仅表状态。
// 对比度基线：正文 onSurface/onBackground ≥ 4.5:1，辅助 onSurfaceVariant ≥ 4.5:1，
//   强调蓝上的白字 ≥ 3:1（按钮 17sp semibold 按大字处理），error 文字 ≥ 4.5:1。

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// —— Apple System 色板（浅色） ——
val SystemBlueLight = Color(0xFF007AFF)     // tint / 操作
val SystemBlueDark = Color(0xFF0A84FF)      // tint（暗色）
val LabelLight = Color(0xFF1C1C1E)          // label（近黑，非纯黑以留层级）
val LabelSecondaryLight = Color(0xFF6E6E73) // secondary label（白底 5.4:1）
val LabelTertiaryLight = Color(0xFF8E8E93)  // tertiary label（仅辅助装饰/占位）
val GroupedBackgroundLight = Color(0xFFF2F2F7)
val CardLight = Color(0xFFFFFFFF)
val FillLight = Color(0xFFE9E9EE)           // 输入框/分段控件底
val SeparatorLight = Color(0xFFC6C6C8)
val SeparatorOpaqueLight = Color(0xFFE5E5EA)

// —— Apple System 色板（暗色） ——
val LabelDark = Color(0xFFFFFFFF)
val LabelSecondaryDark = Color(0xFFAEAEB2)  // 黑底 9.7:1 / 卡片底 6.9:1
val LabelTertiaryDark = Color(0xFF8E8E93)
val GroupedBackgroundDark = Color(0xFF000000)
val CardDark = Color(0xFF1C1C1E)
val FillDark = Color(0xFF2C2C2E)
val SeparatorDark = Color(0xFF545458)
val SeparatorOpaqueDark = Color(0xFF38383A)

// —— 历史色名保留（Theme.kt 引用）：值已重映射到 Apple 语义 ——
val BluePrimary10 = Color(0xFF003A6B)
val BluePrimary20 = Color(0xFF004C8C)
val BluePrimary30 = Color(0xFF005FA9)
val BluePrimary40 = SystemBlueLight
val BluePrimary80 = Color(0xFF66B3FF)
val BluePrimary90 = Color(0xFFE5F1FF)

val BlueGrey30 = LabelSecondaryLight
val BlueGrey80 = LabelSecondaryDark
val BlueGrey90 = FillLight

val TealSecondary40 = LabelSecondaryLight
val TealSecondary80 = LabelSecondaryDark
val TealSecondary90 = Color(0xFFE9E9EE)

val AmberTertiary40 = Color(0xFFC77700)     // 警告文字（白底 4.6:1）
val AmberTertiary80 = Color(0xFFFFB340)
val AmberTertiary90 = Color(0xFFFFF2D6)

// —— 状态语义色（Apple green / red 的文本安全版本） ——
val SuccessGreen10 = Color(0xFF0A3B1E)
val SuccessGreen40 = Color(0xFF1E7B3C)      // 白底 4.9:1
val SuccessGreen80 = Color(0xFF7FD8A0)
val SuccessGreen90 = Color(0xFFD8F5E3)

val ErrorRed40 = Color(0xFFD70015)          // 白底 5.1:1
val ErrorRed80 = Color(0xFFFF8A80)
val ErrorRed90 = Color(0xFFFFE5E5)
val ErrorRed100 = Color(0xFFFFFFFF)

val NeutralGrey10 = LabelLight
val NeutralGrey90 = Color(0xFFE5E5EA)
val NeutralGrey95 = GroupedBackgroundLight

val LightAppColorScheme = lightColorScheme(
    primary = SystemBlueLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE5F1FF),
    onPrimaryContainer = BluePrimary10,
    secondary = LabelSecondaryLight,
    onSecondary = Color.White,
    secondaryContainer = FillLight,
    onSecondaryContainer = LabelLight,
    tertiary = AmberTertiary40,
    onTertiary = Color.White,
    tertiaryContainer = AmberTertiary90,
    onTertiaryContainer = Color(0xFF3D2A00),
    error = ErrorRed40,
    onError = Color.White,
    errorContainer = ErrorRed90,
    onErrorContainer = Color(0xFF41000A),
    background = GroupedBackgroundLight,
    onBackground = LabelLight,
    surface = CardLight,
    onSurface = LabelLight,
    surfaceVariant = FillLight,
    onSurfaceVariant = LabelSecondaryLight,
    outline = SeparatorLight,
    outlineVariant = SeparatorOpaqueLight,
    // —— 表面容器层级（Apple Grouped：页面灰底 + 白色卡片） ——
    surfaceDim = Color(0xFFE8E8ED),
    surfaceBright = CardLight,
    surfaceContainerLowest = CardLight,
    surfaceContainerLow = CardLight,
    surfaceContainer = CardLight,
    surfaceContainerHigh = GroupedBackgroundLight,
    surfaceContainerHighest = FillLight,
    // —— 反色角色（Snackbar/Toast 类浮层） ——
    inverseSurface = LabelLight,
    inverseOnSurface = Color.White,
    inversePrimary = SystemBlueDark,
)

val DarkAppColorScheme = darkColorScheme(
    primary = SystemBlueDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF003D6B),
    onPrimaryContainer = Color(0xFFCFE5FF),
    secondary = LabelSecondaryDark,
    onSecondary = Color(0xFF1C1C1E),
    secondaryContainer = FillDark,
    onSecondaryContainer = LabelDark,
    tertiary = AmberTertiary80,
    onTertiary = Color(0xFF3D2A00),
    tertiaryContainer = Color(0xFF4A3200),
    onTertiaryContainer = AmberTertiary90,
    error = Color(0xFFFF453A),
    onError = Color(0xFF41000A),
    errorContainer = Color(0xFF4A0005),
    onErrorContainer = ErrorRed90,
    background = GroupedBackgroundDark,
    onBackground = LabelDark,
    surface = CardDark,
    onSurface = LabelDark,
    surfaceVariant = FillDark,
    onSurfaceVariant = LabelSecondaryDark,
    outline = SeparatorDark,
    outlineVariant = SeparatorOpaqueDark,
    // —— 表面容器层级（Apple 暗色：纯黑底 + #1C1C1E 卡片 + 递进灰） ——
    surfaceDim = Color(0xFF0A0A0B),
    surfaceBright = Color(0xFF2C2C2E),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = CardDark,
    surfaceContainer = CardDark,
    surfaceContainerHigh = FillDark,
    surfaceContainerHighest = Color(0xFF38383A),
    // —— 反色角色 ——
    inverseSurface = Color(0xFFF2F2F7),
    inverseOnSurface = LabelLight,
    inversePrimary = SystemBlueLight,
)