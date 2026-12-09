/*
 * Copyright (c) 2026, @xiaoye-kotlin (@海蓝色的咕咕鸽). All Rights Reserved.
 * Author: xiaoye-kotlin@163.com (Github: https://github.com/xiaoye-kotlin) and Brainspark (previously RenegadeCreation)
 * Repository: https://github.com/xiaoye-kotlin/Kewu
 */

package com.kewu.app.entity

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Deferred

@Immutable
data class ChaoxingGroupSignActivityEntity(
    val signDestination: Deferred<SignDestination>,
    val title: String,
    val activeId: Long,
    val classId: Int,
    val courseId: Long,
    val courseName: String,
    val startTimeTitle: String,
    val activeTypeName: String,
    val isUnsupportedLegacySign: Boolean = false,
    val messageTimestamp: Long = 0L
)