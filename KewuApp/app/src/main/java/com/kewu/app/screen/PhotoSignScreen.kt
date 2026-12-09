/*
 * Copyright (c) 2025-2026, @xiaoye-kotlin (@海蓝色的咕咕鸽). All Rights Reserved.
 * Author: xiaoye-kotlin@163.com (Github: https://github.com/xiaoye-kotlin) and Brainspark (previously RenegadeCreation)
 * Repository: https://github.com/xiaoye-kotlin/Kewu
 */

package com.kewu.app.screen

import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import com.kewu.app.kewuui.coui.Button
import com.kewu.app.kewuui.coui.Icon
import com.kewu.app.kewuui.coui.IconButton
import io.github.suqi8.coui.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import com.kewu.app.R
import com.kewu.app.api.ChaoxingCloudDriveHelper
import com.kewu.app.api.ChaoxingCourseHelper
import com.kewu.app.api.ChaoxingHttpClient
import com.kewu.app.api.ChaoxingHttpRequesterPool
import com.kewu.app.api.ChaoxingRecommendHelper
import com.kewu.app.api.ChaoxingSignHelper
import com.kewu.app.components.CameraComponent
import com.kewu.app.components.CaptchaHandlerDialog
import com.kewu.app.components.CaptchaHandlerParams
import com.kewu.app.components.CenterCircularProgressIndicator
import com.kewu.app.components.NetworkExceptionComponent
import com.kewu.app.components.OldSignVersionWarningTips
import com.kewu.app.components.NotReadyToSignNoticeComponent
import com.kewu.app.components.OtherUserSelectorComponent
import com.kewu.app.components.SignOutRedirectTips
import com.kewu.app.components.SignPotentialWarningTips
import com.kewu.app.components.SnackbarAlertDialog
import com.kewu.app.components.cloneSessionGuard
import com.kewu.app.components.httpClientGuard
import com.kewu.app.datastore.ChaoxingOtherUserSession
import com.kewu.app.entity.ChaoxingSignActivityEntity
import com.kewu.app.entity.ChaoxingSignActivityStatus
import com.kewu.app.entity.ChaoxingSignOutEntity
import com.kewu.app.entity.ChaoxingSignResult
import com.kewu.app.entity.ChaoxingSignStatus
import com.kewu.app.entity.SignDestination
import com.kewu.app.signer.ChaoxingPhotoSigner
import com.kewu.app.signer.ChaoxingSignHandler
import com.kewu.app.utilities.LocalSnackbarHostState
import com.kewu.app.utilities.UMengHelper
import com.kewu.app.utilities.decodePhotoBitmap
import com.kewu.app.utilities.randomizeStylizeImage
import com.kewu.app.utilities.snackbarReport

typealias ChaoxingPhotoActivityEntity = PhotoSignDestination

@Immutable
@Serializable
data class PhotoSignDestination(
    override val activeId: Long,
    override val classId: Int,
    override val courseId: Long,
    val extContent: String,
    val startTime: Long?,
    override val endTime: Long?,
    val isLate: Boolean,
    override val isCloneSession: Boolean,
    override val isOldSignVersion: Boolean = false,
    override val chatId: Long? = null
) : SignDestination {
    companion object {
        fun parseFromSignActivityEntity(
            activityEntity: ChaoxingSignActivityEntity,
            isLate: Boolean,
            isCloneSession: Boolean
        ): PhotoSignDestination {
            return PhotoSignDestination(
                activityEntity.id,
                activityEntity.course.classId,
                activityEntity.course.courseId,
                activityEntity.ext,
                activityEntity.startTime,
                activityEntity.endTime,
                isLate,
                isCloneSession
            )
        }
    }
}

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun PhotoSignScreen(
    destination: PhotoSignDestination,
    navBack: () -> Unit,
    navToOtherSign: (SignDestination) -> Unit,
    navToOtherUserDestination: () -> Unit
) {
    if (!cloneSessionGuard(destination.isCloneSession, onCloneInvalid = navBack)) return
    val client = httpClientGuard(onNavigateBack = navBack) ?: return
    val snackbarHost = LocalSnackbarHostState.current
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val signer = remember(client) {
        ChaoxingPhotoSigner(
            client,
            destination
        )
    }
    var isImage by remember { mutableStateOf<Boolean?>(null) }
    var signActivityStatus by remember { mutableStateOf<ChaoxingSignActivityStatus?>(null) }
    var isSignSuccess by remember { mutableStateOf(false) }
    var isShowPhotoPicker by remember { mutableStateOf(false) }
    var isForSelf by remember { mutableStateOf(false) }
    var signoffEntity by remember { mutableStateOf<ChaoxingSignOutEntity?>(null) }
    var captchaValidateParams by remember {
        mutableStateOf<CaptchaHandlerParams<ChaoxingPhotoSigner>>(null)
    }
    if (captchaValidateParams != null) {
        CaptchaHandlerDialog(
            captchaValidateParams!!.first,
            captchaValidateParams!!.second,
            onDismiss = {
                captchaValidateParams = null
            })
    }
    val hapticFeedback = LocalHapticFeedback.current
    var isFetchedFailure by remember { mutableStateOf<Result<*>?>(null) }
    LaunchedEffect(Unit) {
        isFetchedFailure = runCatching {
            val data = if (destination.isCloneSession) {
                ChaoxingHttpClient.cloneInstance!!.let { client ->
                    ChaoxingPhotoSigner(
                        client,
                        destination
                    ).let {
                        signActivityStatus = it.preSign(context)
                        it.ifPhotoRequiredLogin()
                    }
                }
            } else {
                signActivityStatus = signer.preSign(context)
                signer.ifPhotoRequiredLogin()
            }
            isImage = data.first
            signoffEntity = data.second
        }.onFailure {
            it.snackbarReport(
                snackbarHost,
                coroutineScope,
                "获取签到信息失败", hapticFeedback
            )
        }
    }
    Crossfade(isFetchedFailure) { v ->
        if (v == null) {
            CenterCircularProgressIndicator()
        } else if (v.isFailure) {
            NetworkExceptionComponent(v.exceptionOrNull()!!) {
                coroutineScope.launch {
                    isFetchedFailure = runCatching {
                        val data = if (destination.isCloneSession) {
                            ChaoxingHttpClient.cloneInstance!!.let { client ->
                                ChaoxingPhotoSigner(
                                    client,
                                    destination
                                ).let {
                                    signActivityStatus = it.preSign(context)
                                    it.ifPhotoRequiredLogin()
                                }
                            }
                        } else {
                            signActivityStatus = signer.preSign(context)
                            signer.ifPhotoRequiredLogin()
                        }
                        isImage = data.first
                        signoffEntity = data.second
                    }.onFailure {
                        it.snackbarReport(
                            snackbarHost,
                            coroutineScope,
                            "获取签到信息失败", hapticFeedback
                        )
                    }
                }
            }
        } else {
            Crossfade(signActivityStatus) { c ->
                if (c == ChaoxingSignActivityStatus.READY_TO_SIGN) {
                    Crossfade(isImage) { image ->
                        if (image == false) {
                            Column(
                                modifier = Modifier.padding(8.dp, 4.dp, 8.dp, 0.dp)
                            ) {

                                val isSigning = remember { mutableStateOf(false) }
                                val signStatus =
                                    remember { mutableListOf(ChaoxingSignStatus(hapticFeedback)) }
                                val userSelections =
                                    remember { mutableStateListOf(isForSelf.not()) }
                                val signHandler = remember {
                                    ChaoxingSignHandler<Unit>(
                                        context = context,
                                        onSelfSigning = { _ ->
                                            runCatching {
                                                if (signer.signByClick()) {
                                                    val resolution =
                                                        suspendCancellableCoroutine { continuation ->
                                                            captchaValidateParams =
                                                                signer to { captchaResult ->
                                                                    if (continuation.isActive)
                                                                        continuation.resumeWith(
                                                                            captchaResult
                                                                        )
                                                                }
                                                        }
                                                    signer.signByClick(
                                                        resolution.validate
                                                    )
                                                    return@runCatching ChaoxingSignResult(
                                                        isCaptchaSigning = true,
                                                        isCaptchaResolvedByModel = resolution.resolvedByModel
                                                    )
                                                } else
                                                    return@runCatching ChaoxingSignResult(
                                                        isCaptchaSigning = false,
                                                        isCaptchaResolvedByModel = false
                                                    )
                                            }
                                        },
                                        onOtherUserSigning = { _, session, bypassChecking, _ ->
                                            runCatching {
                                                ChaoxingHttpRequesterPool.getRequester(
                                                    context,
                                                    session.phoneNumber
                                                )
                                                    .let { client ->
                                                        ChaoxingPhotoSigner(
                                                            client,
                                                            if (isAlwaysForceSign || bypassChecking || (destination.isOldSignVersion && destination.courseId > 0L)) destination.copy(
                                                                classId = ChaoxingCourseHelper.getClassIdFromCourseId(
                                                                    client,
                                                                    destination.courseId
                                                                ).getOrNull() ?: destination.classId
                                                            ) else destination,
                                                            signer.getSignInfo()
                                                        ).run {
                                                            if (!(isAlwaysForceSign || bypassChecking)) checkSignStatusThrowException(
                                                                context
                                                            )
                                                            if (signByClick()) {
                                                                val resolution =
                                                                    suspendCancellableCoroutine { continuation ->
                                                                        captchaValidateParams =
                                                                            this to { captchaResult ->
                                                                                if (continuation.isActive) {
                                                                                    continuation.resumeWith(
                                                                                        captchaResult
                                                                                    )
                                                                                }
                                                                            }
                                                                    }
                                                                this.signByClick(
                                                                    resolution.validate
                                                                )
                                                                return@runCatching ChaoxingSignResult(
                                                                    isCaptchaSigning = true,
                                                                    isCaptchaResolvedByModel = resolution.resolvedByModel
                                                                )
                                                            } else return@runCatching ChaoxingSignResult(
                                                                isCaptchaSigning = false,
                                                                isCaptchaResolvedByModel = false
                                                            )
                                                        }
                                                    }
                                            }
                                        },
                                        destination = destination,
                                        onSigningFinished = { _, name, isOtherUser ->
                                            coroutineScope.launch {
                                                UMengHelper.onSignClickEvent(
                                                    context,
                                                    name,
                                                    isOtherUser
                                                )
                                            }
                                        },
                                        onAllSigningFinished = { isSuccessful ->
                                            isSigning.value = false
                                        }, userSelections = userSelections,
                                        signStatus = signStatus
                                    )
                                }
                                OtherUserSelectorComponent(
                                    navToOtherUser = {
                                        navToOtherUserDestination()
                                    },
                                    signStatus,
                                    isCurrentAlreadySigned = isForSelf,
                                    userSelections = userSelections,
                                    isSigning = isSigning,
                                    prefixTipsContent = {
                                        if (destination.isOldSignVersion)
                                            OldSignVersionWarningTips()
                                        if (signoffEntity != null)
                                            SignOutRedirectTips(
                                                signoffEntity!!
                                            ) {
                                                navToOtherSign(it)
                                            }
                                        if (destination.startTime != null)
                                            SignPotentialWarningTips(
                                                destination.startTime,
                                                destination.endTime,
                                                destination.isLate
                                            )
                                    },
                                    isCloneSession = destination.isCloneSession,
                                    onRetrySignAction = { index, session, bypassChecking ->
                                        signHandler.retryOtherUserSigning(
                                            session,
                                            index,
                                            bypassChecking,
                                            hapticFeedback,
                                            coroutineScope,
                                            snackbarHost
                                        )
                                    }
                                ) { isSelf, otherUserSessionList, _ ->
                                    isSigning.value = true
                                    signHandler.startSigning(
                                        Unit,
                                        isSelf,
                                        otherUserSessionList,
                                        hapticFeedback,
                                        coroutineScope,
                                        snackbarHost
                                    )
                                }
                            }
                        } else if (image == true) {
                            var isSignForOther by remember { mutableStateOf<Boolean?>(null) }
                            Crossfade(isSignForOther) { value ->
                                when (value) {
                                    null -> {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(16.dp),
                                            verticalArrangement = Arrangement.Center,
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Icon(painterResource(R.drawable.ic_image_up), null)
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text("这是一个图片签到")
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Button(
                                                onClick = {
                                                    hapticFeedback.performHapticFeedback(
                                                        HapticFeedbackType.ContextClick
                                                    )
                                                    isSignForOther = false
                                                },
                                                enabled = isForSelf.not(),
                                                modifier = Modifier.fillMaxWidth()
                                            ) { Text("为自己签到（从图库读取图片）") }
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Button(
                                                onClick = {
                                                    hapticFeedback.performHapticFeedback(
                                                        HapticFeedbackType.ContextClick
                                                    )
                                                    isSignForOther = true
                                                }, modifier = Modifier.fillMaxWidth()
                                            ) { Text("为多人签到（拍摄或从图库读取多张图片）") }
                                        }
                                    }

                                    true -> {
                                        val userSelections =
                                            remember { mutableStateListOf(isForSelf.not()) }
                                        val signStatus =
                                            remember {
                                                mutableListOf(
                                                    ChaoxingSignStatus(
                                                        hapticFeedback
                                                    )
                                                )
                                            }
                                        var isCamera by remember { mutableStateOf(false) }
                                        val isSigning = remember { mutableStateOf(false) }
                                        var isSelfForSign by remember { mutableStateOf(false) }
                                        var bitmapList by remember {
                                            mutableStateOf<List<Bitmap>>(
                                                emptyList()
                                            )
                                        }
                                        val otherUserSessionForSignList =
                                            remember {
                                                mutableStateListOf<ChaoxingOtherUserSession?>()
                                            }
                                        var bitmapIndexList by remember {
                                            mutableStateOf<List<Int>>(
                                                emptyList()
                                            )
                                        }

                                        val signHandler = remember {
                                            ChaoxingSignHandler<List<Bitmap>>(
                                                context = context,
                                                onSelfSigning = { value ->
                                                    runCatching {
                                                        ChaoxingCloudDriveHelper.uploadImage(
                                                            ChaoxingHttpClient.instance!!,
                                                            randomizeStylizeImage(value[0])
                                                        ).let { objectId ->
                                                            if (signer.signByImage(objectId)) {
                                                                val resolution =
                                                                    suspendCancellableCoroutine { continuation ->
                                                                        captchaValidateParams =
                                                                            signer to { captchaResult ->
                                                                                if (continuation.isActive)
                                                                                    continuation.resumeWith(
                                                                                        captchaResult
                                                                                    )
                                                                            }
                                                                    }
                                                                signer.signByImage(
                                                                    objectId,
                                                                    resolution.validate
                                                                )
                                                                return@runCatching ChaoxingSignResult(
                                                                    isCaptchaSigning = true,
                                                                    isCaptchaResolvedByModel = resolution.resolvedByModel
                                                                )
                                                            } else return@runCatching ChaoxingSignResult(
                                                                isCaptchaSigning = false,
                                                                isCaptchaResolvedByModel = false
                                                            )
                                                        }
                                                    }
                                                },
                                                onOtherUserSigning = { value, session, bypassChecking, index ->
                                                    runCatching {
                                                        ChaoxingHttpRequesterPool.getRequester(
                                                            context,
                                                            session.phoneNumber
                                                        ).let { client ->
                                                            ChaoxingPhotoSigner(
                                                                client,
                                                                if (isAlwaysForceSign || bypassChecking || (destination.isOldSignVersion && destination.courseId > 0L)) destination.copy(
                                                                    classId = ChaoxingCourseHelper.getClassIdFromCourseId(
                                                                        client,
                                                                        destination.courseId
                                                                    ).getOrNull()
                                                                        ?: destination.classId
                                                                ) else destination,
                                                                signer.getSignInfo()
                                                            ).run {
                                                                if (!(isAlwaysForceSign || bypassChecking)) checkSignStatusThrowException(
                                                                    context
                                                                )
                                                                val objectId =
                                                                    ChaoxingCloudDriveHelper.uploadImage(
                                                                        client,
                                                                        randomizeStylizeImage(
                                                                            value[bitmapIndexList.indexOf(
                                                                                index + 1
                                                                            )]
                                                                        )
                                                                    )
                                                                if (signByImage(objectId)) {
                                                                    val resolution =
                                                                        suspendCancellableCoroutine { continuation ->
                                                                            captchaValidateParams =
                                                                                this to { captchaResult ->
                                                                                    if (continuation.isActive) {
                                                                                        continuation.resumeWith(
                                                                                            captchaResult
                                                                                        )
                                                                                    }
                                                                                }
                                                                        }
                                                                    this.signByImage(
                                                                        objectId,
                                                                        resolution.validate
                                                                    )
                                                                    return@runCatching ChaoxingSignResult(
                                                                        isCaptchaSigning = true,
                                                                        isCaptchaResolvedByModel = resolution.resolvedByModel
                                                                    )
                                                                } else return@runCatching ChaoxingSignResult(
                                                                    isCaptchaSigning = false,
                                                                    isCaptchaResolvedByModel = false
                                                                )
                                                            }
                                                        }
                                                    }
                                                },
                                                onSigningFinished = { _, name, isOtherUser ->
                                                    coroutineScope.launch {
                                                        UMengHelper.onSignPhotoEvent(
                                                            context,
                                                            name,
                                                            isOtherUser
                                                        )
                                                    }

                                                },
                                                onAllSigningFinished = { isSuccessful ->
                                                    isSigning.value = false
                                                    if (isSuccessful) {
                                                    }
                                                },
                                                destination = destination,
                                                userSelections = userSelections,
                                                signStatus = signStatus
                                            )
                                        }
                                        BackHandler(isSignForOther == true && !isCamera) {
                                            isSignForOther = null
                                        }
                                        Box(
                                            modifier = Modifier
                                                .zIndex(0f)
                                                .fillMaxSize()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(8.dp, 4.dp, 8.dp, 0.dp)
                                            ) {
                                                OtherUserSelectorComponent(
                                                    navToOtherUser = {
                                                        navToOtherUserDestination()
                                                    },
                                                    signStatus,
                                                    isCloneSession = destination.isCloneSession,
                                                    isCurrentAlreadySigned = isForSelf,
                                                    userSelections = userSelections,
                                                    isSigning = isSigning,
                                                    prefixTipsContent = {
                                                        if (destination.isOldSignVersion)
                                                            OldSignVersionWarningTips()
                                                        if (signoffEntity != null)
                                                            SignOutRedirectTips(
                                                                signoffEntity!!
                                                            ) {
                                                                navToOtherSign(it)
                                                            }
                                                        if (destination.startTime != null)
                                                            SignPotentialWarningTips(
                                                                destination.startTime,
                                                                destination.endTime,
                                                                destination.isLate
                                                            )
                                                    },
                                                    onRetrySignAction = { index, session, bypassChecking ->
                                                        signHandler.retryOtherUserSigning(
                                                            session,
                                                            index,
                                                            bypassChecking,
                                                            hapticFeedback,
                                                            coroutineScope,
                                                            snackbarHost
                                                        )
                                                    },
                                                    userContent = { index ->
                                                        var isShowDialog by remember {
                                                            mutableStateOf(
                                                                false
                                                            )
                                                        }
                                                        val bitmapIndex by remember(index) {
                                                            derivedStateOf {
                                                                bitmapIndexList.indexOf(
                                                                    index
                                                                )
                                                            }
                                                        }
                                                        bitmapIndex.let {
                                                            if (it != -1 && bitmapList.size > it) {
                                                                IconButton(onClick = {
                                                                    hapticFeedback.performHapticFeedback(
                                                                        HapticFeedbackType.ContextClick
                                                                    )
                                                                    isShowDialog = true
                                                                }) {
                                                                    Icon(
                                                                        painterResource(R.drawable.ic_image),
                                                                        null
                                                                    )
                                                                }
                                                                if (isShowDialog) SnackbarAlertDialog(
                                                                    onDismissRequest = {
                                                                        isShowDialog = false
                                                                    },
                                                                    confirmButton = {
                                                                        Button(onClick = {
                                                                            hapticFeedback.performHapticFeedback(
                                                                                HapticFeedbackType.ContextClick
                                                                            )
                                                                            isShowDialog =
                                                                                false
                                                                        }) {
                                                                            Text("关闭")
                                                                        }
                                                                    },
                                                                    text = { _ ->
                                                                        Image(
                                                                            bitmapList[it].asImageBitmap(),
                                                                            null,
                                                                            modifier = Modifier
                                                                                .fillMaxHeight(
                                                                                    0.5f
                                                                                )
                                                                                .padding(
                                                                                    4.dp,
                                                                                    0.dp
                                                                                )
                                                                        )
                                                                    })
                                                            }
                                                        }
                                                    }) { isSelf, otherUserSessionList, indexList ->
                                                    isSelfForSign = isSelf
                                                    isSigning.value = true
                                                    otherUserSessionForSignList.clear()
                                                    otherUserSessionForSignList.addAll(
                                                        otherUserSessionList
                                                    )
                                                    bitmapIndexList = indexList
                                                    isCamera = true
                                                }
                                            }
                                            Column(
                                                modifier = Modifier
                                                    .zIndex(1f)
                                                    .fillMaxSize(),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                AnimatedVisibility(
                                                    isCamera, enter = slideInHorizontally(
                                                        initialOffsetX = { it },
                                                        animationSpec = tween(300)
                                                    ),
                                                    exit = slideOutHorizontally(
                                                        animationSpec = tween(400),
                                                        targetOffsetX = { (it * 1.5).toInt() }
                                                    )
                                                ) {
                                                    BackHandler(isCamera) {
                                                        isSigning.value = false
                                                        isCamera = false
                                                    }
                                                    val combinedUserList by remember {
                                                        derivedStateOf {
                                                            if (isSelfForSign) {
                                                                listOf(
                                                                    ChaoxingHttpClient.instance!!.name,
                                                                ) + otherUserSessionForSignList.filterNotNull()
                                                                    .map { it.name }
                                                            } else {
                                                                otherUserSessionForSignList.filterNotNull()
                                                                    .map { it.name }
                                                            }
                                                        }
                                                    }
                                                    var imageIndex by remember {
                                                        mutableIntStateOf(
                                                            0
                                                        )
                                                    }
                                                    Column(
                                                        modifier = Modifier
                                                            .zIndex(1f)
                                                            .fillMaxSize(),
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.Center
                                                    ) {
                                                        CameraComponent(
                                                            pictureCount =
                                                                combinedUserList.size,
                                                            onNextPhoto = {
                                                                imageIndex++
                                                            },
                                                            content = {
                                                                Row(
                                                                    modifier = Modifier
                                                                        .animateContentSize()
                                                                        .background(
                                                                            Color(0x88888888),
                                                                            RoundedCornerShape(
                                                                                14.dp
                                                                            )
                                                                        )
                                                                        .border(
                                                                            BorderStroke(
                                                                                2.dp,
                                                                                Color(
                                                                                    0xFF444444
                                                                                )
                                                                            ),
                                                                            RoundedCornerShape(
                                                                                14.dp
                                                                            )
                                                                        )
                                                                        .padding(10.dp),
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.Center
                                                                ) {
                                                                    Text("拍摄给 ${combinedUserList[imageIndex]} 签到的图片")
                                                                }
                                                            }) { imageList ->
                                                            isCamera = false
                                                            signHandler.startSigning(
                                                                imageList,
                                                                isSelfForSign,
                                                                otherUserSessionForSignList,
                                                                hapticFeedback,
                                                                coroutineScope,
                                                                snackbarHost
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    false -> {
                                        BackHandler(isSignForOther == false) {
                                            isSignForOther = null
                                        }
                                        val isNeedPermission =
                                            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                                        val permissionState = if (isNeedPermission) {
                                            rememberMultiplePermissionsState(listOf(android.Manifest.permission.READ_EXTERNAL_STORAGE))
                                        } else null

                                        if (isNeedPermission && permissionState?.allPermissionsGranted != true) {
                                            Column(
                                                modifier = Modifier.fillMaxSize(),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Text("请授予应用读取图片权限")
                                                Spacer(modifier = Modifier.height(8.dp))
                                                Button(
                                                    onClick = {
                                                        hapticFeedback.performHapticFeedback(
                                                            HapticFeedbackType.ContextClick
                                                        )
                                                        permissionState?.launchMultiplePermissionRequest()
                                                    },
                                                    modifier = Modifier.align(Alignment.CenterHorizontally)
                                                ) {
                                                    Text("授予")
                                                }
                                            }
                                        } else {
                                            if (isShowPhotoPicker) ChaoxingCloudDriveHelper.GetPhotoFromMediaStore { uri ->
                                                if (uri == null) {
                                                    return@GetPhotoFromMediaStore
                                                }
                                                coroutineScope.launch {
                                                    runCatching {
                                                        val currentHttpClient =
                                                            ChaoxingHttpClient.instance!!
                                                        val bitmap =
                                                            withContext(Dispatchers.IO) {
                                                                context.contentResolver.decodePhotoBitmap(
                                                                    uri
                                                                )
                                                            }
                                                                ?: throw ChaoxingPhotoSigner.ChaoxingPhotoSignException(
                                                                    "无法读取照片"
                                                                )
                                                        randomizeStylizeImage(bitmap).also {
                                                            bitmap.recycle()
                                                        }.let { stylized ->
                                                            ChaoxingCloudDriveHelper.uploadImage(
                                                                currentHttpClient,
                                                                stylized
                                                            ).also { stylized.recycle() }
                                                        }.let { objectId ->
                                                            if (signer.signByImage(objectId)) {
                                                                captchaValidateParams =
                                                                    signer to { captchaResult ->
                                                                        captchaResult.onSuccess { resolution ->
                                                                            signer.signByImage(
                                                                                objectId,
                                                                                resolution.validate
                                                                            )
                                                                            coroutineScope.launch {
                                                                                ChaoxingRecommendHelper.recordRecommendEvent(
                                                                                    context,
                                                                                    destination.classId,
                                                                                    destination.courseId,
                                                                                    ChaoxingHttpClient.instance!!
                                                                                )
                                                                            }
                                                                            isSignSuccess = true
                                                                            hapticFeedback.performHapticFeedback(
                                                                                HapticFeedbackType.Confirm
                                                                            )
                                                                        }.onFailure {
                                                                            it.snackbarReport(
                                                                                snackbarHost,
                                                                                coroutineScope,
                                                                                "验证码校验错误",
                                                                                hapticFeedback
                                                                            )
                                                                        }
                                                                    }
                                                            } else isSignSuccess = true
                                                            UMengHelper.onSignPhotoEvent(
                                                                context,
                                                                ChaoxingHttpClient.instance!!.name
                                                            )
                                                        }
                                                    }.onFailure {
                                                        it.snackbarReport(
                                                            snackbarHost,
                                                            coroutineScope,
                                                            "签到失败", hapticFeedback
                                                        )
                                                    }
                                                    isShowPhotoPicker = false
                                                }
                                            }
                                            Crossfade(isSignSuccess) { v ->
                                                if (v) {
                                                    Column(
                                                        modifier = Modifier.fillMaxSize(),
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.Center
                                                    ) {
                                                        Icon(
                                                            painterResource(R.drawable.ic_check_px80),
                                                            ""
                                                        )
                                                        Text("签到成功")
                                                        Button(onClick = {
                                                            navBack()
                                                        }) { Text("返回") }
                                                    }
                                                } else {
                                                    Column(
                                                        modifier = Modifier.fillMaxSize(),
                                                        verticalArrangement = Arrangement.Center,
                                                        horizontalAlignment = Alignment.CenterHorizontally
                                                    ) {
                                                        if (signoffEntity != null)
                                                            SignOutRedirectTips(
                                                                signoffEntity!!
                                                            ) {
                                                                navToOtherSign(it)
                                                            }
                                                        Button(onClick = {
                                                            hapticFeedback.performHapticFeedback(
                                                                HapticFeedbackType.ContextClick
                                                            )
                                                            isShowPhotoPicker = true
                                                        }) {
                                                            Text("选择图片")
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            CenterCircularProgressIndicator()
                        }
                    }
                } else if (c != null) {
                    Box(
                        modifier = Modifier.padding(8.dp, 0.dp, 8.dp, 8.dp)
                    ) {
                        NotReadyToSignNoticeComponent({
                            signActivityStatus = ChaoxingSignActivityStatus.READY_TO_SIGN
                            isForSelf = true
                        }, onDismiss = {
                            signActivityStatus = ChaoxingSignActivityStatus.READY_TO_SIGN
                        }, isExpiredSign = c == ChaoxingSignActivityStatus.EXPIRED) {
                            navBack()
                        }
                        if (destination.startTime != null)
                            SignPotentialWarningTips(
                                destination.startTime,
                                destination.endTime,
                                destination.isLate,
                                isPadding = true
                            )
                    }
                } else {
                    CenterCircularProgressIndicator()
                }
            }
        }
    }
}
