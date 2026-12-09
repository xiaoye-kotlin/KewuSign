/*
 * GitHub Releases 新版本检测（2026-12-08）
 *
 * 功能：
 *  - 访问公开仓库 xiaoye-kotlin/KewuSign 的 /releases/latest
 *  - 与当前 BuildConfig.VERSION_NAME 比较，判断是否新版本
 *  - 循环轮询（启动立即一次 + 周期性后台检测），不阻塞 UI
 *
 * 设计要点：
 *  - okhttp 单例，带超时；失败静默（不影响主功能）
 *  - 用 kotlinx.serialization 解析，只取需要字段
 *  - 为避免重复弹窗，记录"已提示过的 tag"，存 DataStore 偏好之外用内存 Set 即可
 */
package com.kewu.app.utilities

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

@Serializable
data class GitHubRelease(
    @SerialName("tag_name") val tagName: String = "",
    @SerialName("name") val name: String = "",
    @SerialName("body") val body: String = "",
    @SerialName("html_url") val htmlUrl: String = "",
    @SerialName("draft") val draft: Boolean = false,
    @SerialName("prerelease") val prerelease: Boolean = false,
)

data class UpdateInfo(
    val tagName: String,
    val title: String,
    val changelog: String,
    val releaseUrl: String,
)

object GitHubUpdateChecker {
    private const val API_URL =
        "https://api.github.com/repos/xiaoye-kotlin/KewuSign/releases/latest"

    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .callTimeout(20, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    /** 轮询间隔：6 小时（毫秒）。启动会立即检测一次。 */
    const val CHECK_INTERVAL_MS = 6L * 60 * 60 * 1000

    /** 已经提示过的 tag（进程内去重，避免循环检测反复弹窗）。 */
    private val notifiedTags = mutableSetOf<String>()

    fun markNotified(tag: String) {
        notifiedTags += tag
    }

    fun hasNotified(tag: String): Boolean = tag in notifiedTags

    /**
     * 查询最新 release。返回 null 表示无可用版本或网络失败（静默）。
     */
    suspend fun fetchLatest(): UpdateInfo? = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url(API_URL)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "KewuApp-UpdateChecker")
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val body = response.body?.string().orEmpty()
                val release = json.decodeFromString<GitHubRelease>(body)
                if (release.draft || release.tagName.isBlank()) return@withContext null
                UpdateInfo(
                    tagName = release.tagName,
                    title = release.name.ifBlank { release.tagName },
                    changelog = release.body,
                    releaseUrl = release.htmlUrl,
                )
            }
        }.getOrNull()
    }

    /**
     * 简单版本比较：把 tag/当前版本里的数字段取出逐位比较，忽略 -stable 等后缀。
     * 例：v1.21.0 > 1.20.0-stable-261120 → true
     */
    fun isNewer(latestTag: String, currentVersion: String): Boolean {
        val a = extractNumbers(latestTag)
        val b = extractNumbers(currentVersion)
        val size = maxOf(a.size, b.size)
        for (i in 0 until size) {
            val av = a.getOrElse(i) { 0 }
            val bv = b.getOrElse(i) { 0 }
            if (av != bv) return av > bv
        }
        return false
    }

    private fun extractNumbers(text: String): List<Int> {
        // 取开头连续的数字.数字.数字（忽略 v 前缀），遇到非数字非点即停
        val trimmed = text.trim().removePrefix("v").removePrefix("V")
        val numberPart = trimmed.takeWhile { it.isDigit() || it == '.' }
        return numberPart.split('.')
            .mapNotNull { it.toIntOrNull() }
            .ifEmpty { listOf(0) }
    }
}
