package com.example.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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

private fun BookSummary.editorialProgressText(): String = when (format) {
    BookFormat.SINGLE -> ""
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
private fun EditorialMainContentRow(
    book: BookSummary,
    showStatusLabel: Boolean,
    showCardArrow: Boolean,
    singleLineTitle: Boolean,
    cardScale: Float,
    modifier: Modifier = Modifier,
) {
    val design = LocalAppDesign.current
    val wordsText = remember(book) { book.editorialWordsText() }
    val showProgress = book.format != BookFormat.SINGLE
    val metaStyle = editorialMonoStyle().copy(
        fontFamily = design.font,
        fontSize = (12f * cardScale).sp,
        lineHeight = (15f * cardScale).sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = 0.sp,
        platformStyle = PlatformTextStyle(includeFontPadding = false),
    )
    val wordsStyle = editorialNumberStyle().copy(
        fontFamily = design.font,
        fontSize = (14.5f * cardScale).sp,
        lineHeight = (19f * cardScale).sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = 0.sp,
        platformStyle = PlatformTextStyle(includeFontPadding = false),
        lineHeightStyle = LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Center,
            trim = LineHeightStyle.Trim.FirstLineTop,
        ),
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text = book.title,
            style = TextStyle(
                fontFamily = design.font,
                fontWeight = FontWeight.SemiBold,
                fontSize = (15f * cardScale).sp,
                lineHeight = (19f * cardScale).sp,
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
        Spacer(modifier = Modifier.width((10f * cardScale).dp))
        Column(
            horizontalAlignment = Alignment.End,
        ) {
            if (showStatusLabel) {
                Text(
                    text = wordsText,
                    style = wordsStyle,
                    color = if (book.effectiveWords > 0) design.foregroundColor else design.mutedTextColor,
                    maxLines = 1,
                    textAlign = TextAlign.End,
                )
                Spacer(modifier = Modifier.height((2f * cardScale).dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (showProgress) {
                        Text(
                            text = book.editorialProgressText(),
                            style = metaStyle,
                            color = design.mutedTextColor,
                            maxLines = 1,
                        )
                        Text(
                            text = " · ",
                            style = metaStyle,
                            color = design.mutedTextColor,
                            maxLines = 1,
                        )
                    }
                    Text(
                        text = book.status.label,
                        style = metaStyle,
                        color = design.statusColor(book.status),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End,
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (showProgress) {
                        Text(
                            text = book.editorialProgressText(),
                            style = metaStyle,
                            color = design.mutedTextColor,
                            maxLines = 1,
                        )
                        Text(
                            text = " · ",
                            style = metaStyle,
                            color = design.mutedTextColor,
                            maxLines = 1,
                        )
                    }
                    Text(
                        text = wordsText,
                        style = wordsStyle,
                        color = if (book.effectiveWords > 0) design.foregroundColor else design.mutedTextColor,
                        maxLines = 1,
                        textAlign = TextAlign.End,
                    )
                }
            }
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

/**
 * 1. Editorial COMPACT row — compact single-height ledger row with tucked 2dp progress bar.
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
                .padding(
                    top = (10f * cardScale).dp,
                    bottom = if (showBar) (4f * cardScale).dp else (10f * cardScale).dp,
                ),
        ) {
            EditorialMainContentRow(
                book = book,
                showStatusLabel = showStatusLabel,
                showCardArrow = showCardArrow,
                singleLineTitle = singleLineTitle,
                cardScale = cardScale,
            )
            if (showBar) {
                Spacer(modifier = Modifier.height((4f * cardScale).dp))
                EditorialProportionalBar(
                    ratio = progressRatio!!,
                    fillColor = design.accent,
                    trackColor = design.trackColor,
                    height = (2f * cardScale).coerceAtLeast(1.5f).dp,
                )
            }
        }
    }
}

/**
 * 2. Editorial MINIMAL row — clean compact ledger row without progress bar.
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
    val interactionSource = remember { MutableInteractionSource() }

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
        EditorialMainContentRow(
            book = book,
            showStatusLabel = showStatusLabel,
            showCardArrow = showCardArrow,
            singleLineTitle = singleLineTitle,
            cardScale = cardScale,
            modifier = Modifier.padding(vertical = (10f * cardScale).dp),
        )
    }
}

/**
 * 3. Editorial NUMBERS row — prominent tabular word count on the right, matching single-volume row height.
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
    val metaStyle = editorialMonoStyle().copy(
        fontFamily = design.font,
        fontSize = (12f * cardScale).sp,
        lineHeight = (15f * cardScale).sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = 0.sp,
        platformStyle = PlatformTextStyle(includeFontPadding = false),
    )
    val wordsStyle = editorialNumberStyle().copy(
        fontFamily = design.font,
        fontSize = if (book.effectiveWords > 0) (17f * cardScale).sp else (12f * cardScale).sp,
        lineHeight = (19f * cardScale).sp,
        fontWeight = if (book.effectiveWords > 0) FontWeight.SemiBold else FontWeight.Normal,
        letterSpacing = 0.sp,
        platformStyle = PlatformTextStyle(includeFontPadding = false),
        lineHeightStyle = LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Center,
            trim = LineHeightStyle.Trim.Both,
        ),
    )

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
                .padding(vertical = (10f * cardScale).dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = book.title,
                    style = TextStyle(
                        fontFamily = design.font,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = (15f * cardScale).sp,
                        lineHeight = (19f * cardScale).sp,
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
                if (showStatusLabel) {
                    Spacer(modifier = Modifier.height((2f * cardScale).dp))
                    Text(
                        text = book.status.label,
                        style = metaStyle,
                        color = design.statusColor(book.status),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(modifier = Modifier.width((10f * cardScale).dp))
            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier.widthIn(min = (56f * cardScale).dp),
            ) {
                if (showStatusLabel) {
                    Text(
                        text = wordsValue,
                        style = wordsStyle,
                        color = if (book.effectiveWords > 0) design.foregroundColor else design.mutedTextColor,
                        maxLines = 1,
                        textAlign = TextAlign.End,
                    )
                    if (book.format != BookFormat.SINGLE) {
                        Spacer(modifier = Modifier.height((2f * cardScale).dp))
                        Text(
                            text = progressText,
                            style = metaStyle,
                            color = design.mutedTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.End,
                        )
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (book.format != BookFormat.SINGLE) {
                            Text(
                                text = progressText,
                                style = metaStyle,
                                color = design.mutedTextColor,
                                maxLines = 1,
                            )
                            Spacer(modifier = Modifier.width((6f * cardScale).dp))
                        }
                        Text(
                            text = wordsValue,
                            style = wordsStyle,
                            color = if (book.effectiveWords > 0) design.foregroundColor else design.mutedTextColor,
                            maxLines = 1,
                            textAlign = TextAlign.End,
                        )
                    }
                }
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
