package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.settings.AppSettings
import com.example.data.settings.ColorThemePreset
import com.example.data.settings.DarkThemePresets
import com.example.data.settings.ThemeMode
import com.example.ui.components.AppIcons
import com.example.ui.components.LibraryBottomSheet
import com.example.ui.components.LibraryTextField
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton
import com.example.ui.theme.applyCustomColorOverrides
import com.example.ui.theme.parseHexColorOrNull
import com.example.ui.theme.relativeLuminance
import com.example.ui.theme.resolveLibraryColorScheme

@Composable
fun ColorThemePresetsSection(
    settings: AppSettings,
    onApplyPreset: (ColorThemePreset) -> Unit,
    onRequestSaveCurrentTheme: () -> Unit,
    onRequestDeleteSavedTheme: (ColorThemePreset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val builtInPresets = DarkThemePresets.all
    val savedThemes = settings.savedColorThemes

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "Готовые тёмные темы",
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
            ),
            color = scheme.primary,
            modifier = Modifier.padding(start = 8.dp, top = 2.dp),
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            builtInPresets.chunked(2).forEach { rowPresets ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowPresets.forEach { preset ->
                        ThemePresetCard(
                            preset = preset,
                            isSelected = preset.matches(settings),
                            onClick = { onApplyPreset(preset) },
                            onDelete = null,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dark_theme_preset_${preset.id}"),
                        )
                    }
                    if (rowPresets.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Мои темы",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                ),
                color = scheme.primary,
            )
            TextButton(
                onClick = onRequestSaveCurrentTheme,
                modifier = Modifier.testTag("save_custom_theme_button"),
            ) {
                Icon(
                    imageVector = AppIcons.BadgeBackup,
                    contentDescription = null,
                    tint = scheme.primary,
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .size(16.dp),
                )
                Text(
                    text = "Сохранить текущую",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp,
                    ),
                    color = scheme.primary,
                )
            }
        }

        if (savedThemes.isEmpty()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(role = Role.Button, onClick = onRequestSaveCurrentTheme),
                shape = RoundedCornerShape(16.dp),
                color = scheme.surface,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(scheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = AppIcons.Plus,
                            contentDescription = null,
                            tint = scheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp),
                    ) {
                        Text(
                            text = "Сохранить свою тему",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = scheme.onSurface,
                        )
                        Text(
                            text = "Настройте цвета ниже и сохраните свой вариант",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                savedThemes.chunked(2).forEach { rowPresets ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowPresets.forEach { preset ->
                            ThemePresetCard(
                                preset = preset,
                                isSelected = preset.matches(settings),
                                onClick = { onApplyPreset(preset) },
                                onDelete = { onRequestDeleteSavedTheme(preset) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("saved_theme_${preset.id}"),
                            )
                        }
                        if (rowPresets.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemePresetCard(
    preset: ColorThemePreset,
    isSelected: Boolean,
    onClick: () -> Unit,
    onDelete: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val activeScheme = MaterialTheme.colorScheme
    val previewScheme = remember(preset) {
        val base = resolveLibraryColorScheme(
            theme = preset.themeMode,
            accentHex = preset.accentHex,
            systemIsDark = preset.themeMode != ThemeMode.LIGHT,
        )
        applyCustomColorOverrides(base, preset.customColors)
    }

    val borderColor = if (isSelected) activeScheme.primary else activeScheme.outlineVariant
    val borderWidth = if (isSelected) 2.dp else 0.75.dp
    val accentCheckTint = if (relativeLuminance(activeScheme.primary) > 0.45) {
        activeScheme.surface
    } else {
        Color.White
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(activeScheme.surface)
            .border(borderWidth, borderColor, RoundedCornerShape(16.dp))
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Miniature UI swatch preview inside preset card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(previewScheme.background)
                .border(0.5.dp, previewScheme.outlineVariant, RoundedCornerShape(11.dp))
                .padding(6.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(previewScheme.surfaceContainerLowest)
                    .padding(horizontal = 7.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(previewScheme.primary),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(4.dp)
                                .clip(RoundedCornerShape(50))
                                .background(previewScheme.onSurface.copy(alpha = 0.9f)),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.48f)
                                .height(3.dp)
                                .clip(RoundedCornerShape(50))
                                .background(previewScheme.onSurfaceVariant.copy(alpha = 0.7f)),
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(previewScheme.surfaceContainerHigh),
                    )
                    Box(
                        modifier = Modifier
                            .size(width = 18.dp, height = 6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(previewScheme.primary),
                    )
                }
            }

            if (isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(activeScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = AppIcons.Check,
                        contentDescription = "Активная тема",
                        tint = accentCheckTint,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(start = 2.dp, end = if (onDelete != null) 0.dp else 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = preset.name,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = if (isSelected) activeScheme.primary else activeScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (preset.themeMode == ThemeMode.AMOLED) {
                    Text(
                        text = "AMOLED",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = activeScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                } else if (onDelete != null) {
                    Text(
                        text = preset.themeMode.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = activeScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
            if (onDelete != null) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_saved_theme_${preset.id}"),
                ) {
                    Icon(
                        imageVector = AppIcons.Trash,
                        contentDescription = "Удалить тему ${preset.name}",
                        tint = activeScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun SaveColorThemeSheet(
    settings: AppSettings,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    var nameInput by remember { mutableStateOf("") }
    val trimmed = nameInput.trim()

    val previewDots = remember(scheme, settings.accentHex) {
        listOf(
            scheme.background,
            scheme.surfaceContainerLowest,
            scheme.surfaceContainerHigh,
            parseHexColorOrNull(settings.accentHex) ?: scheme.primary,
            scheme.onSurface,
        )
    }

    LibraryBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Сохранить тему",
                        style = MaterialTheme.typography.headlineSmall,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Режим: ${settings.theme.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    previewDots.forEach { dotColor ->
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                                .border(0.75.dp, scheme.outlineVariant, CircleShape),
                        )
                    }
                }
            }

            LibraryTextField(
                value = nameInput,
                onValueChange = { raw ->
                    nameInput = raw.take(ColorThemePreset.MAX_NAME_LENGTH)
                },
                label = "Название темы",
                placeholder = "Например, Ночной лес",
                imeAction = ImeAction.Done,
                textFieldModifier = Modifier.testTag("save_theme_name_input"),
            )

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
                    text = "Сохранить",
                    enabled = trimmed.isNotEmpty(),
                    onClick = {
                        if (trimmed.isNotEmpty()) {
                            onSave(trimmed)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_theme_confirm_button"),
                )
            }
        }
    }
}
