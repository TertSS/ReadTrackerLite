package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LibraryTab
import com.example.data.settings.StatusDividerPosition
import com.example.ui.theme.LocalAppDesign
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

private data class TabBounds(
    val leftPx: Int = 0,
    val widthPx: Int = 0,
)

@Composable
fun UnderlineStatusTabs(
    selectedTab: LibraryTab,
    onSelectTab: (LibraryTab) -> Unit,
    modifier: Modifier = Modifier,
    dividerPosition: StatusDividerPosition = StatusDividerPosition.BOTTOM,
    pagerPositionProvider: (() -> Float)? = null,
) {
    val design = LocalAppDesign.current
    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    val tabCount = LibraryTab.entries.size
    val bounds = remember {
        mutableStateListOf<TabBounds>().apply {
            repeat(tabCount) { add(TabBounds()) }
        }
    }
    var viewportWidthPx by remember { mutableIntStateOf(0) }
    val outerPadPx = with(density) { 6.dp.roundToPx() }
    val horizontalPadPx = with(density) { 10.dp.roundToPx() }
    val indicatorHeightPx = with(density) { 2.4.dp.toPx() }
    val indicatorCornerPx = with(density) { 2.dp.toPx() }

    val currentSelectedTab by rememberUpdatedState(selectedTab)
    val currentProvider by rememberUpdatedState(pagerPositionProvider)

    LaunchedEffect(Unit) {
        snapshotFlow {
            val rawPos = currentProvider?.invoke() ?: currentSelectedTab.ordinal.toFloat()
            val pos = rawPos.coerceIn(0f, (tabCount - 1).toFloat())
            val lowerIdx = floor(pos).toInt().coerceIn(0, tabCount - 1)
            val upperIdx = (lowerIdx + 1).coerceIn(0, tabCount - 1)
            val fraction = (pos - lowerIdx).coerceIn(0f, 1f)
            val b0 = bounds[lowerIdx]
            val b1 = bounds[upperIdx]
            val maxScroll = scrollState.maxValue
            val vp = viewportWidthPx
            if (vp <= 0 || b0.widthPx <= 0 || b1.widthPx <= 0 || maxScroll <= 0) {
                null
            } else {
                val center0 = outerPadPx + b0.leftPx + b0.widthPx / 2f
                val center1 = outerPadPx + b1.leftPx + b1.widthPx / 2f
                val interpCenter = center0 + (center1 - center0) * fraction
                (interpCenter - vp / 2f).roundToInt().coerceIn(0, maxScroll)
            }
        }
            .distinctUntilChanged()
            .collectLatest { targetScroll ->
                if (targetScroll != null) {
                    if (currentProvider != null) {
                        scrollState.scrollTo(targetScroll)
                    } else {
                        scrollState.animateScrollTo(targetScroll)
                    }
                }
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
                .horizontalScroll(scrollState)
                .padding(horizontal = 6.dp),
        ) {
            Column(
                modifier = Modifier.drawBehind {
                    val rawPos = currentProvider?.invoke() ?: currentSelectedTab.ordinal.toFloat()
                    val pos = rawPos.coerceIn(0f, (tabCount - 1).toFloat())
                    val lowerIdx = floor(pos).toInt().coerceIn(0, tabCount - 1)
                    val upperIdx = (lowerIdx + 1).coerceIn(0, tabCount - 1)
                    val fraction = (pos - lowerIdx).coerceIn(0f, 1f)
                    val b0 = bounds[lowerIdx]
                    val b1 = bounds[upperIdx]
                    if (b0.widthPx > 0 && b1.widthPx > 0) {
                        val left0 = (b0.leftPx + horizontalPadPx).toFloat()
                        val w0 = (b0.widthPx - horizontalPadPx * 2).coerceAtLeast(12).toFloat()
                        val left1 = (b1.leftPx + horizontalPadPx).toFloat()
                        val w1 = (b1.widthPx - horizontalPadPx * 2).coerceAtLeast(12).toFloat()
                        val interpLeft = left0 + (left1 - left0) * fraction
                        val interpWidth = (w0 + (w1 - w0) * fraction).coerceAtLeast(12f)
                        drawRoundRect(
                            color = design.accent,
                            topLeft = Offset(interpLeft, size.height - indicatorHeightPx),
                            size = Size(interpWidth, indicatorHeightPx),
                            cornerRadius = CornerRadius(indicatorCornerPx, indicatorCornerPx),
                        )
                    }
                },
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                ) {
                    LibraryTab.entries.forEachIndexed { idx, tab ->
                        UnderlineTabItem(
                            tab = tab,
                            index = idx,
                            accentColor = design.accent,
                            mutedColor = design.mutedTextColor,
                            positionProvider = {
                                currentProvider?.invoke() ?: currentSelectedTab.ordinal.toFloat()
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

                Spacer(modifier = Modifier.height(2.4.dp))
            }
        }

        if (dividerPosition == StatusDividerPosition.BOTTOM) {
            HorizontalDivider(
                thickness = 0.7.dp,
                color = design.dividerColor,
            )
        }
    }
}

@Composable
private fun UnderlineTabItem(
    tab: LibraryTab,
    index: Int,
    accentColor: Color,
    mutedColor: Color,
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
    val isBold = selectionFraction > 0.5f
    val textColor = lerp(mutedColor, accentColor, selectionFraction)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .onGloballyPositioned { coords ->
                onPositioned(
                    TabBounds(
                        leftPx = coords.positionInParent().x.roundToInt(),
                        widthPx = coords.size.width,
                    ),
                )
            }
            .testTag("tab_${tab.name.lowercase()}")
            .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        // Reserve constant bold width so adjacent tabs and scroll target never shift mid-swipe
        Text(
            text = tab.label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            ),
            maxLines = 1,
            modifier = Modifier.alpha(0f),
        )
        Text(
            text = tab.label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 13.sp,
                fontWeight = if (isBold) FontWeight.Bold else FontWeight.Medium,
            ),
            color = textColor,
            maxLines = 1,
        )
    }
}
