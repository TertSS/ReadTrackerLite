package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

/**
 * Crisp GPU press-scale feedback for buttons, cards, chips, and tiles without intercepting gestures.
 */
@Composable
fun Modifier.springPressScale(
    interactionSource: InteractionSource,
    enabled: Boolean,
    pressedScale: Float = 0.96f,
): Modifier {
    if (!enabled) return this
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = 850f,
        ),
        label = "spring_press_scale",
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Vertical scroll container with vertical overscroll pull/stretch physics disabled across all screens.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PhysicsVerticalOverscrollContainer(
    @Suppress("UNUSED_PARAMETER") enabled: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
        Box(modifier = modifier) {
            content()
        }
    }
}

