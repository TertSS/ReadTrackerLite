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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LibraryTab
import com.example.data.settings.StatusDividerPosition
import com.example.ui.theme.LocalAppDesign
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
    val horizontalPadPx = with(density) { 10.dp.roundToPx() }

    LaunchedEffect(selectedTab, viewportWidthPx, bounds[selectedTab.ordinal]) {
        if (viewportWidthPx <= 0) return@LaunchedEffect
        val b = bounds[selectedTab.ordinal]
        if (b.widthPx <= 0) return@LaunchedEffect
        val targetCenter = b.leftPx + b.widthPx / 2
        val targetScroll = (targetCenter - viewportWidthPx / 2)
            .coerceIn(0, scrollState.maxValue)
        if (abs(scrollState.value - targetScroll) > 4) {
            scrollState.animateScrollTo(targetScroll)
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
                .onGloballyPositioned { viewportWidthPx = it.size.width }
                .horizontalScroll(scrollState)
                .padding(horizontal = 6.dp),
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.Bottom,
                ) {
                    LibraryTab.entries.forEachIndexed { idx, tab ->
                        val pagePos = pagerPositionProvider?.invoke() ?: selectedTab.ordinal.toFloat()
                        val selectionFraction = (1f - abs(pagePos - idx)).coerceIn(0f, 1f)
                        val textColor = lerp(design.mutedTextColor, design.accent, selectionFraction)
                        val isSelected = tab == selectedTab

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .onGloballyPositioned { coords ->
                                    val newBounds = TabBounds(
                                        leftPx = coords.positionInParent().x.roundToInt(),
                                        widthPx = coords.size.width,
                                    )
                                    if (bounds[idx] != newBounds) {
                                        bounds[idx] = newBounds
                                    }
                                }
                                .testTag("tab_${tab.name.lowercase()}")
                                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                .clickable { onSelectTab(tab) }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected || selectionFraction > 0.5f) {
                                        FontWeight.Bold
                                    } else {
                                        FontWeight.Medium
                                    },
                                ),
                                color = textColor,
                                maxLines = 1,
                            )
                        }
                    }
                }

                // Continuous sliding underline indicator synchronized with HorizontalPager
                val pos = (pagerPositionProvider?.invoke() ?: selectedTab.ordinal.toFloat())
                    .coerceIn(0f, (tabCount - 1).toFloat())
                val lowerIdx = floor(pos).toInt().coerceIn(0, tabCount - 1)
                val upperIdx = (lowerIdx + 1).coerceIn(0, tabCount - 1)
                val fraction = pos - lowerIdx

                val b0 = bounds[lowerIdx]
                val b1 = bounds[upperIdx]
                if (b0.widthPx > 0 && b1.widthPx > 0) {
                    val left0 = b0.leftPx + horizontalPadPx
                    val w0 = (b0.widthPx - horizontalPadPx * 2).coerceAtLeast(12)
                    val left1 = b1.leftPx + horizontalPadPx
                    val w1 = (b1.widthPx - horizontalPadPx * 2).coerceAtLeast(12)

                    val interpLeft = (left0 + (left1 - left0) * fraction).roundToInt()
                    val interpWidthPx = (w0 + (w1 - w0) * fraction).roundToInt().coerceAtLeast(12)
                    val interpWidthDp = with(density) { interpWidthPx.toDp() }

                    Box(
                        modifier = Modifier
                            .offset { IntOffset(x = interpLeft, y = 0) }
                            .width(interpWidthDp)
                            .height(2.4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(design.accent),
                    )
                } else {
                    Spacer(modifier = Modifier.height(2.4.dp))
                }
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
