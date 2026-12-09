/*
 * Copyright (c) 2026, @xiaoye-kotlin (@海蓝色的咕咕鸽). All Rights Reserved.
 * Author: xiaoye-kotlin@163.com (Github: https://github.com/xiaoye-kotlin) and Brainspark (previously RenegadeCreation)
 * Repository: https://github.com/xiaoye-kotlin/Kewu
 */

package com.kewu.app.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import com.kewu.app.kewuui.coui.Button
import com.kewu.app.kewuui.coui.FilledTonalButton
import com.kewu.app.kewuui.coui.OutlinedTextField
import io.github.suqi8.coui.kmp.basic.Text
import com.kewu.app.kewuui.coui.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.kewu.app.datastore.ChaoxingLocation
import com.kewu.app.entity.ChaoxingLocationSignEntity
import com.kewu.app.utilities.chaoxingDataStore

const val DONT_SAVE_NEARBY_DISTANCE = 500.0

fun ChaoxingLocationSignEntity.toChaoxingLocation(label: String = address): ChaoxingLocation {
    return ChaoxingLocation.newBuilder()
        .setAddress(address)
        .setLabel(label)
        .setLatitude(latitude)
        .setLongitude(longitude)
        .build()
}

fun ChaoxingLocation.toChaoxingLocationSignEntity(): ChaoxingLocationSignEntity {
    return ChaoxingLocationSignEntity(latitude, longitude, address)
}

@Composable
fun SaveFavoriteLocationDialog(
    location: ChaoxingLocationSignEntity,
    onDismiss: () -> Unit,
    onSaveToFavorite: (ChaoxingLocation) -> Unit = {},
    label: String? = null
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val hapticFeedback = LocalHapticFeedback.current
    var labelInput by remember(location) {
        mutableStateOf(label?.takeIf { it.isNotBlank() } ?: location.address)
    }
    val trimmedLabel = labelInput.trim()
    SnackbarAlertDialog(
        onDismissRequest = {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
            onDismiss()
        },
        text = { _ ->
            Column {
                Text(
                    "位置：${location.address}",
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    "经度: ${"%.5f".format(location.longitude)}，纬度: ${
                        "%.5f".format(location.latitude)
                    }",
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = labelInput,
                    onValueChange = { labelInput = it },
                    label = { Text("收藏标签") },
                    supportingText = { Text("仅用于本应用内显示，不会上传到学习通") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                    val savedLocation = location.toChaoxingLocation(trimmedLabel)
                    coroutineScope.launch(Dispatchers.IO) {
                        context.chaoxingDataStore.updateData {
                            it.toBuilder().addLocations(savedLocation).build()
                        }
                    }
                    onSaveToFavorite(savedLocation)
                    onDismiss()
                },
                enabled = trimmedLabel.isNotBlank()
            ) {
                Text("是")
            }
        },
        dismissButton = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
                    coroutineScope.launch(Dispatchers.IO) {
                        context.chaoxingDataStore.updateData {
                            it.toBuilder()
                                .addDontSaveNearbyPosition(location.toChaoxingLocation(trimmedLabel.ifBlank { location.address }))
                                .build()
                        }
                    }
                    onDismiss()
                }) {
                    Text("此地点附近不再提醒")
                }
                Spacer(modifier = Modifier.height(8.dp))
                FilledTonalButton(onClick = {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
                    onDismiss()
                }) {
                    Text("否")
                }
            }
        },
        title = {
            Text("是否收藏刚才的签到位置？")
        }
    )
}
