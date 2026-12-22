package com.forgeprom.studio.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.forgeprom.studio.core.settings.ThemeMode
import dev.chrisbanes.haze.HazeDefaults
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeSource
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** وضع المظهر في واجهة Liquid Glass. */
enum class AppThemeMode { DARK, LIGHT, AUTO }

/** نمط الأسطح: زجاج سائل مع تمويه خلفي أو أسطح معتمة بسيطة. */
enum class GlassStyle { LIQUID_GLASS, SIMPLE_OPAQUE }

fun AppThemeMode.toThemeMode(): ThemeMode = when (this) {
    AppThemeMode.DARK -> ThemeMode.DARK
    AppThemeMode.LIGHT -> ThemeMode.LIGHT
    AppThemeMode.AUTO -> ThemeMode.SYSTEM
}

fun ThemeMode.toAppThemeMode(): AppThemeMode = when (this) {
    ThemeMode.DARK -> AppThemeMode.DARK
    ThemeMode.LIGHT -> AppThemeMode.LIGHT
    ThemeMode.SYSTEM -> AppThemeMode.AUTO
}

/**
 * لوحة ألوان Liquid Glass الموحّدة — التدرج الشبكي البنفسجي العميق، الكبسولة النشطة
 * باللون الأصفر الليموني، وألوان بطاقات البينتو (زمردي، أزرق، بنفسجي، ذهبي).
 */
@Immutable
data class LiquidGlassPalette(
    val isDark: Boolean,
    val glassStyle: GlassStyle,
    val reduceTransparency: Boolean,
    val bgTop: Color,
    val bgMiddle: Color,
    val bgBottom: Color,
    val accentGlow: Color,
    val glassSurface: Color,
    val glassBorderTop: Color,
    val glassBorderBottom: Color,
    val activePillBg: Color,
    val activePillText: Color,
    val inactivePillBg: Color,
    val primaryText: Color,
    val secondaryText: Color,
    // ألوان بطاقات البينتو
    val bentoEmerald: Color,
    val bentoBlue: Color,
    val bentoPurple: Color,
    val bentoGold: Color,
    val actionBlue: Color
)

val DarkLiquidPalette = LiquidGlassPalette(
    isDark = true,
    glassStyle = GlassStyle.LIQUID_GLASS,
    reduceTransparency = false,
    bgTop = Color(0xFF140D2C),
    bgMiddle = Color(0xFF2B1354),
    bgBottom = Color(0xFF17225A),
    accentGlow = Color(0xFF5A239E),
    glassSurface = Color(0x38281D4D),
    glassBorderTop = Color(0x55FFFFFF),
    glassBorderBottom = Color(0x14FFFFFF),
    activePillBg = Color(0xFFE9F07E), // الأصفر الليموني المميز للتبويب النشط
    activePillText = Color(0xFF19152E),
    inactivePillBg = Color(0x454A2B8A),
    primaryText = Color(0xFFFFFFFF),
    secondaryText = Color(0xFFB7B1CE),
    bentoEmerald = Color(0xCC187E71),
    bentoBlue = Color(0xCC296CE0),
    bentoPurple = Color(0xCC5D47D6),
    bentoGold = Color(0xCC9E7D1D),
    actionBlue = Color(0xFF2882EB)
)

val LightLiquidPalette = LiquidGlassPalette(
    isDark = false,
    glassStyle = GlassStyle.LIQUID_GLASS,
    reduceTransparency = false,
    bgTop = Color(0xFFF3EEFF),
    bgMiddle = Color(0xFFE6E9FF),
    bgBottom = Color(0xFFF8F9FF),
    accentGlow = Color(0xFFD5C2FF),
    glassSurface = Color(0xB8FFFFFF),
    glassBorderTop = Color(0xE6FFFFFF),
    glassBorderBottom = Color(0x33705CE6),
    activePillBg = Color(0xFFE3EC63),
    activePillText = Color(0xFF1A1633),
    inactivePillBg = Color(0x66DCD2FA),
    primaryText = Color(0xFF19152E),
    secondaryText = Color(0xFF595375),
    bentoEmerald = Color(0xE6229A8A),
    bentoBlue = Color(0xE63B7FF0),
    bentoPurple = Color(0xE66D57E6),
    bentoGold = Color(0xE6B59124),
    actionBlue = Color(0xFF247CE6)
)

val LocalLiquidPalette = staticCompositionLocalOf { DarkLiquidPalette }

/** يحسب [LiquidGlassPalette] الفعّالة مع مراعاة [GlassStyle.SIMPLE_OPAQUE] وتقليل الشفافية. */
fun resolveLiquidPalette(
    isDark: Boolean,
    glassStyle: GlassStyle = GlassStyle.LIQUID_GLASS,
    reduceTransparency: Boolean = false
): LiquidGlassPalette {
    val base = if (isDark) DarkLiquidPalette else LightLiquidPalette
    val opaque = glassStyle == GlassStyle.SIMPLE_OPAQUE || reduceTransparency
    return base.copy(
        glassStyle = glassStyle,
        reduceTransparency = reduceTransparency,
        glassSurface = if (opaque) {
            if (isDark) Color(0xFF211A3D) else Color(0xFFFFFFFF)
        } else {
            base.glassSurface
        }
    )
}

/**
 * لوحة الرموز الموسّعة لمكوّنات Liquid Glass — مبنية مباشرة فوق [LiquidGlassPalette]
 * لضمان تطابق كامل بين جميع المكوّنات والشاشات وبطاقات البينتو.
 */
@Immutable
data class LiquidGlassColors(
    val isDark: Boolean,
    // خلفية التدرج الشبكي (Mesh Gradient)
    val canvasBase: Color,
    val meshPrimary: Color,
    val meshSecondary: Color,
    val meshTertiary: Color,
    val meshWarmGlow: Color,
    val meshAtmosphereTop: Color,
    val meshAtmosphereBottom: Color,
    // أسطح الزجاج بدرجات شفافية متفاوتة
    val glassUltraThin: Color,
    val glassSurface: Color,
    val glassElevated: Color,
    val glassTinted: Color,
    val glassDock: Color,
    val glassDockIndicator: Color,
    val glassTopBar: Color,
    val glassInput: Color,
    val glassChip: Color,
    val glassChipSelected: Color,
    val glassDialog: Color,
    // الانعكاسات والحواف المضيئة (Specular & Refraction)
    val specularTop: Color,
    val specularMid: Color,
    val specularBottom: Color,
    val sheenTop: Color,
    val sheenBottom: Color,
    val borderSubtle: Color,
    val borderAccent: Color,
    val divider: Color,
    val shadowColor: Color,
    // النصوص والأيقونات
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val iconPrimary: Color,
    val iconMuted: Color,
    // ألوان الهوية والحالات الدلالية
    val accentPrimary: Color,
    val accentSecondary: Color,
    val accentCyan: Color,
    val accentGold: Color,
    val onAccent: Color,
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    // رموز الكبسولة النشطة وبطاقات البينتو المباشرة
    val activePillBg: Color,
    val activePillText: Color,
    val inactivePillBg: Color,
    val bentoEmerald: Color,
    val bentoBlue: Color,
    val bentoPurple: Color,
    val bentoGold: Color,
    val actionBlue: Color
)

val LightLiquidGlassColors = LiquidGlassColors(
    isDark = false,
    canvasBase = LightLiquidPalette.bgTop,
    meshPrimary = LightLiquidPalette.accentGlow.copy(alpha = 0.42f),
    meshSecondary = LightLiquidPalette.bentoBlue.copy(alpha = 0.16f),
    meshTertiary = LightLiquidPalette.bentoEmerald.copy(alpha = 0.14f),
    meshWarmGlow = LightLiquidPalette.bentoGold.copy(alpha = 0.12f),
    meshAtmosphereTop = LightLiquidPalette.bgMiddle,
    meshAtmosphereBottom = LightLiquidPalette.bgBottom,
    glassUltraThin = Color(0x88FFFFFF),
    glassSurface = LightLiquidPalette.glassSurface,
    glassElevated = Color(0xDBFFFFFF),
    glassTinted = Color(0xCCECE4FF),
    glassDock = Color(0xDEFAF8FF),
    glassDockIndicator = LightLiquidPalette.activePillBg,
    glassTopBar = Color(0xCCF3EEFF),
    glassInput = Color(0xCCFFFFFF),
    glassChip = LightLiquidPalette.inactivePillBg,
    glassChipSelected = LightLiquidPalette.activePillBg,
    glassDialog = Color(0xF7F8F6FF),
    specularTop = LightLiquidPalette.glassBorderTop,
    specularMid = Color(0x55DCD2FA),
    specularBottom = LightLiquidPalette.glassBorderBottom,
    sheenTop = Color(0xFFFFFFFF).copy(alpha = 0.48f),
    sheenBottom = Color(0xFFFFFFFF).copy(alpha = 0.04f),
    borderSubtle = LightLiquidPalette.glassBorderBottom,
    borderAccent = Color(0xFF6D57E6).copy(alpha = 0.48f),
    divider = Color(0xFF705CE6).copy(alpha = 0.14f),
    shadowColor = Color(0xFF19152E).copy(alpha = 0.13f),
    textPrimary = LightLiquidPalette.primaryText,
    textSecondary = LightLiquidPalette.secondaryText,
    textMuted = Color(0xFF655E82), // تباين 5.32:1 على الخلفية الفاتحة
    iconPrimary = Color(0xFF4B37B8),
    iconMuted = LightLiquidPalette.secondaryText,
    accentPrimary = Color(0xFF6D57E6),
    accentSecondary = LightLiquidPalette.actionBlue,
    accentCyan = Color(0xFF177E70), // تباين 4.94:1 على الأبيض
    accentGold = Color(0xFF8A6D14), // تباين 4.91:1 على الأبيض
    onAccent = Color.White,
    success = Color(0xFF177E70),
    successContainer = Color(0xFFD1FAE5).copy(alpha = 0.82f),
    warning = Color(0xFF9E7B12),
    warningContainer = Color(0xFFFEF3C7).copy(alpha = 0.86f),
    danger = Color(0xFFB3261E),
    dangerContainer = Color(0xFFFEE2E2).copy(alpha = 0.84f),
    activePillBg = LightLiquidPalette.activePillBg,
    activePillText = LightLiquidPalette.activePillText,
    inactivePillBg = LightLiquidPalette.inactivePillBg,
    bentoEmerald = LightLiquidPalette.bentoEmerald,
    bentoBlue = LightLiquidPalette.bentoBlue,
    bentoPurple = LightLiquidPalette.bentoPurple,
    bentoGold = LightLiquidPalette.bentoGold,
    actionBlue = LightLiquidPalette.actionBlue
)

val DarkLiquidGlassColors = LiquidGlassColors(
    isDark = true,
    canvasBase = DarkLiquidPalette.bgTop,
    meshPrimary = DarkLiquidPalette.accentGlow.copy(alpha = 0.42f),
    meshSecondary = DarkLiquidPalette.bentoBlue.copy(alpha = 0.22f),
    meshTertiary = DarkLiquidPalette.bentoEmerald.copy(alpha = 0.18f),
    meshWarmGlow = DarkLiquidPalette.bentoGold.copy(alpha = 0.12f),
    meshAtmosphereTop = DarkLiquidPalette.bgMiddle,
    meshAtmosphereBottom = DarkLiquidPalette.bgBottom,
    glassUltraThin = Color(0x2B281D4D),
    glassSurface = DarkLiquidPalette.glassSurface,
    glassElevated = Color(0x5C281D4D),
    glassTinted = DarkLiquidPalette.inactivePillBg,
    glassDock = Color(0xB81E153E),
    glassDockIndicator = DarkLiquidPalette.activePillBg,
    glassTopBar = Color(0xA6140D2C),
    glassInput = Color(0x52281D4D),
    glassChip = DarkLiquidPalette.inactivePillBg,
    glassChipSelected = DarkLiquidPalette.activePillBg,
    glassDialog = Color(0xF7211A3D),
    specularTop = DarkLiquidPalette.glassBorderTop,
    specularMid = Color(0x29FFFFFF),
    specularBottom = DarkLiquidPalette.glassBorderBottom,
    sheenTop = Color(0xFFFFFFFF).copy(alpha = 0.12f),
    sheenBottom = Color(0xFFFFFFFF).copy(alpha = 0.00f),
    borderSubtle = DarkLiquidPalette.glassBorderBottom,
    borderAccent = DarkLiquidPalette.glassBorderTop,
    divider = Color(0x22FFFFFF),
    shadowColor = Color(0xFF070412).copy(alpha = 0.60f),
    textPrimary = DarkLiquidPalette.primaryText,
    textSecondary = DarkLiquidPalette.secondaryText,
    textMuted = Color(0xFF948DB0),
    iconPrimary = Color(0xFFE2DCFF),
    iconMuted = DarkLiquidPalette.secondaryText,
    accentPrimary = Color(0xFF5D47D6),
    accentSecondary = DarkLiquidPalette.actionBlue,
    accentCyan = Color(0xFF2FBFA8), // تباين 8.13:1 على الخلفية الداكنة
    accentGold = Color(0xFFC9A22D),
    onAccent = Color.White,
    success = Color(0xFF4ED4C0),
    successContainer = Color(0xCC187E71),
    warning = Color(0xFFEED06E),
    warningContainer = Color(0x889E7D1D),
    danger = Color(0xFFFCA5A5),
    dangerContainer = Color(0x887F1D1D),
    activePillBg = DarkLiquidPalette.activePillBg,
    activePillText = DarkLiquidPalette.activePillText,
    inactivePillBg = DarkLiquidPalette.inactivePillBg,
    bentoEmerald = DarkLiquidPalette.bentoEmerald,
    bentoBlue = DarkLiquidPalette.bentoBlue,
    bentoPurple = DarkLiquidPalette.bentoPurple,
    bentoGold = DarkLiquidPalette.bentoGold,
    actionBlue = DarkLiquidPalette.actionBlue
)

/** يحسب [LiquidGlassColors] الفعّالة مع تحويل الأسطح إلى ألوان معتمة عند تفعيل النمط البسيط أو تقليل الشفافية. */
fun resolveLiquidGlassColors(
    isDark: Boolean,
    glassStyle: GlassStyle = GlassStyle.LIQUID_GLASS,
    reduceTransparency: Boolean = false
): LiquidGlassColors {
    val base = if (isDark) DarkLiquidGlassColors else LightLiquidGlassColors
    if (glassStyle == GlassStyle.LIQUID_GLASS && !reduceTransparency) return base
    return if (isDark) {
        val solid = Color(0xFF211A3D)
        base.copy(
            glassUltraThin = Color(0xFF1A1432),
            glassSurface = solid,
            glassElevated = Color(0xFF2A214B),
            glassTinted = Color(0xFF332461),
            glassDock = solid,
            glassTopBar = Color(0xFF171030),
            glassInput = solid,
            glassChip = Color(0xFF362466),
            glassDialog = solid,
            inactivePillBg = Color(0xFF362466)
        )
    } else {
        val solid = Color(0xFFFFFFFF)
        base.copy(
            glassUltraThin = Color(0xFFF6F3FF),
            glassSurface = solid,
            glassElevated = solid,
            glassTinted = Color(0xFFEEE8FF),
            glassDock = solid,
            glassTopBar = Color(0xFFF7F4FF),
            glassInput = solid,
            glassChip = Color(0xFFEAE3FC),
            glassDialog = solid,
            inactivePillBg = Color(0xFFEAE3FC)
        )
    }
}

/**
 * حالة مظهر Liquid Glass — توحّد وضع المظهر، نمط الزجاج، تقليل الشفافية،
 * وحركة التدرج الشبكي وحالة التمويه الخلفي (Haze).
 */
@Stable
class LiquidGlassThemeState(
    val themeMode: ThemeMode,
    val isDark: Boolean,
    // ساكنة افتراضياً (أداء/بطارية): التدرج نفسه يبقى، بلا إعادة رسم كل إطار.
    val animatedMesh: Boolean = false,
    val blurEnabled: Boolean = HazeDefaults.blurEnabled(),
    val glassStyle: GlassStyle = GlassStyle.LIQUID_GLASS,
    val reduceTransparency: Boolean = false,
    private val onModeChange: ((ThemeMode) -> Unit)? = null
) {
    /** `true` عندما يختار المستخدم النمط المعتم البسيط أو خيار تقليل الشفافية. */
    val isOpaqueMode: Boolean
        get() = glassStyle == GlassStyle.SIMPLE_OPAQUE || reduceTransparency

    /** التمويه الفعلي النشط (يُعطّل تلقائياً في الوضع المعتم البسيط). */
    val effectiveBlurEnabled: Boolean
        get() = blurEnabled && !isOpaqueMode

    val modeLabelAr: String
        get() = when (themeMode) {
            ThemeMode.SYSTEM -> "تلقائي"
            ThemeMode.LIGHT -> "فاتح"
            ThemeMode.DARK -> "داكن"
        }

    fun nextMode(): ThemeMode = when (themeMode) {
        ThemeMode.SYSTEM -> ThemeMode.LIGHT
        ThemeMode.LIGHT -> ThemeMode.DARK
        ThemeMode.DARK -> ThemeMode.SYSTEM
    }

    fun selectMode(mode: ThemeMode) {
        onModeChange?.invoke(mode)
    }

    fun cycleMode() {
        onModeChange?.invoke(nextMode())
    }
}

@Composable
fun rememberLiquidGlassThemeState(
    themeMode: ThemeMode,
    systemDark: Boolean = isSystemInDarkTheme(),
    animatedMesh: Boolean = false,
    blurEnabled: Boolean = HazeDefaults.blurEnabled(),
    glassStyle: GlassStyle = GlassStyle.LIQUID_GLASS,
    reduceTransparency: Boolean = false,
    onModeChange: ((ThemeMode) -> Unit)? = null
): LiquidGlassThemeState {
    val isDark = resolveIsDark(themeMode, systemDark)
    return remember(themeMode, isDark, animatedMesh, blurEnabled, glassStyle, reduceTransparency, onModeChange) {
        LiquidGlassThemeState(
            themeMode = themeMode,
            isDark = isDark,
            animatedMesh = animatedMesh,
            blurEnabled = blurEnabled,
            glassStyle = glassStyle,
            reduceTransparency = reduceTransparency,
            onModeChange = onModeChange
        )
    }
}

/** تحويل صريح وقابل للاختبار من [ThemeMode] إلى حالة الوضع الداكن. */
fun resolveIsDark(themeMode: ThemeMode, systemDark: Boolean): Boolean = when (themeMode) {
    ThemeMode.SYSTEM -> systemDark
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

val LocalLiquidGlassColors = staticCompositionLocalOf { LightLiquidGlassColors }

val LocalLiquidGlassThemeState = staticCompositionLocalOf {
    LiquidGlassThemeState(themeMode = ThemeMode.SYSTEM, isDark = false)
}

/** حالة Haze المشتركة لتمويه الخلفية الحيّ؛ `null` تعني استخدام طبقة زجاجية صافية دون تمويه. */
val LocalLiquidHazeState = staticCompositionLocalOf<HazeState?> { null }

/**
 * مخططات Material 3 المتناغمة مع Liquid Glass.
 * نحافظ على سطوع `surface` صريحاً (> 0.5 للفاتح و< 0.5 للداكن) كي يعمل
 * [ForgepromStatus] بثبات في جميع الشاشات.
 */
internal val LiquidLightColorScheme: ColorScheme = lightColorScheme(
    primary = LightLiquidPalette.actionBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCEBFF),
    onPrimaryContainer = Color(0xFF001C3B),
    secondary = Color(0xFF6D57E6),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE9E2FF),
    onSecondaryContainer = Color(0xFF1F0061),
    tertiary = Color(0xFF229A8A),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFCFF5EE),
    onTertiaryContainer = Color(0xFF002B25),
    error = RedError,
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = LightLiquidPalette.bgTop,
    onBackground = LightLiquidPalette.primaryText,
    surface = Color(0xFFF8F9FF),
    onSurface = LightLiquidPalette.primaryText,
    surfaceVariant = Color(0xFFE6E1F7),
    onSurfaceVariant = LightLiquidPalette.secondaryText,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xC7FFFFFF),
    surfaceContainer = Color(0xDCF3EEFF),
    surfaceContainerHigh = Color(0xF2F7F4FF),
    surfaceContainerHighest = Color(0xFFE7E0FA),
    outline = Color(0xFF7B7399),
    outlineVariant = Color(0xFFD2C8F0)
)

internal val LiquidDarkColorScheme: ColorScheme = darkColorScheme(
    primary = DarkLiquidPalette.actionBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1A3E78),
    onPrimaryContainer = Color(0xFFD9E8FF),
    secondary = Color(0xFF8B78F0),
    onSecondary = Color(0xFF19152E),
    secondaryContainer = Color(0xFF3E2A7A),
    onSecondaryContainer = Color(0xFFECE6FF),
    tertiary = DarkLiquidPalette.activePillBg,
    onTertiary = DarkLiquidPalette.activePillText,
    tertiaryContainer = Color(0xFF53581C),
    onTertiaryContainer = Color(0xFFF4F8B2),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFFFDAD6),
    background = DarkLiquidPalette.bgTop,
    onBackground = DarkLiquidPalette.primaryText,
    surface = Color(0xFF181133),
    onSurface = DarkLiquidPalette.primaryText,
    surfaceVariant = Color(0xFF2E2356),
    onSurfaceVariant = DarkLiquidPalette.secondaryText,
    surfaceContainerLowest = Color(0xFF0F0922),
    surfaceContainerLow = Color(0xB8211A3D),
    surfaceContainer = Color(0xD9241C44),
    surfaceContainerHigh = Color(0xED2B2150),
    surfaceContainerHighest = Color(0xFF392B66),
    outline = Color(0xFF8D85AA),
    outlineVariant = Color(0x47FFFFFF)
)

/** نقطة الوصول المركزية لثوابت وفرش Liquid Glass. */
object LiquidGlassTheme {
    val colors: LiquidGlassColors
        @Composable
        @ReadOnlyComposable
        get() = LocalLiquidGlassColors.current

    val palette: LiquidGlassPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalLiquidPalette.current

    val state: LiquidGlassThemeState
        @Composable
        @ReadOnlyComposable
        get() = LocalLiquidGlassThemeState.current

    val isDark: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalLiquidGlassColors.current.isDark

    val hazeState: HazeState?
        @Composable
        @ReadOnlyComposable
        get() = LocalLiquidHazeState.current

    /** نمط Haze موحّد مع خلفية معتمة آمنة لمنع تسرب الحواف وتراجع scrim تلقائي عند تعطيل التمويه. */
    fun hazeStyle(
        colors: LiquidGlassColors,
        tintColor: Color,
        fallbackColor: Color,
        blurRadius: Dp = 20.dp,
        noiseFactor: Float = if (colors.isDark) 0.07f else 0.04f
    ): HazeStyle = HazeStyle(
        backgroundColor = colors.canvasBase,
        tint = HazeTint(tintColor),
        blurRadius = blurRadius,
        noiseFactor = noiseFactor,
        fallbackTint = HazeTint(fallbackColor)
    )

    /** حافة انكسار زجاجية قطرية (إضاءة علوية ساطعة ← منتصف شفاف ← ارتداد لوني سفلي). */
    fun specularBorderBrush(
        colors: LiquidGlassColors,
        highlighted: Boolean = false,
        accentTint: Color? = null
    ): Brush {
        val top = when {
            accentTint != null -> colors.specularTop
            highlighted -> colors.borderAccent
            else -> colors.specularTop
        }
        val mid = when {
            accentTint != null -> accentTint.copy(alpha = if (colors.isDark) 0.28f else 0.20f)
            highlighted -> colors.actionBlue.copy(alpha = if (colors.isDark) 0.28f else 0.22f)
            else -> colors.specularMid
        }
        val bottom = when {
            accentTint != null -> accentTint.copy(alpha = if (colors.isDark) 0.45f else 0.34f)
            highlighted -> colors.borderAccent.copy(alpha = if (colors.isDark) 0.65f else 0.50f)
            else -> colors.specularBottom
        }
        return Brush.linearGradient(
            colors = listOf(top, mid, bottom)
        )
    }

    /** لمعة داخلية عمودية تحاكي تحدّب الزجاج السائل. */
    fun glassSheenBrush(colors: LiquidGlassColors, intensity: Float = 1f): Brush =
        Brush.verticalGradient(
            colors = listOf(
                colors.sheenTop.copy(alpha = (colors.sheenTop.alpha * intensity).coerceIn(0f, 1f)),
                colors.sheenBottom
            )
        )

    /** تدرج أزرار الإجراء الرئيسية بلون [LiquidGlassColors.actionBlue] المتناغم مع البنفسجي الملكي. */
    fun accentGradientBrush(colors: LiquidGlassColors): Brush =
        Brush.linearGradient(
            colors = listOf(colors.actionBlue, colors.accentPrimary)
        )
}

/**
 * غلاف ثيم مباشر يطابق [AppThemeMode] و[GlassStyle] و[reduceTransparency] مع فرض RTL افتراضياً.
 * يفوّض إلى [LiquidGlassTheme] بحيث تتزامن [LocalLiquidPalette] و[LocalLiquidGlassColors] معاً.
 */
@Composable
fun ForgePromLiquidTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    glassStyle: GlassStyle = GlassStyle.LIQUID_GLASS,
    reduceTransparency: Boolean = false,
    onThemeModeChange: ((AppThemeMode) -> Unit)? = null,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        LiquidGlassTheme(
            themeMode = themeMode.toThemeMode(),
            glassStyle = glassStyle,
            reduceTransparency = reduceTransparency,
            onThemeModeChange = onThemeModeChange?.let { callback ->
                { next -> callback(next.toAppThemeMode()) }
            },
            content = content
        )
    }
}

/**
 * غلاف المظهر الرئيسي لنظام Liquid Glass. يضبط ألوان Material 3 ورموز شريط الحالة
 * ويمرّر [LocalLiquidPalette] و[LocalLiquidGlassColors] و[LocalLiquidGlassThemeState].
 */
@Composable
fun LiquidGlassTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    animatedMesh: Boolean = false,
    blurEnabled: Boolean = HazeDefaults.blurEnabled(),
    glassStyle: GlassStyle = GlassStyle.LIQUID_GLASS,
    reduceTransparency: Boolean = false,
    onThemeModeChange: ((ThemeMode) -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val themeState = rememberLiquidGlassThemeState(
        themeMode = themeMode,
        animatedMesh = animatedMesh,
        blurEnabled = blurEnabled,
        glassStyle = glassStyle,
        reduceTransparency = reduceTransparency,
        onModeChange = onThemeModeChange
    )
    val effectivePalette = resolveLiquidPalette(
        isDark = themeState.isDark,
        glassStyle = glassStyle,
        reduceTransparency = reduceTransparency
    )
    val glassColors = resolveLiquidGlassColors(
        isDark = themeState.isDark,
        glassStyle = glassStyle,
        reduceTransparency = reduceTransparency
    )
    val colorScheme = if (themeState.isDark) LiquidDarkColorScheme else LiquidLightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findThemeActivity()?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !themeState.isDark
            controller.isAppearanceLightNavigationBars = !themeState.isDark
        }
    }

    CompositionLocalProvider(
        LocalLiquidPalette provides effectivePalette,
        LocalLiquidGlassColors provides glassColors,
        LocalLiquidGlassThemeState provides themeState
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ForgepromTypography,
            shapes = ForgepromShapes,
            content = content
        )
    }
}

/**
 * خلفية التدرج الشبكي العميق (Mesh Gradient) التي تُبرز تأثير الزجاج السائل:
 * تدرج قطري من `bgTop` إلى `bgMiddle` إلى `bgBottom` مع هالة `accentGlow` (0.42)
 * ولمسات لونية لطيفة، مسجّلة كمصدر Haze (`zIndex = 0f`) لتمويه خلفي حقيقي على Android 12+.
 */
@Composable
fun LiquidMeshBackground(
    modifier: Modifier = Modifier,
    animated: Boolean = LiquidGlassTheme.state.animatedMesh,
    hazeState: HazeState = remember { HazeState() },
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalLiquidPalette.current
    // تقليل الشفافية/النمط المعتم يوقف الحركة أيضاً احتراماً لتقليل الحركة.
    val motionEnabled = animated && !palette.reduceTransparency &&
        palette.glassStyle != GlassStyle.SIMPLE_OPAQUE
    val phase = if (motionEnabled) {
        val transition = rememberInfiniteTransition(label = "liquid-mesh")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 18_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "liquid-mesh-phase"
        )
        value
    } else {
        0.35f
    }

    CompositionLocalProvider(LocalLiquidHazeState provides hazeState) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(palette.bgTop)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(state = hazeState, zIndex = 0f, key = "liquid-mesh")
            ) {
                val w = size.width.coerceAtLeast(1f)
                val h = size.height.coerceAtLeast(1f)
                val baseRadius = size.minDimension.coerceAtLeast(1f)

                // التدرج القطري العميق الأساسي (bgTop -> bgMiddle -> bgBottom)
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(palette.bgTop, palette.bgMiddle, palette.bgBottom),
                        start = Offset.Zero,
                        end = Offset(w * 0.85f, h)
                    )
                )

                // هالة accentGlow الرئيسية (بنفس نسبة التوضع العلوية-اليمنى مع تنفّس ناعم)
                val glowCenter = Offset(
                    x = w * (0.80f + 0.05f * sin(phase * 0.9f)),
                    y = h * (0.28f + 0.04f * cos(phase * 0.8f))
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.accentGlow.copy(alpha = 0.42f), Color.Transparent),
                        center = glowCenter,
                        radius = baseRadius * 0.90f
                    ),
                    radius = baseRadius * 0.90f,
                    center = glowCenter
                )

                // هالة بنفسجية ثانوية علوية-يسرى لموازنة عمق البينتو
                val orbLeft = Offset(
                    x = w * (0.16f + 0.06f * cos(phase)),
                    y = h * (0.14f + 0.04f * sin(phase))
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.bentoBlue.copy(alpha = if (palette.isDark) 0.22f else 0.16f),
                            Color.Transparent
                        ),
                        center = orbLeft,
                        radius = baseRadius * 0.78f
                    ),
                    radius = baseRadius * 0.78f,
                    center = orbLeft
                )

                // وهج زمردي خافت خلف الشريط الزجاجي العائم السفلي
                val orbBottom = Offset(
                    x = w * (0.28f + 0.07f * sin(phase + 1.2f)),
                    y = h * (0.88f + 0.03f * cos(phase + 0.7f))
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.bentoEmerald.copy(alpha = if (palette.isDark) 0.18f else 0.14f),
                            Color.Transparent
                        ),
                        center = orbBottom,
                        radius = baseRadius * 0.75f
                    ),
                    radius = baseRadius * 0.75f,
                    center = orbBottom
                )
            }
            content()
        }
    }
}

private tailrec fun Context.findThemeActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findThemeActivity()
    else -> null
}
