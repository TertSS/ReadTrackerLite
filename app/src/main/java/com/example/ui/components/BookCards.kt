package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BookFormat
import com.example.data.model.BookItem
import com.example.data.model.BookStatus
import com.example.ui.theme.LocalAppDesign
import com.example.ui.theme.NumberTextStyle
import kotlin.math.roundToInt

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

@Composable
private fun StatusChip(
    label: String,
    color: Color,
    scale: Float,
) {
    val shape = RoundedCornerShape((5f * scale).dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(color.copy(alpha = 0.14f))
            .padding(
                horizontal = (6.5f * scale).dp,
                vertical = (2f * scale).dp,
            ),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = (10.5f * scale).sp,
                fontWeight = FontWeight.Bold,
            ),
            color = color,
            maxLines = 1,
        )
    }
}

private fun buildCompactMetricsLine(book: BookItem): String = buildList {
    add("${fmtNum(book.effectiveWords)} сл.")
    val volLabel = book.volumeLabel()
    if (volLabel.isNotEmpty()) add(volLabel)
    if (book.format == BookFormat.WEB) {
        val chLabel = book.chapterLabel()
        if (chLabel.isNotEmpty()) add(chLabel)
    }
}.joinToString("  ·  ")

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
    val metaFontSize = (11f * cardScale).sp
    val metaIconSize = (11f * cardScale).dp

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = (3f * cardScale).dp)
            .testTag("book_card_${book.id}")
            .clip(shape)
            .background(design.cardColor)
            .then(
                if (design.borderWidth > 0.dp) {
                    Modifier.border(design.borderWidth, design.dividerColor, shape)
                } else {
                    Modifier
                },
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(
                horizontal = (12f * cardScale).dp,
                vertical = (11f * cardScale).dp,
            ),
    ) {
        Box(
            modifier = Modifier
                .width((3f * cardScale).coerceAtLeast(2.5f).dp)
                .height((40f * cardScale).dp)
                .clip(RoundedCornerShape(2.dp))
                .background(statusColor),
        )
        Spacer(modifier = Modifier.width((11f * cardScale).dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = (14f * cardScale).sp,
                        lineHeight = (18f * cardScale).sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = design.foregroundColor,
                    maxLines = if (singleLineTitle) 1 else 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width((6f * cardScale).dp))
                FormatBadge(
                    label = book.format.badgeLabel,
                    color = tagColor,
                    scale = cardScale,
                )
            }
            Spacer(modifier = Modifier.height((4f * cardScale).dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy((8f * cardScale).dp),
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
                    horizontalArrangement = Arrangement.spacedBy((3f * cardScale).dp),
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
                            fontWeight = FontWeight.Normal,
                        ),
                        color = design.mutedTextColor,
                    )
                }
                if (volLabel.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy((3f * cardScale).dp),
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
                                fontWeight = FontWeight.Normal,
                            ),
                            color = design.mutedTextColor,
                        )
                    }
                }
                if (book.format == BookFormat.WEB && chLabel.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy((3f * cardScale).dp),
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
                                fontWeight = FontWeight.Normal,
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
    val metaFontSize = (11f * cardScale).sp
    val metricParts = remember(book) { buildCompactMetricsLine(book) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("book_card_${book.id}")
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(horizontal = 16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = (11f * cardScale).dp),
        ) {
            Box(
                modifier = Modifier
                    .size((8.5f * cardScale).dp)
                    .clip(CircleShape)
                    .background(statusColor),
            )
            Spacer(modifier = Modifier.width((12f * cardScale).dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = (14f * cardScale).sp,
                        lineHeight = (18f * cardScale).sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = design.foregroundColor,
                    maxLines = if (singleLineTitle) 1 else 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height((3.5f * cardScale).dp))
                Text(
                    text = buildAnnotatedString {
                        if (showStatusLabel) {
                            withStyle(
                                SpanStyle(
                                    color = statusColor,
                                    fontFamily = FontFamily.Default,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = metaFontSize,
                                ),
                            ) {
                                append(book.status.label)
                            }
                            if (metricParts.isNotEmpty()) {
                                withStyle(
                                    SpanStyle(
                                        color = design.mutedTextColor,
                                        fontFamily = FontFamily.Default,
                                        fontSize = metaFontSize,
                                    ),
                                ) {
                                    append("  ·  ")
                                }
                            }
                        }
                        if (metricParts.isNotEmpty()) {
                            withStyle(
                                SpanStyle(
                                    color = design.mutedTextColor,
                                    fontFamily = FontFamily.Default,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = metaFontSize,
                                ),
                            ) {
                                append(metricParts)
                            }
                        }
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width((8f * cardScale).dp))
            FormatBadge(
                label = book.format.badgeLabel,
                color = tagColor,
                scale = cardScale,
            )
            if (showCardArrow) {
                Spacer(modifier = Modifier.width((4f * cardScale).dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = design.mutedTextColor.copy(alpha = 0.68f),
                    modifier = Modifier.size((18f * cardScale).dp),
                )
            }
        }
        HorizontalDivider(
            thickness = 0.7.dp,
            color = design.dividerColor.copy(alpha = 0.72f),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun BookCardRing(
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
    val explicitProgress = remember(book) { book.progressFraction() }
    val ringFraction = explicitProgress ?: if (book.status == BookStatus.COMPLETED) 1f else 0f
    val metricParts = remember(book) { buildCompactMetricsLine(book) }
    val cardBg = remember(statusColor, design.cardColor) {
        statusColor.copy(alpha = 0.06f).compositeOver(design.cardColor)
    }
    val borderColor = remember(statusColor) { statusColor.copy(alpha = 0.22f) }
    val ringSize = (46f * cardScale).dp

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = (3.5f * cardScale).dp)
            .testTag("book_card_${book.id}")
            .clip(shape)
            .background(cardBg)
            .border(0.8.dp, borderColor, shape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding((12f * cardScale).dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(ringSize),
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val strokePx = (3.8f * cardScale).dp.toPx()
                val inset = strokePx / 2f
                val arcSize = size.copy(
                    width = size.width - strokePx,
                    height = size.height - strokePx,
                )
                drawArc(
                    color = statusColor.copy(alpha = 0.16f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx),
                )
                if (ringFraction > 0f) {
                    drawArc(
                        color = statusColor,
                        startAngle = -90f,
                        sweepAngle = 360f * ringFraction,
                        useCenter = false,
                        topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round),
                    )
                }
            }
            if (explicitProgress != null) {
                Text(
                    text = "${(ringFraction * 100f).roundToInt()}%",
                    style = NumberTextStyle.copy(
                        fontSize = (10.5f * cardScale).sp,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    color = design.foregroundColor,
                    maxLines = 1,
                )
            } else {
                val statusIcon = when (book.status) {
                    BookStatus.PLANNED -> Icons.Rounded.Schedule
                    BookStatus.READING -> Icons.Rounded.AutoStories
                    BookStatus.PAUSED -> Icons.Rounded.Pause
                    BookStatus.COMPLETED -> Icons.Rounded.Check
                    BookStatus.DROPPED -> Icons.Rounded.Close
                }
                Icon(
                    imageVector = statusIcon,
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size((18f * cardScale).dp),
                )
            }
        }

        Spacer(modifier = Modifier.width((12f * cardScale).dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = book.title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = (14f * cardScale).sp,
                    lineHeight = (18f * cardScale).sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = design.foregroundColor,
                maxLines = if (singleLineTitle) 1 else 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height((5f * cardScale).dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy((5f * cardScale).dp),
                verticalArrangement = Arrangement.spacedBy((4f * cardScale).dp),
            ) {
                if (showStatusLabel) {
                    StatusChip(
                        label = book.status.label,
                        color = statusColor,
                        scale = cardScale,
                    )
                }
                FormatBadge(
                    label = book.format.badgeLabel,
                    color = tagColor,
                    scale = cardScale,
                )
                if (book.isOngoing) {
                    FormatBadge(
                        label = "Онг.",
                        color = design.accent,
                        scale = cardScale,
                    )
                }
            }
            if (metricParts.isNotEmpty()) {
                Spacer(modifier = Modifier.height((5f * cardScale).dp))
                Text(
                    text = metricParts,
                    style = NumberTextStyle.copy(
                        fontSize = (11f * cardScale).sp,
                        fontWeight = FontWeight.Normal,
                    ),
                    color = design.mutedTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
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
    val explicitProgress = remember(book) { book.progressFraction() }
    val barFraction = explicitProgress ?: if (book.status == BookStatus.COMPLETED) 1f else null
    val secondaryStat = remember(book) {
        when {
            book.format == BookFormat.WEB -> book.chapterLabel()
            book.countVolumes -> book.volumeLabel()
            else -> ""
        }
    }
    val wordsFormatted = remember(book.effectiveWords) { fmtNum(book.effectiveWords) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = (3.5f * cardScale).dp)
            .testTag("book_card_${book.id}")
            .clip(shape)
            .background(design.cardColor)
            .then(
                if (design.borderWidth > 0.dp) {
                    Modifier.border(design.borderWidth, design.dividerColor, shape)
                } else {
                    Modifier
                },
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = (12f * cardScale).dp,
                    end = (10f * cardScale).dp,
                    top = (11f * cardScale).dp,
                    bottom = (11f * cardScale).dp,
                ),
        ) {
            Box(
                modifier = Modifier
                    .width((3f * cardScale).coerceAtLeast(2.5f).dp)
                    .height((38f * cardScale).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(statusColor),
            )
            Spacer(modifier = Modifier.width((11f * cardScale).dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = (14f * cardScale).sp,
                        lineHeight = (18f * cardScale).sp,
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
                modifier = Modifier
                    .widthIn(min = (68f * cardScale).dp, max = (112f * cardScale).dp)
                    .clip(RoundedCornerShape((design.smallRadius.value * cardScale).dp))
                    .background(design.accent.copy(alpha = 0.11f))
                    .padding(
                        horizontal = (9f * cardScale).dp,
                        vertical = (6f * cardScale).dp,
                    ),
            ) {
                Text(
                    text = wordsFormatted,
                    style = NumberTextStyle.copy(
                        fontSize = (15.5f * cardScale).sp,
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
                        fontSize = (10f * cardScale).sp,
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

        if (barFraction != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(design.dividerColor.copy(alpha = 0.25f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(barFraction.coerceIn(0f, 1f))
                        .height(2.5.dp)
                        .background(statusColor),
                )
            }
        }
    }
}
