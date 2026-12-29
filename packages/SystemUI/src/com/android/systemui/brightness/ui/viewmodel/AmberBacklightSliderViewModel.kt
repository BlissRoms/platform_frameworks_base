/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.systemui.brightness.ui.viewmodel

import androidx.compose.runtime.getValue
import com.android.systemui.brightness.domain.interactor.AmberBacklightInteractor
import com.android.systemui.brightness.domain.model.AmberRateCurve
import com.android.systemui.haptics.slider.compose.ui.SliderHapticsViewModel
import com.android.systemui.lifecycle.HydratedActivatable
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel

class AmberBacklightSliderViewModel
@Inject
constructor(
    private val interactor: AmberBacklightInteractor,
    val hapticsViewModelFactory: SliderHapticsViewModel.Factory,
) : HydratedActivatable() {

    val isVisible: Boolean
        get() = interactor.isAvailable

    val amberRate by interactor.amberRate.hydratedStateOf(0)

    val valueRange = 0..AmberRateCurve.MAX_RATE

    private val pendingChange = Channel<Change>(Channel.CONFLATED)

    fun onAmberRateChange(amberRate: Int) {
        pendingChange.trySend(Change(amberRate, isFinished = false))
    }

    fun onAmberRateChangeFinished(amberRate: Int) {
        pendingChange.trySend(Change(amberRate, isFinished = true))
    }

    override suspend fun onActivated() {
        for (change in pendingChange) {
            if (change.isFinished) {
                interactor.saveAmberRate(change.amberRate)
            } else {
                interactor.previewAmberRate(change.amberRate)
            }
        }
    }

    private data class Change(val amberRate: Int, val isFinished: Boolean)
}
