/*
 * Copyright (c) 2026, @xiaoye-kotlin (@海蓝色的咕咕鸽). All Rights Reserved.
 * Author: xiaoye-kotlin@163.com (Github: https://github.com/xiaoye-kotlin) and Brainspark (previously RenegadeCreation)
 * Repository: https://github.com/xiaoye-kotlin/Kewu
 */

package com.kewu.app.utilities

import androidx.compose.runtime.Composable

@Retention(AnnotationRetention.SOURCE)
@Target(
    AnnotationTarget.VALUE_PARAMETER,
    AnnotationTarget.FUNCTION,
    AnnotationTarget.LOCAL_VARIABLE,
    AnnotationTarget.EXPRESSION,
    AnnotationTarget.PROPERTY
)
annotation class OnlyAppDevelopedMode

@Suppress("unused")
@OnlyAppDevelopedMode
fun disableComposableCode(block: @Composable () -> Unit) {
}

@Suppress("unused")
@OnlyAppDevelopedMode
fun disableCode(block: suspend () -> Unit) {
}
