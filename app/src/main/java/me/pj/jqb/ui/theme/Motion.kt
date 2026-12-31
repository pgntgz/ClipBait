package me.pj.jqb.ui.theme

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import me.pj.jqb.ui.components.tickHaptic

/**
 * MD3 Expressive spring motion tokens for Q-弹 tactile interactions.
 */
object Motion {
    fun <T> spatialFast(): SpringSpec<T> = spring(dampingRatio = 0.85f, stiffness = 900f)
    fun <T> spatialDefault(): SpringSpec<T> = spring(dampingRatio = 0.86f, stiffness = 460f)
    fun <T> spatialSlow(): SpringSpec<T> = spring(dampingRatio = 0.88f, stiffness = 260f)

    // Expressive bouncy specs (Q-弹 focal elements: cards, chips, pills, buttons)
    fun <T> expressiveFast(): SpringSpec<T> = spring(dampingRatio = 0.58f, stiffness = 680f)
    fun <T> expressiveDefault(): SpringSpec<T> = spring(dampingRatio = 0.72f, stiffness = 360f)
    fun <T> expressiveSlow(): SpringSpec<T> = spring(dampingRatio = 0.78f, stiffness = 200f)

    // Effects (opacity, color) — no overshoot
    fun <T> effectsFast(): SpringSpec<T> = spring(dampingRatio = 1f, stiffness = 1800f)
    fun <T> effectsDefault(): SpringSpec<T> = spring(dampingRatio = 1f, stiffness = 900f)
}

/**
 * Springy press-scale feedback for interactive surfaces, buttons, and cards.
 */
fun Modifier.pressScale(
    interactionSource: InteractionSource,
    targetScale: Float = 0.955f,
    enabled: Boolean = true
): Modifier = composed {
    if (!enabled) return@composed this
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) targetScale else 1f,
        animationSpec = Motion.expressiveFast(),
        label = "pressScale"
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Bouncy combined clickable modifier that adds Q-弹 spring squish + crisp haptics on tap & long-press.
 */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.bouncyCombinedClickable(
    hapticEnabled: Boolean = true,
    bouncyEnabled: Boolean = true,
    targetScale: Float = 0.96f,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
): Modifier = composed {
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    this
        .pressScale(
            interactionSource = interactionSource,
            targetScale = targetScale,
            enabled = bouncyEnabled
        )
        .combinedClickable(
            interactionSource = interactionSource,
            indication = androidx.compose.foundation.LocalIndication.current,
            onClick = {
                view.tickHaptic(enabled = hapticEnabled)
                onClick()
            },
            onLongClick = onLongClick?.let { handler ->
                {
                    view.tickHaptic(enabled = hapticEnabled, confirm = true)
                    handler()
                }
            }
        )
}
