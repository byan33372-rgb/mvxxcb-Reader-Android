package com.mvxxcb.reader.ui.theme

// Editorial Literary Archive —— 形状令牌（2.3 / 全面视觉重构）
//
// 克制的圆角：出版物边角而非 App 气泡。卡片/面板 12dp，控件 8dp，细节 6dp；禁止胶囊滥用。

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(3.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp),
)