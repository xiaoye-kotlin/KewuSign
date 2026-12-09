/*
 * Copyright (c) 2026, @xiaoye-kotlin (@海蓝色的咕咕鸽). All Rights Reserved.
 * Author: xiaoye-kotlin@163.com (Github: https://github.com/xiaoye-kotlin) and Brainspark (previously RenegadeCreation)
 * Repository: https://github.com/xiaoye-kotlin/Kewu
 */

package com.kewu.app.api

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import com.alibaba.fastjson2.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import com.kewu.app.signer.ChaoxingPhotoSigner.ChaoxingPhotoSignException
import com.kewu.app.signer.ChaoxingPhotoSigner.Companion.URL_CLOUD_UPLOAD
import com.kewu.app.utilities.checkResponseThrowException
import com.kewu.app.utilities.decodePhotoBitmap
import java.io.ByteArrayOutputStream
import java.util.UUID

object ChaoxingCloudDriveHelper {
    val URL_CLOUD_TOKEN = "https://pan-yz.chaoxing.com/api/token/uservalid".toHttpUrl()

    @Composable
    fun GetPhotoFromMediaStore(onResult: (Uri?) -> Unit) {
        val gallery = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia(),
            onResult = { uri ->
                onResult(uri)
            }
        )
        SideEffect(Unit) {
            gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    }

    suspend fun getCloudToken(client: ChaoxingHttpRequester): String = withContext(Dispatchers.IO) {
        client.storageCloudToken?.let { return@withContext it }
        client.newCall(Request.Builder().url(URL_CLOUD_TOKEN).build()).execute().use {
            it.checkResponseThrowException()
            return@withContext JSONObject.parseObject(it.body.string()).getString("_token").apply {
                client.storageCloudToken = this
            }
        }
    }

    private fun uriToFile(context: Context, uri: Uri): RequestBody {
        val bitmap = runCatching {
            context.contentResolver.decodePhotoBitmap(uri)
                ?: throw ChaoxingPhotoSignException("无法读取照片")
        }.getOrElse { throw ChaoxingPhotoSignException("文件转换失败", it) }
        ByteArrayOutputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 50, out)
            return out.toByteArray().toRequestBody("image/jpeg".toMediaType())
        }
    }

    suspend fun uploadImage(client: ChaoxingHttpRequester, image: Bitmap): String =
        withContext(Dispatchers.IO) {
            val filename = "${UUID.randomUUID()}.jpg"
            ByteArrayOutputStream().use { out ->
                image.compress(Bitmap.CompressFormat.JPEG, 50, out)
                client.newCall(
                    Request.Builder().url(URL_CLOUD_UPLOAD + getCloudToken(client)).post(
                        MultipartBody.Builder().setType(MultipartBody.FORM)
                            .addFormDataPart("puid", client.puid.toString())
                            .addFormDataPart(
                                "file",
                                filename,
                                out.toByteArray().toRequestBody("image/jpeg".toMediaType())
                            )
                            .build()
                    ).build()
                ).execute().use {
                    it.checkResponseThrowException()
                    JSONObject.parseObject(it.body.string()).getString("objectId")
                }
            }
        }

    suspend fun uploadImage(
        client: ChaoxingHttpRequester,
        context: Context,
        uri: Uri
    ): String =
        withContext(Dispatchers.IO) {
            val filename = "${UUID.randomUUID()}.jpg"
            client.newCall(
                Request.Builder().url(URL_CLOUD_UPLOAD + getCloudToken(client)).post(
                    MultipartBody.Builder().setType(MultipartBody.FORM)
                        .addFormDataPart("puid", client.puid.toString())
                        .addFormDataPart(
                            "file",
                            filename,
                            uriToFile(
                                context,
                                uri
                            )
                        )
                        .build()
                ).build()
            ).execute().use {
                it.checkResponseThrowException()
                JSONObject.parseObject(it.body.string()).getString("objectId")
            }
        }
}
