/*
 * Copyright (c) 2025-2026, @xiaoye-kotlin (@海蓝色的咕咕鸽). All Rights Reserved.
 * Author: xiaoye-kotlin@163.com (Github: https://github.com/xiaoye-kotlin) and Brainspark (previously RenegadeCreation)
 * Repository: https://github.com/xiaoye-kotlin/Kewu
 */

package com.kewu.app.utilities

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.Serializer
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStore
import com.google.protobuf.InvalidProtocolBufferException
import com.kewu.app.datastore.KewuDataStore
import java.io.InputStream
import java.io.OutputStream

var isDevelopedMode by mutableStateOf(false)

object DataStoreSerializer : Serializer<KewuDataStore> {
    override val defaultValue: KewuDataStore
        get() = KewuDataStore.newBuilder()
            .setAgreeTerms(false)
            .build()

    override suspend fun readFrom(input: InputStream): KewuDataStore =
        runCatching { KewuDataStore.parseFrom(input) }.getOrElse { exception ->
            if (exception is InvalidProtocolBufferException)
                throw CorruptionException("Cannot read proto.", exception)
            throw exception
        }

    override suspend fun writeTo(t: KewuDataStore, output: OutputStream) =
        t.writeTo(output)
}

val Context.chaoxingDataStore: DataStore<KewuDataStore> by dataStore(
    fileName = "datastore.pb",
    serializer = DataStoreSerializer,
    corruptionHandler = ReplaceFileCorruptionHandler { DataStoreSerializer.defaultValue }
)
