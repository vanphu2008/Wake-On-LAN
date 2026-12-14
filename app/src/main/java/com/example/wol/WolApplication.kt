package com.example.wol

import android.app.Application
import android.content.Context
import com.example.wol.data.local.WolDatabase
import com.example.wol.data.repository.DeviceRepository
import com.example.wol.network.PingChecker
import com.example.wol.network.WolSender

/**
 * Container quản lý dependency dùng chung cho cả App chính và Glance Widget.
 */
class AppContainer(context: Context) {
    private val database: WolDatabase by lazy {
        WolDatabase.getInstance(context)
    }

    private val wolSender: WolSender by lazy {
        WolSender()
    }

    private val pingChecker: PingChecker by lazy {
        PingChecker()
    }

    val repository: DeviceRepository by lazy {
        DeviceRepository(
            deviceDao = database.deviceDao(),
            wolSender = wolSender,
            pingChecker = pingChecker
        )
    }
}

class WolApplication : Application() {
    val container: AppContainer by lazy {
        AppContainer(this)
    }
}
