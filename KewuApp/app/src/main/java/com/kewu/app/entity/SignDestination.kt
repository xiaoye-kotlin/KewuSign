/*
 * Copyright (c) 2026, @xiaoye-kotlin (@海蓝色的咕咕鸽). All Rights Reserved.
 * Author: xiaoye-kotlin@163.com (Github: https://github.com/xiaoye-kotlin) and Brainspark (previously RenegadeCreation)
 * Repository: https://github.com/xiaoye-kotlin/Kewu
 */

package com.kewu.app.entity

import androidx.compose.runtime.Immutable

@Immutable
interface SignDestination {
    val activeId: Long
    val classId: Int
    val courseId: Long
    val endTime: Long?
    val isCloneSession: Boolean
    val isOldSignVersion: Boolean get() = false
    val chatId: Long? get() = null
}