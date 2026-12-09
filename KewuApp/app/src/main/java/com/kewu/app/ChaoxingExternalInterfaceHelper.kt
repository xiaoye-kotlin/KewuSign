/*
 * Copyright (c) 2026, @xiaoye-kotlin (@海蓝色的咕咕鸽). All Rights Reserved.
 * Author: xiaoye-kotlin@163.com (Github: https://github.com/xiaoye-kotlin) and Brainspark (previously RenegadeCreation)
 * Repository: https://github.com/xiaoye-kotlin/Kewu
 */

package com.kewu.app

import android.content.Intent
import com.kewu.app.entity.SignDestination
import com.kewu.app.screen.GestureSignDestination
import com.kewu.app.screen.GetLocationDestination
import com.kewu.app.screen.PasswordSignDestination
import com.kewu.app.screen.PhotoSignDestination
import com.kewu.app.screen.QRCodeSignDestination

data class ExternalSignRequest(
    val classId: Int?,
    val courseId: Long?,
    val fid: Int?,
    val activeId: Long?,
    val signType: String?,
    val courseName: String?
)

fun Intent.parseExternalSignRequest(): ExternalSignRequest? =
    if (action != ExternalSignEntry.ACTION_OPEN_SIGN) null
    else ExternalSignRequest(
        classId = if (hasExtra("classId")) getIntExtra("classId", 0) else null,
        courseId = if (hasExtra("courseId")) getLongExtra("courseId", 0L) else null,
        fid = if (hasExtra("fid")) getIntExtra("fid", 0) else null,
        activeId = if (hasExtra("activeId")) getLongExtra("activeId", 0L) else null,
        signType = getStringExtra("signType")?.takeIf { it.isNotBlank() },
        courseName = getStringExtra("courseName")?.takeIf { it.isNotBlank() }
    )

fun Intent.isOpenSettingToAllowExternalQueryPermission(): Boolean =
    action == ExternalSettingEntry.ACTION_OPEN_SETTING_TO_ALLOW_EXTERNAL_QUERY_PERMISSION

object ExternalSettingEntry {
    const val ACTION_OPEN_SETTING_TO_ALLOW_EXTERNAL_QUERY_PERMISSION =
        "com.kewu.app.action.OPEN_SETTING_TO_ALLOW_EXTERNAL_QUERY_PERMISSION"
}

object ExternalSignEntry {
    const val ACTION_OPEN_SIGN =
        "com.kewu.app.action.OPEN_SIGN"

    fun destinationOf(
        activeId: Long,
        classId: Int,
        courseId: Long,
        signType: String
    ): SignDestination? =
        when (signType.lowercase()) {
            "gesture" -> GestureSignDestination(
                activeId, classId, courseId, "", null, null, isLate = false, isCloneSession = false
            )

            "location" -> GetLocationDestination(
                activeId, classId, courseId, "", null, null, isLate = false, isCloneSession = false
            )

            "password" -> PasswordSignDestination(
                activeId, classId, courseId, "", null, null, isLate = false, isCloneSession = false
            )

            "photo" -> PhotoSignDestination(
                activeId, classId, courseId, "", null, null, isLate = false, isCloneSession = false
            )

            "qrcode" -> QRCodeSignDestination(
                activeId, classId, courseId, "", null, null, isLate = false, isCloneSession = false
            )

            else -> null
        }
}
