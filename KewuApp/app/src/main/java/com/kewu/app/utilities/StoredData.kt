/*
 * Copyright (c) 2026, @xiaoye-kotlin (@海蓝色的咕咕鸽). All Rights Reserved.
 * Author: xiaoye-kotlin@163.com (Github: https://github.com/xiaoye-kotlin) and Brainspark (previously RenegadeCreation)
 * Repository: https://github.com/xiaoye-kotlin/Kewu
 */

package com.kewu.app.utilities

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock


class StoredData<P, R : Any>(private val loader: suspend (P) -> R) {
    @Volatile
    private var cache: R? = null

    private val mutex = Mutex()

    suspend fun getValue(param: P): R {
        cache?.let { return it }
        return mutex.withLock {
            cache ?: loader(param).also { cache = it }
        }
    }

    fun setValue(value: R) {
        cache = value
    }

    suspend fun updateCachedValue(transform: (R?) -> R?) = mutex.withLock {
        transform(cache)?.let { cache = it }
    }

    fun peekValue(): R? = cache

    fun invalidate() {
        cache = null
    }
}

fun <P, R : Any> storedData(loader: suspend (P) -> R): StoredData<P, R> = StoredData(loader)
