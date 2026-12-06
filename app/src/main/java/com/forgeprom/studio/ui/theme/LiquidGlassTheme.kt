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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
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

/**
 * لوحة ألوان Liquid Glass — مصممة بعمق زجاجي متعدد الطبقات وحواف انعكاسية
 * متناغمة مع هوية Forgeprom (بنفسجي ملكي، أزرق ياقوتي، سماوي ضبابي، ولمسة ذهبية).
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
    val dangerContainer: Color
)

val LightLiquidGlassColors = LiquidGlassColors(
    isDark = false,
    canvasBase = Color(0xFFF3F1FA),
    meshPrimary = Color(0xFFA78BFA).copy(alpha = 0.34f),
    meshSecondary = Color(0xFF60A5FA).copy(alpha = 0.28f),
    meshTertiary = Color(0xFF38BDF8).copy(alpha = 0.20f),
    meshWarmGlow = Color(0xFFFCD34D).copy(alpha = 0.16f),
    meshAtmosphereTop = Color(0xFFFFFFFF).copy(alpha = 0.55f),
    meshAtmosphereBottom = Color(0xFFE5DEF7).copy(alpha = 0.45f),
    glassUltraThin = Color(0xFFFFFFFF).copy(alpha = 0.46f),
    glassSurface = Color(0xFFFFFFFF).copy(alpha = 0.68f),
    glassElevated = Color(0xFFFFFFFF).copy(alpha = 0.82f),
    glassTinted = Color(0xFFEDE9FE).copy(alpha = 0.72f),
    glassDock = Color(0xFFFBF9FF).copy(alpha = 0.84f),
    glassDockIndicator = Color(0xFF5B21B6).copy(alpha = 0.14f),
    glassTopBar = Color(0xFFF8F6FD).copy(alpha = 0.78f),
    glassInput = Color(0xFFFFFFFF).copy(alpha = 0.74f),
    glassChip = Color(0xFFFFFFFF).copy(alpha = 0.58f),
    glassChipSelected = Color(0xFF5B21B6).copy(alpha = 0.16f),
    glassDialog = Color(0xFFF9F7FE).copy(alpha = 0.96f),
    specularTop = Color(0xFFFFFFFF).copy(alpha = 0.96f),
    specularMid = Color(0xFFDDD6FE).copy(alpha = 0.28f),
    specularBottom = Color(0xFF5B21B6).copy(alpha = 0.16f),
    sheenTop = Color(0xFFFFFFFF).copy(alpha = 0.50f),
    sheenBottom = Color(0xFFFFFFFF).copy(alpha = 0.04f),
    borderSubtle = Color(0xFF5B21B6).copy(alpha = 0.12f),
    borderAccent = Color(0xFF6D28D9).copy(alpha = 0.42f),
    divider = Color(0xFF5B21B6).copy(alpha = 0.10f),
    shadowColor = Color(0xFF2E1065).copy(alpha = 0.14f),
    textPrimary = Color(0xFF151226),
    textSecondary = Color(0xFF423C59),
    textMuted = Color(0xFF6B6485),
    iconPrimary = Color(0xFF4C1D95),
    iconMuted = Color(0xFF645C7F),
    accentPrimary = Color(0xFF5B21B6),
    accentSecondary = Color(0xFF3B5BDB),
    accentCyan = Color(0xFF0284C7),
    accentGold = Color(0xFFB45309),
    onAccent = Color.White,
    success = Color(0xFF0F7648),
    successContainer = Color(0xFFD1FAE5).copy(alpha = 0.78f),
    warning = Color(0xFF9A5B00),
    warningContainer = Color(0xFFFEF3C7).copy(alpha = 0.84f),
    danger = Color(0xFFB3261E),
    dangerContainer = Color(0xFFFEE2E2).copy(alpha = 0.82f)
)

val DarkLiquidGlassColors = LiquidGlassColors(
    isDark = true,
    canvasBase = Color(0xFF0A0814),
    meshPrimary = Color(0xFF7C3AED).copy(alpha = 0.34f),
    meshSecondary = Color(0xFF2563EB).copy(alpha = 0.28f),
    meshTertiary = Color(0xFF06B6D4).copy(alpha = 0.18f),
    meshWarmGlow = Color(0xFFD97706).copy(alpha = 0.12f),
    meshAtmosphereTop = Color(0xFF1E1638).copy(alpha = 0.42f),
    meshAtmosphereBottom = Color(0xFF07050E).copy(alpha = 0.70f),
    glassUltraThin = Color(0xFF1A162D).copy(alpha = 0.42f),
    glassSurface = Color(0xFF1D1833).copy(alpha = 0.62f),
    glassElevated = Color(0xFF262042).copy(alpha = 0.76f),
    glassTinted = Color(0xFF2E1E59).copy(alpha = 0.62f),
    glassDock = Color(0xFF19152B).copy(alpha = 0.82f),
    glassDockIndicator = Color(0xFFC4B5FD).copy(alpha = 0.22f),
    glassTopBar = Color(0xFF120F21).copy(alpha = 0.74f),
    glassInput = Color(0xFF1B1730).copy(alpha = 0.68f),
    glassChip = Color(0xFFFFFFFF).copy(alpha = 0.08f),
    glassChipSelected = Color(0xFFA78BFA).copy(alpha = 0.26f),
    glassDialog = Color(0xFF1C1731).copy(alpha = 0.96f),
    specularTop = Color(0xFFFFFFFF).copy(alpha = 0.36f),
    specularMid = Color(0xFFC4B5FD).copy(alpha = 0.09f),
    specularBottom = Color(0xFF93C5FD).copy(alpha = 0.18f),
    sheenTop = Color(0xFFFFFFFF).copy(alpha = 0.11f),
    sheenBottom = Color(0xFFFFFFFF).copy(alpha = 0.00f),
    borderSubtle = Color(0xFFFFFFFF).copy(alpha = 0.12f),
    borderAccent = Color(0xFFC4B5FD).copy(alpha = 0.48f),
    divider = Color(0xFFFFFFFF).copy(alpha = 0.10f),
    shadowColor = Color(0xFF020108).copy(alpha = 0.56f),
    textPrimary = Color(0xFFF3EFFB),
    textSecondary = Color(0xFFC8C0DC),
    textMuted = Color(0xFF968CB2),
    iconPrimary = Color(0xFFD8C4FF),
    iconMuted = Color(0xFFA399BF),
    accentPrimary = Color(0xFF8B5CF6),
    accentSecondary = Color(0xFF60A5FA),
    accentCyan = Color(0xFF38BDF8),
    accentGold = Color(0xFFFBBF24),
    onAccent = Color.White,
    success = Color(0xFF6EE7B7),
    successContainer = Color(0xFF064E3B).copy(alpha = 0.56f),
    warning = Color(0xFFFCD34D),
    warningContainer = Color(0xFF451A03).copy(alpha = 0.60f),
    danger = Color(0xFFFCA5A5),
    dangerContainer = Color(0xFF7F1D1D).copy(alpha = 0.52f)
)

/**
 * حالة مظهر Liquid Glass — توحّد وضع المظهر المختار، السطوع الفعلي،
 * وحركة التدرج الشبكي مع دالة تنقّل مريحة بين الأوضاع.
 */
@Stable
class LiquidGlassThemeState(
    val themeMode: ThemeMode,
    val isDark: Boolean,
    val animatedMesh: Boolean = true,
    val blurEnabled: Boolean = HazeDefaults.blurEnabled(),
    private val onModeChange: ((ThemeMode) -> Unit)? = null
) {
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
    animatedMesh: Boolean = true,
    blurEnabled: Boolean = HazeDefaults.blurEnabled(),
    onModeChange: ((ThemeMode) -> Unit)? = null
): LiquidGlassThemeState {
    val isDark = resolveIsDark(themeMode, systemDark)
    return remember(themeMode, isDark, animatedMesh, blurEnabled, onModeChange) {
        LiquidGlassThemeState(
            themeMode = themeMode,
            isDark = isDark,
            animatedMesh = animatedMesh,
            blurEnabled = blurEnabled,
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
 * [ForgepromStatus] بثبات، بينما تأخذ الحاويات طابعاً زجاجياً متجانساً.
 */
internal val LiquidLightColorScheme: ColorScheme = lightColorScheme(
    primary = PurplePrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE9DDFF),
    onPrimaryContainer = Color(0xFF22005D),
    secondary = RoyalBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCE4FF),
    onSecondaryContainer = Color(0xFF00164E),
    tertiary = Gold,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFEFC8),
    onTertiaryContainer = Color(0xFF2E2100),
    error = RedError,
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF3F1FA),
    onBackground = Color(0xFF151226),
    surface = Color(0xFFF7F5FC),
    onSurface = Color(0xFF151226),
    surfaceVariant = Color(0xFFE8E2F4),
    onSurfaceVariant = Color(0xFF453F5A),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xC7FFFFFF),
    surfaceContainer = Color(0xD9F4F0FC),
    surfaceContainerHigh = Color(0xF2F7F4FD),
    surfaceContainerHighest = Color(0xFFE8E1F5),
    outline = Color(0xFF776E91),
    outlineVariant = Color(0xFFD4CBE6)
)

internal val LiquidDarkColorScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFFD6BBFF),
    onPrimary = Color(0xFF33066D),
    primaryContainer = Color(0xFF4B238C),
    onPrimaryContainer = Color(0xFFF1E6FF),
    secondary = Color(0xFFB4C8FF),
    onSecondary = Color(0xFF0B215E),
    secondaryContainer = Color(0xFF23397A),
    onSecondaryContainer = Color(0xFFDDE5FF),
    tertiary = Color(0xFFFCD34D),
    onTertiary = Color(0xFF3B2A00),
    tertiaryContainer = Color(0xFF563F00),
    onTertiaryContainer = Color(0xFFFFF0C4),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF0A0814),
    onBackground = Color(0xFFF3EFFB),
    surface = Color(0xFF100E1E),
    onSurface = Color(0xFFF3EFFB),
    surfaceVariant = Color(0xFF2B2444),
    onSurfaceVariant = Color(0xFFC8C0DC),
    surfaceContainerLowest = Color(0xFF080610),
    surfaceContainerLow = Color(0xA61D1833),
    surfaceContainer = Color(0xCC211C38),
    surfaceContainerHigh = Color(0xEB262040),
    surfaceContainerHighest = Color(0xFF342C52),
    outline = Color(0xFF9389B0),
    outlineVariant = Color(0x47FFFFFF)
)

/** نقطة الوصول المركزية لثوابت وفرش Liquid Glass. */
object LiquidGlassTheme {
    val colors: LiquidGlassColors
        @Composable
        @ReadOnlyComposable
        get() = LocalLiquidGlassColors.current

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
            accentTint != null -> accentTint.copy(alpha = if (colors.isDark) 0.24f else 0.18f)
            highlighted -> colors.accentSecondary.copy(alpha = if (colors.isDark) 0.26f else 0.20f)
            else -> colors.specularMid
        }
        val bottom = when {
            accentTint != null -> accentTint.copy(alpha = if (colors.isDark) 0.42f else 0.30f)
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

    /** تدرج الهوية الرئيسي للأزرار البارزة والشارات النشطة. */
    fun accentGradientBrush(colors: LiquidGlassColors): Brush =
        Brush.linearGradient(
            colors = listOf(colors.accentPrimary, colors.accentSecondary)
        )
}

/**
 * غلاف المظهر الرئيسي لنظام Liquid Glass. يضبط ألوان Material 3 ورموز شريط الحالة
 * ويمرّر [LocalLiquidGlassColors] و[LocalLiquidGlassThemeState] عبر شجرة Compose.
 */
@Composable
fun LiquidGlassTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    animatedMesh: Boolean = true,
    blurEnabled: Boolean = HazeDefaults.blurEnabled(),
    onThemeModeChange: ((ThemeMode) -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val themeState = rememberLiquidGlassThemeState(
        themeMode = themeMode,
        animatedMesh = animatedMesh,
        blurEnabled = blurEnabled,
        onModeChange = onThemeModeChange
    )
    val glassColors = if (themeState.isDark) DarkLiquidGlassColors else LightLiquidGlassColors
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
 * خلفية التدرج الشبكي الحيّ (Mesh Gradient) — ترسم هالات ضوئية ناعمة
 * متعددة الطبقات وتُسجّل طبقة `Canvas` كمصدر Haze (`zIndex = 0f`) لتمويه
 * خلفي حقيقي على Android 12+ وتراجع scrim سلس على الإصدارات الأقدم وRobolectric.
 */
@Composable
fun LiquidMeshBackground(
    modifier: Modifier = Modifier,
    animated: Boolean = LiquidGlassTheme.state.animatedMesh,
    hazeState: HazeState = remember { HazeState() },
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val phase = if (animated) {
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
                .background(colors.canvasBase)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(state = hazeState, zIndex = 0f, key = "liquid-mesh")
            ) {
                val w = size.width
                val h = size.height
                val baseRadius = size.minDimension.coerceAtLeast(1f)

                // خلفية أساسية داخل طبقة Haze لضمان التقاط ألوان الشبكة كاملة
                drawRect(color = colors.canvasBase)

                // طبقة جوّية عمودية خفيفة توحّد التباين
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(colors.meshAtmosphereTop, Color.Transparent, colors.meshAtmosphereBottom)
                    )
                )

                // الهالة البنفسجية العلوية (الأولى)
                val orb1 = Offset(
                    x = w * (0.18f + 0.08f * cos(phase)),
                    y = h * (0.14f + 0.05f * sin(phase))
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(colors.meshPrimary, Color.Transparent),
                        center = orb1,
                        radius = baseRadius * 0.92f
                    ),
                    radius = baseRadius * 0.92f,
                    center = orb1
                )

                // الهالة الياقوتية الجانبية (الثانية)
                val orb2 = Offset(
                    x = w * (0.86f + 0.06f * sin(phase * 0.9f)),
                    y = h * (0.30f + 0.06f * cos(phase * 0.8f))
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(colors.meshSecondary, Color.Transparent),
                        center = orb2,
                        radius = baseRadius * 0.88f
                    ),
                    radius = baseRadius * 0.88f,
                    center = orb2
                )

                // الهالة السماوية السفلية (الثالثة — تبرز الشريط العائم)
                val orb3 = Offset(
                    x = w * (0.30f + 0.09f * sin(phase + 1.2f)),
                    y = h * (0.86f + 0.04f * cos(phase + 0.7f))
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(colors.meshTertiary, Color.Transparent),
                        center = orb3,
                        radius = baseRadius * 0.85f
                    ),
                    radius = baseRadius * 0.85f,
                    center = orb3
                )

                // وميض دافئ خافت للتوازن البصري
                val orb4 = Offset(
                    x = w * (0.78f + 0.05f * cos(phase + 2.1f)),
                    y = h * (0.76f + 0.05f * sin(phase + 1.9f))
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(colors.meshWarmGlow, Color.Transparent),
                        center = orb4,
                        radius = baseRadius * 0.65f
                    ),
                    radius = baseRadius * 0.65f,
                    center = orb4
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
