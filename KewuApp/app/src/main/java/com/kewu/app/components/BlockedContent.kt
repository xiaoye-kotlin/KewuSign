/*
 * 内容屏蔽检查组件（已停用外部 API）。
 *
 * 历史：原实现会请求远端的 banlist 名单判断当前 fid 是否被屏蔽，
 * 该外部接口已按要求移除，组件保留为直通容器，
 * 让既有调用点（首页 / 课程详情等）无需改动。
 */
package com.kewu.app.components

import androidx.compose.runtime.Composable

@Composable
fun BlockedContent(content: @Composable () -> Unit) {
    content()
}
