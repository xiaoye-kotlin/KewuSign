/*
 * Copyright (c) 2025-2026, @xiaoye-kotlin (@海蓝色的咕咕鸽). All Rights Reserved.
 * Author: xiaoye-kotlin@163.com (Github: https://github.com/xiaoye-kotlin) and Brainspark (previously RenegadeCreation)
 * Repository: https://github.com/xiaoye-kotlin/Kewu
 */

package com.kewu.app.components

import io.github.suqi8.coui.kmp.theme.COUITheme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import com.kewu.app.kewuui.coui.Button
import com.kewu.app.kewuui.coui.Icon
import androidx.compose.material3.MaterialTheme
import com.kewu.app.kewuui.coui.OutlinedButton
import io.github.suqi8.coui.kmp.basic.Text
import com.kewu.app.kewuui.coui.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.kewu.app.R

@Composable
fun NotReadyToSignNoticeComponent(
    onSignForOtherUser: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    isExpiredSign: Boolean = false,
    navBack: () -> Unit,
) {
    val hapticFeedback = LocalHapticFeedback.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(COUITheme.colorScheme.surface)
            .padding(16.dp)
            .then(modifier),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            painterResource(
                if (isExpiredSign) {
                    R.drawable.ic_clipboard_x
                } else {
                    R.drawable.ic_clipboard_check
                }
            ),
            contentDescription = if (isExpiredSign) {
                "签到已截止"
            } else {
                "已签到"
            },
            tint = COUITheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            if (isExpiredSign) {
                "当前签到活动已经截止，无法签到。"
            } else {
                "当前签到活动已经签到，不能重复签到。"
            }, color = COUITheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(6.dp))
        Button(onClick = {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
            if (isExpiredSign)
                onDismiss()
            else
                onSignForOtherUser()
        }, modifier = Modifier.fillMaxWidth()) {
            Text(
                if (isExpiredSign) {
                    "仍为其他用户签到"
                } else {
                    "为其他用户签到"
                }
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(onClick = {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
            navBack()
        }, modifier = Modifier.fillMaxWidth()) {
            Text("返回")
        }
        Spacer(modifier = Modifier.height(8.dp))
        TextButton(onClick = {
            onDismiss()
        }, modifier = Modifier.fillMaxWidth()) {
            Text(
                if (isExpiredSign) {
                    "我认为这是BUG，签到并没有截止。"
                } else {
                    "我认为这是BUG，我并没有签到。"
                }
            )
        }
    }
}