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

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import de.timklge.karoopowerbar.KarooPowerbarExtension.Companion.TAG
import de.timklge.karoopowerbar.datatypes.SelectedSource
import io.hammerhead.karooext.KarooSystemService
import io.hammerhead.karooext.models.RideState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class ForegroundService : Service() {
    override fun onBind(intent: Intent?): IBinder {
        throw UnsupportedOperationException("Not yet implemented")
    }

    private val windows = mutableSetOf<Window>()
    private val windowsMutex = Mutex()
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val previewMode = MutableStateFlow(false)

    private suspend fun createBars(settings: PowerbarSettings, preview: Boolean) {
        windowsMutex.withLock {
            withContext(Dispatchers.Main) {
                currentCoroutineContext().ensureActive()

                if (settings.bottomBarSource != SelectedSource.NONE || settings.bottomBarLeftSource != SelectedSource.NONE || settings.bottomBarRightSource != SelectedSource.NONE) {
                    Window(this@ForegroundService, VerticalPowerbarLocation.BOTTOM, settings.showLabelOnBars,
                        settings.barBarSize, settings.barFontSize,
                        settings.splitBottomBar, settings.stickToEdge, settings.bottomBarSource, settings.bottomBarLeftSource, settings.bottomBarRightSource, preview).apply {
                        windows.add(this)
                        open()
                    }
                }

                if (settings.topBarSource != SelectedSource.NONE || settings.topBarLeftSource != SelectedSource.NONE || settings.topBarRightSource != SelectedSource.NONE) {
                    Window(this@ForegroundService, VerticalPowerbarLocation.TOP, settings.showLabelOnBars,
                        settings.barBarSize, settings.barFontSize,
                        settings.splitTopBar, settings.stickToEdge, settings.topBarSource, settings.topBarLeftSource, settings.topBarRightSource, preview).apply {
                        windows.add(this)
                        open()
                    }
                }
            }
        }
    }

    private suspend fun closeWindows() = withContext(NonCancellable) {
        windowsMutex.withLock {
            windows.forEach { it.close() }
            windows.clear()
        }
    }

    override fun onCreate() {
        super.onCreate()
        setupForeground()

        serviceScope.launch {
            val rideProfileService = KarooSystemService(applicationContext)
            try {
                rideProfileService.connect { connected ->
                    Log.i(TAG, "Karoo system service connected (ride profile): $connected")
                }
                rideProfileService.streamActiveRideProfile().collect { activeRideProfile ->
                    SettingsTarget.activeRideProfileName.value = activeRideProfile.profile.name
                }
            } finally {
                SettingsTarget.activeRideProfileName.value = null
                rideProfileService.disconnect()
            }
        }

        serviceScope.launch {
            try {
                previewMode.collectLatest { isPreview ->
                    closeWindows()

                    if (isPreview) {
                        applicationContext
                            .streamSettings()
                            .distinctUntilChanged().collectLatest { settings ->
                                closeWindows()

                                createBars(settings, true)
                            }
                    } else {
                        val rideStateService = KarooSystemService(applicationContext)
                        try {
                            rideStateService.connect { connected ->
                                Log.i(TAG, "Karoo system service connected: $connected")
                            }
                            val rideStateFlow = rideStateService.streamRideState()

                            data class StreamState(val settings: PowerbarSettings, val showBars: Boolean)

                            applicationContext
                                .streamSettings()
                                .combine(rideStateFlow) { settings, rideState ->
                                    val showBars = !settings.onlyShowWhileRiding || rideState is RideState.Recording
                                    StreamState(settings, showBars)
                                }.distinctUntilChanged().collectLatest { (settings, showBars) ->
                                    closeWindows()

                                    if (showBars){
                                        createBars(settings, false)
                                    }
                                }
                        } finally {
                            rideStateService.disconnect()
                        }
                    }
                }
            } finally {
                closeWindows()
            }
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PREVIEW_START -> previewMode.value = true
            ACTION_PREVIEW_STOP -> previewMode.value = false
        }
        return super.onStartCommand(intent, flags, startId)
    }

    private fun setupForeground() {
        val channelId = "de.timklge.karoopowerbar"
        val channelName = getString(R.string.notification_channel_name)
        val chan = NotificationChannel(
            channelId,
            channelName,
            NotificationManager.IMPORTANCE_MIN
        )

        val manager =
            checkNotNull(getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager?)

        manager.createNotificationChannel(chan)
        val notificationBuilder = NotificationCompat.Builder(this, channelId)
        val notification = notificationBuilder.setOngoing(true)
            .setSmallIcon(R.drawable.bar)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.notification_text))
            .setPriority(NotificationManager.IMPORTANCE_MIN)
            .setCategory(Notification.CATEGORY_SERVICE)
            .build()
        startForeground(2, notification)
    }

    companion object {
        const val ACTION_PREVIEW_START = "de.timklge.karoopowerbar.PREVIEW_START"
        const val ACTION_PREVIEW_STOP = "de.timklge.karoopowerbar.PREVIEW_STOP"
    }
}
