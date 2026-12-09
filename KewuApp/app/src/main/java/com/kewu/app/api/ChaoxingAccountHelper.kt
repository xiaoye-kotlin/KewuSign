/*
 * Copyright (c) 2026, @xiaoye-kotlin (@海蓝色的咕咕鸽). All Rights Reserved.
 * Author: xiaoye-kotlin@163.com (Github: https://github.com/xiaoye-kotlin) and Brainspark (previously RenegadeCreation)
 * Repository: https://github.com/xiaoye-kotlin/Kewu
 */

package com.kewu.app.api

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import com.kewu.app.utilities.requirePredictable
import java.io.File
import kotlin.time.Duration.Companion.days

object ChaoxingAccountHelper {
    fun getAvatarUrl(puid: Int): String {
        return "https://photo.chaoxing.com/p/${puid}_120?flag=1&psize=120_120c&ext=jpg&t=${System.currentTimeMillis()}"
    }

    private val AVATAR_CACHE_TIMEOUT = 1.days.inWholeMilliseconds

    suspend fun getCachedAvatar(context: Context, key: String, url: String): Any =
        withContext(Dispatchers.IO) {
            runCatching {
                val avatarFile = File(context.cacheDir.resolve("avatar_cache"), "$key.jpg")
                if (avatarFile.exists() &&
                    avatarFile.length() > 0 &&
                    System.currentTimeMillis() - avatarFile.lastModified() < AVATAR_CACHE_TIMEOUT
                ) {
                    return@withContext avatarFile
                }
                avatarFile.parentFile?.mkdirs()
                (ChaoxingHttpClient.instance ?: return@runCatching null).newCall(
                    Request.Builder().url(url).build()
                ).execute().use { response ->
                    requirePredictable(response.isSuccessful) { "Fetch avatar failed: ${response.code}" }
                    response.body.byteStream().use { input ->
                        avatarFile.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                }
                avatarFile.setLastModified(System.currentTimeMillis())
                avatarFile
            }.getOrNull() ?: url
        }
}
