package com.example.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BookFormat
import com.example.data.model.BookStatus
import com.example.data.model.BookSummary
import com.example.ui.theme.LocalAppDesign
import com.example.ui.theme.editorialMonoStyle
import com.example.ui.theme.editorialNumberStyle

private fun BookSummary.editorialFormatText(): String = when (format) {
    BookFormat.SERIES -> "серия"
    BookFormat.WEB -> "веб"
    BookFormat.SINGLE -> "одиночный том"
}

private fun BookSummary.editorialProgressText(): String = when (format) {
    BookFormat.SINGLE -> "1 т."
    BookFormat.WEB -> {
        val totalStr = if (isOngoing || totalWebChapters == null || totalWebChapters <= 0) "?" else totalWebChapters.toString()
        "$effectiveWebChapters/$totalStr гл."
    }
    BookFormat.SERIES -> {
        val totalStr = if (isOngoing || totalVolumes == null || totalVolumes <= 0) "?" else totalVolumes.toString()
        "$effectiveVolumes/$totalStr т."
    }
}

private fun BookSummary.editorialProgressRatio(): Float? = when {
    format == BookFormat.SINGLE -> null
    isOngoing -> null
    format == BookFormat.WEB && totalWebChapters != null && totalWebChapters > 0 ->
        (effectiveWebChapters.toFloat() / totalWebChapters.toFloat()).coerceIn(0f, 1f)
    format == BookFormat.SERIES && totalVolumes != null && totalVolumes > 0 ->
        (effectiveVolumes.toFloat() / totalVolumes.toFloat()).coerceIn(0f, 1f)
    else -> null
}

private fun BookSummary.editorialWordsText(): String =
    if (effectiveWords > 0) "$formattedWords сл." else "нет данных"

@Composable
private fun EditorialMetaPartsRow(
    book: BookSummary,
    showStatusLabel: Boolean,
    cardScale: Float,
) {
    val design = LocalAppDesign.current
    val metaStyle = editorialMonoStyle().copy(
        fontFamily = design.font,
        fontSize = (12.5f * cardScale).sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = 0.sp,
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy((14f * cardScale).dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = book.editorialFormatText(),
            style = metaStyle,
            color = design.mutedTextColor,
            maxLines = 1,
        )
        Text(
            text = book.editorialProgressText(),
            style = metaStyle,
            color = design.mutedTextColor,
            maxLines = 1,
        )
        if (showStatusLabel) {
            Text(
                text = book.status.label,
                style = metaStyle,
                color = design.statusColor(book.status),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * 1. Editorial COMPACT row — title + words on top, 3-part metadata row below, solid 3dp progress bar.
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
    val interactionSource = remember { MutableInteractionSource() }
    val wordsText = remember(book) { book.editorialWordsText() }
    val progressRatio = remember(book) { book.editorialProgressRatio() }
    val showBar = progressRatio != null && book.status != BookStatus.COMPLETED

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
                .padding(vertical = (14f * cardScale).dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = book.title,
                    style = TextStyle(
                        fontFamily = design.font,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = (15f * cardScale).sp,
                        lineHeight = (20f * cardScale).sp,
                        letterSpacing = 0.sp,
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
                Spacer(modifier = Modifier.width((12f * cardScale).dp))
                Text(
                    text = wordsText,
                    style = editorialNumberStyle().copy(
                        fontFamily = design.font,
                        fontSize = (15f * cardScale).sp,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.sp,
                    ),
                    color = if (book.effectiveWords > 0) design.foregroundColor else design.mutedTextColor,
                    maxLines = 1,
                    textAlign = TextAlign.End,
                )
                if (showCardArrow) {
                    Spacer(modifier = Modifier.width((4f * cardScale).dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = design.mutedTextColor,
                        modifier = Modifier.size((16f * cardScale).dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height((2f * cardScale).dp))
            EditorialMetaPartsRow(
                book = book,
                showStatusLabel = showStatusLabel,
                cardScale = cardScale,
            )
            if (showBar) {
                Spacer(modifier = Modifier.height((10f * cardScale).dp))
                EditorialProportionalBar(
                    ratio = progressRatio!!,
                    fillColor = design.accent,
                    trackColor = design.trackColor,
                    height = 3.dp,
                )
            }
        }
    }
}

/**
 * 2. Editorial MINIMAL row — clean ledger row without progress bar.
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
    val interactionSource = remember { MutableInteractionSource() }
    val wordsText = remember(book) { book.editorialWordsText() }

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
                .padding(vertical = (14f * cardScale).dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = book.title,
                    style = TextStyle(
                        fontFamily = design.font,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = (15f * cardScale).sp,
                        lineHeight = (20f * cardScale).sp,
                        letterSpacing = 0.sp,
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
                Spacer(modifier = Modifier.width((12f * cardScale).dp))
                Text(
                    text = wordsText,
                    style = editorialNumberStyle().copy(
                        fontFamily = design.font,
                        fontSize = (15f * cardScale).sp,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.sp,
                    ),
                    color = if (book.effectiveWords > 0) design.foregroundColor else design.mutedTextColor,
                    maxLines = 1,
                    textAlign = TextAlign.End,
                )
                if (showCardArrow) {
                    Spacer(modifier = Modifier.width((4f * cardScale).dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = design.mutedTextColor,
                        modifier = Modifier.size((16f * cardScale).dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height((2f * cardScale).dp))
            EditorialMetaPartsRow(
                book = book,
                showStatusLabel = showStatusLabel,
                cardScale = cardScale,
            )
        }
    }
}

/**
 * 3. Editorial NUMBERS row — larger tabular word count on the right, clean 14dp gap metadata on the left.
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
    val interactionSource = remember { MutableInteractionSource() }
    val wordsValue = remember(book) {
        if (book.effectiveWords > 0) book.formattedWords else "нет данных"
    }
    val progressText = remember(book) { book.editorialProgressText() }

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
                .padding(vertical = (14f * cardScale).dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = book.title,
                    style = TextStyle(
                        fontFamily = design.font,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = (15f * cardScale).sp,
                        lineHeight = (20f * cardScale).sp,
                        letterSpacing = 0.sp,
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
                Spacer(modifier = Modifier.height((2f * cardScale).dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy((14f * cardScale).dp),
                ) {
                    Text(
                        text = book.editorialFormatText(),
                        style = editorialMonoStyle().copy(
                            fontFamily = design.font,
                            fontSize = (12.5f * cardScale).sp,
                            fontWeight = FontWeight.Normal,
                            letterSpacing = 0.sp,
                        ),
                        color = design.mutedTextColor,
                        maxLines = 1,
                    )
                    if (showStatusLabel) {
                        Text(
                            text = book.status.label,
                            style = editorialMonoStyle().copy(
                                fontFamily = design.font,
                                fontSize = (12.5f * cardScale).sp,
                                fontWeight = FontWeight.Normal,
                                letterSpacing = 0.sp,
                            ),
                            color = design.statusColor(book.status),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width((12f * cardScale).dp))
            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier.widthIn(min = (64f * cardScale).dp, max = (130f * cardScale).dp),
            ) {
                Text(
                    text = wordsValue,
                    style = editorialNumberStyle().copy(
                        fontFamily = design.font,
                        fontSize = if (book.effectiveWords > 0) (18f * cardScale).sp else (12.5f * cardScale).sp,
                        fontWeight = if (book.effectiveWords > 0) FontWeight.SemiBold else FontWeight.Normal,
                        letterSpacing = 0.sp,
                    ),
                    color = if (book.effectiveWords > 0) design.accent else design.mutedTextColor,
                    maxLines = 1,
                    textAlign = TextAlign.End,
                )
                Text(
                    text = progressText,
                    style = editorialMonoStyle().copy(
                        fontFamily = design.font,
                        fontSize = (12.5f * cardScale).sp,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.sp,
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
                    tint = design.mutedTextColor,
                    modifier = Modifier.size((16f * cardScale).dp),
                )
            }
        }
    }
}
