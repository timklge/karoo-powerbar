/*
 * Copyright 2024-2026 karoo-powerbar contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package de.timklge.karoopowerbar.screens

import androidx.activity.compose.BackHandler
import androidx.annotation.ColorInt
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import de.timklge.karoopowerbar.R
import de.timklge.karoopowerbar.ZoneColorCategory
import de.timklge.karoopowerbar.ZoneColorPreset
import de.timklge.karoopowerbar.ZoneColors
import java.util.Locale

private val pickerSwatchRows: List<List<Int>> = listOf(
    // Reds & pinks
    listOf(0xFF800B06, 0xFFD60404, 0xFFFF330C, 0xFFFA6557, 0xFFFFB5AE, 0xFFE91E63).map { it.toInt() },
    // Oranges
    listOf(0xFFC22700, 0xFFFC5200, 0xFFFE581F, 0xFFFF6639, 0xFFFB8C65, 0xFFFFA066).map { it.toInt() },
    // Yellows & greens
    listOf(0xFFFDC84C, 0xFFFFCC3F, 0xFFFFF500, 0xFF9BD14B, 0xFF59BF59, 0xFF00B988).map { it.toInt() },
    // Teals & blues
    listOf(0xFF60EEB2, 0xFF00BCD4, 0xFF2386D9, 0xFF338CFF, 0xFF1565C0, 0xFF3F51B5).map { it.toInt() },
    // Purples & neutrals
    listOf(0xFF420C80, 0xFF7126C2, 0xFFA46AE2, 0xFFB700A2, 0xFF7F7F7F, 0xFFFFFFFF).map { it.toInt() },
)

@Composable
fun ColorStripBar(colors: List<Int>, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(14.dp)
            .clip(RoundedCornerShape(7.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(7.dp))
    ) {
        colors.forEach { colorInt ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .background(Color(colorInt))
            )
        }
    }
}

@Composable
fun ZoneColorPreviewStrip(
    preset: ZoneColorPreset,
    customZoneColors: List<Int>,
    powerZoneCount: Int,
    hrZoneCount: Int,
    modifier: Modifier = Modifier,
) {
    val displayPowerCount = powerZoneCount.coerceIn(1, ZoneColors.MAX_ZONE_COUNT)
    val displayHrCount = hrZoneCount.coerceIn(1, ZoneColors.MAX_ZONE_COUNT)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        when (preset) {
            ZoneColorPreset.STRAVA -> {
                LabeledColorStrip(
                    label = stringResource(R.string.zone_colors_power_label),
                    colors = ZoneColors.getPresetZonePalette(preset, displayPowerCount, ZoneColorCategory.POWER),
                )
                LabeledColorStrip(
                    label = stringResource(R.string.zone_colors_hr_label),
                    colors = ZoneColors.getPresetZonePalette(preset, displayHrCount, ZoneColorCategory.HEART_RATE),
                )
                LabeledColorStrip(
                    label = stringResource(R.string.zone_colors_other_label),
                    colors = ZoneColors.getPresetZonePalette(preset, ZoneColors.DEFAULT_ZONE_COUNT, ZoneColorCategory.OTHER),
                )
            }
            ZoneColorPreset.ZWIFT -> {
                LabeledColorStrip(
                    label = stringResource(R.string.zone_colors_power_label),
                    colors = ZoneColors.getPresetZonePalette(preset, displayPowerCount, ZoneColorCategory.POWER),
                )
                LabeledColorStrip(
                    label = stringResource(R.string.zone_colors_hr_label),
                    colors = ZoneColors.getPresetZonePalette(preset, displayHrCount, ZoneColorCategory.HEART_RATE),
                )
            }
            ZoneColorPreset.CUSTOM -> {
                val count = ZoneColors.displayZoneCount(displayPowerCount, displayHrCount)
                val colors = ZoneColors.resolveCustomColors(
                    sourcePreset = ZoneColorPreset.CUSTOM,
                    customZoneColors = customZoneColors,
                    zoneCount = count,
                )
                ColorStripBar(colors)
            }
            ZoneColorPreset.KAROO -> {
                ColorStripBar(ZoneColors.getPresetZonePalette(preset, displayPowerCount, ZoneColorCategory.POWER))
            }
        }
    }
}

@Composable
private fun LabeledColorStrip(label: String, colors: List<Int>) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.width(80.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        ColorStripBar(colors, modifier = Modifier.weight(1f))
    }
}

private data class EditingZone(
    val index: Int,
    @ColorInt val currentColor: Int,
    val basePalette: List<Int>,
)

@Composable
fun ZoneColorsScreen(
    preset: ZoneColorPreset,
    customZoneColors: List<Int>,
    powerZoneCount: Int,
    hrZoneCount: Int,
    onUpdateZoneColors: (ZoneColorPreset, List<Int>) -> Unit,
    onBack: () -> Unit,
) {
    val displayPowerCount = powerZoneCount.coerceIn(1, ZoneColors.MAX_ZONE_COUNT)
    val displayHrCount = hrZoneCount.coerceIn(1, ZoneColors.MAX_ZONE_COUNT)
    val displayZoneCount = ZoneColors.displayZoneCount(displayPowerCount, displayHrCount)

    var editingZone by remember { mutableStateOf<EditingZone?>(null) }

    val dropdownOptions = ZoneColorPreset.entries.map {
        DropdownOption(it.id, stringResource(it.labelResId))
    }
    val selectedOption = dropdownOptions.first { it.id == preset.id }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            ScreenHeader(stringResource(R.string.zone_colors_title))

            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SettingsCard {
                    Dropdown(
                        label = stringResource(R.string.zone_color_preset),
                        options = dropdownOptions,
                        selected = selectedOption,
                    ) { option ->
                        val newPreset = ZoneColorPreset.entries.first { it.id == option.id }
                        val newCustomColors = ZoneColors.seedCustomColorsIfEmpty(
                            currentPreset = preset,
                            newPreset = newPreset,
                            customZoneColors = customZoneColors,
                            powerZoneCount = displayPowerCount,
                            hrZoneCount = displayHrCount,
                        )
                        onUpdateZoneColors(newPreset, newCustomColors)
                    }

                    ZoneColorPreviewStrip(
                        preset = preset,
                        customZoneColors = customZoneColors,
                        powerZoneCount = displayPowerCount,
                        hrZoneCount = displayHrCount,
                    )

                    Text(
                        text = stringResource(
                            if (preset == ZoneColorPreset.STRAVA) R.string.zone_colors_strava_hint
                            else R.string.zone_colors_tap_hint
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }

                if (preset == ZoneColorPreset.STRAVA) {
                    val powerPalette = ZoneColors.getPresetZonePalette(
                        ZoneColorPreset.STRAVA,
                        displayPowerCount,
                        ZoneColorCategory.POWER
                    )
                    val powerBase = ZoneColors.extendPresetPalette(
                        displayed = powerPalette,
                        targetSize = displayZoneCount,
                        preset = ZoneColorPreset.STRAVA,
                        category = ZoneColorCategory.POWER,
                    )
                    SettingsCard {
                        Text(
                            text = stringResource(R.string.zone_colors_power_label),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        powerPalette.forEachIndexed { index, colorInt ->
                            ZoneColorRow(
                                zoneNumber = index + 1,
                                colorInt = colorInt,
                                onClick = {
                                    editingZone = EditingZone(index, colorInt, powerBase)
                                }
                            )
                            if (index < powerPalette.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            }
                        }
                    }

                    val hrPalette = ZoneColors.getPresetZonePalette(
                        ZoneColorPreset.STRAVA,
                        displayHrCount,
                        ZoneColorCategory.HEART_RATE
                    )
                    val hrBase = ZoneColors.extendPresetPalette(
                        displayed = hrPalette,
                        targetSize = displayZoneCount,
                        preset = ZoneColorPreset.STRAVA,
                        category = ZoneColorCategory.HEART_RATE,
                    )
                    SettingsCard {
                        Text(
                            text = stringResource(R.string.zone_colors_hr_label),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        hrPalette.forEachIndexed { index, colorInt ->
                            ZoneColorRow(
                                zoneNumber = index + 1,
                                colorInt = colorInt,
                                onClick = {
                                    editingZone = EditingZone(index, colorInt, hrBase)
                                }
                            )
                            if (index < hrPalette.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            }
                        }
                    }
                } else {
                    val displayedColors = ZoneColors.resolveCustomColors(
                        sourcePreset = preset,
                        customZoneColors = customZoneColors,
                        zoneCount = displayZoneCount,
                        category = ZoneColorCategory.POWER,
                    )
                    SettingsCard {
                        displayedColors.forEachIndexed { index, colorInt ->
                            ZoneColorRow(
                                zoneNumber = index + 1,
                                colorInt = colorInt,
                                onClick = {
                                    editingZone = EditingZone(index, colorInt, displayedColors)
                                }
                            )
                            if (index < displayedColors.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            }
                        }
                    }
                }

                if (preset == ZoneColorPreset.CUSTOM) {
                    FilledTonalButton(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        onClick = {
                            onUpdateZoneColors(ZoneColorPreset.KAROO, emptyList())
                        }
                    ) {
                        Text(stringResource(R.string.zone_colors_reset))
                    }
                }

                Spacer(modifier = Modifier.height(60.dp))
            }
        }

        BackButton(modifier = Modifier.align(Alignment.BottomStart), onClick = onBack)
    }

    editingZone?.let { target ->
        ColorPickerDialog(
            title = stringResource(R.string.zone_label, target.index + 1),
            initialColor = target.currentColor,
            onDismiss = { editingZone = null },
            onConfirm = { pickedColor ->
                val updated = target.basePalette.toMutableList()
                if (target.index in updated.indices) {
                    updated[target.index] = pickedColor
                }
                editingZone = null
                onUpdateZoneColors(ZoneColorPreset.CUSTOM, updated)
            }
        )
    }

    BackHandler(onBack = onBack)
}

@Composable
private fun ZoneColorRow(
    zoneNumber: Int,
    @ColorInt colorInt: Int,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = stringResource(R.string.zone_label, zoneNumber),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = ZoneColors.formatHex(colorInt),
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
            color = MaterialTheme.colorScheme.secondary,
        )
        Box(
            modifier = Modifier
                .width(42.dp)
                .height(26.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(colorInt))
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
        )
    }
}

@Composable
fun ColorPickerDialog(
    title: String,
    @ColorInt initialColor: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    var selectedColorInt by remember(initialColor) { mutableIntStateOf(initialColor) }
    var hexInput by remember(initialColor) {
        mutableStateOf(ZoneColors.formatHex(initialColor).removePrefix("#"))
    }
    val focusManager = LocalFocusManager.current

    val parsedHexColor = ZoneColors.parseHex(hexInput)
    val isHexValid = parsedHexColor != null
    val selectedColor = Color(selectedColorInt)
    val previewContentColor = if (selectedColor.luminance() > 0.5f) Color.Black else Color.White
    val hexTextStyle = MaterialTheme.typography.titleSmall.copy(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
    )

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )

                // Curated swatch grid
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    pickerSwatchRows.forEach { rowColors ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            rowColors.forEach { swatchInt ->
                                val isSelected = (swatchInt and 0xFFFFFF) == (selectedColorInt and 0xFFFFFF)
                                val swatchColor = Color(swatchInt)
                                val checkTint = if (swatchColor.luminance() > 0.5f) Color.Black else Color.White
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(
                                            width = if (isSelected) 2.5.dp else 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                            shape = CircleShape,
                                        )
                                        .clickable {
                                            focusManager.clearFocus()
                                            selectedColorInt = swatchInt
                                            hexInput = ZoneColors.formatHex(swatchInt).removePrefix("#")
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = checkTint,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Live color preview bar with editable hex code
                OutlinedTextField(
                    value = hexInput,
                    onValueChange = { newValue ->
                        val sanitized = newValue
                            .uppercase(Locale.US)
                            .filter { it in '0'..'9' || it in 'A'..'F' }
                            .take(6)
                        hexInput = sanitized
                        ZoneColors.parseHex(sanitized)?.let { parsed ->
                            selectedColorInt = parsed
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    isError = !isHexValid,
                    shape = RoundedCornerShape(10.dp),
                    textStyle = hexTextStyle,
                    prefix = {
                        Text(
                            text = "#",
                            style = hexTextStyle,
                        )
                    },
                    placeholder = {
                        Text(
                            text = "RRGGBB",
                            style = hexTextStyle,
                        )
                    },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        autoCorrectEnabled = false,
                        keyboardType = KeyboardType.Ascii,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { focusManager.clearFocus() },
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = selectedColor,
                        unfocusedContainerColor = selectedColor,
                        errorContainerColor = selectedColor,
                        focusedTextColor = previewContentColor,
                        unfocusedTextColor = previewContentColor,
                        errorTextColor = previewContentColor,
                        focusedPrefixColor = previewContentColor.copy(alpha = 0.8f),
                        unfocusedPrefixColor = previewContentColor.copy(alpha = 0.8f),
                        errorPrefixColor = previewContentColor.copy(alpha = 0.8f),
                        focusedPlaceholderColor = previewContentColor.copy(alpha = 0.5f),
                        unfocusedPlaceholderColor = previewContentColor.copy(alpha = 0.5f),
                        errorPlaceholderColor = previewContentColor.copy(alpha = 0.5f),
                        focusedTrailingIconColor = previewContentColor.copy(alpha = 0.8f),
                        unfocusedTrailingIconColor = previewContentColor.copy(alpha = 0.8f),
                        errorTrailingIconColor = previewContentColor.copy(alpha = 0.8f),
                        cursorColor = previewContentColor,
                        errorCursorColor = previewContentColor,
                        selectionColors = TextSelectionColors(
                            handleColor = previewContentColor,
                            backgroundColor = previewContentColor.copy(alpha = 0.3f),
                        ),
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        errorBorderColor = MaterialTheme.colorScheme.error,
                    ),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    TextButton(
                        enabled = isHexValid,
                        onClick = { onConfirm(parsedHexColor ?: selectedColorInt) },
                    ) {
                        Text(stringResource(R.string.action_save))
                    }
                }
            }
        }
    }
}
