/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.systemui.brightness.domain.interactor

import android.content.Context
import android.database.ContentObserver
import android.os.UserHandle
import com.android.systemui.brightness.domain.model.AmberRateCurve
import com.android.systemui.dagger.SysUISingleton
import com.android.systemui.dagger.qualifiers.Application
import com.android.systemui.dagger.qualifiers.Background
import com.android.systemui.res.R
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import lineageos.hardware.LineageHardwareManager
import lineageos.hardware.LiveDisplayManager
import lineageos.providers.LineageSettings

@SysUISingleton
class AmberBacklightInteractor
@Inject
constructor(
    @Application private val context: Context,
    @Background private val backgroundDispatcher: CoroutineDispatcher,
) {
    private val hardware by lazy { LineageHardwareManager.getInstance(context) }
    private val liveDisplay by lazy { LiveDisplayManager.getInstance(context) }

    private val curve by lazy {
        val config = liveDisplay.config
        val temperatures = config.colorTemperatureRange
        AmberRateCurve(temperatures.lower, config.defaultDayTemperature, temperatures.upper)
    }

    val isAvailable: Boolean by lazy {
        context.resources.getBoolean(R.bool.config_showAmberBacklightSlider) &&
            hardware.isSupported(LineageHardwareManager.FEATURE_COLOR_BALANCE)
    }

    val amberRate: Flow<Int> =
        callbackFlow {
                val observer =
                    object : ContentObserver(null) {
                        override fun onChange(selfChange: Boolean) {
                            trySend(Unit)
                        }
                    }
                LIVE_DISPLAY_SETTINGS.forEach {
                    context.contentResolver.registerContentObserver(
                        LineageSettings.System.getUriFor(it),
                        false,
                        observer,
                        UserHandle.USER_ALL,
                    )
                }
                trySend(Unit)
                awaitClose { context.contentResolver.unregisterContentObserver(observer) }
            }
            .conflate()
            .map { readAmberRate() }
            .flowOn(backgroundDispatcher)

    suspend fun previewAmberRate(amberRate: Int) =
        withContext(backgroundDispatcher) { hardware.setColorBalance(-amberRate) }

    suspend fun saveAmberRate(amberRate: Int) =
        withContext(backgroundDispatcher) {
            hardware.setColorBalance(-amberRate)
            val mode = liveDisplay.mode
            val temperature = curve.toTemperature(amberRate)
            if (isNight(mode)) {
                putSetting(LineageSettings.System.DISPLAY_TEMPERATURE_NIGHT, temperature)
            } else {
                putSetting(LineageSettings.System.DISPLAY_TEMPERATURE_DAY, temperature)
                if (mode == LiveDisplayManager.MODE_OFF) {
                    putSetting(
                        LineageSettings.System.DISPLAY_TEMPERATURE_MODE,
                        LiveDisplayManager.MODE_DAY,
                    )
                }
            }
        }

    private fun putSetting(name: String, value: Int) =
        LineageSettings.System.putIntForUser(
            context.contentResolver,
            name,
            value,
            UserHandle.USER_CURRENT,
        )

    private fun readAmberRate(): Int {
        val mode = liveDisplay.mode
        return when {
            !isAvailable || mode == LiveDisplayManager.MODE_OFF -> 0
            isNight(mode) -> curve.toAmberRate(liveDisplay.nightColorTemperature)
            else -> curve.toAmberRate(liveDisplay.dayColorTemperature)
        }
    }

    private fun isNight(mode: Int) =
        mode == LiveDisplayManager.MODE_NIGHT ||
            (mode == LiveDisplayManager.MODE_AUTO && liveDisplay.isNightModeEnabled)

    private companion object {
        val LIVE_DISPLAY_SETTINGS =
            listOf(
                LineageSettings.System.DISPLAY_TEMPERATURE_MODE,
                LineageSettings.System.DISPLAY_TEMPERATURE_DAY,
                LineageSettings.System.DISPLAY_TEMPERATURE_NIGHT,
            )
    }
}
