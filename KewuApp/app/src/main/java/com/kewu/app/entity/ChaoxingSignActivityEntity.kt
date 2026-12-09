/*
 * Copyright (c) 2025-2026, @xiaoye-kotlin (@海蓝色的咕咕鸽). All Rights Reserved.
 * Author: xiaoye-kotlin@163.com (Github: https://github.com/xiaoye-kotlin) and Brainspark (previously RenegadeCreation)
 * Repository: https://github.com/xiaoye-kotlin/Kewu
 */

package com.kewu.app.entity

import android.os.Bundle
import androidx.compose.runtime.Immutable
import androidx.navigation.NavType
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Immutable
@Serializable
data class ChaoxingSignActivityEntity(
    val startTime: Long,
    val endTime: Long?,
    val userStatus: Int,
    val otherId: String,
    val isLook: Boolean,
    val type: Int,
    val activeType: Int,
    val nameOne: String,
    val id: Long,
    val status: Int,
    val nameFour: String,
    val course: ChaoxingCourseEntity,
    val ext: String
) {
    object SignActivityNavType : NavType<ChaoxingSignActivityEntity>(false) {
        override fun get(bundle: Bundle, key: String): ChaoxingSignActivityEntity? {
            return Json.decodeFromString(bundle.getString(key) ?: return null)
        }

        override fun parseValue(value: String): ChaoxingSignActivityEntity {
            return Json.decodeFromString(value)
        }

        override fun put(bundle: Bundle, key: String, value: ChaoxingSignActivityEntity) {
            bundle.putString(key, Json.encodeToString(value))
        }
    }
}
