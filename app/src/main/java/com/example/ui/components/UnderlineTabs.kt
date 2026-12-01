package com.example.ui.components

import androidx.compose.animation.core.FloatSpringSpec
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LibraryTab
import com.example.data.settings.StatusDividerPosition
import com.example.ui.theme.LocalAppDesign
import com.example.ui.theme.LocalSmoothPhysics
import com.example.ui.theme.editorialMonoStyle
import kotlinx.coroutines.flow.first
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

private data class TabBounds(
    val leftPx: Int = 0,
    val widthPx: Int = 0,
)

private suspend fun runSpringLoop(
    springSpec: FloatSpringSpec,
    initialValue: Float,
    targetProvider: () -> Float,
    canRun: () -> Boolean = { true },
    onPaused: () -> Float = { initialValue },
    onStep: (value: Float, delta: Float) -> Unit,
    stopThreshold: Float = 0.0005f,
    velocityThreshold: Float = 0.002f,
) {
    var value = initialValue
    var velocity = 0f
    var lastFrameNanos = 0L

    while (true) {
        if (!canRun()) {
            snapshotFlow { canRun() }.first { it }
            value = onPaused()
            velocity = 0f
            lastFrameNanos = 0L
        }

        val target = targetProvider()
        if (abs(target - value) < stopThreshold && abs(velocity) < velocityThreshold) {
            if (value != target) {
                val diff = target - value
                value = target
                onStep(value, diff)
            }
            velocity = 0f
            lastFrameNanos = 0L
            snapshotFlow {
                val can = canRun()
                val nextTarget = targetProvider()
                can && abs(nextTarget - value) >= stopThreshold
            }.first { it }
            continue
        }

        withFrameNanos { frameNanos ->
            if (!canRun()) return@withFrameNanos
            val currentTarget = targetProvider()
            val dtNanos = if (lastFrameNanos == 0L) {
                8_333_333L
            } else {
                (frameNanos - lastFrameNanos).coerceIn(1_000_000L, 32_000_000L)
            }
            lastFrameNanos = frameNanos
            val prev = value
            val nextVal = springSpec.getValueFromNanos(dtNanos, prev, currentTarget, velocity)
            val nextVel = springSpec.getVelocityFromNanos(dtNanos, prev, currentTarget, velocity)
            value = nextVal
            velocity = nextVel
            onStep(nextVal, nextVal - prev)
        }
    }
}

@Composable
fun UnderlineStatusTabs(
    selectedTab: LibraryTab,
    onSelectTab: (LibraryTab) -> Unit,
    modifier: Modifier = Modifier,
    tabs: List<LibraryTab> = LibraryTab.entries,
    dividerPosition: StatusDividerPosition = StatusDividerPosition.BOTTOM,
    smoothPhysics: Boolean = LocalSmoothPhysics.current,
    pagerPositionProvider: (() -> Float)? = null,
) {
    val design = LocalAppDesign.current
    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    val tabCount = tabs.size
    val bounds = remember(tabCount) {
        mutableStateListOf<TabBounds>().apply {
            repeat(tabCount) { add(TabBounds()) }
        }
    }
    var viewportWidthPx by remember { mutableIntStateOf(0) }
    val isNoAi = design.isNoAi
    val outerPadDp = if (isNoAi) 11.dp else 6.dp
    val outerPadPx = with(density) { outerPadDp.roundToPx() }
    val itemHorizontalPadDp = if (isNoAi) 9.dp else 10.dp
    val horizontalPadPx = with(density) { itemHorizontalPadDp.roundToPx() }
    val edgeMarginPx = with(density) { (if (isNoAi) 20.dp else 16.dp).toPx() }
    val fadePx = with(density) { 14.dp.toPx() }
    val indicatorHeightPx = with(density) { (if (isNoAi) 2.dp else 2.4.dp).toPx() }
    val indicatorCornerPx = with(density) { (if (isNoAi) 0.dp else 2.dp).toPx() }

    val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)
    val currentSelectedIndex by rememberUpdatedState(selectedIndex)
    val currentProvider by rememberUpdatedState(pagerPositionProvider)

    // Continuous velocity-preserving spring states for elastic underline & smooth scroll physics
    var leadPos by remember { mutableFloatStateOf(selectedIndex.toFloat()) }
    var trailPos by remember { mutableFloatStateOf(selectedIndex.toFloat()) }

    fun readTargetTabPos(): Float {
        val rawPos = currentProvider?.invoke() ?: currentSelectedIndex.toFloat()
        return rawPos.coerceIn(0f, (tabCount - 1).toFloat())
    }

    fun computeTargetScroll(): Float? {
        val pos = readTargetTabPos()
        val lowerIdx = floor(pos).toInt().coerceIn(0, tabCount - 1)
        val upperIdx = (lowerIdx + 1).coerceIn(0, tabCount - 1)
        val fraction = (pos - lowerIdx).coerceIn(0f, 1f)
        val b0 = bounds[lowerIdx]
        val b1 = bounds[upperIdx]
        val maxScroll = scrollState.maxValue.toFloat()
        val vp = viewportWidthPx.toFloat()
        if (vp <= 0f || b0.widthPx <= 0 || b1.widthPx <= 0) {
            return null
        }
        if (maxScroll <= 0f) {
            return 0f
        }
        val tabLeft = outerPadPx + b0.leftPx + (b1.leftPx - b0.leftPx) * fraction
        val tabWidth = b0.widthPx + (b1.widthPx - b0.widthPx) * fraction
        val tabRight = tabLeft + tabWidth
        val tabCenter = tabLeft + tabWidth * 0.5f

        // Keep early tabs ("Все", "Читаю", "В планах") stationary while they fit comfortably,
        // and only start scrolling the strip once the active tab passes the viewport midpoint
        // (adaptively scaling to any screen width and font size).
        val centered = (tabCenter - vp * 0.5f).coerceIn(0f, maxScroll)
        val minVisibleScroll = (tabRight + edgeMarginPx - vp).coerceIn(0f, maxScroll)
        val maxVisibleScroll = (tabLeft - edgeMarginPx).coerceIn(0f, maxScroll)
        return if (minVisibleScroll <= maxVisibleScroll) {
            centered.coerceIn(minVisibleScroll, maxVisibleScroll)
        } else {
            centered
        }
    }

    LaunchedEffect(smoothPhysics) {
        if (!smoothPhysics) {
            snapshotFlow { readTargetTabPos() }.collect { pos ->
                leadPos = pos
                trailPos = pos
            }
        } else {
            runSpringLoop(
                springSpec = FloatSpringSpec(
                    dampingRatio = 0.85f,
                    stiffness = 780f,
                    visibilityThreshold = 0.0005f,
                ),
                initialValue = leadPos,
                targetProvider = ::readTargetTabPos,
                onStep = { value, _ -> leadPos = value },
            )
        }
    }

    LaunchedEffect(smoothPhysics) {
        if (!smoothPhysics) return@LaunchedEffect
        runSpringLoop(
            springSpec = FloatSpringSpec(
                dampingRatio = 0.88f,
                stiffness = 420f,
                visibilityThreshold = 0.0005f,
            ),
            initialValue = trailPos,
            targetProvider = ::readTargetTabPos,
            onStep = { value, _ -> trailPos = value },
        )
    }

    LaunchedEffect(scrollState, smoothPhysics) {
        val initialTarget = snapshotFlow { computeTargetScroll() }.first { it != null } ?: 0f
        val snappedInit = initialTarget.roundToInt()
        scrollState.scrollTo(snappedInit)
        if (!smoothPhysics) {
            snapshotFlow { computeTargetScroll() }.collect { target ->
                if (target != null && !scrollState.isScrollInProgress) {
                    scrollState.scrollTo(target.roundToInt())
                }
            }
        } else {
            runSpringLoop(
                springSpec = FloatSpringSpec(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = 380f,
                    visibilityThreshold = 0.5f,
                ),
                initialValue = snappedInit.toFloat(),
                targetProvider = { computeTargetScroll() ?: scrollState.value.toFloat() },
                canRun = { !scrollState.isScrollInProgress && computeTargetScroll() != null },
                onPaused = { scrollState.value.toFloat() },
                onStep = { _, delta ->
                    if (delta != 0f && !scrollState.isScrollInProgress) {
                        scrollState.dispatchRawDelta(delta)
                    }
                },
                stopThreshold = 0.25f,
                velocityThreshold = 1.5f,
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(design.backgroundColor),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { viewportWidthPx = it.width }
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .drawWithContent {
                    drawContent()
                    val w = size.width
                    val h = size.height
                    if (w > fadePx * 2f && scrollState.maxValue > 0) {
                        val leftFade = (scrollState.value.toFloat() / fadePx).coerceIn(0f, 1f)
                        val rightFade = ((scrollState.maxValue - scrollState.value).toFloat() / fadePx).coerceIn(0f, 1f)
                        if (leftFade > 0.01f) {
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 1f - leftFade),
                                        Color.Black,
                                    ),
                                    startX = 0f,
                                    endX = fadePx,
                                ),
                                topLeft = Offset.Zero,
                                size = Size(fadePx, h),
                                blendMode = BlendMode.DstIn,
                            )
                        }
                        if (rightFade > 0.01f) {
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Black,
                                        Color.Black.copy(alpha = 1f - rightFade),
                                    ),
                                    startX = w - fadePx,
                                    endX = w,
                                ),
                                topLeft = Offset(w - fadePx, 0f),
                                size = Size(fadePx, h),
                                blendMode = BlendMode.DstIn,
                            )
                        }
                    }
                }
                .horizontalScroll(scrollState)
                .padding(horizontal = outerPadDp),
        ) {
            Column(
                modifier = Modifier.drawBehind {
                    val leftPos = minOf(leadPos, trailPos).coerceIn(0f, (tabCount - 1).toFloat())
                    val rightPos = maxOf(leadPos, trailPos).coerceIn(0f, (tabCount - 1).toFloat())

                    fun interpEdge(p: Float, isRightEdge: Boolean): Float? {
                        val lIdx = floor(p).toInt().coerceIn(0, tabCount - 1)
                        val uIdx = (lIdx + 1).coerceIn(0, tabCount - 1)
                        val f = (p - lIdx).coerceIn(0f, 1f)
                        val b0 = bounds[lIdx]
                        val b1 = bounds[uIdx]
                        if (b0.widthPx <= 0 || b1.widthPx <= 0) return null
                        val e0 = if (isRightEdge) {
                            (b0.leftPx + b0.widthPx - horizontalPadPx).toFloat()
                        } else {
                            (b0.leftPx + horizontalPadPx).toFloat()
                        }
                        val e1 = if (isRightEdge) {
                            (b1.leftPx + b1.widthPx - horizontalPadPx).toFloat()
                        } else {
                            (b1.leftPx + horizontalPadPx).toFloat()
                        }
                        return e0 + (e1 - e0) * f
                    }

                    val barStart = interpEdge(leftPos, isRightEdge = false)
                    val barEnd = interpEdge(rightPos, isRightEdge = true)
                    if (barStart != null && barEnd != null) {
                        val width = (barEnd - barStart).coerceAtLeast(12f)
                        drawRoundRect(
                            color = design.accent,
                            topLeft = Offset(barStart, size.height - indicatorHeightPx),
                            size = Size(width, indicatorHeightPx),
                            cornerRadius = CornerRadius(indicatorCornerPx, indicatorCornerPx),
                        )
                    }
                },
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                ) {
                    tabs.forEachIndexed { idx, tab ->
                        UnderlineTabItem(
                            tab = tab,
                            index = idx,
                            isSelected = tab == selectedTab,
                            activeColor = if (isNoAi) design.foregroundColor else design.accent,
                            mutedColor = design.mutedTextColor,
                            isNoAi = isNoAi,
                            horizontalPadDp = itemHorizontalPadDp,
                            smoothPhysics = smoothPhysics,
                            positionProvider = {
                                (leadPos + trailPos) * 0.5f
                            },
                            onPositioned = { newBounds ->
                                if (bounds[idx] != newBounds) {
                                    bounds[idx] = newBounds
                                }
                            },
                            onClick = { onSelectTab(tab) },
                        )
                    }
                }

                if (!isNoAi) {
                    Spacer(modifier = Modifier.height(2.4.dp))
                }
            }
        }

        if (dividerPosition == StatusDividerPosition.BOTTOM) {
            HorizontalDivider(
                thickness = if (isNoAi) 1.dp else 0.7.dp,
                color = design.dividerColor,
            )
        }
    }
}

@Composable
private fun UnderlineTabItem(
    tab: LibraryTab,
    index: Int,
    isSelected: Boolean,
    activeColor: Color,
    mutedColor: Color,
    isNoAi: Boolean,
    horizontalPadDp: androidx.compose.ui.unit.Dp,
    smoothPhysics: Boolean,
    positionProvider: () -> Float,
    onPositioned: (TabBounds) -> Unit,
    onClick: () -> Unit,
) {
    val currentProvider by rememberUpdatedState(positionProvider)
    val selectionFraction by remember(index) {
        derivedStateOf {
            (1f - abs(currentProvider() - index)).coerceIn(0f, 1f)
        }
    }
    val interactionSource = remember { MutableInteractionSource() }
    val baseStyle = if (isNoAi) {
        editorialMonoStyle().copy(
            fontSize = 15.sp,
            letterSpacing = 0.sp,
            platformStyle = PlatformTextStyle(includeFontPadding = false),
        )
    } else {
        MaterialTheme.typography.labelLarge.copy(
            fontSize = 13.sp,
            platformStyle = PlatformTextStyle(includeFontPadding = false),
        )
    }

    Box(
        contentAlignment = if (isNoAi) Alignment.BottomCenter else Alignment.Center,
        modifier = Modifier
            .then(if (isNoAi) Modifier.heightIn(min = 48.dp) else Modifier)
            .onGloballyPositioned { coords ->
                onPositioned(
                    TabBounds(
                        leftPx = coords.positionInParent().x.roundToInt(),
                        widthPx = coords.size.width,
                    ),
                )
            }
            .testTag("tab_${tab.name.lowercase()}")
            .springPressScale(
                interactionSource = interactionSource,
                enabled = smoothPhysics,
                pressedScale = 0.94f,
            )
            .clip(RoundedCornerShape(6.dp))
            .semantics { selected = isSelected }
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(
                start = horizontalPadDp,
                end = horizontalPadDp,
                top = if (isNoAi) 8.dp else 0.dp,
                bottom = if (isNoAi) 9.dp else 5.dp,
            ),
    ) {
        Text(
            text = tab.label,
            style = baseStyle.copy(
                fontWeight = FontWeight.Normal.let { if (isNoAi) it else FontWeight.Medium },
            ),
            color = mutedColor,
            maxLines = 1,
            modifier = Modifier.graphicsLayer {
                alpha = 1f - selectionFraction
            },
        )
        Text(
            text = tab.label,
            style = baseStyle.copy(
                fontWeight = if (isNoAi) FontWeight.SemiBold else FontWeight.Bold,
            ),
            color = activeColor,
            maxLines = 1,
            modifier = Modifier.graphicsLayer {
                alpha = selectionFraction
            },
        )
    }
}
