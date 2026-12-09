/*
 * Copyright (c) 2025-2026, @xiaoye-kotlin (@海蓝色的咕咕鸽). All Rights Reserved.
 * Author: xiaoye-kotlin@163.com (Github: https://github.com/xiaoye-kotlin) and Brainspark (previously RenegadeCreation)
 * Repository: https://github.com/xiaoye-kotlin/Kewu
 */

package com.kewu.app.entity

import androidx.compose.runtime.Immutable

@Immutable
data class ChaoxingCaptchaDataEntity(
    val captchaId: String,
    val type: String,
    val version: String,
    val token: String,
    val captchaKey: String,
    val iv: String,
    val shadeImageUrl: String,
    val cutoutImageUrl: String
)
