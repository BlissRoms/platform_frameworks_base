/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.systemui.brightness.domain.model

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SmallTest
import com.android.systemui.SysuiTestCase
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith

@SmallTest
@RunWith(AndroidJUnit4::class)
class AmberRateCurveTest : SysuiTestCase() {

    private val underTest =
        AmberRateCurve(minTemperature = 2700, whiteTemperature = 6500, maxTemperature = 7000)

    @Test
    fun whiteOnly_isWhiteTemperature() {
        assertThat(underTest.toTemperature(0)).isEqualTo(6500)
    }

    @Test
    fun amberOnly_isLowestTemperature() {
        assertThat(underTest.toTemperature(AmberRateCurve.MAX_RATE)).isEqualTo(2700)
    }

    @Test
    fun coolerThanWhite_isWhiteOnly() {
        assertThat(underTest.toAmberRate(7000)).isEqualTo(0)
    }

    @Test
    fun everyRate_survivesConversion() {
        for (amberRate in 0..AmberRateCurve.MAX_RATE) {
            assertThat(underTest.toAmberRate(underTest.toTemperature(amberRate)))
                .isEqualTo(amberRate)
        }
    }
}
