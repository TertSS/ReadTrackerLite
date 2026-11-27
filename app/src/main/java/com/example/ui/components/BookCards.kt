package com.example.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BookFormat
import com.example.data.model.BookItem
import com.example.ui.theme.LocalAppDesign
import com.example.ui.theme.NumberTextStyle

@Composable
fun FormatBadge(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    scale: Float = 1.0f,
) {
    val shape = RoundedCornerShape((5f * scale).dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(color.copy(alpha = 0.14f))
            .padding(
                horizontal = (6f * scale).dp,
                vertical = (2f * scale).dp,
            ),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = (10f * scale).sp,
                fontWeight = FontWeight.Bold,
            ),
            color = color,
            maxLines = 1,
        )
    }
}

private fun buildCompactMetricsLine(book: BookItem): String {
    val parts = mutableListOf("${fmtNum(book.effectiveWords)} сл.")
    val volLabel = book.volumeLabel()
    if (volLabel.isNotEmpty()) parts.add(volLabel)
    if (book.format == BookFormat.WEB) {
        val chLabel = book.chapterLabel()
        if (chLabel.isNotEmpty()) parts.add(chLabel)
    }
    return parts.joinToString("  ·  ")
}

/**
 * 1. COMPACT — standard clean card with left vertical status strip.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BookCardCompact(
    book: BookItem,
    showStatusLabel: Boolean,
    showCardArrow: Boolean = true,
    singleLineTitle: Boolean = false,
    cardScale: Float = 1.0f,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val design = LocalAppDesign.current
    val statusColor = design.statusColor(book.status)
    val tagColor = design.tagColor(book.format)
    val shape = RoundedCornerShape(design.cardRadius)
    val volLabel = remember(book) { book.volumeLabel() }
    val chLabel = remember(book) { book.chapterLabel() }
    val wordsText = remember(book.effectiveWords) { "${fmtNum(book.effectiveWords)} сл." }
    val metaFontSize = (11.5f * cardScale).sp
    val metaIconSize = (12f * cardScale).dp
    val interactionSource = remember { MutableInteractionSource() }

    val base = modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = (4f * cardScale).dp)
        .testTag("book_card_${book.id}")
        .springPressScale(
            interactionSource = interactionSource,
            enabled = design.settings.smoothPhysics,
            pressedScale = 0.976f,
        )
        .clip(shape)
        .background(design.cardColor)
    val bordered = if (design.borderWidth > 0.dp) {
        base.border(design.borderWidth, design.dividerColor, shape)
    } else {
        base
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = bordered
            .combinedClickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(
                start = (12f * cardScale).dp,
                end = (if (showCardArrow) 10f else 14f).let { (it * cardScale).dp },
                top = (11f * cardScale).dp,
                bottom = (11f * cardScale).dp,
            ),
    ) {
        Box(
            modifier = Modifier
                .width((4f * cardScale).coerceAtLeast(3f).dp)
                .height((38f * cardScale).dp)
                .clip(RoundedCornerShape(2.dp))
                .background(statusColor),
        )
        Spacer(modifier = Modifier.width((12f * cardScale).dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = (14.5f * cardScale).sp,
                        lineHeight = (19f * cardScale).sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = design.foregroundColor,
                    maxLines = if (singleLineTitle) 1 else 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width((8f * cardScale).dp))
                FormatBadge(
                    label = book.format.badgeLabel,
                    color = tagColor,
                    scale = cardScale,
                )
            }
            Spacer(modifier = Modifier.height((5f * cardScale).dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy((10f * cardScale).dp),
            ) {
                if (showStatusLabel) {
                    Text(
                        text = book.status.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = metaFontSize,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = statusColor,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy((3.5f * cardScale).dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TextFields,
                        contentDescription = null,
                        tint = design.mutedTextColor,
                        modifier = Modifier.size(metaIconSize),
                    )
                    Text(
                        text = wordsText,
                        style = NumberTextStyle.copy(
                            fontSize = metaFontSize,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = design.mutedTextColor,
                    )
                }
                if (volLabel.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy((3.5f * cardScale).dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Layers,
                            contentDescription = null,
                            tint = design.mutedTextColor,
                            modifier = Modifier.size(metaIconSize),
                        )
                        Text(
                            text = volLabel,
                            style = NumberTextStyle.copy(
                                fontSize = metaFontSize,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = design.mutedTextColor,
                        )
                    }
                }
                if (book.format == BookFormat.WEB && chLabel.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy((3.5f * cardScale).dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.FormatListBulleted,
                            contentDescription = null,
                            tint = design.mutedTextColor,
                            modifier = Modifier.size(metaIconSize),
                        )
                        Text(
                            text = chLabel,
                            style = NumberTextStyle.copy(
                                fontSize = metaFontSize,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = design.mutedTextColor,
                        )
                    }
                }
            }
        }
        if (showCardArrow) {
            Spacer(modifier = Modifier.width((6f * cardScale).dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = design.mutedTextColor.copy(alpha = 0.7f),
                modifier = Modifier.size((18f * cardScale).dp),
            )
        }
    }
}

/**
 * 2. MINIMAL — clean card without left strip or metric icons: title + badge on top, status dot + concise line below.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BookCardMinimal(
    book: BookItem,
    showStatusLabel: Boolean,
    showCardArrow: Boolean = true,
    singleLineTitle: Boolean = false,
    cardScale: Float = 1.0f,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val design = LocalAppDesign.current
    val statusColor = design.statusColor(book.status)
    val tagColor = design.tagColor(book.format)
    val shape = RoundedCornerShape(design.cardRadius)
    val metaFontSize = (11.5f * cardScale).sp
    val metricsLine = remember(book) { buildCompactMetricsLine(book) }
    val interactionSource = remember { MutableInteractionSource() }

    val base = modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = (3.5f * cardScale).dp)
        .testTag("book_card_${book.id}")
        .springPressScale(
            interactionSource = interactionSource,
            enabled = design.settings.smoothPhysics,
            pressedScale = 0.976f,
        )
        .clip(shape)
        .background(design.cardColor)
    val bordered = if (design.borderWidth > 0.dp) {
        base.border(design.borderWidth, design.dividerColor, shape)
    } else {
        base
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = bordered
            .combinedClickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(
                start = (14f * cardScale).dp,
                end = (if (showCardArrow) 10f else 14f).let { (it * cardScale).dp },
                top = (11f * cardScale).dp,
                bottom = (11f * cardScale).dp,
            ),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = (14.5f * cardScale).sp,
                        lineHeight = (19f * cardScale).sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = design.foregroundColor,
                    maxLines = if (singleLineTitle) 1 else 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width((8f * cardScale).dp))
                FormatBadge(
                    label = book.format.badgeLabel,
                    color = tagColor,
                    scale = cardScale,
                )
            }
            Spacer(modifier = Modifier.height((5f * cardScale).dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size((7.5f * cardScale).dp)
                        .clip(CircleShape)
                        .background(statusColor),
                )
                Spacer(modifier = Modifier.width((7f * cardScale).dp))
                Text(
                    text = buildAnnotatedString {
                        if (showStatusLabel) {
                            withStyle(
                                SpanStyle(
                                    color = statusColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = metaFontSize,
                                ),
                            ) {
                                append(book.status.label)
                            }
                            if (metricsLine.isNotEmpty()) {
                                withStyle(
                                    SpanStyle(
                                        color = design.mutedTextColor,
                                        fontSize = metaFontSize,
                                    ),
                                ) {
                                    append("  ·  ")
                                }
                            }
                        }
                        if (metricsLine.isNotEmpty()) {
                            withStyle(
                                SpanStyle(
                                    color = design.mutedTextColor,
                                    fontWeight = FontWeight.Medium,
                                    fontFeatureSettings = "tnum",
                                    fontSize = metaFontSize,
                                ),
                            ) {
                                append(metricsLine)
                            }
                        }
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (showCardArrow) {
            Spacer(modifier = Modifier.width((6f * cardScale).dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = design.mutedTextColor.copy(alpha = 0.7f),
                modifier = Modifier.size((18f * cardScale).dp),
            )
        }
    }
}

/**
 * 3. NUMBERS — card highlighting a large tabular word count on the right (no box shell or bottom bar).
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun BookCardNumbers(
    book: BookItem,
    showStatusLabel: Boolean,
    showCardArrow: Boolean = true,
    singleLineTitle: Boolean = false,
    cardScale: Float = 1.0f,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val design = LocalAppDesign.current
    val statusColor = design.statusColor(book.status)
    val tagColor = design.tagColor(book.format)
    val shape = RoundedCornerShape(design.cardRadius)
    val secondaryStat = remember(book) {
        when {
            book.format == BookFormat.WEB -> book.chapterLabel()
            book.countVolumes -> book.volumeLabel()
            else -> ""
        }
    }
    val wordsFormatted = remember(book.effectiveWords) { fmtNum(book.effectiveWords) }
    val interactionSource = remember { MutableInteractionSource() }

    val base = modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = (4f * cardScale).dp)
        .testTag("book_card_${book.id}")
        .springPressScale(
            interactionSource = interactionSource,
            enabled = design.settings.smoothPhysics,
            pressedScale = 0.976f,
        )
        .clip(shape)
        .background(design.cardColor)
    val bordered = if (design.borderWidth > 0.dp) {
        base.border(design.borderWidth, design.dividerColor, shape)
    } else {
        base
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = bordered
            .combinedClickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(
                start = (12f * cardScale).dp,
                end = (if (showCardArrow) 8f else 12f).let { (it * cardScale).dp },
                top = (11f * cardScale).dp,
                bottom = (11f * cardScale).dp,
            ),
    ) {
        Box(
            modifier = Modifier
                .width((3.5f * cardScale).coerceAtLeast(2.5f).dp)
                .height((36f * cardScale).dp)
                .clip(RoundedCornerShape(2.dp))
                .background(statusColor),
        )
        Spacer(modifier = Modifier.width((11f * cardScale).dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = book.title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = (14f * cardScale).sp,
                    lineHeight = (18.5f * cardScale).sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = design.foregroundColor,
                maxLines = if (singleLineTitle) 1 else 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height((5f * cardScale).dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy((6f * cardScale).dp),
                verticalArrangement = Arrangement.spacedBy((3f * cardScale).dp),
            ) {
                if (showStatusLabel) {
                    Text(
                        text = book.status.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = (11f * cardScale).sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = statusColor,
                        modifier = Modifier.align(Alignment.CenterVertically),
                    )
                }
                FormatBadge(
                    label = book.format.badgeLabel,
                    color = tagColor,
                    scale = cardScale,
                    modifier = Modifier.align(Alignment.CenterVertically),
                )
                if (book.isOngoing) {
                    FormatBadge(
                        label = "Онг.",
                        color = design.accent,
                        scale = cardScale,
                        modifier = Modifier.align(Alignment.CenterVertically),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width((10f * cardScale).dp))

        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier.widthIn(min = (58f * cardScale).dp, max = (112f * cardScale).dp),
        ) {
            Text(
                text = wordsFormatted,
                style = NumberTextStyle.copy(
                    fontSize = (17f * cardScale).sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.3).sp,
                ),
                color = design.accent,
                maxLines = 1,
                textAlign = TextAlign.End,
            )
            Text(
                text = if (secondaryStat.isNotEmpty()) secondaryStat else "слов",
                style = NumberTextStyle.copy(
                    fontSize = (10.5f * cardScale).sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = design.mutedTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
            )
        }

        if (showCardArrow) {
            Spacer(modifier = Modifier.width((4f * cardScale).dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = design.mutedTextColor.copy(alpha = 0.7f),
                modifier = Modifier.size((18f * cardScale).dp),
            )
        }
    }
}
