package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.LocalAppDesign
import com.example.ui.theme.LocalSmoothPhysics

/**
 * Clean editorial icon button (>=48dp interactive touch target, 40dp visual box, no text label).
 */
@Composable
fun EditorialIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    testTag: String? = null,
    visualSize: Dp = 40.dp,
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
                .size(visualSize)
                .springPressScale(
                    interactionSource = interactionSource,
                    enabled = smoothPhysics,
                    pressedScale = 0.96f,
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
 * Editorial Library top header: compact 34dp base height so status tabs sit directly under the title.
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
    val titleLineHeight = (24f * titleScale).sp
    val barHeight = (34f * (1f + ((titleScale - 1f).coerceAtLeast(0f) * 0.45f))).dp

    Surface(
        color = design.backgroundColor,
        modifier = modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(barHeight)
                .padding(start = if (centered) 7.dp else 20.dp, end = 7.dp),
        ) {
            if (centered) {
                Text(
                    text = title,
                    style = TextStyle(
                        fontFamily = design.font,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = titleSize,
                        lineHeight = titleLineHeight,
                        letterSpacing = 0.sp,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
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
                    horizontalArrangement = Arrangement.spacedBy((-8).dp),
                    modifier = Modifier.align(Alignment.CenterEnd),
                    content = actions,
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.CenterStart),
                ) {
                    Text(
                        text = title,
                        style = TextStyle(
                            fontFamily = design.font,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = titleSize,
                            lineHeight = titleLineHeight,
                            letterSpacing = 0.sp,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                        color = design.foregroundColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy((-8).dp),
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
                .height(56.dp)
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
                        style = TextStyle(
                            fontFamily = design.font,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 22.sp,
                            lineHeight = 28.sp,
                            letterSpacing = 0.sp,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                        color = design.foregroundColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 88.dp),
                    )
                }
                if (actions != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy((-8).dp),
                        modifier = Modifier.align(Alignment.CenterEnd),
                        content = actions,
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .align(Alignment.CenterStart),
                ) {
                    if (leading != null) {
                        leading()
                    }
                    if (!title.isNullOrBlank()) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = title,
                            style = TextStyle(
                                fontFamily = design.font,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 22.sp,
                                lineHeight = 28.sp,
                                letterSpacing = 0.sp,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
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
                            horizontalArrangement = Arrangement.spacedBy((-8).dp),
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
    bottomPadding: Dp = 8.dp,
) {
    val design = LocalAppDesign.current
    Text(
        text = text,
        style = TextStyle(
            fontFamily = design.font,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            letterSpacing = 0.sp,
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
 * Solid 3dp progress bar with flat corners.
 */
@Composable
fun EditorialProgressBar(
    filled: Int,
    total: Int,
    fillColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
    height: Dp = 3.dp,
) {
    val safeTotal = total.coerceAtLeast(1)
    val safeFilled = filled.coerceIn(0, safeTotal)
    EditorialProportionalBar(
        ratio = safeFilled.toFloat() / safeTotal.toFloat(),
        fillColor = fillColor,
        trackColor = trackColor,
        modifier = modifier,
        height = height,
    )
}

/**
 * Smooth 3dp solid bar used for goals, book rows, and per-volume proportional breakdown.
 */
@Composable
fun EditorialProportionalBar(
    ratio: Float,
    fillColor: Color,
    trackColor: Color = Color.Transparent,
    modifier: Modifier = Modifier,
    height: Dp = 3.dp,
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

/**
 * 40x22dp flat switch matching the No AI prototype:
 * unchecked: dividerColor track, mutedTextColor 16dp thumb;
 * checked: accent track, onPrimary 16dp thumb.
 */
@Composable
fun EditorialSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val design = LocalAppDesign.current
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val trackColor = if (checked) design.accent else design.dividerColor
    val thumbColor = if (checked) onPrimary else design.mutedTextColor
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .toggleable(
                value = checked,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            ),
    ) {
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .size(width = 40.dp, height = 22.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(trackColor),
        ) {
            Box(
                modifier = Modifier
                    .offset(x = if (checked) 21.dp else 3.dp)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(thumbColor),
            )
        }
    }
}

/**
 * Clean bordered dialog without shadow matching No AI spec (3.5 & 4.2):
 * max width 340dp, 20dp padding, 6dp radius, 1dp divider border, cardColor surface,
 * 18sp/24sp SemiBold title, 15sp muted text, right-aligned text buttons with 20dp gap.
 */
@Composable
fun EditorialDialog(
    onDismissRequest: () -> Unit,
    title: String,
    text: @Composable ColumnScope.() -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null,
) {
    val design = LocalAppDesign.current
    val shape = RoundedCornerShape(design.cardRadius)
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = design.cardColor,
            shape = shape,
            border = BorderStroke(1.dp, design.dividerColor),
            shadowElevation = 0.dp,
            tonalElevation = 0.dp,
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .imePadding()
                .fillMaxWidth()
                .widthIn(max = 340.dp)
                .heightIn(max = 520.dp),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
            ) {
                Text(
                    text = title,
                    style = TextStyle(
                        fontFamily = design.font,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 18.sp,
                        lineHeight = 24.sp,
                        letterSpacing = 0.sp,
                    ),
                    color = design.foregroundColor,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    content = text,
                )
                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (dismissButton != null) {
                        dismissButton()
                    }
                    confirmButton()
                }
            }
        }
    }
}
