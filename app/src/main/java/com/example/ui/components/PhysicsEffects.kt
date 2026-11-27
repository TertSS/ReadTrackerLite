package com.example.ui.components

import androidx.compose.animation.core.Animatable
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs

private fun rubberBandStretch(rawPull: Float, maxPullPx: Float): Float {
    if (rawPull == 0f || maxPullPx <= 0f) return 0f
    val absPull = abs(rawPull)
    val damped = (absPull * maxPullPx) / (absPull + maxPullPx * 1.55f)
    return if (rawPull > 0f) damped else -damped
}

private fun inverseRubberBandStretch(visual: Float, maxPullPx: Float): Float {
    if (visual == 0f || maxPullPx <= 0f) return 0f
    val absV = abs(visual).coerceAtMost(maxPullPx * 0.96f)
    val raw = (1.55f * maxPullPx * absV) / (maxPullPx - absV)
    return if (visual > 0f) raw else -raw
}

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
 * Smooth edge-stretch overscroll physics for scrollable screens (LazyColumn / verticalScroll).
 * Anchors stretch cleanly to top or bottom edge on pull and settles smoothly without floaty fling kicks.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PhysicsVerticalOverscrollContainer(
    enabled: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    if (!enabled) {
        Box(modifier = modifier) {
            content()
        }
        return
    }

    val density = LocalDensity.current
    val maxPullPx = remember(density) { with(density) { 18.dp.toPx() } }
    val scope = rememberCoroutineScope()
    val settleAnim = remember { Animatable(0f) }

    var currentOffset by remember { mutableFloatStateOf(0f) }

    val connection = remember(maxPullPx) {
        object : NestedScrollConnection {
            private var rawPull = 0f
            private var settleJob: Job? = null

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput || rawPull == 0f) {
                    return Offset.Zero
                }
                val pullingBack = (rawPull > 0f && available.y < 0f) || (rawPull < 0f && available.y > 0f)
                if (!pullingBack) return Offset.Zero

                settleJob?.cancel()
                val newRaw = if (rawPull > 0f) {
                    (rawPull + available.y).coerceAtLeast(0f)
                } else {
                    (rawPull + available.y).coerceAtMost(0f)
                }
                val consumedY = newRaw - rawPull
                rawPull = newRaw
                currentOffset = rubberBandStretch(rawPull, maxPullPx)
                return Offset(0f, consumedY)
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (source != NestedScrollSource.UserInput || abs(available.y) < 0.01f) {
                    return Offset.Zero
                }
                settleJob?.cancel()
                if (rawPull == 0f && currentOffset != 0f) {
                    rawPull = inverseRubberBandStretch(currentOffset, maxPullPx)
                }
                rawPull += available.y
                currentOffset = rubberBandStretch(rawPull, maxPullPx)
                return Offset(0f, available.y)
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                rawPull = 0f
                if (abs(currentOffset) <= 0.25f) {
                    currentOffset = 0f
                    return Velocity.Zero
                }
                settleJob?.cancel()
                val startOffset = currentOffset
                settleJob = scope.launch {
                    settleAnim.snapTo(startOffset)
                    settleAnim.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(
                            dampingRatio = 0.90f,
                            stiffness = 560f,
                        ),
                    ) {
                        currentOffset = value
                    }
                    currentOffset = 0f
                }
                return available
            }
        }
    }

    CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
        Box(
            modifier = modifier
                .clipToBounds()
                .nestedScroll(connection),
        ) {
            Box(
                modifier = Modifier.graphicsLayer {
                    val fraction = (abs(currentOffset) / maxPullPx).coerceIn(0f, 1f)
                    if (fraction > 0.001f) {
                        scaleY = 1f + 0.028f * fraction
                        translationY = currentOffset * 0.45f
                        transformOrigin = if (currentOffset >= 0f) {
                            TransformOrigin(0.5f, 0f)
                        } else {
                            TransformOrigin(0.5f, 1f)
                        }
                    }
                },
            ) {
                content()
            }
        }
    }
}
