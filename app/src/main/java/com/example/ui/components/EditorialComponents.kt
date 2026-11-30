package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.EditorialMonoTextStyle
import com.example.ui.theme.LiterataFontFamily
import com.example.ui.theme.LocalAppDesign
import com.example.ui.theme.LocalSmoothPhysics
import kotlin.math.roundToInt

/**
 * Clean editorial icon button (>=48dp touch target, no text label, minimal hairline/flat surface).
 */
@Composable
fun EditorialIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    testTag: String? = null,
) {
    val design = LocalAppDesign.current
    val smoothPhysics = LocalSmoothPhysics.current
    val iconColor = tint ?: design.foregroundColor
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .let { if (testTag != null) it.testTag(testTag) else it },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .springPressScale(
                    interactionSource = interactionSource,
                    enabled = smoothPhysics,
                    pressedScale = 0.90f,
                )
                .clip(CircleShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = androidx.compose.material3.ripple(bounded = true),
                    role = Role.Button,
                    onClick = onClick,
                ),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconColor,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/**
 * Editorial Library top header:
 * large Literata title + icon-only actions.
 */
@Composable
fun EditorialLibraryHeaderBar(
    title: String,
    centered: Boolean,
    titleScale: Float,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit,
) {
    val design = LocalAppDesign.current
    val titleSize = (22f * titleScale).sp

    Surface(
        color = design.backgroundColor,
        modifier = modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 20.dp, end = 7.dp, top = 4.dp, bottom = 0.dp),
        ) {
            if (centered) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontFamily = design.font,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = titleSize,
                        lineHeight = (22f * titleScale * 1.12f).sp,
                        letterSpacing = (-0.2).sp,
                    ),
                    color = design.foregroundColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 88.dp),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy((-12).dp),
                    modifier = Modifier.align(Alignment.CenterEnd),
                    content = actions,
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = design.font,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = titleSize,
                            lineHeight = (22f * titleScale * 1.12f).sp,
                            letterSpacing = (-0.2).sp,
                        ),
                        color = design.foregroundColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy((-12).dp),
                        content = actions,
                    )
                }
            }
        }
    }
}

/**
 * Clean editorial secondary screen top bar with icon-only back button and icon-only actions.
 */
@Composable
fun EditorialScreenTopBar(
    title: String?,
    centered: Boolean,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    val design = LocalAppDesign.current
    Surface(
        color = design.backgroundColor,
        modifier = modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(48.dp)
                .padding(horizontal = 7.dp),
        ) {
            if (centered) {
                if (leading != null) {
                    Box(modifier = Modifier.align(Alignment.CenterStart)) {
                        leading()
                    }
                }
                if (!title.isNullOrBlank()) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = design.font,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 20.sp,
                        ),
                        color = design.foregroundColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 56.dp),
                    )
                }
                if (actions != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy((-12).dp),
                        modifier = Modifier.align(Alignment.CenterEnd),
                        content = actions,
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .align(Alignment.CenterStart),
                ) {
                    if (leading != null) {
                        leading()
                    }
                    if (!title.isNullOrBlank()) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = design.font,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 20.sp,
                            ),
                            color = design.foregroundColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    if (actions != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy((-12).dp),
                            content = actions,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EditorialSectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    bottomPadding: Dp = 10.dp,
) {
    val design = LocalAppDesign.current
    Text(
        text = text.uppercase(),
        style = EditorialMonoTextStyle.copy(
            fontFamily = design.font,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            letterSpacing = 0.9.sp,
        ),
        color = design.mutedTextColor,
        modifier = modifier.padding(bottom = bottomPadding),
    )
}

@Composable
fun EditorialHairlineDivider(
    modifier: Modifier = Modifier,
) {
    val design = LocalAppDesign.current
    HorizontalDivider(
        thickness = 1.dp,
        color = design.dividerColor,
        modifier = modifier,
    )
}

@Composable
fun EditorialHairlineCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val design = LocalAppDesign.current
    val shape = RoundedCornerShape(design.cardRadius)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(design.cardColor)
            .border(1.dp, design.dividerColor, shape),
    ) {
        content()
    }
}

/**
 * Segmented progress bar matching the HTML aesthetic (`repeating-linear-gradient` segments).
 * Automatically caps visual segments on large totals while preserving exact ratios.
 */
@Composable
fun EditorialSegmentedBar(
    filled: Int,
    total: Int,
    fillColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
    height: Dp = 6.dp,
    gap: Dp = 2.dp,
    maxVisualSegments: Int = 26,
) {
    val design = LocalAppDesign.current
    val safeTotal = total.coerceAtLeast(1)
    val safeFilled = filled.coerceIn(0, safeTotal)

    if (design.useSolidProgressBar) {
        EditorialProportionalBar(
            ratio = safeFilled.toFloat() / safeTotal.toFloat(),
            fillColor = fillColor,
            trackColor = trackColor,
            modifier = modifier,
            height = height,
        )
        return
    }

    val (visualTotal, visualFilled) = remember(safeTotal, safeFilled, maxVisualSegments) {
        if (safeTotal <= maxVisualSegments) {
            safeTotal to safeFilled
        } else {
            val scaledFilled = ((safeFilled.toFloat() / safeTotal.toFloat()) * maxVisualSegments)
                .roundToInt()
                .coerceIn(if (safeFilled > 0) 1 else 0, maxVisualSegments)
            maxVisualSegments to scaledFilled
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
    ) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f || visualTotal <= 0) return@Canvas

        val gapPx = if (visualTotal > 1) gap.toPx() else 0f
        val totalGapPx = gapPx * (visualTotal - 1)
        val segWidth = ((w - totalGapPx) / visualTotal).coerceAtLeast(1.5f)
        val step = segWidth + gapPx

        for (i in 0 until visualTotal) {
            val x = i * step
            val color = if (i < visualFilled) fillColor else trackColor
            drawRect(
                color = color,
                topLeft = Offset(x, 0f),
                size = Size(segWidth, h),
            )
        }
    }
}

/**
 * Smooth 4dp solid bar used for word goal and per-volume proportional breakdown in the HTML.
 */
@Composable
fun EditorialProportionalBar(
    ratio: Float,
    fillColor: Color,
    trackColor: Color = Color.Transparent,
    modifier: Modifier = Modifier,
    height: Dp = 4.dp,
) {
    val clamped = ratio.coerceIn(0f, 1f)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
    ) {
        if (trackColor != Color.Transparent) {
            drawRect(
                color = trackColor,
                topLeft = Offset.Zero,
                size = size,
            )
        }
        if (clamped > 0f) {
            drawRect(
                color = fillColor,
                topLeft = Offset.Zero,
                size = Size(size.width * clamped, size.height),
            )
        }
    }
}
