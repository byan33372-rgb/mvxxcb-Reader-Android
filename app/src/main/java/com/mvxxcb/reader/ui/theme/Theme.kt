package com.mvxxcb.reader.ui.theme

// WP-U（04 §4）：应用主题。明暗三态（SYSTEM/LIGHT/DARK）+ Android 12+ 动态取色，
// 由 SettingsScreen 经 AppSettingsViewModel 接 AppPreferences 后传入。
// MainActivity 集成调用形态（04 §1 占位注释约定）：
//   setContent { AppTheme(themeMode = …, dynamicColor = …) { AppNavHost(container) } }
// 2.1 视觉升级（M1）：新增 ExtendedColors（成功/警告语义色，随明暗主题切换；
// 动态取色时回退到静态语义色，保证状态色语义稳定）。

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.mvxxcb.reader.domain.model.ThemeMode
import com.mvxxcb.reader.domain.model.ThemePalette

/** 应用明暗判定（WP-INS：MainActivity 系统栏外观同步与 AppTheme 共用同口径，避免逻辑分叉） */
@Composable
fun rememberAppDarkTheme(themeMode: ThemeMode): Boolean = when (themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

/**
 * M3 ColorScheme 未覆盖的语义状态色（成功/警告），M1 token 化补充。
 * 对比度与 error 同基线：状态文字 ≥ 4.5:1（浅色 success/警告色在 surface 上，深色反之）。
 */
@Immutable
data class ExtendedColors(
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val onWarning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
)

val LightExtendedColors = ExtendedColors(
    success = SuccessGreen40,
    onSuccess = Color.White,
    successContainer = SuccessGreen90,
    onSuccessContainer = SuccessGreen10,
    warning = AmberTertiary40,
    onWarning = Color.White,
    warningContainer = AmberTertiary90,
    onWarningContainer = Color(0xFF261A00),
)

val DarkExtendedColors = ExtendedColors(
    success = SuccessGreen80,
    onSuccess = Color(0xFF00391D),
    successContainer = Color(0xFF005328),
    onSuccessContainer = SuccessGreen90,
    warning = AmberTertiary80,
    onWarning = Color(0xFF412D00),
    warningContainer = Color(0xFF5E4300),
    onWarningContainer = AmberTertiary90,
)

val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }

/** 便捷访问：MaterialTheme.extendedColors.success（AppTheme 提供的 LocalExtendedColors 支撑） */
val MaterialTheme.extendedColors: ExtendedColors
    @Composable get() = LocalExtendedColors.current

@Composable
fun AppTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    // 2.4.1：外壳多配色（纸白/水墨/藏青），品牌色谱不再是唯一真源；
    // 阅读器五主题由 ReaderSettings 独立控制，与本参数无关。
    palette: ThemePalette = ThemePalette.BRAND,
    // 动态取色仅保留参数兼容（不覆盖配色，避免系统蓝紫渗入）。
    @Suppress("UNUSED_PARAMETER") dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val darkTheme = rememberAppDarkTheme(themeMode)
    val colorScheme = when (palette) {
        ThemePalette.INK -> if (darkTheme) InkDarkColorScheme else InkLightColorScheme
        ThemePalette.NAVY -> if (darkTheme) NavyDarkColorScheme else NavyLightColorScheme
        ThemePalette.BRAND -> if (darkTheme) DarkAppColorScheme else LightAppColorScheme
    }
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors
    CompositionLocalProvider(
        LocalSpacing provides Spacing(),
        LocalExtendedColors provides extendedColors,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}

// ---------------------------------------------------------------- //
// 2.4.1：多配色方案 —— INK（水墨·宣纸灰墨）/ NAVY（藏青·冷纸深蓝）  //
// 与 BRAND 同构：明暗各自成对、低饱和、深色非纯黑；语义色沿用扩展色  //
// ---------------------------------------------------------------- //

/* —— 水墨 INK：淡墨宣纸灰，主色为砚青，弱化暖色 —— */
val InkLightColorScheme = lightColorScheme(
    primary = Color(0xFF474F46),
    onPrimary = Color(0xFFF7F5EF),
    primaryContainer = Color(0xFFDBDED5),
    onPrimaryContainer = Color(0xFF272D25),
    secondary = Color(0xFF6B7268),
    onSecondary = Color(0xFFF6F4EE),
    secondaryContainer = Color(0xFFE0E4DA),
    onSecondaryContainer = Color(0xFF2A3027),
    tertiary = Color(0xFF57564C),
    onTertiary = Color(0xFFF5F3ED),
    tertiaryContainer = Color(0xFFDFDED6),
    onTertiaryContainer = Color(0xFF2C2C25),
    error = ErrorRed40,
    onError = Color(0xFFFDF9F0),
    errorContainer = ErrorRed90,
    onErrorContainer = Color(0xFF4A241E),
    background = Color(0xFFF3F1EB),
    onBackground = Color(0xFF2B2A26),
    surface = Color(0xFFFAF8F3),
    onSurface = Color(0xFF2B2A26),
    surfaceVariant = Color(0xFFE7E4DB),
    onSurfaceVariant = Color(0xFF6E6A5F),
    outline = Color(0xFFC9C5B7),
    outlineVariant = Color(0xFFDCD8CB),
    surfaceDim = Color(0xFFEAE7DF),
    surfaceBright = Color(0xFFFAF8F3),
    surfaceContainerLowest = Color(0xFFFDFCF8),
    surfaceContainerLow = Color(0xFFFAF8F3),
    surfaceContainer = Color(0xFFF5F3EC),
    surfaceContainerHigh = Color(0xFFF0ECE2),
    surfaceContainerHighest = Color(0xFFE7E4DB),
    inverseSurface = Color(0xFF262722),
    inverseOnSurface = Color(0xFFF3F1EB),
    inversePrimary = Color(0xFF9FA896),
)

val InkDarkColorScheme = darkColorScheme(
    primary = Color(0xFF9FA896),
    onPrimary = Color(0xFF232620),
    primaryContainer = Color(0xFF3A3E36),
    onPrimaryContainer = Color(0xFFD4DCC9),
    secondary = Color(0xFFACB4A6),
    onSecondary = Color(0xFF232620),
    secondaryContainer = Color(0xFF343830),
    onSecondaryContainer = Color(0xFFD6DCD0),
    tertiary = Color(0xFFB6B4A6),
    onTertiary = Color(0xFF23241F),
    tertiaryContainer = Color(0xFF3A3B33),
    onTertiaryContainer = Color(0xFFDDDCCF),
    error = ErrorRed80,
    onError = Color(0xFF2A1310),
    errorContainer = Color(0xFF4A241E),
    onErrorContainer = Color(0xFFF5DCD4),
    background = Color(0xFF1C1D19),
    onBackground = Color(0xFFE8E5DA),
    surface = Color(0xFF232420),
    onSurface = Color(0xFFE8E5DA),
    surfaceVariant = Color(0xFF2C2D27),
    onSurfaceVariant = Color(0xFFA7A296),
    outline = Color(0xFF4A4B41),
    outlineVariant = Color(0xFF38392F),
    surfaceDim = Color(0xFF141511),
    surfaceBright = Color(0xFF2C2D27),
    surfaceContainerLowest = Color(0xFF141511),
    surfaceContainerLow = Color(0xFF232420),
    surfaceContainer = Color(0xFF232420),
    surfaceContainerHigh = Color(0xFF2C2D27),
    surfaceContainerHighest = Color(0xFF33342C),
    inverseSurface = Color(0xFFF3F1EB),
    inverseOnSurface = Color(0xFF262722),
    inversePrimary = Color(0xFF565E53),
)

/* —— 藏青 NAVY：冷纸藏蓝，低饱和蓝不作霓虹 —— */
val NavyLightColorScheme = lightColorScheme(
    primary = Color(0xFF2E4B7E),
    onPrimary = Color(0xFFF4F7FC),
    primaryContainer = Color(0xFFD8E0EF),
    onPrimaryContainer = Color(0xFF1E3354),
    secondary = Color(0xFF4E647E),
    onSecondary = Color(0xFFF2F6FA),
    secondaryContainer = Color(0xFFDCE5EE),
    onSecondaryContainer = Color(0xFF25384A),
    tertiary = Color(0xFF41536B),
    onTertiary = Color(0xFFF2F6FA),
    tertiaryContainer = Color(0xFFDAE2EA),
    onTertiaryContainer = Color(0xFF263343),
    error = ErrorRed40,
    onError = Color(0xFFFDF9F0),
    errorContainer = ErrorRed90,
    onErrorContainer = Color(0xFF4A241E),
    background = Color(0xFFF1F3F6),
    onBackground = Color(0xFF212B3C),
    surface = Color(0xFFFAFBFD),
    onSurface = Color(0xFF212B3C),
    surfaceVariant = Color(0xFFE4E8EE),
    onSurfaceVariant = Color(0xFF5D6878),
    outline = Color(0xFFC2CCD8),
    outlineVariant = Color(0xFFD6DEE8),
    surfaceDim = Color(0xFFE9ECF1),
    surfaceBright = Color(0xFFFAFBFD),
    surfaceContainerLowest = Color(0xFFFDFEFF),
    surfaceContainerLow = Color(0xFFFAFBFD),
    surfaceContainer = Color(0xFFF6F8FA),
    surfaceContainerHigh = Color(0xFFF1F4F8),
    surfaceContainerHighest = Color(0xFFE4E8EE),
    inverseSurface = Color(0xFF1A2331),
    inverseOnSurface = Color(0xFFE7ECF4),
    inversePrimary = Color(0xFF8FA6CE),
)

val NavyDarkColorScheme = darkColorScheme(
    primary = Color(0xFF8FA6CE),
    onPrimary = Color(0xFF142640),
    primaryContainer = Color(0xFF2B3D5C),
    onPrimaryContainer = Color(0xFFD9E2F2),
    secondary = Color(0xFF9DB2C4),
    onSecondary = Color(0xFF17293A),
    secondaryContainer = Color(0xFF2F3E50),
    onSecondaryContainer = Color(0xFFE0E9F2),
    tertiary = Color(0xFFA8B6C8),
    onTertiary = Color(0xFF1B2837),
    tertiaryContainer = Color(0xFF34455A),
    onTertiaryContainer = Color(0xFFE1E9F2),
    error = ErrorRed80,
    onError = Color(0xFF2A1310),
    errorContainer = Color(0xFF4A241E),
    onErrorContainer = Color(0xFFF5DCD4),
    background = Color(0xFF131A26),
    onBackground = Color(0xFFE7ECF4),
    surface = Color(0xFF1A2331),
    onSurface = Color(0xFFE7ECF4),
    surfaceVariant = Color(0xFF242E3D),
    onSurfaceVariant = Color(0xFFA6B2C4),
    outline = Color(0xFF3C4A5E),
    outlineVariant = Color(0xFF2B3647),
    surfaceDim = Color(0xFF0E141D),
    surfaceBright = Color(0xFF2A3545),
    surfaceContainerLowest = Color(0xFF0E141D),
    surfaceContainerLow = Color(0xFF1A2331),
    surfaceContainer = Color(0xFF1A2331),
    surfaceContainerHigh = Color(0xFF242E3D),
    surfaceContainerHighest = Color(0xFF2A3545),
    inverseSurface = Color(0xFFE7ECF4),
    inverseOnSurface = Color(0xFF1A2331),
    inversePrimary = Color(0xFF2E4B7E),
)