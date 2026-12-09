/*
 * Copyright (c) 2026, @xiaoye-kotlin (@海蓝色的咕咕鸽). All Rights Reserved.
 * Author: xiaoye-kotlin@163.com (Github: https://github.com/xiaoye-kotlin) and Brainspark (previously RenegadeCreation)
 * Repository: https://github.com/xiaoye-kotlin/Kewu
 */

package com.kewu.app.entity

import android.net.Uri
import android.os.Bundle
import androidx.compose.runtime.Immutable
import androidx.navigation.NavType
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

@Immutable
@Serializable
data class ChaoxingEasemobIMGroup(
    val chatName: String,
    val id: String,
    val imageUrl: String?
) {
    object ChaoxingEasemobIMGroupListNavType : NavType<List<ChaoxingEasemobIMGroup>>(false) {
        private val listSerializer = ListSerializer(serializer())
        override fun get(bundle: Bundle, key: String): List<ChaoxingEasemobIMGroup>? {
            return Json.decodeFromString(listSerializer, bundle.getString(key) ?: return null)
        }

        override fun parseValue(value: String): List<ChaoxingEasemobIMGroup> {
            return Json.decodeFromString(listSerializer, Uri.decode(value))
        }

        override fun serializeAsValue(value: List<ChaoxingEasemobIMGroup>): String {
            return Uri.encode(Json.encodeToString(listSerializer, value))
        }

        override fun put(bundle: Bundle, key: String, value: List<ChaoxingEasemobIMGroup>) {
            bundle.putString(key, Json.encodeToString(listSerializer, value))
        }
    }
}