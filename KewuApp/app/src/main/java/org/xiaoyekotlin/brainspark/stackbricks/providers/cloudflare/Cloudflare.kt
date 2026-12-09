package org.xiaoyekotlin.brainspark.stackbricks.providers.cloudflare

import okhttp3.OkHttpClient
import org.xiaoyekotlin.brainspark.stackbricks.StackbricksProvider

class CloudflareConfiguration(
    val possibleConfigurations: List<Pair<String, String>> = emptyList(),
    val defaultBaseUrl: String = "",
    val okHttpClient: OkHttpClient? = null,
)

class CloudflareMessageProvider(val configuration: CloudflareConfiguration) : StackbricksProvider
class CloudflarePackageProvider(val configuration: CloudflareConfiguration) : StackbricksProvider
