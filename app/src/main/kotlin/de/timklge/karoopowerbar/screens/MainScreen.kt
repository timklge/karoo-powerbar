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

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusState
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.LifecycleResumeEffect
import de.timklge.karoopowerbar.CustomProgressBarBarSize
import de.timklge.karoopowerbar.CustomProgressBarFontSize
import de.timklge.karoopowerbar.ForegroundService
import de.timklge.karoopowerbar.KarooPowerbarExtension
import de.timklge.karoopowerbar.PowerbarSettings
import de.timklge.karoopowerbar.R
import de.timklge.karoopowerbar.SettingsTarget
import de.timklge.karoopowerbar.StoredSettings
import de.timklge.karoopowerbar.ZoneColorPreset
import de.timklge.karoopowerbar.ZoneColors
import de.timklge.karoopowerbar.addProfileSettings
import de.timklge.karoopowerbar.datatypes.SelectedSource
import de.timklge.karoopowerbar.deleteProfileSettings
import de.timklge.karoopowerbar.saveSettings
import de.timklge.karoopowerbar.saveSettingsInBackground
import de.timklge.karoopowerbar.streamSettings
import de.timklge.karoopowerbar.streamStoredSettings
import de.timklge.karoopowerbar.streamUserProfile
import de.timklge.karoopowerbar.util.Updater
import io.hammerhead.karooext.KarooSystemService
import io.hammerhead.karooext.models.UserProfile
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun BarSelectDialog(
    currentSelectedSource: SelectedSource,
    onHide: () -> Unit,
    onSelect: (SelectedSource) -> Unit
) {
    Dialog(onDismissRequest = { onHide() }) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            shape = RoundedCornerShape(10.dp),
        ) {
            Column(
                modifier = Modifier
                    .padding(5.dp)
                    .verticalScroll(rememberScrollState())
                    .fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {

                SelectedSource.entries.forEach { pattern ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelect(pattern)
                            }, verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = currentSelectedSource == pattern, onClick = {
                            onSelect(pattern)
                        })
                        Text(
                            text = stringResource(pattern.labelResId),
                            modifier = Modifier.padding(start = 10.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MainScreen(onFinish: () -> Unit) {
    val ctx = LocalContext.current
    val stored = remember(ctx) { ctx.streamStoredSettings() }.collectAsState(initial = null).value ?: return
    val activeRideProfileName by rememberActiveRideProfileName()
    val coroutineScope = rememberCoroutineScope()

    var showProfileList by rememberSaveable { mutableStateOf(stored.profiles.isNotEmpty()) }
    // Key of the profile whose settings are edited, null for the default settings
    var profileKey by rememberSaveable { mutableStateOf<String?>(null) }

    fun openProfile(key: String?) {
        profileKey = key
        showProfileList = false
    }

    if (showProfileList) {
        ProfileListScreen(
            stored = stored,
            activeRideProfileName = activeRideProfileName,
            onOpenDefault = { openProfile(null) },
            onOpenProfile = { openProfile(it) },
            onAddProfile = { name ->
                coroutineScope.launch {
                    val key = ctx.addProfileSettings(name, stored.default)
                    if (key != null) openProfile(key)
                }
            },
            onFinish = onFinish,
        )
    } else {
        key(profileKey) {
            SettingsScreen(
                profileKey = profileKey,
                stored = stored,
                activeRideProfileName = activeRideProfileName,
                onBack = { if (stored.profiles.isNotEmpty()) showProfileList = true else onFinish() },
                onShowProfileList = { showProfileList = true },
                onOpenProfile = { openProfile(it) },
                onProfileDeleted = { deletedKey ->
                    if (stored.profiles.keys.any { it != deletedKey }) showProfileList = true else openProfile(null)
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsScreen(
    profileKey: String?,
    stored: StoredSettings,
    activeRideProfileName: String?,
    onBack: () -> Unit,
    onShowProfileList: () -> Unit,
    onOpenProfile: (String) -> Unit,
    onProfileDeleted: (String) -> Unit,
) {
    var karooConnected by remember { mutableStateOf(false) }
    val ctx = LocalContext.current
    val initialSettings = remember(ctx, profileKey) { stored.exact(profileKey) ?: stored.default }
    val coroutineScope = rememberCoroutineScope()
    val karooSystem = remember { KarooSystemService(ctx) }

    var profileDialogVisible by remember { mutableStateOf(false) }
    var deleteDialogVisible by remember { mutableStateOf(false) }
    var profileDeleted by remember { mutableStateOf(false) }

    var bottomSelectedSource by remember { mutableStateOf(initialSettings.bottomBarSource) }
    var topSelectedSource by remember { mutableStateOf(initialSettings.topBarSource) }

    var splitTopBar by remember { mutableStateOf(initialSettings.splitTopBar) }
    var splitBottomBar by remember { mutableStateOf(initialSettings.splitBottomBar) }

    var topSelectedSourceLeft by remember { mutableStateOf(initialSettings.topBarLeftSource) }
    var topSelectedSourceRight by remember { mutableStateOf(initialSettings.topBarRightSource) }
    var bottomSelectedSourceLeft by remember { mutableStateOf(initialSettings.bottomBarLeftSource) }
    var bottomSelectedSourceRight by remember { mutableStateOf(initialSettings.bottomBarRightSource) }

    var bottomBarDialogVisible by remember { mutableStateOf(false) }
    var topBarDialogVisible by remember { mutableStateOf(false) }

    var topBarLeftDialogVisible by remember { mutableStateOf(false) }
    var topBarRightDialogVisible by remember { mutableStateOf(false) }
    var bottomBarLeftDialogVisible by remember { mutableStateOf(false) }
    var bottomBarRightDialogVisible by remember { mutableStateOf(false) }

    var showAlerts by remember { mutableStateOf(false) }
    var givenPermissions by remember { mutableStateOf(false) }

    var onlyShowWhileRiding by remember { mutableStateOf(initialSettings.onlyShowWhileRiding) }
    var colorBasedOnZones by remember { mutableStateOf(initialSettings.useZoneColors) }
    var zoneColorPreset by remember { mutableStateOf(initialSettings.zoneColorPreset) }
    var customZoneColors by remember { mutableStateOf(initialSettings.customZoneColors) }
    var showZoneColorsScreen by rememberSaveable { mutableStateOf(false) }
    var showLabelOnBars by remember { mutableStateOf(initialSettings.showLabelOnBars) }
    var barBarSize by remember { mutableStateOf(initialSettings.barBarSize) }
    var barFontSize by remember { mutableStateOf(initialSettings.barFontSize) }
    var stickToEdge by remember { mutableStateOf(initialSettings.stickToEdge) }
    var enableUpdateNotifications by remember { mutableStateOf(initialSettings.enableUpdateNotifications) }
    var availableUpdate by remember { mutableStateOf<Updater.UpdateInfo?>(null) }

    var minCadence by remember { mutableStateOf(initialSettings.minCadence.toString()) }
    var maxCadence by remember { mutableStateOf(initialSettings.maxCadence.toString()) }
    var minSpeed by remember {
        mutableStateOf(
            (initialSettings.minSpeed * 3.6f).roundToInt().toString()
        )
    }
    var maxSpeed by remember {
        mutableStateOf(
            (initialSettings.maxSpeed * 3.6f).roundToInt().toString()
        )
    }
    var isImperial by remember { mutableStateOf(false) }
    var customMinPower by remember { mutableStateOf(initialSettings.minPower?.toString() ?: "") }
    var customMaxPower by remember { mutableStateOf(initialSettings.maxPower?.toString() ?: "") }
    var customMinHr by remember { mutableStateOf(initialSettings.minHr?.toString() ?: "") }
    var customMaxHr by remember { mutableStateOf(initialSettings.maxHr?.toString() ?: "") }
    var minGrade by remember { mutableStateOf(initialSettings.minGradient?.toString() ?: "") }
    var maxGrade by remember { mutableStateOf(initialSettings.maxGradient?.toString() ?: "") }
    var minPedalSmoothness by remember {
        mutableStateOf(
            initialSettings.minPedalSmoothness?.roundToInt()?.toString()
                ?: PowerbarSettings.defaultMinPedalSmoothnessPercent.roundToInt().toString()
        )
    }
    var maxPedalSmoothness by remember {
        mutableStateOf(
            initialSettings.maxPedalSmoothness?.roundToInt()?.toString()
                ?: PowerbarSettings.defaultMaxPedalSmoothnessPercent.roundToInt().toString()
        )
    }
    var useCustomPowerRange by remember { mutableStateOf(initialSettings.useCustomPowerRange) }
    var useCustomHrRange by remember { mutableStateOf(initialSettings.useCustomHrRange) }

    var profileMaxHr by remember { mutableIntStateOf(0) }
    var profileRestHr by remember { mutableIntStateOf(0) }
    var profileMinPower by remember { mutableIntStateOf(0) }
    var profileMaxPower by remember { mutableIntStateOf(0) }
    var profilePowerZoneCount by remember { mutableIntStateOf(ZoneColors.DEFAULT_ZONE_COUNT) }
    var profileHrZoneCount by remember { mutableIntStateOf(5) }

    var anyFieldHasFocus by remember { mutableStateOf(false) }

    fun buildSettings(): PowerbarSettings {
        val minSpeedSetting =
            (minSpeed.toIntOrNull()?.toFloat()?.div((if (isImperial) 2.23694f else 3.6f)))
                ?: PowerbarSettings.defaultMinSpeedMs
        val maxSpeedSetting =
            (maxSpeed.toIntOrNull()?.toFloat()?.div((if (isImperial) 2.23694f else 3.6f)))
                ?: PowerbarSettings.defaultMaxSpeedMs

        return PowerbarSettings(
            bottomBarSource = bottomSelectedSource, topBarSource = topSelectedSource,
            splitTopBar = splitTopBar,
            splitBottomBar = splitBottomBar,
            topBarLeftSource = topSelectedSourceLeft,
            topBarRightSource = topSelectedSourceRight,
            bottomBarLeftSource = bottomSelectedSourceLeft,
            bottomBarRightSource = bottomSelectedSourceRight,
            onlyShowWhileRiding = onlyShowWhileRiding, showLabelOnBars = showLabelOnBars,
            stickToEdge = stickToEdge,
            enableUpdateNotifications = enableUpdateNotifications,
            useZoneColors = colorBasedOnZones,
            zoneColorPreset = zoneColorPreset,
            customZoneColors = customZoneColors,
            minCadence = minCadence.toIntOrNull() ?: PowerbarSettings.defaultMinCadence,
            maxCadence = maxCadence.toIntOrNull() ?: PowerbarSettings.defaultMaxCadence,
            minSpeed = minSpeedSetting, maxSpeed = maxSpeedSetting,
            minPower = customMinPower.toIntOrNull(),
            maxPower = customMaxPower.toIntOrNull(),
            minHr = customMinHr.toIntOrNull(),
            maxHr = customMaxHr.toIntOrNull(),
            minGradient = minGrade.toIntOrNull() ?: PowerbarSettings.defaultMinGradient,
            maxGradient = maxGrade.toIntOrNull() ?: PowerbarSettings.defaultMaxGradient,
            minPedalSmoothness = minPedalSmoothness.toFloatOrNull()
                ?: PowerbarSettings.defaultMinPedalSmoothnessPercent,
            maxPedalSmoothness = maxPedalSmoothness.toFloatOrNull()
                ?: PowerbarSettings.defaultMaxPedalSmoothnessPercent,
            barBarSize = barBarSize,
            barFontSize = barFontSize,
            useCustomPowerRange = useCustomPowerRange,
            useCustomHrRange = useCustomHrRange,
        )
    }

    suspend fun updateSettings() {
        if (profileDeleted) return

        Log.d(KarooPowerbarExtension.TAG, "Saving settings")
        ctx.saveSettings(profileKey, buildSettings())
    }

    fun updateFocus(focusState: FocusState) {
        val fieldGotFocus = focusState.isFocused
        // Only save settings when truly losing focus (not because another field gained focus)
        if (!fieldGotFocus && anyFieldHasFocus) {
            anyFieldHasFocus = false
            coroutineScope.launch { updateSettings() }
        } else if (fieldGotFocus) {
            anyFieldHasFocus = true
        }
    }

    fun updateField(update: () -> Unit) {
        update()
        coroutineScope.launch { updateSettings() }
    }

    LaunchedEffect(Unit) {
        karooSystem.streamUserProfile().distinctUntilChanged().collect { profileData ->
            isImperial =
                profileData.preferredUnit.distance == UserProfile.PreferredUnit.UnitType.IMPERIAL
            profileMaxHr = profileData.maxHr
            profileRestHr = profileData.restingHr
            if (profileData.powerZones.isNotEmpty()) {
                profileMinPower = profileData.powerZones.first().min
                profileMaxPower = profileData.powerZones.last().min + 50
                profilePowerZoneCount = profileData.powerZones.size
            }
            if (profileData.heartRateZones.isNotEmpty()) {
                profileHrZoneCount = profileData.heartRateZones.size
            }
        }
    }
    LaunchedEffect(Unit) {
        givenPermissions = Settings.canDrawOverlays(ctx)

        ctx.streamStoredSettings(onError = {
            Toast.makeText(ctx, R.string.settings_restore_error, Toast.LENGTH_LONG).show()
        })
            .mapNotNull { it.exact(profileKey) }
            .combine(karooSystem.streamUserProfile()) { settings, profile -> settings to profile }
            .distinctUntilChanged()
            .collect { (settings, profile) ->
                bottomSelectedSource = settings.bottomBarSource
                topSelectedSource = settings.topBarSource
                splitTopBar = settings.splitTopBar
                splitBottomBar = settings.splitBottomBar
                topSelectedSourceLeft = settings.topBarLeftSource
                topSelectedSourceRight = settings.topBarRightSource
                bottomSelectedSourceLeft = settings.bottomBarLeftSource
                bottomSelectedSourceRight = settings.bottomBarRightSource
                onlyShowWhileRiding = settings.onlyShowWhileRiding
                showLabelOnBars = settings.showLabelOnBars
                colorBasedOnZones = settings.useZoneColors
                zoneColorPreset = settings.zoneColorPreset
                customZoneColors = settings.customZoneColors
                barBarSize = settings.barBarSize
                barFontSize = settings.barFontSize
                stickToEdge = settings.stickToEdge
                enableUpdateNotifications = settings.enableUpdateNotifications
                isImperial =
                    profile.preferredUnit.distance == UserProfile.PreferredUnit.UnitType.IMPERIAL
                if (!anyFieldHasFocus) {
                    minCadence = settings.minCadence.toString()
                    maxCadence = settings.maxCadence.toString()
                    minSpeed =
                        (if (isImperial) settings.minSpeed * 2.23694f else settings.minSpeed * 3.6f).roundToInt()
                            .toString()
                    maxSpeed =
                        (if (isImperial) settings.maxSpeed * 2.23694f else settings.maxSpeed * 3.6f).roundToInt()
                            .toString()
                    customMinPower = settings.minPower?.toString() ?: ""
                    customMaxPower = settings.maxPower?.toString() ?: ""
                    customMinHr = settings.minHr?.toString() ?: ""
                    customMaxHr = settings.maxHr?.toString() ?: ""
                    minGrade = settings.minGradient?.toString() ?: ""
                    maxGrade = settings.maxGradient?.toString() ?: ""
                    minPedalSmoothness = settings.minPedalSmoothness?.roundToInt()?.toString()
                        ?: PowerbarSettings.defaultMinPedalSmoothnessPercent.roundToInt().toString()
                    maxPedalSmoothness = settings.maxPedalSmoothness?.roundToInt()?.toString()
                        ?: PowerbarSettings.defaultMaxPedalSmoothnessPercent.roundToInt().toString()
                }
                useCustomPowerRange = settings.useCustomPowerRange
                useCustomHrRange = settings.useCustomHrRange
            }
    }

    LaunchedEffect(Unit) {
        delay(1_000)
        showAlerts = true
    }

    LaunchedEffect(Unit) {
        karooSystem.connect { connected ->
            karooConnected = connected
        }
    }

    LaunchedEffect(karooConnected) {
        if (!karooConnected || updateCheckDone) return@LaunchedEffect

        val settings = ctx.streamSettings().first()
        if (!settings.enableUpdateNotifications) return@LaunchedEffect

        try {
            availableUpdate = Updater.checkForUpdate(ctx, karooSystem)
        } catch (e: Exception) {
            Log.w(KarooPowerbarExtension.TAG, "Update check failed", e)
        }
        updateCheckDone = true
    }

    LifecycleResumeEffect(Unit) {
        val hasOverlayPermission = Settings.canDrawOverlays(ctx)
        givenPermissions = hasOverlayPermission
        SettingsTarget.previewTarget.value = SettingsTarget.PreviewTarget(profileKey)
        if (hasOverlayPermission) {
            ctx.startService(
                Intent(ctx, ForegroundService::class.java).setAction(ForegroundService.ACTION_PREVIEW_START)
            )
        }

        onPauseOrDispose {
            SettingsTarget.previewTarget.value = null
            if (hasOverlayPermission) {
                ctx.startService(
                    Intent(ctx, ForegroundService::class.java).setAction(ForegroundService.ACTION_PREVIEW_STOP)
                )
            }
        }
    }

    fun isCharAllowed(index: Int, c: Char): Boolean {
        return c.isDigit() || (c == '-' && index == 0)
    }

    val settingsScrollState = rememberScrollState()

    if (showZoneColorsScreen) {
        ZoneColorsScreen(
            preset = zoneColorPreset,
            customZoneColors = customZoneColors,
            powerZoneCount = profilePowerZoneCount,
            hrZoneCount = profileHrZoneCount,
            onUpdateZoneColors = { newPreset, newCustomColors ->
                zoneColorPreset = newPreset
                customZoneColors = newCustomColors
                coroutineScope.launch { updateSettings() }
            },
            onBack = { showZoneColorsScreen = false },
        )
    } else {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                ScreenHeader(
                    if (profileKey == null) stringResource(R.string.powerbar_title)
                    else stringResource(R.string.profile_settings_title, profileKey)
                )
                Column(
                    modifier = Modifier
                        .verticalScroll(settingsScrollState)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {

                    if (showAlerts) {
                        if (!karooConnected) {
                            AlertCard(stringResource(R.string.karoo_connection_error))
                        }

                        if (!givenPermissions) {
                            AlertCard(stringResource(R.string.permission_not_granted))

                            FilledTonalButton(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp), onClick = {
                                    val myIntent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
                                    ctx.startActivity(myIntent, null)
                                }) {
                                Icon(
                                    Icons.Default.Build,
                                    contentDescription = stringResource(R.string.content_desc_give_permission)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(stringResource(R.string.give_permission))
                            }
                        }
                    }

                    SettingsCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                stringResource(R.string.top_bar),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            Text(stringResource(R.string.split))
                            Spacer(modifier = Modifier.width(10.dp))
                            Switch(checked = splitTopBar, onCheckedChange = {
                                splitTopBar = it
                                coroutineScope.launch { updateSettings() }
                            })
                        }

                        if (splitTopBar) {
                            FilledTonalButton(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(60.dp),
                                onClick = {
                                    topBarLeftDialogVisible = true
                                }) {
                                Icon(
                                    Icons.Default.Build,
                                    contentDescription = stringResource(R.string.content_desc_select),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    stringResource(
                                        R.string.top_bar_left,
                                        stringResource(topSelectedSourceLeft.labelResId)
                                    ), modifier = Modifier.weight(1.0f)
                                )
                            }

                            if (topBarLeftDialogVisible) {
                                BarSelectDialog(
                                    topSelectedSourceLeft,
                                    onHide = { topBarLeftDialogVisible = false },
                                    onSelect = { selected ->
                                        topSelectedSourceLeft = selected
                                        coroutineScope.launch { updateSettings() }
                                        topBarLeftDialogVisible = false
                                    })
                            }

                            FilledTonalButton(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(60.dp),
                                onClick = {
                                    topBarRightDialogVisible = true
                                }) {
                                Icon(
                                    Icons.Default.Build,
                                    contentDescription = stringResource(R.string.content_desc_select),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    stringResource(
                                        R.string.top_bar_right,
                                        stringResource(topSelectedSourceRight.labelResId)
                                    ), modifier = Modifier.weight(1.0f)
                                )
                            }

                            if (topBarRightDialogVisible) {
                                BarSelectDialog(
                                    topSelectedSourceRight,
                                    onHide = { topBarRightDialogVisible = false },
                                    onSelect = { selected ->
                                        topSelectedSourceRight = selected
                                        coroutineScope.launch { updateSettings() }
                                        topBarRightDialogVisible = false
                                    })
                            }
                        } else {
                            FilledTonalButton(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(60.dp),
                                onClick = {
                                    topBarDialogVisible = true
                                }) {
                                Icon(
                                    Icons.Default.Build,
                                    contentDescription = stringResource(R.string.content_desc_select),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    stringResource(
                                        R.string.top_bar_single,
                                        stringResource(topSelectedSource.labelResId)
                                    ), modifier = Modifier.weight(1.0f)
                                )
                            }
                        }

                        if (topBarDialogVisible) {
                            BarSelectDialog(
                                topSelectedSource,
                                onHide = { topBarDialogVisible = false },
                                onSelect = { selected ->
                                    topSelectedSource = selected
                                    coroutineScope.launch { updateSettings() }
                                    topBarDialogVisible = false
                                })
                        }

                    }
                    SettingsCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                stringResource(R.string.bottom_bar),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            Text(stringResource(R.string.split))
                            Spacer(modifier = Modifier.width(10.dp))
                            Switch(checked = splitBottomBar, onCheckedChange = {
                                splitBottomBar = it
                                coroutineScope.launch { updateSettings() }
                            })
                        }

                        if (splitBottomBar) {
                            FilledTonalButton(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(60.dp),
                                onClick = {
                                    bottomBarLeftDialogVisible = true
                                }) {
                                Icon(
                                    Icons.Default.Build,
                                    contentDescription = stringResource(R.string.content_desc_select),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    stringResource(
                                        R.string.bottom_bar_left,
                                        stringResource(bottomSelectedSourceLeft.labelResId)
                                    ), modifier = Modifier.weight(1.0f)
                                )
                            }

                            if (bottomBarLeftDialogVisible) {
                                BarSelectDialog(
                                    bottomSelectedSourceLeft,
                                    onHide = { bottomBarLeftDialogVisible = false },
                                    onSelect = { selected ->
                                        bottomSelectedSourceLeft = selected
                                        coroutineScope.launch { updateSettings() }
                                        bottomBarLeftDialogVisible = false
                                    })
                            }

                            FilledTonalButton(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(60.dp),
                                onClick = {
                                    bottomBarRightDialogVisible = true
                                }) {
                                Icon(
                                    Icons.Default.Build,
                                    contentDescription = stringResource(R.string.content_desc_select),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    stringResource(
                                        R.string.bottom_bar_right,
                                        stringResource(bottomSelectedSourceRight.labelResId)
                                    ), modifier = Modifier.weight(1.0f)
                                )
                            }

                            if (bottomBarRightDialogVisible) {
                                BarSelectDialog(
                                    bottomSelectedSourceRight,
                                    onHide = { bottomBarRightDialogVisible = false },
                                    onSelect = { selected ->
                                        bottomSelectedSourceRight = selected
                                        coroutineScope.launch { updateSettings() }
                                        bottomBarRightDialogVisible = false
                                    })
                            }
                        } else {
                            FilledTonalButton(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(60.dp),
                                onClick = {
                                    bottomBarDialogVisible = true
                                }) {
                                Icon(
                                    Icons.Default.Build,
                                    contentDescription = stringResource(R.string.content_desc_select),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    stringResource(
                                        R.string.bottom_bar_single,
                                        stringResource(bottomSelectedSource.labelResId)
                                    ), modifier = Modifier.weight(1.0f)
                                )
                            }
                        }

                        if (bottomBarDialogVisible) {
                            BarSelectDialog(
                                bottomSelectedSource,
                                onHide = { bottomBarDialogVisible = false },
                                onSelect = { selected ->
                                    bottomSelectedSource = selected
                                    coroutineScope.launch { updateSettings() }
                                    bottomBarDialogVisible = false
                                })
                        }

                    }
                    SettingsCard {
                        apply {
                            val dropdownOptions = CustomProgressBarBarSize.entries.toList()
                                .map { unit ->
                                    DropdownOption(
                                        unit.id,
                                        stringResource(unit.labelResId)
                                    )
                                }
                            val dropdownInitialSelection by remember(barBarSize) {
                                mutableStateOf(dropdownOptions.find { option -> option.id == barBarSize.id }!!)
                            }
                            Dropdown(
                                label = stringResource(R.string.bar_size),
                                options = dropdownOptions,
                                selected = dropdownInitialSelection
                            ) { selectedOption ->
                                barBarSize =
                                    CustomProgressBarBarSize.entries.find { unit -> unit.id == selectedOption.id }!!
                                coroutineScope.launch { updateSettings() }
                            }
                        }

                        apply {
                            val dropdownOptions = CustomProgressBarFontSize.entries.toList()
                                .map { unit ->
                                    DropdownOption(
                                        unit.id,
                                        stringResource(unit.labelResId)
                                    )
                                }
                            val dropdownInitialSelection by remember(barFontSize) {
                                mutableStateOf(dropdownOptions.find { option -> option.id == barFontSize.id }!!)
                            }
                            Dropdown(
                                label = stringResource(R.string.text_size),
                                options = dropdownOptions,
                                selected = dropdownInitialSelection
                            ) { selectedOption ->
                                barFontSize =
                                    CustomProgressBarFontSize.entries.find { unit -> unit.id == selectedOption.id }!!
                                coroutineScope.launch { updateSettings() }
                            }
                        }

                    }

                    if (topSelectedSource == SelectedSource.SPEED || topSelectedSource == SelectedSource.SPEED_3S ||
                        bottomSelectedSource == SelectedSource.SPEED || bottomSelectedSource == SelectedSource.SPEED_3S ||
                        (splitTopBar && (topSelectedSourceLeft == SelectedSource.SPEED || topSelectedSourceLeft == SelectedSource.SPEED_3S || topSelectedSourceRight == SelectedSource.SPEED || topSelectedSourceRight == SelectedSource.SPEED_3S)) ||
                        (splitBottomBar && (bottomSelectedSourceLeft == SelectedSource.SPEED || bottomSelectedSourceLeft == SelectedSource.SPEED_3S || bottomSelectedSourceRight == SelectedSource.SPEED || bottomSelectedSourceRight == SelectedSource.SPEED_3S))
                    ) {
                        SettingsCard {

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = minSpeed, modifier = Modifier
                                        .weight(1f)
                                        .absolutePadding(right = 2.dp)
                                        .onFocusEvent(::updateFocus),
                                    onValueChange = {
                                        updateField { minSpeed = it.filterIndexed(::isCharAllowed) }
                                    },
                                    label = { Text(stringResource(R.string.min_speed)) },
                                    suffix = { Text(stringResource(if (isImperial) R.string.unit_mph else R.string.unit_kph)) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true
                                )

                                OutlinedTextField(
                                    value = maxSpeed, modifier = Modifier
                                        .weight(1f)
                                        .absolutePadding(left = 2.dp)
                                        .onFocusEvent(::updateFocus),
                                    onValueChange = {
                                        updateField { maxSpeed = it.filterIndexed(::isCharAllowed) }
                                    },
                                    label = { Text(stringResource(R.string.max_speed)) },
                                    suffix = { Text(stringResource(if (isImperial) R.string.unit_mph else R.string.unit_kph)) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true
                                )
                            }

                        }
                    }

                    if (topSelectedSource.isPower() || bottomSelectedSource.isPower() ||
                        (splitTopBar && (topSelectedSourceLeft.isPower() || topSelectedSourceRight.isPower())) ||
                        (splitBottomBar && (bottomSelectedSourceLeft.isPower() || bottomSelectedSourceRight.isPower()))
                    ) {
                        SettingsCard {
                            SwitchRow(
                                stringResource(R.string.use_custom_power_range),
                                useCustomPowerRange
                            ) {
                                useCustomPowerRange = it
                                coroutineScope.launch { updateSettings() }
                            }

                            if (useCustomPowerRange) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedTextField(
                                        value = customMinPower, modifier = Modifier
                                            .weight(1f)
                                            .absolutePadding(right = 2.dp)
                                            .onFocusEvent(::updateFocus),
                                        onValueChange = {
                                            updateField {
                                                customMinPower = it.filterIndexed(::isCharAllowed)
                                            }
                                        },
                                        label = {
                                            Text(
                                                stringResource(R.string.min_power),
                                                fontSize = 12.sp
                                            )
                                        },
                                        suffix = { Text(stringResource(R.string.unit_watts)) },
                                        placeholder = { Text("$profileMinPower") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true
                                    )

                                    OutlinedTextField(
                                        value = customMaxPower, modifier = Modifier
                                            .weight(1f)
                                            .absolutePadding(left = 2.dp)
                                            .onFocusEvent(::updateFocus),
                                        onValueChange = {
                                            updateField {
                                                customMaxPower = it.filterIndexed(::isCharAllowed)
                                            }
                                        },
                                        label = {
                                            Text(
                                                stringResource(R.string.max_power),
                                                fontSize = 12.sp
                                            )
                                        },
                                        suffix = { Text(stringResource(R.string.unit_watts)) },
                                        placeholder = { Text("$profileMaxPower") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true
                                    )
                                }
                            }

                        }
                    }

                    if (topSelectedSource == SelectedSource.HEART_RATE || bottomSelectedSource == SelectedSource.HEART_RATE ||
                        (splitTopBar && (topSelectedSourceLeft == SelectedSource.HEART_RATE || topSelectedSourceRight == SelectedSource.HEART_RATE)) ||
                        (splitBottomBar && (bottomSelectedSourceLeft == SelectedSource.HEART_RATE || bottomSelectedSourceRight == SelectedSource.HEART_RATE))
                    ) {
                        SettingsCard {
                            SwitchRow(stringResource(R.string.use_custom_hr_range), useCustomHrRange) {
                                useCustomHrRange = it
                                coroutineScope.launch { updateSettings() }
                            }

                            if (useCustomHrRange) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedTextField(
                                        value = customMinHr, modifier = Modifier
                                            .weight(1f)
                                            .absolutePadding(right = 2.dp)
                                            .onFocusEvent(::updateFocus),
                                        onValueChange = {
                                            updateField {
                                                customMinHr = it.filterIndexed(::isCharAllowed)
                                            }
                                        },
                                        label = { Text(stringResource(R.string.min_hr)) },
                                        suffix = { Text(stringResource(R.string.unit_bpm)) },
                                        placeholder = { if (profileRestHr > 0) Text("$profileRestHr") else Unit },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true
                                    )

                                    OutlinedTextField(
                                        value = customMaxHr, modifier = Modifier
                                            .weight(1f)
                                            .absolutePadding(left = 2.dp)
                                            .onFocusEvent(::updateFocus),
                                        onValueChange = {
                                            updateField {
                                                customMaxHr = it.filterIndexed(::isCharAllowed)
                                            }
                                        },
                                        label = { Text(stringResource(R.string.max_hr)) },
                                        suffix = { Text(stringResource(R.string.unit_bpm)) },
                                        placeholder = { if (profileMaxHr > 0) Text("$profileMaxHr") else Unit },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true
                                    )
                                }
                            }

                        }
                    }

                    if (bottomSelectedSource == SelectedSource.CADENCE || topSelectedSource == SelectedSource.CADENCE ||
                        bottomSelectedSource == SelectedSource.CADENCE_3S || topSelectedSource == SelectedSource.CADENCE_3S ||
                        (splitTopBar && (topSelectedSourceLeft == SelectedSource.CADENCE || topSelectedSourceLeft == SelectedSource.CADENCE_3S || topSelectedSourceRight == SelectedSource.CADENCE || topSelectedSourceRight == SelectedSource.CADENCE_3S)) ||
                        (splitBottomBar && (bottomSelectedSourceLeft == SelectedSource.CADENCE || bottomSelectedSourceLeft == SelectedSource.CADENCE_3S || bottomSelectedSourceRight == SelectedSource.CADENCE || bottomSelectedSourceRight == SelectedSource.CADENCE_3S))
                    ) {
                        SettingsCard {

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = minCadence, modifier = Modifier
                                        .weight(1f)
                                        .absolutePadding(right = 2.dp)
                                        .onFocusEvent(::updateFocus),
                                    onValueChange = {
                                        updateField { minCadence = it.filterIndexed(::isCharAllowed) }
                                    },
                                    label = { Text(stringResource(R.string.min_cadence)) },
                                    suffix = { Text(stringResource(R.string.unit_rpm)) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true
                                )

                                OutlinedTextField(
                                    value = maxCadence, modifier = Modifier
                                        .weight(1f)
                                        .absolutePadding(left = 2.dp)
                                        .onFocusEvent(::updateFocus),
                                    onValueChange = {
                                        updateField { maxCadence = it.filterIndexed(::isCharAllowed) }
                                    },
                                    label = { Text(stringResource(R.string.max_cadence)) },
                                    suffix = { Text(stringResource(R.string.unit_rpm)) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true
                                )
                            }

                        }
                    }

                    if (topSelectedSource == SelectedSource.GRADE || bottomSelectedSource == SelectedSource.GRADE ||
                        (splitTopBar && (topSelectedSourceLeft == SelectedSource.GRADE || topSelectedSourceRight == SelectedSource.GRADE)) ||
                        (splitBottomBar && (bottomSelectedSourceLeft == SelectedSource.GRADE || bottomSelectedSourceRight == SelectedSource.GRADE))
                    ) {
                        SettingsCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = minGrade, modifier = Modifier
                                        .weight(1f)
                                        .absolutePadding(right = 2.dp)
                                        .onFocusEvent(::updateFocus),
                                    onValueChange = {
                                        updateField { minGrade = it.filterIndexed(::isCharAllowed) }
                                    },
                                    label = { Text(stringResource(R.string.min_grade)) },
                                    suffix = { Text(stringResource(R.string.unit_percent)) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true
                                )

                                OutlinedTextField(
                                    value = maxGrade, modifier = Modifier
                                        .weight(1f)
                                        .absolutePadding(left = 2.dp)
                                        .onFocusEvent(::updateFocus),
                                    onValueChange = {
                                        updateField { maxGrade = it.filterIndexed(::isCharAllowed) }
                                    },
                                    label = { Text(stringResource(R.string.max_grade)) },
                                    suffix = { Text(stringResource(R.string.unit_percent)) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true
                                )
                            }

                        }
                    }

                    if (topSelectedSource == SelectedSource.PEDAL_SMOOTHNESS || bottomSelectedSource == SelectedSource.PEDAL_SMOOTHNESS ||
                        (splitTopBar && (topSelectedSourceLeft == SelectedSource.PEDAL_SMOOTHNESS || topSelectedSourceRight == SelectedSource.PEDAL_SMOOTHNESS)) ||
                        (splitBottomBar && (bottomSelectedSourceLeft == SelectedSource.PEDAL_SMOOTHNESS || bottomSelectedSourceRight == SelectedSource.PEDAL_SMOOTHNESS))
                    ) {
                        SettingsCard {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = minPedalSmoothness, modifier = Modifier
                                        .weight(1f)
                                        .absolutePadding(right = 2.dp)
                                        .onFocusEvent(::updateFocus),
                                    onValueChange = { input ->
                                        val digitsOnly = input.filter { it.isDigit() }
                                        val clamped =
                                            digitsOnly.toIntOrNull()?.coerceIn(0, 100)?.toString()
                                                ?: digitsOnly
                                        updateField { minPedalSmoothness = clamped }
                                    },
                                    label = {
                                        Text(
                                            stringResource(R.string.min_pedal_smoothness),
                                            fontSize = 12.sp
                                        )
                                    },
                                    suffix = { Text(stringResource(R.string.unit_percent)) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true
                                )

                                OutlinedTextField(
                                    value = maxPedalSmoothness, modifier = Modifier
                                        .weight(1f)
                                        .absolutePadding(left = 2.dp)
                                        .onFocusEvent(::updateFocus),
                                    onValueChange = { input ->
                                        val digitsOnly = input.filter { it.isDigit() }
                                        val clamped =
                                            digitsOnly.toIntOrNull()?.coerceIn(0, 100)?.toString()
                                                ?: digitsOnly
                                        updateField { maxPedalSmoothness = clamped }
                                    },
                                    label = {
                                        Text(
                                            stringResource(R.string.max_pedal_smoothness),
                                            fontSize = 12.sp
                                        )
                                    },
                                    suffix = { Text(stringResource(R.string.unit_percent)) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true
                                )
                            }

                        }
                    }

                    SettingsCard {
                        SwitchRow(stringResource(R.string.color_based_on_zones), colorBasedOnZones) {
                            colorBasedOnZones = it
                            coroutineScope.launch { updateSettings() }
                        }

                        if (colorBasedOnZones) {
                            val presetOptions = ZoneColorPreset.entries.map { preset ->
                                DropdownOption(preset.id, stringResource(preset.labelResId))
                            }
                            val selectedPresetOption = presetOptions.first { it.id == zoneColorPreset.id }
                            Dropdown(
                                label = stringResource(R.string.zone_color_preset),
                                options = presetOptions,
                                selected = selectedPresetOption,
                            ) { selectedOption ->
                                val newPreset = ZoneColorPreset.entries.first { it.id == selectedOption.id }
                                customZoneColors = ZoneColors.seedCustomColorsIfEmpty(
                                    currentPreset = zoneColorPreset,
                                    newPreset = newPreset,
                                    customZoneColors = customZoneColors,
                                    powerZoneCount = profilePowerZoneCount,
                                    hrZoneCount = profileHrZoneCount,
                                )
                                zoneColorPreset = newPreset
                                coroutineScope.launch { updateSettings() }
                            }

                            ZoneColorPreviewStrip(
                                preset = zoneColorPreset,
                                customZoneColors = customZoneColors,
                                powerZoneCount = profilePowerZoneCount,
                                hrZoneCount = profileHrZoneCount,
                                modifier = Modifier.clickable { showZoneColorsScreen = true },
                            )

                            FilledTonalButton(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp),
                                onClick = { showZoneColorsScreen = true }
                            ) {
                                Icon(
                                    Icons.Default.Palette,
                                    contentDescription = stringResource(R.string.customize_zone_colors),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.customize_zone_colors))
                            }
                        }

                        SwitchRow(stringResource(R.string.show_value_on_bars), showLabelOnBars) {
                            showLabelOnBars = it
                            coroutineScope.launch { updateSettings() }
                        }

                        SwitchRow(stringResource(R.string.stick_to_edge), stickToEdge) {
                            stickToEdge = it
                            coroutineScope.launch { updateSettings() }
                        }

                        SwitchRow(
                            stringResource(R.string.only_show_while_riding),
                            onlyShowWhileRiding
                        ) {
                            onlyShowWhileRiding = it
                            coroutineScope.launch { updateSettings() }
                        }

                        SwitchRow(stringResource(R.string.enable_update_notifications), enableUpdateNotifications) {
                            enableUpdateNotifications = it
                            coroutineScope.launch { updateSettings() }
                        }
                    }

                    SettingsCard {
                        Text(
                            stringResource(R.string.profile_section_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )

                        if (profileKey == null) {
                            FilledTonalButton(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(60.dp),
                                onClick = { profileDialogVisible = true }
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.DirectionsBike,
                                    contentDescription = stringResource(R.string.profile_apply_to_one),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.profile_apply_to_one))
                            }
                        } else {
                            Text(
                                stringResource(R.string.profile_applies_to, profileKey),
                                style = MaterialTheme.typography.bodyMedium
                            )

                            FilledTonalButton(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(60.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                ),
                                onClick = { deleteDialogVisible = true }
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = stringResource(R.string.profile_delete),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.profile_delete))
                            }
                        }
                    }
                    Spacer(modifier = Modifier.padding(30.dp))
                }
            }

            BackButton(modifier = Modifier.align(Alignment.BottomStart), onClick = onBack)
        }
    }

    if (profileDialogVisible) {
        ProfileNameDialog(
            activeRideProfileName = activeRideProfileName,
            isNameTaken = { stored.findProfileKey(it) != null },
            onDismiss = { profileDialogVisible = false },
            onConfirm = { name ->
                profileDialogVisible = false
                coroutineScope.launch {
                    updateSettings()
                    val newKey = ctx.addProfileSettings(name, buildSettings())
                    if (newKey != null) onOpenProfile(newKey)
                }
            }
        )
    }

    if (deleteDialogVisible && profileKey != null) {
        DeleteProfileDialog(
            profileName = profileKey,
            onDismiss = { deleteDialogVisible = false },
            onConfirm = {
                deleteDialogVisible = false
                profileDeleted = true
                coroutineScope.launch {
                    ctx.deleteProfileSettings(profileKey)
                    onProfileDeleted(profileKey)
                }
            }
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            if (!profileDeleted) {
                ctx.saveSettingsInBackground(profileKey, buildSettings())
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            karooSystem.disconnect()
        }
    }

    if (!showZoneColorsScreen) {
        BackHandler {
            coroutineScope.launch {
                updateSettings()
                onBack()
            }
        }
    }

    availableUpdate?.let { update ->
        AlertDialog(
            onDismissRequest = { availableUpdate = null },
            title = { Text(stringResource(R.string.update_available_title)) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(stringResource(R.string.update_available_text, update.latestVersion, update.currentVersion))
                    update.releaseNotes?.takeIf { it.isNotBlank() }?.let { notes ->
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(notes)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    openAppInfoInSettings(ctx)
                    availableUpdate = null
                }) {
                    Text(stringResource(R.string.update_button))
                }
            },
            dismissButton = {
                TextButton(onClick = { availableUpdate = null }) {
                    Text(stringResource(R.string.update_later_button))
                }
            },
        )
    }
}

private const val SETTINGS_APP_PACKAGE = "io.hammerhead.settingsapp"
private const val APP_INFO_ACTION = "io.hammerhead.action.APP_INFO"
private const val EXTRA_MANIFEST_URL = "manifestUrl"

// Process-wide so the update dialog is only checked once per app start, not on every screen open.
private var updateCheckDone = false

private fun openAppInfoInSettings(context: Context) {
    val intent = Intent(APP_INFO_ACTION).apply {
        setPackage(SETTINGS_APP_PACKAGE)
        Updater.getManifestUrl(context)?.let { putExtra(EXTRA_MANIFEST_URL, it) }
    }
    try {
        context.startActivity(intent)
    } catch (e: Exception) {
        Log.w(KarooPowerbarExtension.TAG, "Failed to open app info in settings", e)
        Toast.makeText(context, context.getString(R.string.open_app_info_failed), Toast.LENGTH_SHORT).show()
    }
}
