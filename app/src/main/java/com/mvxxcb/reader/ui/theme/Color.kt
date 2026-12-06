package com.mvxxcb.reader.ui.theme

// Editorial Literary Archive —— 颜色令牌（2.3 / 全面视觉重构）
//
// 视觉语言：现代文学杂志 × 私人藏书室 × 纸张质感 × 东方留白。
// 色板：纸白 / 旧纸 / 墨黑 / 苔绿 / 赭棕。
// 浅色 = 温纸底 + 墨字 + 赭棕强调；深色 = 深墨底 + 低亮度辅助色（非简单反转）。
// 对比度：正文 onBackground ≥ 4.5:1；辅助 ≥ 4.5:1（小字）；强调色仅用于大字号/色块/分隔装饰。

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// —— 原始色 ——
val PaperWhite = Color(0xFFF4F0E7)   // 纸白
val PaperHigh = Color(0xFFFBF8F1)    // 高光纸（浮起面）
val OldPaper = Color(0xFFE6DFD1)     // 旧纸（内凹面/衬底）
val InkBlack = Color(0xFF24241F)     // 墨黑
val InkSecondary = Color(0xFF5C574B) // 次级墨（纸白底 6.2:1）
val InkMuted = Color(0xFF6E675A)     // 三级墨（纸白底 4.9:1）
val MossGreen = Color(0xFF78816A)    // 苔绿
val MossInk = Color(0xFF5A6350)      // 苔绿文字安全色
val OchreBrown = Color(0xFFA66F55)   // 赭棕（强调）
val OchreDeep = Color(0xFF8A5A43)    // 赭棕文字安全色
val Hairline = Color(0xFFD9D2C2)     // 细分隔线
val HairlineStrong = Color(0xFFC9C2B2)

// 深墨（深色主题）
val DeepInk = Color(0xFF1A1912)
val DeepInkRaised = Color(0xFF22211A)
val DeepInkInset = Color(0xFF2C2A22)
val DimPaper = Color(0xFFE9E2D2)     // 深底上的"纸白"（不是纯白）
val DimInkSecondary = Color(0xFFB7AE9C)
val DimInkMuted = Color(0xFF9A9280)
val DimMoss = Color(0xFF8F9A7C)
val DimOchre = Color(0xFFC08F6C)
val DarkHairline = Color(0xFF4A4638)
val DarkHairlineSoft = Color(0xFF3A372E)

// —— 历史色名保留（Theme.kt 引用）：值映射到 Editorial 语义 ——
val BluePrimary10 = Color(0xFF4A3128)
val BluePrimary20 = Color(0xFF63402F)
val BluePrimary30 = Color(0xFF73503B)
val BluePrimary40 = OchreBrown
val BluePrimary80 = DimOchre
val BluePrimary90 = Color(0xFFF0DCCB)

val BlueGrey30 = InkMuted
val BlueGrey80 = DimInkSecondary
val BlueGrey90 = OldPaper

val TealSecondary40 = MossInk
val TealSecondary80 = DimMoss
val TealSecondary90 = Color(0xFFDFE3D6)

val AmberTertiary40 = Color(0xFF8C6D2F)
val AmberTertiary80 = Color(0xFFC7A96B)
val AmberTertiary90 = Color(0xFFEFE3C9)

val SuccessGreen10 = Color(0xFF2E3B27)
val SuccessGreen40 = Color(0xFF5F7A52)
val SuccessGreen80 = Color(0xFF8FA57E)
val SuccessGreen90 = Color(0xFFDFE8D8)

val ErrorRed40 = Color(0xFFA5483B)
val ErrorRed80 = Color(0xFFC97B6B)
val ErrorRed90 = Color(0xFFF0DAD3)
val ErrorRed100 = Color(0xFFFDF9F0)

val NeutralGrey10 = InkBlack
val NeutralGrey90 = Color(0xFFE6DFD1)
val NeutralGrey95 = PaperWhite

val LightAppColorScheme = lightColorScheme(
    primary = OchreBrown,
    onPrimary = Color(0xFFFDF9F0),
    primaryContainer = Color(0xFFEBD9CC),
    onPrimaryContainer = Color(0xFF4A3128),
    secondary = MossGreen,
    onSecondary = Color(0xFFF6F2E7),
    secondaryContainer = Color(0xFFDFE3D6),
    onSecondaryContainer = Color(0xFF2F3427),
    tertiary = OchreDeep,
    onTertiary = Color(0xFFFBF7EF),
    tertiaryContainer = Color(0xFFEBD9CC),
    onTertiaryContainer = Color(0xFF4A3128),
    error = ErrorRed40,
    onError = Color(0xFFFDF9F0),
    errorContainer = ErrorRed90,
    onErrorContainer = Color(0xFF4A241E),
    background = PaperWhite,
    onBackground = InkBlack,
    surface = PaperHigh,
    onSurface = InkBlack,
    surfaceVariant = OldPaper,
    onSurfaceVariant = InkMuted,
    outline = HairlineStrong,
    outlineVariant = Hairline,
    surfaceDim = Color(0xFFEAE4D6),
    surfaceBright = PaperHigh,
    surfaceContainerLowest = Color(0xFFFFFDF8),
    surfaceContainerLow = PaperHigh,
    surfaceContainer = Color(0xFFF7F3EA),
    surfaceContainerHigh = Color(0xFFF0EADC),
    surfaceContainerHighest = OldPaper,
    inverseSurface = Color(0xFF2A2921),
    inverseOnSurface = PaperWhite,
    inversePrimary = DimOchre,
)

val DarkAppColorScheme = darkColorScheme(
    primary = DimOchre,
    onPrimary = DeepInk,
    primaryContainer = Color(0xFF4A3128),
    onPrimaryContainer = Color(0xFFF0DCCB),
    secondary = DimMoss,
    onSecondary = DeepInk,
    secondaryContainer = Color(0xFF31362A),
    onSecondaryContainer = Color(0xFFDCE3D3),
    tertiary = Color(0xFFB49A6F),
    onTertiary = DeepInk,
    tertiaryContainer = Color(0xFF3E3325),
    onTertiaryContainer = Color(0xFFEFE4D2),
    error = ErrorRed80,
    onError = Color(0xFF2A1310),
    errorContainer = Color(0xFF4A241E),
    onErrorContainer = Color(0xFFF5DCD4),
    background = DeepInk,
    onBackground = DimPaper,
    surface = DeepInkRaised,
    onSurface = DimPaper,
    surfaceVariant = DeepInkInset,
    onSurfaceVariant = DimInkMuted,
    outline = DarkHairline,
    outlineVariant = DarkHairlineSoft,
    surfaceDim = Color(0xFF131208),
    surfaceBright = Color(0xFF2C2A22),
    surfaceContainerLowest = Color(0xFF131208),
    surfaceContainerLow = DeepInkRaised,
    surfaceContainer = DeepInkRaised,
    surfaceContainerHigh = DeepInkInset,
    surfaceContainerHighest = Color(0xFF363328),
    inverseSurface = PaperWhite,
    inverseOnSurface = InkBlack,
    inversePrimary = OchreDeep,
)