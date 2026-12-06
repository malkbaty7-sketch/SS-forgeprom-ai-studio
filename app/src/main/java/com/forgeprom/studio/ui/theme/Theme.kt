package com.forgeprom.studio.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.forgeprom.studio.core.settings.ThemeMode

/** ألوان الحالة (نجاح/تحذير) تتبع سطوع الثيم الفعلي لا إعداد النظام. */
object ForgepromStatus {
    @Composable
    @ReadOnlyComposable
    fun success(): Color = if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) SuccessLight else SuccessDark

    @Composable
    @ReadOnlyComposable
    fun successContainer(): Color =
        if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) SuccessContainerLight else SuccessContainerDark

    @Composable
    @ReadOnlyComposable
    fun warning(): Color = if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) WarningLight else WarningDark

    @Composable
    @ReadOnlyComposable
    fun warningContainer(): Color =
        if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) WarningContainerLight else WarningContainerDark
}

/**
 * غلاف ثيم Forgeprom — يفوّض إلى [LiquidGlassTheme] لتمكين ألوان الزجاج السائل
 * والتدرج الشبكي وحالة المظهر في جميع الشاشات مع الحفاظ على توافق Material 3.
 */
@Composable
fun ForgepromTheme(
    themeMode: ThemeMode,
    glassStyle: GlassStyle = GlassStyle.LIQUID_GLASS,
    reduceTransparency: Boolean = false,
    onThemeModeChange: ((ThemeMode) -> Unit)? = null,
    content: @Composable () -> Unit
) {
    LiquidGlassTheme(
        themeMode = themeMode,
        glassStyle = glassStyle,
        reduceTransparency = reduceTransparency,
        onThemeModeChange = onThemeModeChange,
        content = content
    )
}
