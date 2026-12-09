/*
 * GitHub 新版本提示弹窗（kewu 风格：coui Card + 液态玻璃高光 + coui 按钮）
 */
package com.kewu.app.components

import androidx.compose.runtime.Composable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import io.github.suqi8.coui.kmp.basic.Button
import io.github.suqi8.coui.kmp.basic.ButtonDefaults
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.theme.COUITheme
import com.kewu.app.kewuui.KewuBlue
import com.kewu.app.kewuui.kewuCardColors
import com.kewu.app.utilities.UpdateInfo

/**
 * 检测到 GitHub 有新版本时弹出。
 * @param onDismiss 暂不更新
 * @param onOpen 前往 Release 页面（浏览器）
 */
@Composable
fun UpdateAvailableDialog(
    info: UpdateInfo,
    currentVersion: String,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
) {
    val cs = COUITheme.colorScheme
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.widthIn(min = 300.dp, max = 480.dp),
            cornerRadius = 22.dp,
            colors = kewuCardColors(),
        ) {
            Column(Modifier.fillMaxWidth().padding(22.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(
                        Modifier.size(12.dp).clip(RoundedCornerShape(6.dp)).background(KewuBlue)
                    )
                    Spacer(Modifier.padding(start = 8.dp))
                    Text("发现新版本", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = cs.onSurface)
                }
                Spacer(Modifier.height(14.dp))
                Text(info.title, fontSize = 15.sp, color = cs.onSurface, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(4.dp))
                Text("当前 $currentVersion  →  ${info.tagName}", fontSize = 12.sp, color = cs.onSurfaceSecondary)
                if (info.changelog.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        info.changelog.take(600),
                        fontSize = 13.sp,
                        color = cs.onSurfaceSecondary,
                        lineHeight = 18.sp,
                        maxLines = 10,
                    )
                }
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.End) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(),
                        modifier = Modifier.padding(end = 8.dp),
                    ) { Text("稍后", color = cs.onSurface) }
                    Button(
                        onClick = onOpen,
                        colors = ButtonDefaults.buttonColorsPrimary(),
                    ) { Text("前往更新", color = cs.onPrimary) }
                }
            }
        }
    }
}
