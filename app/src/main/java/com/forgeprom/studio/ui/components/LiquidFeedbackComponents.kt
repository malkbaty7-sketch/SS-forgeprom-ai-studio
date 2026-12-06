package com.forgeprom.studio.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.forgeprom.studio.ui.i18n.Text
import com.forgeprom.studio.ui.theme.LiquidGlassTheme
import com.forgeprom.studio.ui.theme.LocalLiquidPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** رسالة Toast زجاجية قصيرة بنبرة واضحة. */
data class LiquidToastMessage(
    val id: Long,
    val message: String,
    val tone: GlassNoticeTone = GlassNoticeTone.Info
)

/** متحكم بسيط لرسائل الزجاج؛ مستقل عن ViewModel ولا يغيّر طبقة البيانات. */
class LiquidToastController {
    private val _message = MutableStateFlow<LiquidToastMessage?>(null)
    val message: StateFlow<LiquidToastMessage?> = _message.asStateFlow()
    private var nextId = 0L

    fun show(
        message: String,
        tone: GlassNoticeTone = GlassNoticeTone.Info
    ) {
        if (message.isBlank()) return
        nextId += 1
        _message.value = LiquidToastMessage(nextId, message, tone)
    }

    fun dismiss() {
        _message.value = null
    }

    fun showSuccess(message: String) = show(message, GlassNoticeTone.Success)

    fun showError(message: String) = show(message, GlassNoticeTone.Error)
}

val LocalLiquidToast = staticCompositionLocalOf { LiquidToastController() }

/** شريط Toast زجاجي يظهر فوق الحافة السفلية ويختفي تلقائياً. */
@Composable
fun LiquidToastHost(
    controller: LiquidToastController,
    modifier: Modifier = Modifier,
    bottomPadding: Dp = 96.dp
) {
    val message by controller.message.collectAsState()
    LaunchedEffect(message?.id) {
        if (message != null) {
            delay(2_800)
            controller.dismiss()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = bottomPadding),
        contentAlignment = Alignment.BottomCenter
    ) {
        AnimatedVisibility(
            visible = message != null,
            enter = fadeIn(tween(180)) + slideInVertically(tween(220)) { it / 2 },
            exit = fadeOut(tween(140)) + slideOutVertically(tween(160)) { it / 3 }
        ) {
            message?.let { current ->
                LiquidToast(
                    message = current.message,
                    tone = current.tone,
                    onDismiss = controller::dismiss,
                    modifier = Modifier.widthIn(max = 520.dp)
                )
            }
        }
    }
}

@Composable
fun LiquidToast(
    message: String,
    modifier: Modifier = Modifier,
    tone: GlassNoticeTone = GlassNoticeTone.Info,
    onDismiss: (() -> Unit)? = null
) {
    val palette = LiquidGlassTheme.colors
    val accent = when (tone) {
        GlassNoticeTone.Info -> palette.actionBlue
        GlassNoticeTone.Success -> palette.success
        GlassNoticeTone.Error -> palette.danger
    }
    val icon = when (tone) {
        GlassNoticeTone.Info -> Icons.Outlined.Info
        GlassNoticeTone.Success -> Icons.Outlined.CheckCircle
        GlassNoticeTone.Error -> Icons.Outlined.CloudOff
    }
    LiquidGlassSurface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        elevation = GlassElevation.Elevated,
        accentTint = accent,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            horizontal = 14.dp,
            vertical = 11.dp
        )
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
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = message,
                color = palette.textPrimary,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier
                    .weight(1f)
                    .semantics { liveRegion = LiveRegionMode.Polite }
            )
            if (onDismiss != null) {
                LiquidGlassIconButton(
                    icon = Icons.Filled.Clear,
                    contentDescription = "إغلاق التنبيه",
                    onClick = onDismiss,
                    size = 28.dp,
                    tint = palette.textSecondary
                )
            }
        }
    }
}

/** هالة تحميل زجاجية بشيمر خفيف؛ تُركّب فقط أثناء العمل لتقليل كلفة الرسم. */
@Composable
fun GlassShimmer(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    height: Dp = 86.dp
) {
    val palette = LiquidGlassTheme.colors
    val transition = rememberInfiniteTransition(label = "glass-shimmer")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1_450, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "glass-shimmer-progress"
    )
    val highlight = if (palette.isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.46f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .liquidGlass(shape = shape, blurRadius = 18.dp)
            .drawWithCache {
                val width = size.width
                val travel = width * 2.4f
                val start = -width + progress * travel
                val brush = Brush.linearGradient(
                    colors = listOf(Color.Transparent, highlight, Color.Transparent),
                    start = Offset(start, 0f),
                    end = Offset(start + width * 0.58f, size.height)
                )
                onDrawBehind { drawRect(brush) }
            }
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Box(
                Modifier
                    .fillMaxWidth(0.42f)
                    .height(12.dp)
                    .clip(CircleShape)
                    .background(palette.textPrimary.copy(alpha = 0.14f))
            )
            Box(
                Modifier
                    .fillMaxWidth(0.78f)
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(palette.textPrimary.copy(alpha = 0.10f))
            )
            Box(
                Modifier
                    .fillMaxWidth(0.60f)
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(palette.textPrimary.copy(alpha = 0.08f))
            )
        }
    }
}

/** نافذة تأكيد زجاجية صغيرة للحذف والاستعادة والعمليات الحساسة. */
@Composable
fun LiquidDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    confirmEnabled: Boolean = true,
    destructive: Boolean = false
) {
    val palette = LiquidGlassTheme.colors
    val haptics = LocalHapticFeedback.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (palette.isDark) 0.62f else 0.34f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.Center
        ) {
            LiquidGlassSurface(
                modifier = modifier
                    .widthIn(max = 430.dp)
                    .fillMaxWidth()
                    .padding(22.dp),
                shape = RoundedCornerShape(28.dp),
                elevation = GlassElevation.Elevated,
                accentTint = if (destructive) palette.danger else palette.accentPrimary,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(22.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = title,
                        color = palette.textPrimary,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = text,
                        color = palette.textSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LiquidGlassSecondaryButton(
                            label = "إلغاء",
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f)
                        )
                        if (destructive) {
                            LiquidGlassSecondaryButton(
                                label = confirmLabel,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onConfirm()
                                },
                                enabled = confirmEnabled,
                                tint = palette.danger,
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            LiquidGlassActionButton(
                                label = confirmLabel,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onConfirm()
                                },
                                enabled = confirmEnabled,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun <T> kotlinx.coroutines.flow.StateFlow<T>.collectAsStateSafely() =
    androidx.compose.runtime.collectAsState(value)
