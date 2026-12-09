/*
 * Copyright (c) 2025-2026, @xiaoye-kotlin (@海蓝色的咕咕鸽). All Rights Reserved.
 * Author: xiaoye-kotlin@163.com (Github: https://github.com/xiaoye-kotlin) and Brainspark (previously RenegadeCreation)
 * Repository: https://github.com/xiaoye-kotlin/Kewu
 */

package com.kewu.app.components

import io.github.suqi8.coui.kmp.theme.COUITheme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import io.github.suqi8.coui.kmp.basic.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds


@Composable
fun CenterCircularProgressIndicator(
    modifier: Modifier = Modifier,
    isDelay: Boolean = true
) {
    var isShow by remember { mutableStateOf(isDelay.not()) }
    if (isDelay) {
        LaunchedEffect(Unit) {
            delay(500.milliseconds)
            isShow = true
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(COUITheme.colorScheme.surface)
    ) {
        if (isShow) {
            CircularProgressIndicator(
                modifier = Modifier
                    .align(Alignment.Center)
                    .then(modifier)
            )
        }
    }
}