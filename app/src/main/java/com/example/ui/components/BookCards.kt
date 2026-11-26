package com.example.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BookFormat
import com.example.data.model.BookItem
import com.example.ui.theme.LocalAppDesign
import com.example.ui.theme.NumberTextStyle
import com.example.ui.theme.PlusJakartaSansFontFamily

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
    val volLabel = book.volumeLabel()
    val chLabel = book.chapterLabel()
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
                        text = "${fmtNum(book.effectiveWords)} сл.",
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

    val metricParts = buildList {
        add("${fmtNum(book.effectiveWords)} сл.")
        val volLabel = book.volumeLabel()
        if (volLabel.isNotEmpty()) add(volLabel)
        if (book.format == BookFormat.WEB) {
            val chLabel = book.chapterLabel()
            if (chLabel.isNotEmpty()) add(chLabel)
        }
    }.joinToString("  ·  ")

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("book_card_${book.id}")
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = (11f * cardScale).dp),
        ) {
            Box(
                modifier = Modifier
                    .size((9f * cardScale).dp)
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
                Spacer(modifier = Modifier.height((3f * cardScale).dp))
                Text(
                    text = buildAnnotatedString {
                        if (showStatusLabel) {
                            withStyle(
                                SpanStyle(
                                    color = statusColor,
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = metaFontSize,
                                ),
                            ) {
                                append(book.status.label)
                            }
                            withStyle(
                                SpanStyle(
                                    color = design.mutedTextColor,
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = metaFontSize,
                                ),
                            ) {
                                append("  ·  ")
                            }
                        }
                        withStyle(
                            SpanStyle(
                                color = design.mutedTextColor,
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = metaFontSize,
                            ),
                        ) {
                            append(metricParts)
                        }
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width((10f * cardScale).dp))
            FormatBadge(
                label = book.format.badgeLabel,
                color = tagColor,
                scale = cardScale,
            )
        }
        HorizontalDivider(
            thickness = 0.7.dp,
            color = design.dividerColor,
        )
    }
}
