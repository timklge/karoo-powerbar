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

package de.timklge.karoopowerbar

import android.graphics.Color
import androidx.annotation.ColorInt
import androidx.annotation.StringRes
import androidx.core.graphics.ColorUtils
import io.hammerhead.karooext.models.UserProfile
import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

enum class Zone(val colorResource: Int){
    Zone0(R.color.zone0),
    Zone1(R.color.zone1),
    Zone2(R.color.zone2),
    Zone3(R.color.zone3),
    Zone4(R.color.zone4),
    Zone5(R.color.zone5),
    Zone6(R.color.zone6),
    Zone7(R.color.zone7),
    Zone8(R.color.zone8),
}

enum class ZoneColorCategory {
    POWER,
    HEART_RATE,
    OTHER,
}

@Serializable
enum class ZoneColorPreset(val id: String, @StringRes val labelResId: Int) {
    KAROO("karoo", R.string.zone_color_preset_karoo),
    ZWIFT("zwift", R.string.zone_color_preset_zwift),
    STRAVA("strava", R.string.zone_color_preset_strava),
    CUSTOM("custom", R.string.zone_color_preset_custom),
}

val zones = mapOf(
    1 to listOf(Zone.Zone7),
    2 to listOf(Zone.Zone1, Zone.Zone7),
    3 to listOf(Zone.Zone1, Zone.Zone3, Zone.Zone7),
    4 to listOf(Zone.Zone1, Zone.Zone3, Zone.Zone5, Zone.Zone7),
    5 to listOf(Zone.Zone1, Zone.Zone2, Zone.Zone3, Zone.Zone5, Zone.Zone7),
    6 to listOf(Zone.Zone1, Zone.Zone2, Zone.Zone3, Zone.Zone5, Zone.Zone7, Zone.Zone8),
    7 to listOf(Zone.Zone1, Zone.Zone2, Zone.Zone3, Zone.Zone5, Zone.Zone6, Zone.Zone7, Zone.Zone8),
    8 to listOf(Zone.Zone0, Zone.Zone1, Zone.Zone2, Zone.Zone3, Zone.Zone5, Zone.Zone6, Zone.Zone7, Zone.Zone8),
    9 to listOf(Zone.Zone0, Zone.Zone1, Zone.Zone2, Zone.Zone3, Zone.Zone4, Zone.Zone5, Zone.Zone6, Zone.Zone7, Zone.Zone8)
)

fun getZone(userZones: List<UserProfile.Zone>, value: Int): Zone? {
    val zoneList = zones[userZones.size] ?: return null

    userZones.forEachIndexed { index, zone ->
        if (value in zone.min..zone.max) {
            return zoneList.getOrNull(index) ?: Zone.Zone7
        }
    }

    return null
}

val zoneList = listOf(Zone.Zone0, Zone.Zone1, Zone.Zone2, Zone.Zone3, Zone.Zone4, Zone.Zone5, Zone.Zone6, Zone.Zone7, Zone.Zone8)

fun getZone(progress: Double): Zone {
    val index = (progress * zoneList.size).toInt().coerceIn(0, zoneList.size - 1)
    return zoneList[index]
}

object ZoneColors {
    const val DEFAULT_ZONE_COUNT = 7
    const val MAX_ZONE_COUNT = 9

    /** Current/default Karoo zone palette matching colors.xml zone0..zone8. */
    val karooPalette: List<Int> = listOf(
        0xFF2386D9.toInt(), // Zone0 - Blue
        0xFF00B988.toInt(), // Zone1 - Teal
        0xFF60EEB2.toInt(), // Zone2 - Light Green
        0xFFFFF500.toInt(), // Zone3 - Yellow
        0xFFFDC84C.toInt(), // Zone4 - Amber
        0xFFFB8C65.toInt(), // Zone5 - Light Orange
        0xFFFE581F.toInt(), // Zone6 - Orange
        0xFFD60404.toInt(), // Zone7 - Red
        0xFFB700A2.toInt(), // Zone8 - Purple
    )

    /** Zwift zone palette: Grey, Blue, Green, Yellow, Orange, Red (plus Dark Grey / Yellow-Green / Purple for 7-9 zones). */
    val zwiftPalette: List<Int> = listOf(
        0xFF5A5A5A.toInt(), // 0 - Dark Grey
        0xFF7F7F7F.toInt(), // 1 - Grey (Z1 Recovery)
        0xFF338CFF.toInt(), // 2 - Blue (Z2 Endurance / HR Z1)
        0xFF59BF59.toInt(), // 3 - Green (Z3 Tempo / HR Z2)
        0xFF9BD14B.toInt(), // 4 - Yellow-Green (extra step for 9 zones)
        0xFFFFCC3F.toInt(), // 5 - Yellow (Z4 Threshold / HR Z3)
        0xFFFF6639.toInt(), // 6 - Orange (Z5 VO2 Max / HR Z4)
        0xFFFF330C.toInt(), // 7 - Red (Z6 Anaerobic / HR Z5)
        0xFFB700A2.toInt(), // 8 - Purple (Z7 Neuromuscular)
    )

    /** Strava Power monochromatic purple ramp (light lavender to deep purple). */
    val stravaPowerPalette: List<Int> = listOf(
        0xFFE5D4F7.toInt(),
        0xFFD5B8F2.toInt(),
        0xFFBD91EB.toInt(),
        0xFFA46AE2.toInt(),
        0xFF9352DB.toInt(),
        0xFF843AD4.toInt(),
        0xFF7126C2.toInt(),
        0xFF5C17A8.toInt(),
        0xFF420C80.toInt(),
    )

    /** Strava Heart Rate monochromatic red ramp (light coral pink to deep crimson). */
    val stravaHeartRatePalette: List<Int> = listOf(
        0xFFFFD8D4.toInt(),
        0xFFFFB5AE.toInt(),
        0xFFFF8D82.toInt(),
        0xFFFA6557.toInt(),
        0xFFF24E3E.toInt(),
        0xFFE6392E.toInt(),
        0xFFCC261D.toInt(),
        0xFFAD1710.toInt(),
        0xFF800B06.toInt(),
    )

    /** Strava red/orange brand ramp for non-HR/Power bars. */
    val stravaOtherPalette: List<Int> = listOf(
        0xFFFFE0CC.toInt(),
        0xFFFFC199.toInt(),
        0xFFFFA066.toInt(),
        0xFFFF7D33.toInt(),
        0xFFFC6714.toInt(),
        0xFFFC5200.toInt(),
        0xFFE03E00.toInt(),
        0xFFC22700.toInt(),
        0xFF941500.toInt(),
    )

    private fun pickFromNineStepPalette(palette: List<Int>, zoneCount: Int): List<Int> {
        val count = zoneCount.coerceAtLeast(1)
        val mappedZones = zones[count]
        if (mappedZones != null) {
            return mappedZones.map { palette[it.ordinal] }
        }
        return List(count) { index ->
            val fraction = if (count == 1) 0.5 else index.toDouble() / (count - 1).toDouble()
            palette[(fraction * palette.lastIndex).roundToInt().coerceIn(0, palette.lastIndex)]
        }
    }

    private fun pickZwiftPalette(zoneCount: Int, category: ZoneColorCategory): List<Int> {
        val count = zoneCount.coerceAtLeast(1)
        val indices = when (count) {
            1 -> listOf(7)
            2 -> listOf(2, 7)
            3 -> listOf(2, 3, 7)
            4 -> listOf(2, 3, 5, 7)
            5 -> if (category == ZoneColorCategory.HEART_RATE) {
                // Zwift 5 HR zones: Blue, Green, Yellow, Orange, Red
                listOf(2, 3, 5, 6, 7)
            } else {
                // 5 Power zones: Grey, Blue, Green, Yellow, Red
                listOf(1, 2, 3, 5, 7)
            }
            6 -> listOf(1, 2, 3, 5, 6, 7) // Zwift 6 Power zones: Grey, Blue, Green, Yellow, Orange, Red
            7 -> listOf(1, 2, 3, 5, 6, 7, 8) // 7 Coggan zones: Grey, Blue, Green, Yellow, Orange, Red, Purple
            8 -> listOf(0, 1, 2, 3, 5, 6, 7, 8)
            9 -> listOf(0, 1, 2, 3, 4, 5, 6, 7, 8)
            else -> return pickFromNineStepPalette(zwiftPalette, count)
        }
        return indices.map { zwiftPalette[it] }
    }

    fun getPresetContinuousPalette(
        preset: ZoneColorPreset,
        category: ZoneColorCategory = ZoneColorCategory.OTHER,
    ): List<Int> = when (preset) {
        ZoneColorPreset.KAROO, ZoneColorPreset.CUSTOM -> karooPalette
        ZoneColorPreset.ZWIFT -> zwiftPalette
        ZoneColorPreset.STRAVA -> when (category) {
            ZoneColorCategory.POWER -> stravaPowerPalette
            ZoneColorCategory.HEART_RATE -> stravaHeartRatePalette
            ZoneColorCategory.OTHER -> stravaOtherPalette
        }
    }

    fun getPresetZonePalette(
        preset: ZoneColorPreset,
        zoneCount: Int,
        category: ZoneColorCategory = ZoneColorCategory.POWER,
    ): List<Int> = when (preset) {
        ZoneColorPreset.KAROO, ZoneColorPreset.CUSTOM -> pickFromNineStepPalette(karooPalette, zoneCount)
        ZoneColorPreset.ZWIFT -> pickZwiftPalette(zoneCount, category)
        ZoneColorPreset.STRAVA -> pickFromNineStepPalette(getPresetContinuousPalette(preset, category), zoneCount)
    }

    fun displayZoneCount(powerZoneCount: Int, hrZoneCount: Int): Int {
        val displayPowerCount = powerZoneCount.coerceIn(1, MAX_ZONE_COUNT)
        val displayHrCount = hrZoneCount.coerceIn(1, MAX_ZONE_COUNT)
        return maxOf(displayPowerCount, displayHrCount)
    }

    internal fun samplePalette(palette: List<Int>, targetCount: Int): List<Int> {
        val count = targetCount.coerceAtLeast(1)
        if (palette.isEmpty()) return emptyList()
        if (palette.size == count) return palette
        if (count == 1) return listOf(palette.last())
        if (palette.size == 1) return List(count) { palette.first() }
        return List(count) { index ->
            val fraction = index.toDouble() / (count - 1).toDouble()
            palette[(fraction * palette.lastIndex).roundToInt().coerceIn(0, palette.lastIndex)]
        }
    }

    fun resolveCustomColors(
        sourcePreset: ZoneColorPreset,
        customZoneColors: List<Int>,
        zoneCount: Int,
        category: ZoneColorCategory = ZoneColorCategory.POWER,
    ): List<Int> {
        val count = zoneCount.coerceIn(1, MAX_ZONE_COUNT)
        return if (sourcePreset == ZoneColorPreset.CUSTOM && customZoneColors.isNotEmpty()) {
            samplePalette(customZoneColors, count)
        } else {
            getPresetZonePalette(sourcePreset, count, category)
        }
    }

    fun seedCustomColorsIfEmpty(
        currentPreset: ZoneColorPreset,
        newPreset: ZoneColorPreset,
        customZoneColors: List<Int>,
        powerZoneCount: Int,
        hrZoneCount: Int,
    ): List<Int> {
        return if (newPreset == ZoneColorPreset.CUSTOM && customZoneColors.isEmpty()) {
            resolveCustomColors(
                sourcePreset = currentPreset,
                customZoneColors = customZoneColors,
                zoneCount = displayZoneCount(powerZoneCount, hrZoneCount),
                category = ZoneColorCategory.POWER,
            )
        } else {
            customZoneColors
        }
    }

    /**
     * Extends a displayed preset palette (e.g. a 5-zone Strava HR palette) to [targetSize]
     * while preserving every displayed color at its exact index and avoiding duplicate colors.
     */
    fun extendPresetPalette(
        displayed: List<Int>,
        targetSize: Int,
        preset: ZoneColorPreset,
        category: ZoneColorCategory,
    ): List<Int> {
        if (displayed.size >= targetSize) return displayed.take(targetSize)

        val continuous = getPresetContinuousPalette(preset, category)
        val lastIdx = displayed.lastOrNull()?.let { continuous.indexOf(it) } ?: -1
        val darker = if (lastIdx in 0 until continuous.lastIndex) {
            continuous.subList(lastIdx + 1, continuous.size)
        } else {
            emptyList()
        }

        val result = (displayed + darker).take(targetSize).toMutableList()
        while (result.size < targetSize) {
            val base = result.lastOrNull() ?: continuous.last()
            result.add(ColorUtils.blendARGB(base, Color.BLACK, 0.25f))
        }
        return result
    }

    fun formatHex(@ColorInt color: Int): String = String.format(java.util.Locale.US, "#%06X", 0xFFFFFF and color)

    @ColorInt
    fun parseHex(input: String): Int? {
        val cleaned = input.trim().removePrefix("#")
        if (cleaned.length != 6 || !cleaned.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) {
            return null
        }
        val rgb = cleaned.toIntOrNull(16) ?: return null
        return (0xFF shl 24) or (rgb and 0xFFFFFF)
    }
}

fun PowerbarSettings.getZonePalette(
    zoneCount: Int,
    category: ZoneColorCategory = ZoneColorCategory.POWER,
): List<Int> {
    val count = zoneCount.coerceAtLeast(1)
    if (zoneColorPreset == ZoneColorPreset.CUSTOM && customZoneColors.isNotEmpty()) {
        return ZoneColors.samplePalette(customZoneColors, count)
    }
    return ZoneColors.getPresetZonePalette(zoneColorPreset, count, category)
}

@ColorInt
fun PowerbarSettings.getZoneColor(
    userZones: List<UserProfile.Zone>,
    value: Int,
    category: ZoneColorCategory,
): Int {
    if (userZones.isEmpty()) {
        return getZonePalette(ZoneColors.DEFAULT_ZONE_COUNT, category).last()
    }

    val palette = getZonePalette(userZones.size, category)
    val matchedIndex = userZones.indexOfFirst { value in it.min..it.max }
    if (matchedIndex != -1) {
        return palette[matchedIndex.coerceIn(0, palette.lastIndex)]
    }

    val fallbackIndex = userZones.indexOfLast { value >= it.min }.coerceAtLeast(0)
    return palette[fallbackIndex.coerceIn(0, palette.lastIndex)]
}

@ColorInt
fun PowerbarSettings.getProgressZoneColor(
    progress: Double,
    category: ZoneColorCategory = ZoneColorCategory.OTHER,
    roundIndex: Boolean = false,
): Int {
    val palette = if (zoneColorPreset == ZoneColorPreset.CUSTOM && customZoneColors.isNotEmpty()) {
        customZoneColors
    } else {
        ZoneColors.getPresetContinuousPalette(zoneColorPreset, category)
    }
    if (!progress.isFinite()) return palette.first()
    val rawIndex = if (roundIndex) {
        (progress * palette.size).roundToInt()
    } else {
        (progress * palette.size).toInt()
    }
    return palette[rawIndex.coerceIn(0, palette.lastIndex)]
}