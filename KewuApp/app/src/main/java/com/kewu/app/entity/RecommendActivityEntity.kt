/*
 * Copyright (c) 2025-2026, @xiaoye-kotlin (@海蓝色的咕咕鸽). All Rights Reserved.
 * Author: xiaoye-kotlin@163.com (Github: https://github.com/xiaoye-kotlin) and Brainspark (previously RenegadeCreation)
 * Repository: https://github.com/xiaoye-kotlin/Kewu
 */

package com.kewu.app.entity

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Deferred

@Immutable
data class RecommendActivityEntity(
    val destination: Deferred<SignDestination>,
    val startTime: Long,
    val className: String,
    val classId: Int,
    val courseId: Long,
    val activityName: String
)
