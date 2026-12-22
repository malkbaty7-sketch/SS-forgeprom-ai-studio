package com.forgeprom.studio.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.forgeprom.studio.ui.i18n.Text
import com.forgeprom.studio.ui.i18n.translate
import com.forgeprom.studio.ui.theme.GlassStyle
import com.forgeprom.studio.ui.theme.LiquidGlassTheme
import com.forgeprom.studio.ui.theme.LocalLiquidHazeState
import com.forgeprom.studio.ui.theme.LocalLiquidPalette
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

/** مستويات عمق السطح الزجاجي. */
enum class GlassElevation {
    UltraThin,
    Regular,
    Elevated,
    Tinted,
    Dock
}

/** نصف قطر التمويه الخلفي (Haze) المناسب لكل مستوى عمق زجاجي. */
fun glassBlurRadius(elevation: GlassElevation): Dp = when (elevation) {
    GlassElevation.UltraThin -> 14.dp
    GlassElevation.Regular -> 20.dp
    GlassElevation.Elevated -> 24.dp
    GlassElevation.Tinted -> 22.dp
    GlassElevation.Dock -> 28.dp
}

/**
 * السطح الزجاجي الأساسي (LiquidGlassSurface) — يجمع بين:
 * 1) ظل محيطي ناعم ملوّن.
 * 2) تمويه خلفي حقيقي عبر Haze على Android 12+ مع تراجع scrim تلقائي للأقدم.
 * 3) هالة ركنية اختيارية (`accentTint`) ولمعة انكسار داخلية عمودية.
 * 4) إطار specular قطري مضيء.
 * 5) ارتداد ضغط لمسي ناعم عند جعل السطح قابلاً للنقر.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    elevation: GlassElevation = GlassElevation.Regular,
    highlighted: Boolean = false,
    accentTint: Color? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    hazeState: HazeState? = LocalLiquidHazeState.current,
    blurEnabled: Boolean = LiquidGlassTheme.state.effectiveBlurEnabled,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val isOpaqueMode = LiquidGlassTheme.state.isOpaqueMode
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && enabled && pressed) 0.982f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "glass-press-scale"
    )

    val containerColor = when (elevation) {
        GlassElevation.UltraThin -> colors.glassUltraThin
        GlassElevation.Regular -> colors.glassSurface
        GlassElevation.Elevated -> colors.glassElevated
        GlassElevation.Tinted -> colors.glassTinted
        GlassElevation.Dock -> colors.glassDock
    }
    val liveTintAlpha = when (elevation) {
        GlassElevation.UltraThin -> if (colors.isDark) 0.28f else 0.36f
        GlassElevation.Regular -> if (colors.isDark) 0.42f else 0.50f
        GlassElevation.Elevated -> if (colors.isDark) 0.52f else 0.62f
        GlassElevation.Tinted -> if (colors.isDark) 0.44f else 0.54f
        GlassElevation.Dock -> if (colors.isDark) 0.52f else 0.64f
    }
    val noiseFactor = when (elevation) {
        GlassElevation.UltraThin -> if (colors.isDark) 0.06f else 0.03f
        GlassElevation.Regular -> if (colors.isDark) 0.07f else 0.04f
        GlassElevation.Elevated -> if (colors.isDark) 0.08f else 0.05f
        GlassElevation.Tinted -> if (colors.isDark) 0.08f else 0.04f
        GlassElevation.Dock -> if (colors.isDark) 0.09f else 0.05f
    }
    val shadowDp = when (elevation) {
        GlassElevation.UltraThin -> 0.dp
        GlassElevation.Regular -> if (colors.isDark) 10.dp else 8.dp
        GlassElevation.Elevated -> if (colors.isDark) 16.dp else 12.dp
        GlassElevation.Tinted -> if (colors.isDark) 14.dp else 10.dp
        GlassElevation.Dock -> if (colors.isDark) 24.dp else 18.dp
    }
    val sheenIntensity = when (elevation) {
        GlassElevation.UltraThin -> 0.55f
        GlassElevation.Regular -> 0.90f
        GlassElevation.Elevated -> 1.15f
        GlassElevation.Tinted -> 1.05f
        GlassElevation.Dock -> 1.25f
    }
    val borderWidth = if (highlighted) 1.25.dp else 1.dp
    val borderBrush = LiquidGlassTheme.specularBorderBrush(
        colors = colors,
        highlighted = highlighted,
        accentTint = accentTint
    )
    val sheenBrush = LiquidGlassTheme.glassSheenBrush(colors, intensity = sheenIntensity)

    val backdropModifier = if (hazeState != null && blurEnabled && !isOpaqueMode) {
        val style = LiquidGlassTheme.hazeStyle(
            colors = colors,
            tintColor = containerColor.copy(alpha = liveTintAlpha),
            fallbackColor = containerColor,
            blurRadius = glassBlurRadius(elevation),
            noiseFactor = noiseFactor
        )
        Modifier.hazeEffect(state = hazeState, style = style) {
            this.blurEnabled = true
        }
    } else {
        Modifier.background(containerColor)
    }

    val interactiveModifier = if (onClick != null) {
        Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.58f
            }
    } else {
        Modifier
    }

    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            enabled = enabled,
            role = Role.Button,
            onClick = onClick
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(interactiveModifier)
            .then(
                if (shadowDp > 0.dp) {
                    Modifier.shadow(
                        elevation = shadowDp,
                        shape = shape,
                        clip = false,
                        ambientColor = colors.shadowColor,
                        spotColor = colors.shadowColor
                    )
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .then(backdropModifier)
            .drawBehind {
                if (accentTint != null) {
                    val glowRadius = size.maxDimension.coerceAtLeast(1f) * 0.72f
                    val center = Offset(x = size.width * 0.14f, y = size.height * 0.08f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accentTint.copy(alpha = if (colors.isDark) 0.24f else 0.16f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = glowRadius
                        ),
                        radius = glowRadius,
                        center = center
                    )
                }
                if (!isOpaqueMode) {
                    drawRect(brush = sheenBrush)
                }
            }
            .border(BorderStroke(borderWidth, borderBrush), shape)
            .then(clickModifier)
            .padding(contentPadding),
        content = content
    )
}

/** شارة أيقونة زجاجية ناعمة ذات حافة مضيئة. */
@Composable
fun LiquidGlassIconOrb(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    tint: Color = LiquidGlassTheme.colors.accentPrimary,
    circular: Boolean = false
) {
    val colors = LiquidGlassTheme.colors
    val shape = if (circular) CircleShape else RoundedCornerShape(size * 0.34f)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        tint.copy(alpha = if (colors.isDark) 0.30f else 0.18f),
                        tint.copy(alpha = if (colors.isDark) 0.12f else 0.08f)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        colors.specularTop.copy(alpha = if (colors.isDark) 0.45f else 0.85f),
                        tint.copy(alpha = 0.25f)
                    )
                ),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (colors.isDark) tint.copy(alpha = 0.96f) else tint,
            modifier = Modifier.size(size * 0.50f)
        )
    }
}

/** كبسولة زجاجية قابلة للتحديد أو العرض (شرائح التصفية والوسوم والشارات). */
@Composable
fun LiquidGlassCapsule(
    label: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    badge: String? = null,
    accentColor: Color? = null,
    compact: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val colors = LiquidGlassTheme.colors
    val useLimeActive = selected && accentColor == null
    val accent = accentColor ?: colors.actionBlue
    val bgColor by animateColorAsState(
        targetValue = when {
            useLimeActive -> colors.activePillBg
            selected -> accent.copy(alpha = if (colors.isDark) 0.36f else 0.22f)
            else -> colors.inactivePillBg
        },
        animationSpec = tween(200),
        label = "capsule-bg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            useLimeActive -> colors.activePillBg
            selected -> accent.copy(alpha = if (colors.isDark) 0.72f else 0.52f)
            else -> colors.borderSubtle
        },
        animationSpec = tween(200),
        label = "capsule-border"
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            !enabled -> colors.textMuted.copy(alpha = 0.6f)
            useLimeActive -> colors.activePillText
            selected -> if (colors.isDark) Color.White else accent
            else -> colors.textSecondary
        },
        animationSpec = tween(200),
        label = "capsule-content"
    )

    val horizontalPad = if (compact) 10.dp else 13.dp
    val verticalPad = if (compact) 5.dp else 7.dp

    val clickMod = if (onClick != null) {
        Modifier
            .semantics { this.selected = selected }
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
    } else {
        Modifier
    }

    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(bgColor)
            .border(
                width = if (selected) 1.15.dp else 0.85.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        if (selected) colors.specularTop.copy(alpha = if (colors.isDark) 0.55f else 0.90f)
                        else colors.specularTop.copy(alpha = if (colors.isDark) 0.25f else 0.70f),
                        borderColor
                    )
                ),
                shape = CircleShape
            )
            .then(clickMod)
            .padding(horizontal = horizontalPad, vertical = verticalPad),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(if (compact) 13.dp else 15.dp)
            )
        }
        Text(
            text = label,
            style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!badge.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(
                        when {
                            useLimeActive -> colors.activePillText.copy(alpha = 0.14f)
                            selected -> accent.copy(alpha = if (colors.isDark) 0.45f else 0.22f)
                            else -> colors.divider
                        }
                    )
                    .padding(horizontal = 6.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = contentColor,
                    maxLines = 1
                )
            }
        }
    }
}

/** عنصر داخل شريط التبديل الكبسولي الزجاجي. */
@Immutable
data class LiquidGlassSegment<T>(
    val value: T,
    val label: String,
    val icon: ImageVector? = null,
    val badge: String? = null
)

/** شريط تبديل كبسولي زجاجي (Segmented Control) بحركة لونية ناعمة. */
@Composable
fun <T> LiquidGlassSegmentedControl(
    segments: List<LiquidGlassSegment<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LiquidGlassTheme.colors
    LiquidGlassSurface(
        modifier = modifier.fillMaxWidth(),
        shape = CircleShape,
        elevation = GlassElevation.UltraThin,
        contentPadding = PaddingValues(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            segments.forEach { segment ->
                val isSelected = segment.value == selected
                val pillColor by animateColorAsState(
                    targetValue = if (isSelected) colors.activePillBg else Color.Transparent,
                    animationSpec = tween(220),
                    label = "segment-pill"
                )
                val labelColor by animateColorAsState(
                    targetValue = if (isSelected) colors.activePillText else colors.textSecondary,
                    animationSpec = tween(220),
                    label = "segment-label"
                )
                val borderMod = if (isSelected) {
                    Modifier.border(
                        width = 0.85.dp,
                        color = Color.White.copy(alpha = if (colors.isDark) 0.40f else 0.70f),
                        shape = CircleShape
                    )
                } else {
                    Modifier
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .clip(CircleShape)
                        .background(pillColor)
                        .then(borderMod)
                        .semantics { this.selected = isSelected }
                        .clickable(role = Role.Tab) { onSelect(segment.value) }
                        .padding(horizontal = 8.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        segment.icon?.let { icon ->
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = labelColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = segment.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = labelColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!segment.badge.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) colors.activePillText.copy(alpha = 0.14f)
                                        else colors.divider
                                    )
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = segment.badge,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = labelColor,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** كبسولة حالة زجاجية بنقطة ضوئية دلالية. */
@Composable
fun LiquidGlassStatusPill(
    label: String,
    color: Color,
    containerColor: Color,
    modifier: Modifier = Modifier,
    showDot: Boolean = true
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(containerColor)
            .border(1.dp, color.copy(alpha = 0.30f), CircleShape)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (showDot) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.28f)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(4.5.dp)
                        .clip(CircleShape)
                        .background(color)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** زر أيقونة دائري زجاجي بحجم مريح للمس. */
@Composable
fun LiquidGlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = 40.dp,
    tint: Color = LiquidGlassTheme.colors.textPrimary,
    containerTint: Color? = null
) {
    val colors = LiquidGlassTheme.colors
    val localizedDesc = translate(contentDescription)
    // هدف لمس 48dp على الأقل (Material/WCAG) مع بقاء الشكل البصري بحجمه.
    Box(
        modifier = modifier
            .size(maxOf(size, 48.dp))
            .graphicsLayer { alpha = if (enabled) 1f else 0.42f }
            .semantics { this.contentDescription = localizedDesc }
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(
                    containerTint?.copy(alpha = if (colors.isDark) 0.24f else 0.14f)
                        ?: colors.glassChip
                )
                .border(
                    width = 0.9.dp,
                    brush = LiquidGlassTheme.specularBorderBrush(colors, accentTint = containerTint),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(size * 0.48f)
            )
        }
    }
}

/** زر أساسي لامع بتدرج الهوية وإطار specular علوي. */
@Composable
fun LiquidGlassActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    compact: Boolean = false
) {
    val colors = LiquidGlassTheme.colors
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && pressed) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "action-btn-scale"
    )
    val shape = CircleShape
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.48f
            }
            .shadow(
                elevation = if (enabled) 12.dp else 0.dp,
                shape = shape,
                clip = false,
                ambientColor = colors.accentPrimary.copy(alpha = 0.45f),
                spotColor = colors.accentPrimary.copy(alpha = 0.45f)
            )
            .clip(shape)
            .background(LiquidGlassTheme.accentGradientBrush(colors))
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.24f), Color.Transparent)
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.65f),
                        Color.White.copy(alpha = 0.14f)
                    )
                ),
                shape = shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .padding(
                horizontal = if (compact) 14.dp else 18.dp,
                vertical = if (compact) 8.dp else 11.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.onAccent,
                    modifier = Modifier.size(if (compact) 17.dp else 19.dp)
                )
            }
            Text(
                text = label,
                style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = colors.onAccent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** زر ثانوي زجاجي بلوري بحافة انعكاسية. */
@Composable
fun LiquidGlassSecondaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    tint: Color? = null,
    compact: Boolean = false
) {
    val colors = LiquidGlassTheme.colors
    val fg = tint ?: colors.textPrimary
    LiquidGlassSurface(
        modifier = modifier.heightIn(min = if (compact) 38.dp else 44.dp),
        shape = CircleShape,
        elevation = GlassElevation.UltraThin,
        accentTint = tint,
        onClick = onClick,
        enabled = enabled,
        contentPadding = PaddingValues(
            horizontal = if (compact) 12.dp else 16.dp,
            vertical = if (compact) 7.dp else 10.dp
        )
    ) {
        Row(
            modifier = Modifier.align(Alignment.Center),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(if (compact) 16.dp else 18.dp)
                )
            }
            Text(
                text = label,
                style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** شريط بحث كبسولي زجاجي. */
@Composable
fun LiquidGlassSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    onClear: () -> Unit = { onQueryChange("") }
) {
    val colors = LiquidGlassTheme.colors
    LiquidGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        shape = CircleShape,
        elevation = GlassElevation.Regular,
        highlighted = query.isNotEmpty(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = if (query.isNotEmpty()) colors.accentPrimary else colors.iconMuted,
                modifier = Modifier.size(20.dp)
            )
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = colors.textPrimary,
                        textDirection = TextDirection.Content
                    ),
                    cursorBrush = SolidColor(colors.accentPrimary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions.Default,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            AnimatedVisibility(visible = query.isNotEmpty(), enter = fadeIn(), exit = fadeOut()) {
                LiquidGlassIconButton(
                    icon = Icons.Filled.Clear,
                    contentDescription = "مسح البحث",
                    onClick = onClear,
                    size = 28.dp,
                    tint = colors.textSecondary
                )
            }
        }
    }
}

/** بطاقة بينتو زجاجية (Bento Grid Tile) بهالة ركنية ناعمة وترويسة مرنة. */
@Composable
fun LiquidBentoCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    icon: ImageVector? = null,
    accentTint: Color? = null,
    elevation: GlassElevation = GlassElevation.Regular,
    highlighted: Boolean = false,
    cornerRadius: Dp = 24.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit = {}
) {
    val colors = LiquidGlassTheme.colors
    LiquidGlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius),
        elevation = elevation,
        highlighted = highlighted,
        accentTint = accentTint,
        onClick = onClick,
        enabled = enabled,
        contentPadding = contentPadding
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (icon != null || title != null || trailing != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (icon != null) {
                        LiquidGlassIconOrb(
                            icon = icon,
                            size = 36.dp,
                            tint = accentTint ?: colors.accentPrimary
                        )
                    }
                    if (title != null || subtitle != null) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            if (title != null) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.semantics { heading() }
                                )
                            }
                            if (subtitle != null) {
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                    trailing?.invoke()
                }
            }
            content()
        }
    }
}

/** بلاطة بينتو إحصائية مدمجة (أيقونة + قيمة رقمية + تسمية). */
@Composable
fun LiquidBentoMetricTile(
    icon: ImageVector,
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    sublabel: String? = null,
    accentColor: Color = LiquidGlassTheme.colors.accentPrimary,
    onClick: (() -> Unit)? = null
) {
    val colors = LiquidGlassTheme.colors
    LiquidGlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        elevation = GlassElevation.Regular,
        accentTint = accentColor,
        onClick = onClick,
        contentPadding = PaddingValues(13.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LiquidGlassIconOrb(icon = icon, size = 32.dp, tint = accentColor)
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!sublabel.isNullOrBlank()) {
                Text(
                    text = sublabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = accentColor,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** صف بينتو يوحّد ارتفاع البلاطات المتجاورة تلقائياً. */
@Composable
fun LiquidBentoRow(
    modifier: Modifier = Modifier,
    spacing: Dp = 10.dp,
    content: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(spacing),
        content = content
    )
}

/** ترويسة قسم داخل الشاشة مع عدّاد اختياري وإجراء جانبي. */
@Composable
fun LiquidGlassSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    countLabel: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val colors = LiquidGlassTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.accentPrimary,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = colors.textPrimary,
            modifier = Modifier.semantics { heading() }
        )
        if (!countLabel.isNullOrBlank()) {
            LiquidGlassCapsule(label = countLabel, compact = true)
        }
        Spacer(Modifier.weight(1f))
        trailing?.invoke()
    }
}

/** مستوى شريط التنبيه الزجاجي. */
enum class GlassNoticeTone { Info, Success, Error }

/** شريط إشعار زجاجي لطيف داخل الشاشات. */
@Composable
fun LiquidGlassNoticeBanner(
    message: String,
    modifier: Modifier = Modifier,
    tone: GlassNoticeTone = GlassNoticeTone.Info,
    onDismiss: (() -> Unit)? = null
) {
    val colors = LiquidGlassTheme.colors
    val accent = when (tone) {
        GlassNoticeTone.Info -> colors.accentSecondary
        GlassNoticeTone.Success -> colors.success
        GlassNoticeTone.Error -> colors.danger
    }
    val icon = when (tone) {
        GlassNoticeTone.Info -> Icons.Outlined.Info
        GlassNoticeTone.Success -> Icons.Outlined.CheckCircle
        GlassNoticeTone.Error -> Icons.Outlined.CloudOff
    }
    LiquidGlassSurface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        elevation = GlassElevation.Elevated,
        accentTint = accent,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textPrimary,
                modifier = Modifier
                    .weight(1f)
                    .semantics { liveRegion = LiveRegionMode.Polite }
            )
            if (onDismiss != null) {
                LiquidGlassIconButton(
                    icon = Icons.Filled.Clear,
                    contentDescription = "إغلاق",
                    onClick = onDismiss,
                    size = 28.dp,
                    tint = colors.textSecondary
                )
            }
        }
    }
}

/** شريط علوي زجاجي نصف شفاف يراعي `statusBarsPadding()` ويدعم تمويه Haze وزر الرجوع أو أيقونة الهوية. */
@Composable
fun LiquidGlassTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    hazeState: HazeState? = LocalLiquidHazeState.current,
    blurEnabled: Boolean = LiquidGlassTheme.state.effectiveBlurEnabled,
    onBack: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null
) {
    val colors = LiquidGlassTheme.colors
    val isOpaqueMode = LiquidGlassTheme.state.isOpaqueMode
    val topBarBackdrop = if (hazeState != null && blurEnabled && !isOpaqueMode) {
        val style = LiquidGlassTheme.hazeStyle(
            colors = colors,
            tintColor = colors.glassTopBar.copy(alpha = if (colors.isDark) 0.52f else 0.62f),
            fallbackColor = colors.glassTopBar,
            blurRadius = 22.dp,
            noiseFactor = if (colors.isDark) 0.06f else 0.03f
        )
        Modifier.hazeEffect(state = hazeState, style = style) {
            this.blurEnabled = true
        }
    } else {
        Modifier.background(colors.glassTopBar)
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(topBarBackdrop)
            .background(
                Brush.verticalGradient(
                    colors = listOf(colors.sheenTop.copy(alpha = colors.sheenTop.alpha * 0.5f), Color.Transparent)
                )
            )
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 58.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when {
                onBack != null -> {
                    LiquidGlassIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "رجوع",
                        onClick = onBack,
                        size = 38.dp,
                        tint = colors.textPrimary
                    )
                }
                leading != null -> leading()
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (actions != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    content = actions
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.75.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            colors.specularTop.copy(alpha = if (colors.isDark) 0.24f else 0.72f),
                            colors.divider,
                            Color.Transparent
                        )
                    )
                )
        )
    }
}

/** عنصر تنقّل في الشريط الزجاجي العائم. */
@Immutable
data class LiquidGlassNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val icon: ImageVector,
    val badgeCount: Int = 0
)

/**
 * الشريط الزجاجي العائم (Floating Glass Dock) — يحوم فوق أسفل الشاشة مع كبسولة نشطة
 * مضيئة وحركة زنبركية خفيفة للأيقونة، متوافق مع العربية RTL والإنجليزية LTR.
 */
@Composable
fun LiquidGlassFloatingBar(
    items: List<LiquidGlassNavItem>,
    currentRoute: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = LocalLiquidHazeState.current,
    blurEnabled: Boolean = LiquidGlassTheme.state.effectiveBlurEnabled
) {
    val colors = LiquidGlassTheme.colors
    val haptics = LocalHapticFeedback.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassSurface(
            modifier = Modifier
                .widthIn(max = 540.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(30.dp),
            elevation = GlassElevation.Dock,
            hazeState = hazeState,
            blurEnabled = blurEnabled,
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    val isSelected = currentRoute == item.route
                    val indicatorColor by animateColorAsState(
                        targetValue = if (isSelected) colors.activePillBg else Color.Transparent,
                        animationSpec = tween(220),
                        label = "dock-indicator"
                    )
                    val tint by animateColorAsState(
                        targetValue = if (isSelected) colors.activePillText else colors.iconMuted,
                        animationSpec = tween(220),
                        label = "dock-tint"
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.10f else 1.0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "dock-icon-scale"
                    )

                    val activeBorder = if (isSelected) {
                        Modifier.border(
                            width = 0.9.dp,
                            brush = LiquidGlassTheme.specularBorderBrush(colors, highlighted = true),
                            shape = RoundedCornerShape(24.dp)
                        )
                    } else {
                        Modifier
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(indicatorColor)
                            .then(activeBorder)
                            .semantics {
                                selected = isSelected
                            }
                            .clickable(role = Role.Tab) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(item.route)
                            }
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Box(contentAlignment = Alignment.TopEnd) {
                                Icon(
                                    imageVector = if (isSelected) item.selectedIcon else item.icon,
                                    contentDescription = null,
                                    tint = tint,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .graphicsLayer {
                                            scaleX = iconScale
                                            scaleY = iconScale
                                        }
                                )
                                if (item.badgeCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) colors.actionBlue else colors.activePillBg)
                                    )
                                }
                            }
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = tint,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/** ألوان موحّدة لحقول `OutlinedTextField` فوق أسطح Liquid Glass. */
@Composable
fun liquidGlassTextFieldColors(): TextFieldColors {
    val colors = LiquidGlassTheme.colors
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colors.glassInput,
        unfocusedContainerColor = colors.glassUltraThin,
        disabledContainerColor = colors.glassUltraThin.copy(alpha = 0.35f),
        focusedBorderColor = colors.accentPrimary,
        unfocusedBorderColor = colors.borderSubtle,
        focusedLabelColor = if (colors.isDark) colors.iconPrimary else colors.accentPrimary,
        unfocusedLabelColor = colors.textSecondary,
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        cursorColor = colors.accentPrimary
    )
}

/** ألوان موحّدة لمفتاح `Switch` ضمن Liquid Glass. */
@Composable
fun liquidGlassSwitchColors(): SwitchColors {
    val colors = LiquidGlassTheme.colors
    return SwitchDefaults.colors(
        checkedThumbColor = Color.White,
        checkedTrackColor = colors.accentPrimary,
        checkedBorderColor = colors.borderAccent,
        uncheckedThumbColor = colors.textSecondary,
        uncheckedTrackColor = colors.glassChip,
        uncheckedBorderColor = colors.borderSubtle
    )
}

/**
 * معدِّل `liquidGlass` الخفيف لتطبيق الزجاج السائل على أي حاوية Compose:
 * يستخدم تمويه Haze الخلفي الحقيقي على Android 12+ ويتراجع تلقائياً إلى سطح
 * معتم نظيف عند تفعيل `GlassStyle.SIMPLE_OPAQUE` أو `reduceTransparency` أو غياب [LocalLiquidHazeState].
 */
fun Modifier.liquidGlass(
    shape: Shape = RoundedCornerShape(24.dp),
    tintColor: Color? = null,
    blurRadius: Dp = 20.dp,
    borderWidth: Dp = 1.dp
): Modifier = composed {
    val palette = LocalLiquidPalette.current
    val hazeState = LocalLiquidHazeState.current
    val isOpaque = palette.glassStyle == GlassStyle.SIMPLE_OPAQUE ||
        palette.reduceTransparency ||
        LiquidGlassTheme.state.isOpaqueMode
    val canBlur = hazeState != null && LiquidGlassTheme.state.effectiveBlurEnabled && !isOpaque
    val resolvedSurface = when {
        tintColor != null && isOpaque -> tintColor.copy(alpha = 1f)
        tintColor != null -> tintColor
        else -> palette.glassSurface
    }
    val backdrop = if (canBlur && hazeState != null) {
        val style = HazeStyle(
            backgroundColor = palette.bgTop,
            tint = HazeTint(resolvedSurface),
            blurRadius = blurRadius,
            noiseFactor = if (palette.isDark) 0.07f else 0.04f,
            fallbackTint = HazeTint(resolvedSurface)
        )
        Modifier.hazeEffect(state = hazeState, style = style) {
            this.blurEnabled = true
        }
    } else {
        Modifier.background(resolvedSurface, shape)
    }

    this
        .clip(shape)
        .then(backdrop)
        .border(
            width = borderWidth,
            brush = Brush.verticalGradient(
                colors = listOf(palette.glassBorderTop, palette.glassBorderBottom)
            ),
            shape = shape
        )
}

/** عنصر إجراء سريع داخل [LiquidQuickActionsOverlay]. */
@Immutable
data class QuickActionItem(
    val title: String,
    val icon: ImageVector,
    val accentColor: Color,
    val onClick: () -> Unit
)

/** كبسولة تبويب/تصفية أفقية تعتمد اللون الأصفر الليموني (`activePillBg`) للعنصر النشط. */
@Composable
fun LiquidPillTab(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLiquidPalette.current
    val bgColor by animateColorAsState(
        targetValue = if (selected) palette.activePillBg else palette.inactivePillBg,
        animationSpec = tween(200),
        label = "pill-tab-bg"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) palette.activePillText else palette.primaryText,
        animationSpec = tween(200),
        label = "pill-tab-text"
    )
    val borderBrush = if (selected) {
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.65f), palette.activePillBg)
        )
    } else {
        Brush.verticalGradient(
            listOf(palette.glassBorderTop, palette.glassBorderBottom)
        )
    }

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(bgColor)
            .border(width = 1.dp, brush = borderBrush, shape = CircleShape)
            .semantics { this.selected = selected }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = LocalIndication.current,
                role = Role.Tab,
                onClick = onClick
            )
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            color = textColor,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * بطاقة بينتو زجاجية ملوّنة (`bentoEmerald`, `bentoBlue`, `bentoPurple`, `bentoGold`)
 * بتمويه خلفي حقيقي، لمعان علوي ناعم، وحافة مضيئة مع ارتداد ضغط لمسي.
 */
@Composable
fun BentoGlassCard(
    tintColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalLiquidPalette.current
    val hazeState = LocalLiquidHazeState.current
    val isOpaque = palette.glassStyle == GlassStyle.SIMPLE_OPAQUE ||
        palette.reduceTransparency ||
        LiquidGlassTheme.state.isOpaqueMode
    val canBlur = hazeState != null && LiquidGlassTheme.state.effectiveBlurEnabled && !isOpaque

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.976f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "bento-card-scale"
    )

    val resolvedTint = if (isOpaque) tintColor.copy(alpha = 1f) else tintColor
    val liveBlurTint = tintColor.copy(alpha = (tintColor.alpha * 0.88f).coerceIn(0.62f, 0.92f))
    val backdrop = if (canBlur && hazeState != null) {
        val style = HazeStyle(
            backgroundColor = palette.bgTop,
            tint = HazeTint(liveBlurTint),
            blurRadius = 22.dp,
            noiseFactor = if (palette.isDark) 0.07f else 0.04f,
            fallbackTint = HazeTint(resolvedTint)
        )
        Modifier.hazeEffect(state = hazeState, style = style) {
            this.blurEnabled = true
        }
    } else {
        Modifier.background(resolvedTint, shape)
    }

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (palette.isDark) 14.dp else 10.dp,
                shape = shape,
                clip = false,
                ambientColor = tintColor.copy(alpha = 0.35f),
                spotColor = tintColor.copy(alpha = 0.40f)
            )
            .clip(shape)
            .then(backdrop)
            .drawBehind {
                if (!isOpaque) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.22f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.10f)
                            )
                        )
                    )
                }
            }
            .border(
                width = 1.1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.48f),
                        Color.White.copy(alpha = 0.14f)
                    )
                ),
                shape = shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick
            )
            .padding(contentPadding),
        content = content
    )
}

/** حالة فارغة زجاجية أنيقة مع زر إجراء أساسي. */
@Composable
fun LiquidEmptyState(
    title: String,
    subtitle: String,
    ctaText: String,
    onCtaClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLiquidPalette.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .liquidGlass(shape = RoundedCornerShape(28.dp))
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(palette.actionBlue.copy(alpha = 0.18f))
                .border(1.dp, palette.glassBorderTop, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Folder,
                contentDescription = null,
                tint = palette.actionBlue,
                modifier = Modifier.size(26.dp)
            )
        }
        Text(
            text = title,
            color = palette.primaryText,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Text(
            text = subtitle,
            color = palette.secondaryText,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(4.dp))
        LiquidGlassActionButton(
            label = ctaText,
            icon = Icons.Rounded.Add,
            onClick = onCtaClick
        )
    }
}

/** قائمة إجراءات سريعة زجاجية منبثقة فوق الشاشة (تُغلق تلقائياً عند النقر خارجها أو على أي إجراء). */
@Composable
fun LiquidQuickActionsOverlay(
    visible: Boolean,
    actions: List<QuickActionItem>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    bottomClearance: Dp = 96.dp
) {
    val palette = LocalLiquidPalette.current
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(180)),
        exit = fadeOut(animationSpec = tween(150)),
        modifier = modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (palette.isDark) 0.56f else 0.30f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(180)) + slideInVertically(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    initialOffsetY = { it / 3 }
                ),
                exit = fadeOut(tween(140)) + slideOutVertically(
                    animationSpec = tween(140),
                    targetOffsetY = { it / 4 }
                ),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, bottom = bottomClearance)
                    .widthIn(max = 420.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(
                            shape = RoundedCornerShape(28.dp),
                            tintColor = if (palette.isDark) Color(0xD9211A3D) else Color(0xF0FFFFFF),
                            blurRadius = 26.dp
                        )
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    actions.forEach { action ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(action.accentColor.copy(alpha = if (palette.isDark) 0.16f else 0.10f))
                                .border(
                                    width = 0.85.dp,
                                    color = action.accentColor.copy(alpha = 0.34f),
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = LocalIndication.current,
                                    role = Role.Button,
                                    onClick = {
                                        onDismiss()
                                        action.onClick()
                                    }
                                )
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(action.accentColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = action.icon,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = action.title,
                                color = palette.primaryText,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

/** شريط الإجراءات الزجاجي العائم الثنائي (زر إنشاء/قائمة بالليموني + زر تحليل لقطة الشاشة الزجاجي). */
@Composable
fun FloatingGlassDock(
    isMenuExpanded: Boolean,
    onPrimaryActionClick: () -> Unit,
    onSecondaryActionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLiquidPalette.current
    val rotation by animateFloatAsState(
        targetValue = if (isMenuExpanded) 45f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "floating-dock-rotation"
    )
    val primaryDesc = translate(if (isMenuExpanded) "إغلاق قائمة الإجراءات" else "إجراء سريع جديد")
    val secondaryDesc = translate("تحليل لقطة شاشة UI")

    Row(
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .liquidGlass(shape = CircleShape, blurRadius = 28.dp)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(palette.activePillBg)
                .border(1.dp, Color.White.copy(alpha = 0.55f), CircleShape)
                .semantics { contentDescription = primaryDesc }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = LocalIndication.current,
                    role = Role.Button,
                    onClick = onPrimaryActionClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = palette.activePillText,
                modifier = Modifier
                    .size(28.dp)
                    .graphicsLayer { rotationZ = rotation }
            )
        }
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(palette.inactivePillBg)
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(listOf(palette.glassBorderTop, palette.glassBorderBottom)),
                    shape = CircleShape
                )
                .semantics { contentDescription = secondaryDesc }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = LocalIndication.current,
                    role = Role.Button,
                    onClick = onSecondaryActionClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.ImageSearch,
                contentDescription = null,
                tint = palette.primaryText,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

