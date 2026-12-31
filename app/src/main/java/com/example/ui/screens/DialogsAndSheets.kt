package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.data.model.BookStatus
import com.example.data.model.BookSummary
import com.example.data.settings.AccentPresets
import com.example.data.settings.GoalKey
import com.example.ui.components.AppIcons
import com.example.ui.components.LibraryBottomSheet
import com.example.ui.components.LibraryDialog
import com.example.ui.components.LibraryListActionItem
import com.example.ui.components.LibraryTextField
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton
import com.example.ui.components.SectionDivider
import com.example.ui.components.StatusFilterChips
import com.example.ui.theme.buildTonalDarkColorScheme
import com.example.ui.theme.buildTonalLightColorScheme
import com.example.ui.theme.parseHexColorOrNull
import com.example.ui.theme.relativeLuminance
import com.example.ui.theme.tabular

@Composable
fun QuickActionsSheet(
    book: BookSummary,
    onDismiss: () -> Unit,
    onSelectStatus: (BookStatus) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    LibraryBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = book.name,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = buildString {
                        append(book.format.label)
                        if (book.formattedWords.isNotBlank()) {
                            append(" · ")
                            append(book.formattedWords)
                            append(" слов")
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Статус",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                StatusFilterChips(
                    selectedStatus = book.status,
                    onSelect = onSelectStatus,
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        SectionDivider(insetStart = 0.dp, insetEnd = 0.dp)

        LibraryListActionItem(
            headline = "Редактировать",
            leadingIcon = AppIcons.Pencil,
            leadingTint = MaterialTheme.colorScheme.primary,
            onClick = onEdit,
        )
        LibraryListActionItem(
            headline = "Удалить тайтл",
            leadingIcon = AppIcons.Trash,
            leadingTint = MaterialTheme.colorScheme.error,
            headlineColor = MaterialTheme.colorScheme.error,
            onClick = onDelete,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccentColorSheet(
    currentHex: String,
    onDismiss: () -> Unit,
    onSelectHex: (String) -> Unit,
) {
    var hexInput by remember(currentHex) {
        mutableStateOf(AccentPresets.normalizeHexOrNull(currentHex) ?: AccentPresets.DEFAULT_HEX)
    }
    val parsedColor = remember(hexInput) { parseHexColorOrNull(hexInput) }
    val normalizedCurrent = AccentPresets.normalizeHexOrNull(hexInput)
    val isHexInvalid = hexInput.isNotBlank() && parsedColor == null
    val previewColor = parsedColor ?: MaterialTheme.colorScheme.primary

    LibraryBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "Цвет акцента",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            val isDarkSurface = relativeLuminance(MaterialTheme.colorScheme.surface) < 0.35
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy((-2).dp),
            ) {
                AccentPresets.all.forEach { preset ->
                    val presetColor = parseHexColorOrNull(preset.hex) ?: MaterialTheme.colorScheme.primary
                    val isSelected = normalizedCurrent.equals(preset.hex, ignoreCase = true)
                    val presetScheme = remember(preset.hex, isDarkSurface) {
                        if (isDarkSurface) {
                            buildTonalDarkColorScheme(presetColor)
                        } else {
                            buildTonalLightColorScheme(presetColor)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isSelected) {
                            presetScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 0.75.dp,
                            color = if (isSelected) {
                                presetScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                        ),
                        modifier = Modifier
                            .testTag("accent_preset_${preset.name}")
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable(role = Role.RadioButton) {
                                hexInput = preset.hex
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(androidx.compose.foundation.shape.CircleShape)
                                    .background(presetColor),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = AppIcons.Check,
                                        contentDescription = null,
                                        tint = if (relativeLuminance(presetColor) > 0.4) Color(0xFF0A1620) else Color.White,
                                        modifier = Modifier.size(12.dp),
                                    )
                                }
                            }
                            Text(
                                text = preset.name,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = if (isSelected) {
                                    presetScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .size(48.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(previewColor)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, androidx.compose.foundation.shape.CircleShape),
                )
                LibraryTextField(
                    value = hexInput,
                    onValueChange = { raw ->
                        val cleaned = raw.uppercase()
                            .filter { it == '#' || it in '0'..'9' || it in 'A'..'F' }
                            .take(7)
                        hexInput = cleaned
                    },
                    label = "Свой HEX",
                    placeholder = "#2AABEE",
                    error = if (isHexInvalid) "Формат: #RRGGBB" else null,
                    helper = "Контраст подбирается автоматически",
                    imeAction = ImeAction.Done,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SecondaryButton(
                    text = "Отмена",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                PrimaryButton(
                    text = "Применить",
                    enabled = normalizedCurrent != null,
                    onClick = {
                        if (normalizedCurrent != null) {
                            onSelectHex(normalizedCurrent)
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
fun GoalDialog(
    goalKey: GoalKey,
    currentValue: Int?,
    onDismiss: () -> Unit,
    onSave: (Int?) -> Unit,
) {
    var valueText by remember(goalKey, currentValue) {
        mutableStateOf(currentValue?.takeIf { it > 0 }?.toString() ?: "")
    }
    var errorText by remember(goalKey) { mutableStateOf<String?>(null) }

    LibraryDialog(
        title = goalKey.label,
        body = "Укажите целевое значение или оставьте поле пустым, чтобы скрыть цель.",
        onDismissRequest = onDismiss,
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LibraryTextField(
                    value = valueText,
                    onValueChange = { raw ->
                        valueText = raw.filter { it.isDigit() }.take(9)
                        errorText = null
                    },
                    label = "Цель",
                    placeholder = "Например: 500000",
                    error = errorText,
                    numeric = true,
                    imeAction = ImeAction.Done,
                    textFieldModifier = Modifier.testTag("goal_input"),
                )
                if (currentValue != null && currentValue > 0) {
                    TextButton(
                        onClick = {
                            onSave(null)
                            onDismiss()
                        },
                    ) {
                        Text(
                            text = "Сбросить цель",
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        },
        confirmText = "Сохранить",
        onConfirm = {
            if (valueText.isBlank()) {
                onSave(null)
                onDismiss()
            } else {
                val parsed = valueText.toIntOrNull()
                if (parsed == null || parsed <= 0) {
                    errorText = "Введите число больше 0"
                } else {
                    onSave(parsed)
                    onDismiss()
                }
            }
        },
    )
}
