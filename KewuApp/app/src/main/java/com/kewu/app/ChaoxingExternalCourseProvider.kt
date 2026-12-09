/*
 * Copyright (c) 2026, @xiaoye-kotlin (@海蓝色的咕咕鸽). All Rights Reserved.
 * Author: xiaoye-kotlin@163.com (Github: https://github.com/xiaoye-kotlin) and Brainspark (previously RenegadeCreation)
 * Repository: https://github.com/xiaoye-kotlin/Kewu
 */

package com.kewu.app

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import com.alibaba.fastjson2.JSONArray
import com.alibaba.fastjson2.JSONObject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import com.kewu.app.api.ChaoxingActivityHelper
import com.kewu.app.api.ChaoxingCourseHelper
import com.kewu.app.api.ChaoxingHttpClient
import com.kewu.app.utilities.chaoxingDataStore
import com.kewu.app.utilities.requirePredictable

class ChaoxingExternalCourseProvider : ContentProvider() {
    companion object {
        const val AUTHORITY = "com.kewu.app.coursesProvider"
        private const val METHOD_GET_COURSES = "getCourses"
        private const val KEY_JSON = "json"
        private const val KEY_ERROR = "error"
    }

    override fun onCreate(): Boolean = true

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle {
        val result = Bundle()
        if (method != METHOD_GET_COURSES) {
            result.putString(KEY_ERROR, "未知方法: $method")
            return result
        }
        val context = context
        if (context == null) {
            result.putString(KEY_ERROR, "上下文不可用")
            return result
        }
        val datastore = runBlocking { context.chaoxingDataStore.data.first() }
        if (!datastore.preferences.isAllowExternalProviderFetchInformation) {
            result.putString(KEY_ERROR, "用户未授权查询接口")
            return result
        }
        runCatching {
            val client = ChaoxingHttpClient.instance ?: runBlocking {
                requirePredictable(datastore.agreeTerms && datastore.hasLoginSession()) {
                    "请先打开 Kewu 登录学习通"
                }
                ChaoxingHttpClient.loadFromDataStore(datastore, context)
            }
            val courses = runBlocking { ChaoxingCourseHelper.getAllCourse(client) }
            val picked = runBlocking {
                courses.groupBy { it.courseName }.values.map { group ->
                    if (group.size == 1) group.first()
                    else group.maxByOrNull { candidate ->
                        runCatching {
                            ChaoxingActivityHelper.getActivitiesEntity(client, candidate)
                                .signActivities.maxOfOrNull { activity -> activity.startTime }
                                ?: Long.MIN_VALUE
                        }.getOrDefault(Long.MIN_VALUE)
                    } ?: group.first()
                }
            }
            val array = JSONArray()
            picked.forEach { course ->
                array.add(
                    JSONObject().apply {
                        put("name", course.courseName)
                        put("teacher", course.teacherName ?: "")
                        put("classId", course.classId)
                        put("courseId", course.courseId)
                    }
                )
            }
            val json = JSONObject().apply {
                put("fid", client.configuredFid)
                put("courses", array)
            }.toJSONString()
            result.putString(KEY_JSON, json)
        }.onFailure { throwable ->
            if (throwable is CancellationException) throw throwable
            result.putString(KEY_ERROR, throwable.message ?: "获取课程失败")
        }
        return result
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor? = null

    override fun getType(uri: Uri): String? = null

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?
    ): Int = 0
}
