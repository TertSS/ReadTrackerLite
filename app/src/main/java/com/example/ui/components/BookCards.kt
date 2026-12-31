package com.example.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BookFormat
import com.example.data.model.BookStatus
import com.example.data.model.BookSummary
import com.example.data.settings.CardStyle
import com.example.ui.theme.rememberStatusColors
import com.example.ui.theme.tabular

private fun BookSummary.progressFractionOrNull(): Float? = when (format) {
    BookFormat.SERIES -> if (!countVolumes || ongoing || totalVolumes == null || totalVolumes <= 0.0) {
        null
    } else {
        (readVolumes.toFloat() / totalVolumes.toFloat()).coerceIn(0f, 1f)
    }
    BookFormat.SINGLE -> {
        val denom = totalVolumes?.takeIf { it > 0.0 } ?: 1.0
        (readVolumes.toFloat() / denom.toFloat()).coerceIn(0f, 1f)
    }
    BookFormat.WEB -> if (ongoing || totalChapters == null || totalChapters <= 0.0) {
        null
    } else {
        (readChapters.toFloat() / totalChapters.toFloat()).coerceIn(0f, 1f)
    }
}

@Composable
fun BookCard(
    item: BookSummary,
    cardStyle: CardStyle,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
) {
    when (cardStyle) {
        CardStyle.COZY -> TelegramBookRow(
            item = item,
            onClick = onClick,
            onLongClick = onLongClick,
            selected = selected,
            modifier = modifier,
        )
        CardStyle.COMPACT -> CompactBookRow(
            item = item,
            onClick = onClick,
            onLongClick = onLongClick,
            selected = selected,
            modifier = modifier,
        )
        CardStyle.MINIMAL -> MinimalBookRow(
            item = item,
            onClick = onClick,
            onLongClick = onLongClick,
            selected = selected,
            modifier = modifier,
        )
    }
}

/**
 * Default "Обложка" row matching modern Telegram chat list rhythm:
 * rounded book cover with ribbon bookmark on the left, bold grotesque title + muted preview,
 * right-aligned word count + pill badge counter, and inset hairline divider.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TelegramBookRow(
    item: BookSummary,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    selected: Boolean,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val visual = rememberStatusColors(item.status)
    val fraction = item.progressFractionOrNull()
    val bgColor = if (selected) scheme.primaryContainer.copy(alpha = 0.42f) else androidx.compose.ui.graphics.Color.Transparent

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(bgColor)
            .combinedClickable(
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .testTag("book_card_${item.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            BookCoverPlate(
                title = item.name,
                format = item.format,
                status = item.status,
                hero = false,
                modifier = Modifier.size(width = 42.dp, height = 56.dp),
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                    )
                    Text(
                        text = item.formattedWords,
                        style = MaterialTheme.typography.bodySmall.tabular().copy(
                            fontWeight = FontWeight.Medium,
                        ),
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    val subtitle = buildString {
                        append(item.format.label)
                        append(" · ")
                        append(item.status.label)
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(visual.accent),
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (item.progressLabel.isNotBlank()) {
                        val highlight = item.status == BookStatus.READING || item.status == BookStatus.DONE
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (highlight) visual.container else scheme.surfaceContainerHigh,
                        ) {
                            Text(
                                text = item.progressLabel,
                                style = MaterialTheme.typography.labelSmall.tabular().copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp,
                                ),
                                color = if (highlight) visual.onContainer else scheme.onSurfaceVariant,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }

                if (fraction != null) {
                    LibraryProgressBar(
                        fraction = fraction,
                        fillColor = visual.accent,
                        trackColor = scheme.surfaceContainerHigh,
                        height = 3.dp,
                    )
                }
            }
        }
    }
}

/**
 * "Компактный": dense Telegram list row with vertical status accent strip.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CompactBookRow(
    item: BookSummary,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    selected: Boolean,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val visual = rememberStatusColors(item.status)
    val bgColor = if (selected) scheme.primaryContainer.copy(alpha = 0.42f) else androidx.compose.ui.graphics.Color.Transparent

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(bgColor)
            .combinedClickable(
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .testTag("book_card_${item.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(36.dp)
                    .clip(RoundedCornerShape(50))
                    .background(visual.accent),
            )
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val meta = buildString {
                    append(item.format.label)
                    append(" · ")
                    append(item.status.label)
                    if (item.progressLabel.isNotBlank()) {
                        append(" · ")
                        append(item.progressLabel)
                    }
                }
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(12.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = scheme.surfaceContainerHigh,
            ) {
                Text(
                    text = item.formattedWords,
                    style = MaterialTheme.typography.labelMedium.tabular().copy(
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = scheme.onSurface,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
    }
}

/**
 * "Минимальный": ultra-clean chat-style row with dot status, title, and word count.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MinimalBookRow(
    item: BookSummary,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    selected: Boolean,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val visual = rememberStatusColors(item.status)
    val bgColor = if (selected) scheme.primaryContainer.copy(alpha = 0.42f) else androidx.compose.ui.graphics.Color.Transparent

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(bgColor)
            .combinedClickable(
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .testTag("book_card_${item.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(visual.accent),
            )
            Text(
                text = item.name,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${item.formattedWords} слов",
                style = MaterialTheme.typography.bodySmall.tabular(),
                color = scheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}
