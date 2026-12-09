/*
 * Copyright (c) 2026, @xiaoye-kotlin (@海蓝色的咕咕鸽). All Rights Reserved.
 * Author: xiaoye-kotlin@163.com (Github: https://github.com/xiaoye-kotlin) and Brainspark (previously RenegadeCreation)
 * Repository: https://github.com/xiaoye-kotlin/Kewu
 */

package com.kewu.app.components

import io.github.suqi8.coui.kmp.theme.COUITheme
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import com.kewu.app.kewuui.coui.Button
import io.github.suqi8.coui.kmp.basic.HorizontalDivider
import com.kewu.app.kewuui.coui.Icon
import androidx.compose.material3.MaterialTheme
import io.github.suqi8.coui.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.kewu.app.R
import com.kewu.app.api.ChaoxingHttpClient
import com.kewu.app.utilities.LocalImageLoader

@Composable
fun CloneSessionTips(onExitCloning: () -> Unit) {
    val userEntity = ChaoxingHttpClient.cloneInstance?.userEntity
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp, 9.dp, 16.dp, 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier.size(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(R.drawable.ic_square_stack),
                    contentDescription = null,
                    tint = COUITheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
            AsyncImage(
                userEntity?.pic,
                imageLoader = LocalImageLoader.current,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(5.dp))
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "当前正在克隆的用户：",
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row {
                    Text(
                        userEntity?.name ?: "未知用户",
                        color = COUITheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Visible,
                        modifier = Modifier.alignByBaseline()
                    )
                    Text(
                        " (${userEntity?.fidList?.firstOrNull()?.second ?: "未知学校"})",
                        color = Color.Gray,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .alignByBaseline()
                    )
                }
            }
            Button(
                onClick = onExitCloning,
                contentPadding = PaddingValues(horizontal = 14.dp),
                modifier = Modifier.height(36.dp)
            ) {
                Text(
                    "退出克隆",
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
        HorizontalDivider(modifier = Modifier.padding(12.dp, 0.dp))
    }
}


@Composable
fun cloneSessionGuard(
    isCloneSession: Boolean,
    onCloneInvalid: () -> Unit
): Boolean {
    val context = LocalContext.current
    val isInvalid = isCloneSession && ChaoxingHttpClient.cloneInstance == null
    SideEffect(isInvalid) {
        if (isInvalid) {
            Toast.makeText(context, "克隆登录已失效，请重新进入克隆模式", Toast.LENGTH_SHORT).show()
            onCloneInvalid()
        }
    }
    return !isInvalid
}
