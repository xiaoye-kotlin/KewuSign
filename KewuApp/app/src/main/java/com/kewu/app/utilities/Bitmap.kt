/*
 * Copyright (c) 2026, @xiaoye-kotlin (@海蓝色的咕咕鸽). All Rights Reserved.
 * Author: xiaoye-kotlin@163.com (Github: https://github.com/xiaoye-kotlin) and Brainspark (previously RenegadeCreation)
 * Repository: https://github.com/xiaoye-kotlin/Kewu
 */

package com.kewu.app.utilities

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import androidx.camera.core.ImageProxy
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.core.graphics.scale
import coil3.ImageLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import kotlin.contracts.ExperimentalContracts
import kotlin.contracts.InvocationKind
import kotlin.contracts.contract
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

val LocalImageLoader = staticCompositionLocalOf<ImageLoader> { error("ImageLoader not provided") }

const val MAX_DECODE_DIMENSION = 3072

suspend fun randomizeStylizeImage(bitmap: Bitmap): Bitmap = withContext(Dispatchers.IO) {
    val cropRatio = 0.90f + Random.nextFloat() * 0.09f
    val cropWidth = (bitmap.width * cropRatio).toInt().coerceAtLeast(1)
    val cropHeight = (bitmap.height * cropRatio).toInt().coerceAtLeast(1)
    val cropped = Bitmap.createBitmap(
        bitmap,
        Random.nextInt(bitmap.width - cropWidth + 1),
        Random.nextInt(bitmap.height - cropHeight + 1),
        cropWidth,
        cropHeight
    )
    val angle = Random.nextFloat() * 10f - 5f
    val radians = Math.toRadians(abs(angle.toDouble()))
    val sinValue = sin(radians)
    val cosValue = cos(radians)
    val heightRatio = cropHeight.toDouble() / cropWidth.toDouble()
    val safeWidth = minOf(
        cropWidth / (cosValue + sinValue * heightRatio),
        cropHeight / (sinValue + cosValue * heightRatio)
    ).toInt().coerceIn(1, cropWidth)
    val safeHeight = (safeWidth * heightRatio).toInt().coerceIn(1, cropHeight)
    val rotated = Bitmap.createBitmap(
        cropped, 0, 0, cropped.width, cropped.height,
        Matrix().apply { postRotate(angle) }, true
    )
    val result = Bitmap.createBitmap(
        rotated,
        (rotated.width - safeWidth) / 2,
        (rotated.height - safeHeight) / 2,
        safeWidth,
        safeHeight
    )
    if (rotated !== cropped && rotated !== result) rotated.recycle()
    if (cropped !== result) cropped.recycle()
    ByteArrayOutputStream().use { out ->
        result.compress(Bitmap.CompressFormat.JPEG, 90, out)
        val compressed =
            BitmapFactory.decodeByteArray(out.toByteArray(), 0, out.size())
        if (compressed != null) {
            if (compressed !== result) result.recycle()
            compressed
        } else {
            result
        }
    }
}

fun Bitmap.scaleDownToMaxDimension(maxDimension: Int = MAX_DECODE_DIMENSION): Bitmap {
    val largest = maxOf(width, height)
    if (largest <= maxDimension || width <= 0 || height <= 0) return this
    val ratio = maxDimension / largest.toFloat()
    val targetWidth = (width * ratio).toInt().coerceAtLeast(1)
    val targetHeight = (height * ratio).toInt().coerceAtLeast(1)
    val scaled = this.scale(targetWidth, targetHeight)
    if (scaled !== this && !isRecycled) recycle()
    return scaled
}

fun ContentResolver.decodePhotoBitmap(uri: Uri): Bitmap? {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        runCatching {
            ImageDecoder.decodeBitmap(
                ImageDecoder.createSource(this, uri)
            ) { decoder, info, _ ->
                decoder.isMutableRequired = true
                val largestDimension = maxOf(info.size.width, info.size.height)
                if (largestDimension > MAX_DECODE_DIMENSION) {
                    val sample =
                        ceil(largestDimension / MAX_DECODE_DIMENSION.toDouble()).toInt()
                    decoder.setTargetSize(
                        info.size.width / sample,
                        info.size.height / sample
                    )
                }
            }
        }.getOrNull()?.let { return it }
    }
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) } ?: return null
    var sampleSize = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / sampleSize > MAX_DECODE_DIMENSION) {
        sampleSize *= 2
    }
    return openInputStream(uri)?.use {
        BitmapFactory.decodeStream(
            it,
            null,
            BitmapFactory.Options().apply { inSampleSize = sampleSize })
    }
}

/**
 * 读取 CameraX 拍摄的 JPEG 字节。
 *
 * ★ CameraX 的 [ImageProxy] 里 JPEG 是**传感器原始方向**（绝大多数手机横屏），
 * 正确朝向只记录在 [ImageProxy.getImageInfo] 的 rotationDegrees 里，JPEG 本身不带
 * EXIF 旋转标签。旧实现只取字节、丢掉这个角度 → 竖着拍出来却被声明成横屏。
 * 这里把角度一并读出来（在 use 关闭 image 之前），交给 [decodeCapturedBitmap] 转正。
 */
data class CapturedJpeg(val bytes: ByteArray, val rotationDegrees: Int)

fun ImageProxy.readCapturedJpeg(): CapturedJpeg {
    val rotation = imageInfo.rotationDegrees
    requirePredictable(planes.isNotEmpty()) { "拍摄的照片数据为空" }
    val buffer = planes[0].buffer.duplicate().apply { rewind() }
    val bytes = ByteArray(buffer.remaining())
    buffer.get(bytes)
    requirePredictable(bytes.size >= 4) { "拍摄的照片数据为空" }
    return CapturedJpeg(bytes, rotation)
}

/** 兼容旧调用：只读字节（不含旋转信息）。 */
fun ImageProxy.readJpegBytes(): ByteArray = readCapturedJpeg().bytes

/**
 * 解码拍摄的 JPEG，并按 [rotationDegrees] 把传感器原始方向旋转到用户看到的正确朝向。
 * 竖拍时 rotationDegrees=90/270，旋转后 Bitmap 才会是「竖高横窄」。
 */
fun ByteArray.decodeCapturedBitmap(
    maxDimension: Int = MAX_DECODE_DIMENSION,
    rotationDegrees: Int = 0,
): Bitmap {
    val jpeg = trimJpegPadding()
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size, bounds)
    var sampleSize = 1
    if (bounds.outWidth > 0 && bounds.outHeight > 0) {
        while (maxOf(bounds.outWidth, bounds.outHeight) / sampleSize > maxDimension) {
            sampleSize *= 2
        }
    }
    val decoded = BitmapFactory.decodeByteArray(
        jpeg,
        0,
        jpeg.size,
        BitmapFactory.Options().apply { inSampleSize = sampleSize }
    ) ?: run {
        val fallback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(ByteBuffer.wrap(jpeg))) { decoder, info, _ ->
                    decoder.isMutableRequired = true
                    val largestDimension = maxOf(info.size.width, info.size.height)
                    if (largestDimension > maxDimension) {
                        val ratio = maxDimension / largestDimension.toFloat()
                        decoder.setTargetSize(
                            (info.size.width * ratio).toInt().coerceAtLeast(1),
                            (info.size.height * ratio).toInt().coerceAtLeast(1)
                        )
                    }
                }
            }.getOrNull()
        } else null
        fallback ?: throw ChaoxingPredictableException("无法解析拍摄的照片，请重新拍摄")
    }
    return decoded.rotateCaptured(rotationDegrees)
}

/** 按 CameraX rotationDegrees（0/90/180/270）把传感器原始 Bitmap 转正；0 时原样返回。 */
private fun Bitmap.rotateCaptured(degrees: Int): Bitmap {
    val normalized = ((degrees % 360) + 360) % 360
    if (normalized == 0) return this
    val matrix = Matrix().apply { postRotate(normalized.toFloat()) }
    return Bitmap.createBitmap(this, 0, 0, width, height, matrix, true)
        .also { if (it !== this) recycle() }
}

private fun ByteArray.trimJpegPadding(): ByteArray {
    for (index in size - 2 downTo 1) {
        if (this[index] == 0xFF.toByte() && this[index + 1] == 0xD9.toByte()) {
            return if (index + 2 == size) this else copyOf(index + 2)
        }
    }
    return this
}

@OptIn(ExperimentalContracts::class)
fun checkThrowFaceException(value: Boolean, lazyMessage: () -> String) {
    contract {
        returns() implies value
    }
    if (!value) {
        val message = lazyMessage()
        throw ChaoxingFaceImageException(message)
    }
}

@OptIn(ExperimentalContracts::class)
inline fun <R> Bitmap.use(block: (Bitmap) -> R): R {
    contract {
        callsInPlace(block, InvocationKind.EXACTLY_ONCE)
    }
    try {
        return block(this)
    } finally {
        if (!isRecycled) recycle()
    }
}