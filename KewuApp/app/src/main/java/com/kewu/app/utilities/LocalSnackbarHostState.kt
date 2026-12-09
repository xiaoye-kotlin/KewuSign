/*
 * Copyright (c) 2025-2026, @xiaoye-kotlin (@海蓝色的咕咕鸽). All Rights Reserved.
 * Author: xiaoye-kotlin@163.com (Github: https://github.com/xiaoye-kotlin) and Brainspark (previously RenegadeCreation)
 * Repository: https://github.com/xiaoye-kotlin/Kewu
 */

package com.kewu.app.utilities

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

val LocalSnackbarHostState = staticCompositionLocalOf<SnackbarHostState> { error("") }

fun SnackbarHostState?.displaySnackbar(
    message: String,
    coroutineScope: CoroutineScope
) {
    this?.currentSnackbarData?.dismiss()
    coroutineScope.launch {
        this@displaySnackbar?.showSnackbar(message, withDismissAction = true)
    }
}