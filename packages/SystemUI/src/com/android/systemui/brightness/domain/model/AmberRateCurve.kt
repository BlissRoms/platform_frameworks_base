/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.systemui.brightness.domain.model

import kotlin.math.roundToInt
import org.lineageos.internal.util.MathUtils

class AmberRateCurve(minTemperature: Int, private val whiteTemperature: Int, maxTemperature: Int) {

    private val curve =
        MathUtils.powerCurve(
            minTemperature.toDouble(),
            whiteTemperature.toDouble(),
            maxTemperature.toDouble(),
        )

    fun toTemperature(amberRate: Int): Int {
        val position = (MAX_RATE - amberRate) / (2.0 * MAX_RATE)
        return MathUtils.linearToPowerCurve(curve, position).roundToInt()
    }

    fun toAmberRate(temperature: Int): Int {
        if (temperature >= whiteTemperature) {
            return 0
        }
        val position = MathUtils.powerCurveToLinear(curve, temperature.toDouble())
        return (MAX_RATE - 2 * MAX_RATE * position).roundToInt().coerceIn(0, MAX_RATE)
    }

    companion object {
        const val MAX_RATE = 255
    }
}
