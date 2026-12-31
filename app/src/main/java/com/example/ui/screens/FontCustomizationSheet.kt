package com.example.ui.screens

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import com.example.data.settings.AppFontOption
import com.example.data.settings.AppSettings
import com.example.ui.components.AppIcons
import com.example.ui.components.LibraryBottomSheet
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SectionDivider
import com.example.ui.components.TelegramGroupCard
import com.example.ui.theme.resolveFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private const val MAX_FONT_FILE_BYTES = 12L * 1024L * 1024L

private val BuiltInFontOptions = listOf(
    AppFontOption.DEFAULT,
    AppFontOption.SYSTEM_SANS,
    AppFontOption.SYSTEM_SERIF,
    AppFontOption.SYSTEM_MONO,
    AppFontOption.SYSTEM_CURSIVE,
)

@Composable
fun FontPickerSheet(
    settings: AppSettings,
    onDismiss: () -> Unit,
    onSelectOption: (AppFontOption) -> Unit,
    onCustomFontImported: (name: String, path: String) -> Unit,
    onRemoveCustomFont: () -> Unit,
    onImportError: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val pickFontLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = importCustomFontFile(context, uri)
                result.fold(
                    onSuccess = { (name, path) -> onCustomFontImported(name, path) },
                    onFailure = { err ->
                        onImportError(err.message ?: "Не удалось загрузить шрифт")
                    },
                )
            }
        }
    }

    val hasCustomFont = !settings.customFontPath.isNullOrBlank() &&
        remember(settings.customFontPath) {
            File(settings.customFontPath.orEmpty()).let { it.exists() && it.canRead() }
        }

    LibraryBottomSheet(onDismissRequest = onDismiss) {
        Text(
            text = "Шрифт",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
        )

        TelegramGroupCard(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "Повелитель тайн",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Читаю · 5/8 т. · 485 000 слов",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }

        BuiltInFontOptions.forEachIndexed { idx, option ->
            val previewFamily = remember(option) { resolveFontFamily(option) }
            val selected = settings.fontOption == option
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("font_option_${option.key}")
                    .clickable(role = Role.RadioButton) { onSelectOption(option) }
                    .padding(start = 12.dp, end = 20.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(
                    selected = selected,
                    onClick = { onSelectOption(option) },
                    colors = RadioButtonDefaults.colors(
                        selectedColor = MaterialTheme.colorScheme.primary,
                        unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                )
                Spacer(Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = previewFamily,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = option.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (idx < BuiltInFontOptions.lastIndex || hasCustomFont) {
                SectionDivider(insetStart = 60.dp, insetEnd = 20.dp)
            }
        }

        if (hasCustomFont) {
            val customFamily = remember(settings.customFontPath) {
                resolveFontFamily(AppFontOption.CUSTOM, settings.customFontPath)
            }
            val selected = settings.fontOption == AppFontOption.CUSTOM
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("font_option_custom")
                    .clickable(role = Role.RadioButton) { onSelectOption(AppFontOption.CUSTOM) }
                    .padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(
                    selected = selected,
                    onClick = { onSelectOption(AppFontOption.CUSTOM) },
                    colors = RadioButtonDefaults.colors(
                        selectedColor = MaterialTheme.colorScheme.primary,
                        unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                )
                Spacer(Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = settings.customFontName ?: "Свой шрифт",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = customFamily,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Свой файл шрифта",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                IconButton(
                    onClick = onRemoveCustomFont,
                    modifier = Modifier.testTag("font_remove_custom"),
                ) {
                    Icon(
                        imageVector = AppIcons.Trash,
                        contentDescription = "Удалить свой шрифт",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        PrimaryButton(
            text = if (hasCustomFont) "Заменить файл шрифта (.ttf / .otf)" else "Загрузить файл шрифта (.ttf / .otf)",
            icon = AppIcons.Upload,
            onClick = {
                pickFontLauncher.launch(
                    arrayOf(
                        "font/*",
                        "application/x-font-ttf",
                        "application/x-font-otf",
                        "application/font-sfnt",
                        "application/octet-stream",
                    ),
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("font_import_button"),
        )
        Spacer(Modifier.height(6.dp))
    }
}

private suspend fun importCustomFontFile(
    context: Context,
    uri: Uri,
): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
    runCatching {
        val resolver = context.contentResolver
        val rawName = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: "custom_font.ttf"

        val ext = rawName.substringAfterLast('.', missingDelimiterValue = "").lowercase()
        val safeExt = when (ext) {
            "otf" -> "otf"
            "ttc" -> "ttc"
            else -> "ttf"
        }

        val dir = File(context.filesDir, "custom_fonts").apply { mkdirs() }
        val tempFile = File(dir, "tmp_${System.currentTimeMillis()}.$safeExt")

        try {
            val input = resolver.openInputStream(uri)
                ?: throw IllegalArgumentException("Не удалось открыть файл")

            var totalBytes = 0L
            input.use { stream ->
                tempFile.outputStream().use { out ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = stream.read(buffer)
                        if (read <= 0) break
                        totalBytes += read
                        if (totalBytes > MAX_FONT_FILE_BYTES) {
                            throw IllegalArgumentException("Файл слишком большой (макс. 12 МБ)")
                        }
                        out.write(buffer, 0, read)
                    }
                }
            }

            if (totalBytes < 16L || !hasValidFontHeader(tempFile)) {
                throw IllegalArgumentException("Выберите файл шрифта .ttf или .otf")
            }

            // Verify Android's font engine can actually parse this file
            runCatching { Typeface.createFromFile(tempFile) }
                .getOrElse { throw IllegalArgumentException("Файл шрифта повреждён или не поддерживается") }

            dir.listFiles()?.forEach { existing ->
                if (existing.absolutePath != tempFile.absolutePath) {
                    existing.delete()
                }
            }
            val destFile = File(dir, "custom_font_${System.currentTimeMillis()}.$safeExt")
            if (!tempFile.renameTo(destFile)) {
                tempFile.copyTo(destFile, overwrite = true)
                tempFile.delete()
            }

            val displayLabel = rawName
                .substringBeforeLast('.', missingDelimiterValue = rawName)
                .trim()
                .ifEmpty { rawName }
            displayLabel to destFile.absolutePath
        } catch (t: Throwable) {
            tempFile.delete()
            throw t
        }
    }
}

private fun hasValidFontHeader(file: File): Boolean {
    val header = ByteArray(4)
    val read = file.inputStream().use { it.read(header) }
    if (read < 4) return false
    val b0 = header[0].toInt() and 0xFF
    val b1 = header[1].toInt() and 0xFF
    val b2 = header[2].toInt() and 0xFF
    val b3 = header[3].toInt() and 0xFF
    val isTrueType = b0 == 0x00 && b1 == 0x01 && b2 == 0x00 && b3 == 0x00
    val isOpenTypeCff = b0 == 'O'.code && b1 == 'T'.code && b2 == 'T'.code && b3 == 'O'.code
    val isAppleTrueType = b0 == 't'.code && b1 == 'r'.code && b2 == 'u'.code && b3 == 'e'.code
    val isTrueTypeCollection = b0 == 't'.code && b1 == 't'.code && b2 == 'c'.code && b3 == 'f'.code
    return isTrueType || isOpenTypeCff || isAppleTrueType || isTrueTypeCollection
}
