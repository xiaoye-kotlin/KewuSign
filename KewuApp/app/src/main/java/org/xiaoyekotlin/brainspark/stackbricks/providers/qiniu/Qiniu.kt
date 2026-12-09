package org.xiaoyekotlin.brainspark.stackbricks.providers.qiniu

import okhttp3.OkHttpClient
import org.xiaoyekotlin.brainspark.stackbricks.StackbricksProvider

class QiniuConfiguration(
    val possibleConfigurations: List<Pair<String, String>> = emptyList(),
    val referer: String = "",
    val okHttpClient: OkHttpClient? = null,
)

class QiniuMessageProvider(val configuration: QiniuConfiguration) : StackbricksProvider
