/*
 * NetViewTool - Android Network Monitor
 * Copyright (C) 2024
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.netviewtool.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.netviewtool.app.data.local.SettingsDataStore
import com.netviewtool.app.service.NetViewService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * 启动完成广播接收器
 * 监听设备启动完成事件，在设备启动时自动启动网络监控服务
 *
 * 功能特性：
 * - 监听 BOOT_COMPLETED 广播
 * - 检查用户设置是否启用了开机自启动
 * - 自动启动网络监控前台服务
 *
 * @property scope 协程作用域
 * @property settingsDataStore 设置数据存储
 */
class BootReceiver : BroadcastReceiver() {

    companion object {
        /** 启动完成 Action */
        const val ACTION_BOOT_COMPLETED = Intent.ACTION_BOOT_COMPLETED

        /** 快速启动完成 Action（部分设备使用） */
        private const val ACTION_QUICKBOOT_POWER_ON = "android.intent.action.QUICKBOOT_POWERON"
    }

    /** 协程作用域 */
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    /** 设置数据存储 */
    private lateinit var settingsDataStore: SettingsDataStore

    /**
     * 广播接收回调
     * 当设备启动完成时自动启动网络监控服务
     *
     * @param context 应用程序上下文
     * @param intent 广播意图
     */
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action

        // 检查是否为启动完成广播
        if (action == ACTION_BOOT_COMPLETED || action == ACTION_QUICKBOOT_POWER_ON) {
            // 启动网络监控服务
            startNetworkMonitorService(context)
        }
    }

    /**
     * 启动网络监控服务
     * 检查用户设置并决定是否启动服务
     *
     * @param context 应用程序上下文
     */
    private fun startNetworkMonitorService(context: Context) {
        // 初始化 settingsDataStore
        settingsDataStore = SettingsDataStore.getInstance(context)
        
        scope.launch {
            try {
                // 检查用户设置是否启用了开机自启动
                val autoStartEnabled = settingsDataStore.getAutoStartEnabled().first()

                if (autoStartEnabled) {
                    // 启动网络监控前台服务
                    NetViewService.startService(context)
                }
            } catch (e: Exception) {
                // 发生异常时仍然尝试启动服务，确保服务能够运行
                e.printStackTrace()
                try {
                    NetViewService.startService(context)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }
}
