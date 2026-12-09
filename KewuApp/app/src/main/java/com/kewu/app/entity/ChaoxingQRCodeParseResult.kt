/*
 * Copyright (c) 2025-2026, @xiaoye-kotlin (@海蓝色的咕咕鸽). All Rights Reserved.
 * Author: xiaoye-kotlin@163.com (Github: https://github.com/xiaoye-kotlin) and Brainspark (previously RenegadeCreation)
 * Repository: https://github.com/xiaoye-kotlin/Kewu
 */

package com.kewu.app.entity

import androidx.compose.runtime.Immutable

@Immutable
data class ChaoxingQRCodeParseResult(
    val aid: Long?,
    val code: String?,
    val enc: String?
) {
    val isStaticQRCode: Boolean get() = enc.isNullOrBlank()
}
