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
import com.example.ui.theme.TabularNumberStyle

@Composable
fun FormatBadge(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(5.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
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

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 3.dp)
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
            .padding(horizontal = 12.dp, vertical = 11.dp),
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(40.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(statusColor),
        )
        Spacer(modifier = Modifier.width(11.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = design.foregroundColor,
                    maxLines = if (singleLineTitle) 1 else 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(6.dp))
                FormatBadge(
                    label = book.format.badgeLabel,
                    color = tagColor,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (showStatusLabel) {
                    Text(
                        text = book.status.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = statusColor,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TextFields,
                        contentDescription = null,
                        tint = design.mutedTextColor,
                        modifier = Modifier.size(11.dp),
                    )
                    Text(
                        text = "${fmtNum(book.effectiveWords)} сл.",
                        style = TabularNumberStyle.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Normal,
                        ),
                        color = design.mutedTextColor,
                    )
                }
                if (volLabel.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Layers,
                            contentDescription = null,
                            tint = design.mutedTextColor,
                            modifier = Modifier.size(11.dp),
                        )
                        Text(
                            text = volLabel,
                            style = TabularNumberStyle.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Normal,
                            ),
                            color = design.mutedTextColor,
                        )
                    }
                }
                if (book.format == BookFormat.WEB && chLabel.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.FormatListBulleted,
                            contentDescription = null,
                            tint = design.mutedTextColor,
                            modifier = Modifier.size(11.dp),
                        )
                        Text(
                            text = chLabel,
                            style = TabularNumberStyle.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Normal,
                            ),
                            color = design.mutedTextColor,
                        )
                    }
                }
            }
        }
        if (showCardArrow) {
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = design.mutedTextColor.copy(alpha = 0.7f),
                modifier = Modifier.size(18.dp),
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
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val design = LocalAppDesign.current
    val statusColor = design.statusColor(book.status)
    val tagColor = design.tagColor(book.format)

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
                .padding(vertical = 11.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(statusColor),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = design.foregroundColor,
                    maxLines = if (singleLineTitle) 1 else 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = buildAnnotatedString {
                        if (showStatusLabel) {
                            withStyle(
                                SpanStyle(
                                    color = statusColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                ),
                            ) {
                                append(book.status.label)
                            }
                            withStyle(
                                SpanStyle(
                                    color = design.mutedTextColor,
                                    fontSize = 11.sp,
                                ),
                            ) {
                                append("  ·  ")
                            }
                        }
                        withStyle(
                            SpanStyle(
                                color = design.mutedTextColor,
                                fontSize = 11.sp,
                                fontFeatureSettings = "tnum",
                            ),
                        ) {
                            append(metricParts)
                        }
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            FormatBadge(
                label = book.format.badgeLabel,
                color = tagColor,
            )
        }
        HorizontalDivider(
            thickness = 0.7.dp,
            color = design.dividerColor,
        )
    }
}
