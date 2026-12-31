package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BookFormat
import com.example.data.model.BookStatus
import com.example.data.settings.AccentPresets
import com.example.data.settings.AppSettings
import com.example.data.settings.ColorRole
import com.example.data.settings.ColorRoleGroup
import com.example.data.settings.ColorThemePreset
import com.example.ui.components.AppIcons
import com.example.ui.components.BookCoverPlate
import com.example.ui.components.LibraryBottomSheet
import com.example.ui.components.LibraryTextField
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton
import com.example.ui.components.SectionDivider
import com.example.ui.components.StatusTag
import com.example.ui.components.TelegramGroupCard
import com.example.ui.theme.LocalCustomColors
import com.example.ui.theme.parseHexColorOrNull
import com.example.ui.theme.relativeLuminance
import com.example.ui.theme.resolveColorRoleColor
import com.example.ui.theme.tabular
import com.example.ui.theme.toHexString
import kotlin.math.roundToInt

private val QuickColorSwatches = listOf(
    "#2AABEE", "#5C7CFA", "#9B6BF2", "#EC4899", "#EE5D52",
    "#F5A623", "#2AB87A", "#14B8A6", "#64748B", "#F2F6FA",
    "#1D2733", "#131A21", "#000000",
)

@Composable
fun AllColorsSheet(
    settings: AppSettings,
    onDismiss: () -> Unit,
    onPickRole: (ColorRole) -> Unit,
    onResetAllColors: () -> Unit,
    onApplyPreset: (ColorThemePreset) -> Unit,
    onRequestSaveCurrentTheme: () -> Unit,
    onRequestDeleteSavedTheme: (ColorThemePreset) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val custom = LocalCustomColors.current
    val overrideCount = custom.overrideCount() +
        if (!settings.accentHex.equals(AccentPresets.DEFAULT_HEX, ignoreCase = true)) 1 else 0

    LibraryBottomSheet(onDismissRequest = onDismiss, scrollable = false) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Все цвета",
                    style = MaterialTheme.typography.headlineSmall,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                )
                if (overrideCount > 0) {
                    TextButton(
                        onClick = onResetAllColors,
                        modifier = Modifier.testTag("reset_all_colors_button"),
                    ) {
                        Text(
                            text = "Сбросить все",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = scheme.error,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Live mini preview showing how background, card, text, pill, accent, status, and cover interact
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(scheme.background)
                    .border(0.75.dp, scheme.outlineVariant, RoundedCornerShape(16.dp))
                    .padding(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = scheme.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        BookCoverPlate(
                            title = "П",
                            format = BookFormat.SERIES,
                            status = BookStatus.READING,
                            modifier = Modifier.size(width = 30.dp, height = 40.dp),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "Повелитель тайн",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Серия · 485 000 слов",
                                style = MaterialTheme.typography.bodySmall.tabular(),
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                        StatusTag(status = BookStatus.READING)
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ColorThemePresetsSection(
                settings = settings,
                onApplyPreset = onApplyPreset,
                onRequestSaveCurrentTheme = onRequestSaveCurrentTheme,
                onRequestDeleteSavedTheme = onRequestDeleteSavedTheme,
            )

            ColorRoleGroup.entries.forEach { group ->
                val roles = ColorRole.entries.filter { it.group == group }
                Text(
                    text = group.label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                    ),
                    color = scheme.primary,
                    modifier = Modifier.padding(start = 8.dp, top = 4.dp),
                )
                TelegramGroupCard(
                    containerColor = scheme.surface,
                ) {
                    roles.forEachIndexed { idx, role ->
                        val activeColor = resolveColorRoleColor(role, scheme, custom)
                        val isOverridden = if (role == ColorRole.ACCENT) {
                            !settings.accentHex.equals(AccentPresets.DEFAULT_HEX, ignoreCase = true)
                        } else {
                            custom.get(role) != null
                        }
                        val hexText = if (role == ColorRole.ACCENT) {
                            settings.accentHex
                        } else {
                            custom.get(role) ?: activeColor.toHexString()
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("color_role_${role.key}")
                                .clickable { onPickRole(role) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(activeColor)
                                    .border(1.dp, scheme.outlineVariant, CircleShape),
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(1.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = role.label,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                        color = scheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (isOverridden) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(scheme.primary),
                                        )
                                    }
                                }
                                Text(
                                    text = role.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = hexText,
                                style = MaterialTheme.typography.labelSmall.tabular().copy(
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = if (isOverridden) scheme.primary else scheme.onSurfaceVariant,
                            )
                            Icon(
                                imageVector = AppIcons.ChevronRight,
                                contentDescription = null,
                                tint = scheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        if (idx < roles.lastIndex) {
                            SectionDivider(insetStart = 56.dp, insetEnd = 14.dp)
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
fun ColorPickerSheet(
    role: ColorRole,
    currentHex: String,
    isOverridden: Boolean,
    onDismiss: () -> Unit,
    onResetRole: () -> Unit,
    onApplyHex: (String) -> Unit,
) {
    val initialColor = remember(role, currentHex) {
        parseHexColorOrNull(currentHex) ?: Color(0xFF2AABEE)
    }
    val initialHsv = remember(initialColor) {
        FloatArray(3).also { android.graphics.Color.colorToHSV(initialColor.toArgb(), it) }
    }

    var hue by remember(role, currentHex) { mutableFloatStateOf(initialHsv[0]) }
    var sat by remember(role, currentHex) { mutableFloatStateOf(initialHsv[1]) }
    var value by remember(role, currentHex) { mutableFloatStateOf(initialHsv[2]) }
    var hexInput by remember(role, currentHex) {
        mutableStateOf(AccentPresets.normalizeHexOrNull(currentHex) ?: initialColor.toHexString())
    }

    val currentColor = remember(hue, sat, value) {
        Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value)))
    }
    val normalizedHex = AccentPresets.normalizeHexOrNull(hexInput)
    val isHexInvalid = hexInput.isNotBlank() && normalizedHex == null
    val scheme = MaterialTheme.colorScheme

    fun syncFromHsv(h: Float, s: Float, v: Float) {
        hue = h.coerceIn(0f, 360f)
        sat = s.coerceIn(0f, 1f)
        value = v.coerceIn(0f, 1f)
        hexInput = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value))).toHexString()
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
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(currentColor)
                            .border(1.5.dp, scheme.outlineVariant, CircleShape),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = role.label,
                            style = MaterialTheme.typography.titleLarge,
                            color = scheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = role.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (isOverridden || role == ColorRole.ACCENT) {
                    TextButton(onClick = onResetRole) {
                        Text(
                            text = "Авто",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = scheme.primary,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Hue slider (full rainbow)
            val hueColors = remember {
                listOf(
                    Color(0xFFFF0000),
                    Color(0xFFFFFF00),
                    Color(0xFF00FF00),
                    Color(0xFF00FFFF),
                    Color(0xFF0000FF),
                    Color(0xFFFF00FF),
                    Color(0xFFFF0000),
                )
            }
            HsvGradientSlider(
                label = "Оттенок",
                fraction = (hue / 360f).coerceIn(0f, 1f),
                gradientColors = hueColors,
                thumbColor = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, 1f, 1f))),
                onFractionChange = { f -> syncFromHsv(f * 360f, sat, value) },
            )

            // Saturation slider
            val satStart = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, 0f, value)))
            val satEnd = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, 1f, value)))
            HsvGradientSlider(
                label = "Насыщенность",
                fraction = sat,
                gradientColors = listOf(satStart, satEnd),
                thumbColor = currentColor,
                onFractionChange = { f -> syncFromHsv(hue, f, value) },
            )

            // Brightness / Value slider
            val valEnd = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, 1f)))
            HsvGradientSlider(
                label = "Яркость",
                fraction = value,
                gradientColors = listOf(Color.Black, valEnd),
                thumbColor = currentColor,
                onFractionChange = { f -> syncFromHsv(hue, sat, f) },
            )

            // Curated quick swatches with full 48dp touch targets
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                QuickColorSwatches.forEach { hex ->
                    val swatchColor = parseHexColorOrNull(hex) ?: return@forEach
                    val selected = normalizedHex.equals(hex, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.RadioButton) {
                                val hsv = FloatArray(3)
                                android.graphics.Color.colorToHSV(swatchColor.toArgb(), hsv)
                                hue = hsv[0]
                                sat = hsv[1]
                                value = hsv[2]
                                hexInput = hex
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) scheme.onSurface else scheme.outlineVariant,
                                    shape = CircleShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = AppIcons.Check,
                                    contentDescription = null,
                                    tint = if (relativeLuminance(swatchColor) > 0.4) Color(0xFF0A1620) else Color.White,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }

            LibraryTextField(
                value = hexInput,
                onValueChange = { raw ->
                    val cleaned = raw.uppercase()
                        .filter { it == '#' || it in '0'..'9' || it in 'A'..'F' }
                        .take(7)
                    hexInput = cleaned
                    parseHexColorOrNull(cleaned)?.let { parsed ->
                        val hsv = FloatArray(3)
                        android.graphics.Color.colorToHSV(parsed.toArgb(), hsv)
                        hue = hsv[0]
                        sat = hsv[1]
                        value = hsv[2]
                    }
                },
                label = "Код HEX",
                placeholder = "#2AABEE",
                error = if (isHexInvalid) "Формат: #RRGGBB" else null,
                imeAction = ImeAction.Done,
                textFieldModifier = Modifier.testTag("custom_color_hex_input"),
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
                    text = "Применить",
                    enabled = normalizedHex != null,
                    onClick = {
                        if (normalizedHex != null) {
                            onApplyHex(normalizedHex)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("custom_color_apply_button"),
                )
            }
        }
    }
}

@Composable
private fun HsvGradientSlider(
    label: String,
    fraction: Float,
    gradientColors: List<Color>,
    thumbColor: Color,
    onFractionChange: (Float) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    var trackWidthPx by remember { mutableFloatStateOf(1f) }
    val thumbSizeDp = 24.dp
    val clamped = fraction.coerceIn(0f, 1f)

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurfaceVariant,
            )
            Text(
                text = "${(clamped * 100f).roundToInt()}%",
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = scheme.onSurfaceVariant,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        onFractionChange((offset.x / trackWidthPx).coerceIn(0f, 1f))
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        onFractionChange((change.position.x / trackWidthPx).coerceIn(0f, 1f))
                    }
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(gradientColors))
                    .border(0.75.dp, scheme.outlineVariant, RoundedCornerShape(50)),
            )
            Box(
                modifier = Modifier
                    .offset {
                        val maxOffset = (trackWidthPx - thumbSizeDp.toPx()).coerceAtLeast(0f)
                        IntOffset((maxOffset * clamped).roundToInt(), 0)
                    }
                    .size(thumbSizeDp)
                    .clip(CircleShape)
                    .background(thumbColor)
                    .border(2.5.dp, Color.White, CircleShape),
            )
        }
    }
}
