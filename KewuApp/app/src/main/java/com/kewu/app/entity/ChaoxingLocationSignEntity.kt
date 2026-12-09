/*
 * Copyright (c) 2025-2026, @xiaoye-kotlin (@海蓝色的咕咕鸽). All Rights Reserved.
 * Author: xiaoye-kotlin@163.com (Github: https://github.com/xiaoye-kotlin) and Brainspark (previously RenegadeCreation)
 * Repository: https://github.com/xiaoye-kotlin/Kewu
 */

package com.kewu.app.entity

import androidx.compose.runtime.Stable
import kotlinx.serialization.Serializable
import kotlin.random.Random

@Stable
@Serializable
data class ChaoxingLocationSignEntity(
    val latitude: Double,
    val longitude: Double,
    val address: String
) {
    @Volatile
    var isRandomizationTightened = false
        private set

    val randomizedLatitude: Double
        get() = latitude + Random.nextDouble(-randomRange, randomRange)
    val randomizedLongitude: Double
        get() = longitude + Random.nextDouble(-randomRange, randomRange)

    private val randomRange: Double
        get() = if (isRandomizationTightened) 0.00001 else 0.00005

    fun disableRandomizedLocation() {
        isRandomizationTightened = true
    }
}
