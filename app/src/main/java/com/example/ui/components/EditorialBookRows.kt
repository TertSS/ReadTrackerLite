package com.example.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BookFormat
import com.example.data.model.BookStatus
import com.example.data.model.BookSummary
import com.example.ui.theme.EditorialLiterataNumberStyle
import com.example.ui.theme.EditorialMonoTextStyle
import com.example.ui.theme.LiterataFontFamily
import com.example.ui.theme.LocalAppDesign

private fun BookSummary.editorialMetaLine(): String = buildList {
    add("$formattedWords сл.")
    when (format) {
        BookFormat.WEB -> {
            add("веб")
            val c = effectiveWebChapters
            when {
                isOngoing -> add("$c из ? гл.")
                totalWebChapters != null && totalWebChapters > 0 -> add("$c/$totalWebChapters гл.")
                c > 0 -> add("$c гл.")
            }
        }
        BookFormat.SINGLE -> {
            if (!countVolumes || (effectiveVolumes <= 1 && (totalVolumes == null || totalVolumes <= 1))) {
                add("одиночный том")
            } else {
                val v = effectiveVolumes
                when {
                    isOngoing -> add("$v из ? т.")
                    totalVolumes != null && totalVolumes > 0 -> add("$v/$totalVolumes т.")
                    else -> add("$v т.")
                }
            }
        }
        BookFormat.SERIES -> {
            if (!countVolumes) {
                add("серия")
            } else {
                val v = effectiveVolumes
                when {
                    isOngoing -> add("$v из ? т.")
                    totalVolumes != null && totalVolumes > 0 -> add("$v/$totalVolumes т.")
                    else -> add("$v т.")
                }
            }
        }
    }
}.joinToString(" · ")

private fun BookSummary.editorialSegments(): Pair<Int, Int> = when (format) {
    BookFormat.WEB -> when {
        isOngoing -> (if (effectiveWebChapters > 0) 5 else 0) to 10
        totalWebChapters != null && totalWebChapters > 0 ->
            effectiveWebChapters.coerceIn(0, totalWebChapters) to totalWebChapters
        status == BookStatus.COMPLETED -> 1 to 1
        effectiveWebChapters > 0 -> 1 to 2
        else -> 0 to 1
    }
    BookFormat.SINGLE -> when {
        status == BookStatus.COMPLETED -> 1 to 1
        totalVolumes != null && totalVolumes > 0 ->
            effectiveVolumes.coerceIn(0, totalVolumes) to totalVolumes
        status == BookStatus.READING || effectiveWords > 0 -> 1 to 2
        else -> 0 to 1
    }
    BookFormat.SERIES -> when {
        isOngoing -> (if (effectiveVolumes > 0) 5 else 0) to 10
        totalVolumes != null && totalVolumes > 0 ->
            effectiveVolumes.coerceIn(0, totalVolumes) to totalVolumes
        status == BookStatus.COMPLETED -> effectiveVolumes.coerceAtLeast(1) to effectiveVolumes.coerceAtLeast(1)
        effectiveVolumes > 0 -> effectiveVolumes to (effectiveVolumes + 1)
        else -> 0 to 1
    }
}

/**
 * 1. Editorial COMPACT row — faithful match to the attached HTML Library design.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EditorialBookRowCompact(
    book: BookSummary,
    showStatusLabel: Boolean,
    showCardArrow: Boolean,
    singleLineTitle: Boolean,
    cardScale: Float,
    smoothPhysics: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    isFirst: Boolean = false,
) {
    val design = LocalAppDesign.current
    val statusColor = design.statusColor(book.status)
    val interactionSource = remember { MutableInteractionSource() }
    val metaLine = remember(book) { book.editorialMetaLine() }
    val (filledSeg, totalSeg) = remember(book) { book.editorialSegments() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .testTag("book_card_${book.id}")
            .springPressScale(
                interactionSource = interactionSource,
                enabled = smoothPhysics,
                pressedScale = 0.985f,
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    top = ((if (isFirst) 6f else 10f) * cardScale).dp,
                    bottom = (10f * cardScale).dp,
                ),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = design.font,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = (17f * cardScale).sp,
                        lineHeight = (21.5f * cardScale).sp,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                        lineHeightStyle = LineHeightStyle(
                            alignment = LineHeightStyle.Alignment.Center,
                            trim = LineHeightStyle.Trim.FirstLineTop,
                        ),
                    ),
                    color = design.foregroundColor,
                    maxLines = if (singleLineTitle) 1 else 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width((10f * cardScale).dp))
                if (showStatusLabel) {
                    Text(
                        text = book.status.label.uppercase(),
                        style = EditorialMonoTextStyle.copy(
                            fontFamily = design.font,
                            fontSize = (11f * cardScale).sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.7.sp,
                        ),
                        color = statusColor,
                        maxLines = 1,
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size((8f * cardScale).dp)
                            .clip(CircleShape)
                            .background(statusColor),
                    )
                }
                if (showCardArrow) {
                    Spacer(modifier = Modifier.width((4f * cardScale).dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = design.mutedTextColor.copy(alpha = 0.6f),
                        modifier = Modifier.size((16f * cardScale).dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height((5f * cardScale).dp))
            Text(
                text = metaLine,
                style = EditorialMonoTextStyle.copy(
                    fontFamily = design.font,
                    fontSize = (12f * cardScale).sp,
                    fontWeight = FontWeight.Normal,
                ),
                color = design.mutedTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height((7f * cardScale).dp))
            EditorialSegmentedBar(
                filled = filledSeg,
                total = totalSeg,
                fillColor = statusColor,
                trackColor = design.trackColor,
                height = (6f * cardScale).coerceIn(4f, 8f).dp,
                gap = 2.dp,
            )
        }
    }
}

/**
 * 2. Editorial MINIMAL row — clean hairline row without progress bar.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EditorialBookRowMinimal(
    book: BookSummary,
    showStatusLabel: Boolean,
    showCardArrow: Boolean,
    singleLineTitle: Boolean,
    cardScale: Float,
    smoothPhysics: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    isFirst: Boolean = false,
) {
    val design = LocalAppDesign.current
    val statusColor = design.statusColor(book.status)
    val interactionSource = remember { MutableInteractionSource() }
    val metaLine = remember(book) { book.editorialMetaLine() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .testTag("book_card_${book.id}")
            .springPressScale(
                interactionSource = interactionSource,
                enabled = smoothPhysics,
                pressedScale = 0.985f,
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    top = ((if (isFirst) 6f else 10f) * cardScale).dp,
                    bottom = (10f * cardScale).dp,
                ),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = design.font,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = (16.5f * cardScale).sp,
                        lineHeight = (21f * cardScale).sp,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                        lineHeightStyle = LineHeightStyle(
                            alignment = LineHeightStyle.Alignment.Center,
                            trim = LineHeightStyle.Trim.FirstLineTop,
                        ),
                    ),
                    color = design.foregroundColor,
                    maxLines = if (singleLineTitle) 1 else 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height((4f * cardScale).dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy((7f * cardScale).dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size((7f * cardScale).dp)
                            .clip(CircleShape)
                            .background(statusColor),
                    )
                    if (showStatusLabel) {
                        Text(
                            text = "${book.status.label.uppercase()} · $metaLine",
                            style = EditorialMonoTextStyle.copy(
                                fontFamily = design.font,
                                fontSize = (11.5f * cardScale).sp,
                                fontWeight = FontWeight.Normal,
                            ),
                            color = design.mutedTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    } else {
                        Text(
                            text = metaLine,
                            style = EditorialMonoTextStyle.copy(
                                fontFamily = design.font,
                                fontSize = (11.5f * cardScale).sp,
                                fontWeight = FontWeight.Normal,
                            ),
                            color = design.mutedTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            if (showCardArrow) {
                Spacer(modifier = Modifier.width((8f * cardScale).dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = design.mutedTextColor.copy(alpha = 0.6f),
                    modifier = Modifier.size((16f * cardScale).dp),
                )
            }
        }
    }
}

/**
 * 3. Editorial NUMBERS row — large tabular word count on the right.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EditorialBookRowNumbers(
    book: BookSummary,
    showStatusLabel: Boolean,
    showCardArrow: Boolean,
    singleLineTitle: Boolean,
    cardScale: Float,
    smoothPhysics: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    isFirst: Boolean = false,
) {
    val design = LocalAppDesign.current
    val statusColor = design.statusColor(book.status)
    val interactionSource = remember { MutableInteractionSource() }
    val secondaryStat = book.secondaryStat.ifEmpty { book.format.badgeLabel.lowercase() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .testTag("book_card_${book.id}")
            .springPressScale(
                interactionSource = interactionSource,
                enabled = smoothPhysics,
                pressedScale = 0.985f,
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    top = ((if (isFirst) 6f else 10f) * cardScale).dp,
                    bottom = (10f * cardScale).dp,
                ),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = book.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = design.font,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = (16f * cardScale).sp,
                            lineHeight = (20.5f * cardScale).sp,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                            lineHeightStyle = LineHeightStyle(
                                alignment = LineHeightStyle.Alignment.Center,
                                trim = LineHeightStyle.Trim.FirstLineTop,
                            ),
                        ),
                        color = design.foregroundColor,
                        maxLines = if (singleLineTitle) 1 else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height((4f * cardScale).dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy((6f * cardScale).dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size((6.5f * cardScale).dp)
                                .clip(CircleShape)
                                .background(statusColor),
                        )
                        val tagLine = buildString {
                            if (showStatusLabel) {
                                append(book.status.label.uppercase())
                                append(" · ")
                            }
                            append(book.format.badgeLabel.uppercase())
                            if (book.isOngoing) append(" · ОНГ.")
                        }
                        Text(
                            text = tagLine,
                            style = EditorialMonoTextStyle.copy(
                                fontFamily = design.font,
                                fontSize = (10.5f * cardScale).sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.6.sp,
                            ),
                            color = if (showStatusLabel) statusColor else design.mutedTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(modifier = Modifier.width((12f * cardScale).dp))
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier.widthIn(min = (64f * cardScale).dp, max = (120f * cardScale).dp),
                ) {
                    Text(
                        text = book.formattedWords,
                        style = EditorialLiterataNumberStyle.copy(
                            fontFamily = design.font,
                            fontSize = (18f * cardScale).sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.3).sp,
                        ),
                        color = design.accent,
                        maxLines = 1,
                        textAlign = TextAlign.End,
                    )
                    Text(
                        text = secondaryStat,
                        style = EditorialMonoTextStyle.copy(
                            fontFamily = design.font,
                            fontSize = (11f * cardScale).sp,
                            fontWeight = FontWeight.Normal,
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
                        tint = design.mutedTextColor.copy(alpha = 0.6f),
                        modifier = Modifier.size((16f * cardScale).dp),
                    )
                }
            }
        }
    }
}
