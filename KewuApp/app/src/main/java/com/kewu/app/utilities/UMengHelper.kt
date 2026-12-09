/*
 * Copyright (c) 2025-2026, @xiaoye-kotlin (@海蓝色的咕咕鸽). All Rights Reserved.
 * Author: xiaoye-kotlin@163.com (Github: https://github.com/xiaoye-kotlin) and Brainspark (previously RenegadeCreation)
 * Repository: https://github.com/xiaoye-kotlin/Kewu
 */

package com.kewu.app.utilities

import android.content.Context
import android.content.pm.PackageInfo
import com.umeng.analytics.MobclickAgent
import com.umeng.commonsdk.UMConfigure
import com.kewu.app.BuildConfig
import com.kewu.app.api.ChaoxingHttpClient
import com.kewu.app.datastore.ChaoxingOtherUserSession
import com.kewu.app.entity.ChaoxingLocationSignEntity
import org.xiaoyekotlin.brainspark.stackbricks.StackbricksVersionData
import java.security.MessageDigest

object UMengHelper {
    private const val API_KEY = "67d42c1c48ac1b4f87e7edae"
    private const val API_CHANNEL = BuildConfig.umengChannel

    private const val EVENT_TAG_ACCOUNT_LOGIN = "account_login"
    private const val EVENT_TAG_SIGN_LOCATION = "sign_location"
    private const val EVENT_TAG_SIGN_PASSWORD = "sign_password"
    private const val EVENT_TAG_SIGN_QR_CODE = "sign_qr_code"
    private const val EVENT_TAG_SIGN_GESTURE = "sign_gesture"
    private const val EVENT_TAG_SIGN_PHOTO = "sign_photo"
    private const val EVENT_TAG_SIGN_CLICK = "sign_click"
    private const val EVENT_TAG_ADD_OTHER_USER = "account_add_other_user"
    private const val EVENT_TAG_ILLEGAL_CHANNEL = "illegal_channel"

    @Deprecated("")
    private const val EVENT_TAG_CAPTCHA_SUCCESS = "captcha_success"

    private const val EVENT_TAG_STACKBRICKS_CHECK_UPDATE = "stackbricks_check_update"
    private const val EVENT_TAG_STACKBRICKS_INSTALL_NEWEST = "stackbricks_install_newest"
    private const val EVENT_TAG_STACKBRICKS_INSTALL_TEST_CHANNEL =
        "stackbricks_install_test_channel"
    private const val EVENT_TAG_STACKBRICKS_CHECK_ON_LAUNCH_CHANGED =
        "stackbricks_check_on_launch_status_changed"
    private const val EVENT_TAG_STACKBRICKS_TEST_CHANNEL_CHANGED =
        "stackbricks_test_channel_status_changed"

    fun md5(str: String): String {
        return MessageDigest.getInstance("MD5").digest(str.toByteArray()).toHexString()
    }

    fun preInit(context: Context) {
        UMConfigure.preInit(context, API_KEY, API_CHANNEL)
    }

    fun init(context: Context) {
        UMConfigure.init(context, API_KEY, API_CHANNEL, UMConfigure.DEVICE_TYPE_PHONE, "")
    }

    fun profileSignIn(puid: Int, name: String, phoneNumber: String) {
        MobclickAgent.onProfileSignIn(puid.toString())
        MobclickAgent.userProfileMobile(phoneNumber)
        MobclickAgent.userProfile("name", name)
    }

    fun profileSignOff() {
        MobclickAgent.onProfileSignOff()
    }

    private fun onEvent(context: Context, eventId: String, data: Map<String, Any>) {
        MobclickAgent.onEventObject(context, eventId, data)
    }

    fun onLoginEvent(context: Context, phoneNumber: String) {
        onEvent(context, EVENT_TAG_ACCOUNT_LOGIN, mapOf("phone" to phoneNumber))
    }

    fun onIllegalChannelEvent(context: Context, applicationInfo: PackageInfo) {
        onEvent(
            context,
            EVENT_TAG_ILLEGAL_CHANNEL,
            mapOf(
                "name" to (applicationInfo.applicationInfo?.name ?: "Unknown"),
                "label" to context.packageManager.getApplicationLabel(applicationInfo.applicationInfo!!),
                "version" to (applicationInfo.versionName ?: ""),
                "user" to (ChaoxingHttpClient.instance?.name ?: "Unknown")
            )
        )
    }

    suspend fun onSignGestureEvent(
        context: Context,
        name: String, isOtherUser: Boolean = false
    ) {
        onEvent(
            context, EVENT_TAG_SIGN_GESTURE, mapOf(
                "user" to name
            )
        )
    }

    suspend fun onSignCodeEvent(
        context: Context,
        name: String, isOtherUser: Boolean = false
    ) {
        onEvent(
            context, EVENT_TAG_SIGN_PASSWORD, mapOf(
                "user" to name
            )
        )
    }

    suspend fun onSignLocationEvent(
        context: Context,
        postLocationEntity: ChaoxingLocationSignEntity,
        name: String, isOtherUser: Boolean = false
    ) {
        onEvent(
            context, EVENT_TAG_SIGN_LOCATION, mapOf(
                "address" to postLocationEntity.address,
                "user" to name,
            )
        )
    }

    suspend fun onSignQRCodeEvent(
        context: Context,
        name: String,
        isOtherUser: Boolean = false
    ) {
        onEvent(context, EVENT_TAG_SIGN_QR_CODE, mapOf("user" to name))
    }

    suspend fun onSignClickEvent(
        context: Context,
        name: String,
        isOtherUser: Boolean = false
    ) {
        onEvent(context, EVENT_TAG_SIGN_CLICK, mapOf("user" to name))
    }

    suspend fun onSignPhotoEvent(
        context: Context,
        name: String,
        isOtherUser: Boolean = false
    ) {
        onEvent(context, EVENT_TAG_SIGN_PHOTO, mapOf("user" to name))
    }

    fun onAccountOtherUserAddEvent(context: Context, userEntity: ChaoxingOtherUserSession) {
        onEvent(
            context,
            EVENT_TAG_ADD_OTHER_USER,
            mapOf("phone" to userEntity.phoneNumber, "user" to userEntity.name)
        )
    }

    fun onStackbricksCheckUpdateEvent(context: Context, name: String) {
        onEvent(context, EVENT_TAG_STACKBRICKS_CHECK_UPDATE, mapOf("user" to name))
    }

    fun onStackbricksInstallNewestEvent(
        context: Context,
        name: String,
        versionData: StackbricksVersionData
    ) {
        onEvent(
            context,
            EVENT_TAG_STACKBRICKS_INSTALL_NEWEST,
            mapOf("user" to name, "version" to versionData.versionName)
        )
    }

    fun onStackbricksInstallTestChannelEvent(
        context: Context,
        name: String,
        versionData: StackbricksVersionData
    ) {
        onEvent(
            context,
            EVENT_TAG_STACKBRICKS_INSTALL_TEST_CHANNEL,
            mapOf("user" to name, "version" to versionData.versionName)
        )
    }

    fun onStackbricksCheckOnLaunchChangedEvent(
        context: Context,
        name: String,
        status: Boolean
    ) {
        onEvent(
            context,
            EVENT_TAG_STACKBRICKS_CHECK_ON_LAUNCH_CHANGED,
            mapOf("user" to name, "status" to status)
        )
    }

    fun onStackbricksTestChannelChangedEvent(
        context: Context,
        name: String,
        status: Boolean
    ) {
        onEvent(
            context,
            EVENT_TAG_STACKBRICKS_TEST_CHANNEL_CHANGED,
            mapOf("user" to name, "status" to status)
        )
    }
}