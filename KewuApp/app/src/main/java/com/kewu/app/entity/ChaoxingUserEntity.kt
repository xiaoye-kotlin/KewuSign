/*
 * Copyright (c) 2025-2026, @xiaoye-kotlin (@海蓝色的咕咕鸽). All Rights Reserved.
 * Author: xiaoye-kotlin@163.com (Github: https://github.com/xiaoye-kotlin) and Brainspark (previously RenegadeCreation)
 * Repository: https://github.com/xiaoye-kotlin/Kewu
 */

package com.kewu.app.entity

import androidx.compose.runtime.Immutable

@Immutable
data class ChaoxingUserEntity(
    val uid: Int,
    @Deprecated(
        "Use `ChaoxingHttpClient.configuredFid`",
        replaceWith = ReplaceWith("ChaoxingHttpClient.configuredFid")
    )
    val fid: Int,
    val name: String,
    @Deprecated(
        "Use `fidList` instead",
        replaceWith = ReplaceWith("fidList.map{ it.second }.distinct()"),
        level = DeprecationLevel.ERROR
    )
    val schoolName: List<String>,
    val uname: String?,
    val pic: String,
    @Deprecated("Use ChaoxingHttpClient.puid")
    val puid: Int,
    val phoneNumber: String,
    val imEncryptedPassword: String,
    val clientId: String? = null,
    val fidList: List<Pair<Int, String>>
)
