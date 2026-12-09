/*
 * 校园跑科技 —— Application
 *
 * 只做一件事：按源码的方式绑定 LSPosed 的 XposedService，
 * 这样配置才能通过 getRemotePreferences() 写进模块真正读取的地方。
 * 之前直接写自己的 shared_prefs 是无效的，模块根本读不到。
 */
package com.kewu.app

import android.app.Application
import io.github.libxposed.service.XposedService
import io.github.libxposed.service.XposedServiceHelper

class KewuApp : Application(), XposedServiceHelper.OnServiceListener {

    override fun onCreate() {
        super.onCreate()
        Thread {
            runCatching { XposedServiceHelper.registerListener(this) }
        }.start()
    }

    override fun onServiceBind(service: XposedService) {
        SourceServiceHolder.update(service)
    }

    override fun onServiceDied(service: XposedService) {
        SourceServiceHolder.clear(service)
    }
}

/** 保存 LSPosed 服务引用，供配置发布使用。 */
object SourceServiceHolder {
    @Volatile
    var service: XposedService? = null
        private set

    fun update(s: XposedService) {
        service = s
    }

    fun clear(s: XposedService) {
        if (service === s) service = null
    }
}
