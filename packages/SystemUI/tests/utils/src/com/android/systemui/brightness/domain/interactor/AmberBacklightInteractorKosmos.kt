/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.systemui.brightness.domain.interactor

import android.content.applicationContext
import com.android.systemui.kosmos.Kosmos
import com.android.systemui.kosmos.testDispatcher

val Kosmos.amberBacklightInteractor by
    Kosmos.Fixture { AmberBacklightInteractor(applicationContext, testDispatcher) }
