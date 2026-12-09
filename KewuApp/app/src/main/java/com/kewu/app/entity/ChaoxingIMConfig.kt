/*
 * Copyright (c) 2026, @xiaoye-kotlin (@海蓝色的咕咕鸽). All Rights Reserved.
 * Author: xiaoye-kotlin@163.com (Github: https://github.com/xiaoye-kotlin) and Brainspark (previously RenegadeCreation)
 * Repository: https://github.com/xiaoye-kotlin/Kewu
 */

package com.kewu.app.entity

import androidx.compose.runtime.Immutable

@Deprecated(
    "The service of im.chaoxing.com is no longer available. Please use the new interface based on easecdn.com. For more information, please refer to: https://github.com/xiaoye-kotlin/Kewu/issues/188",
    replaceWith = ReplaceWith("ChaoxingEasemobIMConfig")
)
@Immutable
data class ChaoxingIMConfig(
    val imImgUrl: String,
    val imName: String,
    val imToken: String,
    val imTuid: String,
    val imPuid: String,
    val imFid: String
)
