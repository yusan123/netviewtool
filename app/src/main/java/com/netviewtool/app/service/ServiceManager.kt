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

package com.netviewtool.app.service

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 服务状态枚举
 * 表示网络监控服务的运行状态
 */
enum class ServiceStatus {
    /** 服务已停止 */
    STOPPED,
    /** 服务正在运行 */
    RUNNING,
    /** 服务正在启动 */
    STARTING,
    /** 服务正在停止 */
    STOPPING
}

/**
 * 网络监控服务管理器
 * 统一管理网络监控服务的启动、停止和状态查询
 * 使用单例模式，提供全局的服务控制接口
 *
 * 功能特性：
 * - 提供启动服务方法
 * - 提供停止服务方法
 * - 提供检查服务状态方法
 * - 维护服务状态的状态流
 *
 * @property context 应用程序上下文
 * @property _serviceStatus 服务状态流
 * @property serviceStatus 服务状态公开流
 */
@Singleton
class ServiceManager @Inject constructor(
    @ApplicationContext private val context: Context
) {

    /** 服务状态流 */
    private val _serviceStatus = MutableStateFlow(ServiceStatus.STOPPED)
    val serviceStatus: StateFlow<ServiceStatus> = _serviceStatus.asStateFlow()

    /**
     * 启动网络监控服务
     * 以前台服务方式启动网络监控
     *
     * @throws IllegalStateException 如果服务已经在运行
     */
    fun startService() {
        if (_serviceStatus.value == ServiceStatus.RUNNING) {
            throw IllegalStateException("网络监控服务已经在运行")
        }

        try {
            _serviceStatus.value = ServiceStatus.STARTING
            NetViewService.startService(context)
        } catch (e: Exception) {
            _serviceStatus.value = ServiceStatus.STOPPED
            throw e
        }
    }

    /**
     * 停止网络监控服务
     * 停止前台服务
     *
     * @throws IllegalStateException 如果服务未运行
     */
    fun stopService() {
        if (_serviceStatus.value == ServiceStatus.STOPPED) {
            throw IllegalStateException("网络监控服务未运行")
        }

        try {
            _serviceStatus.value = ServiceStatus.STOPPING
            NetViewService.stopService(context)
        } catch (e: Exception) {
            _serviceStatus.value = ServiceStatus.RUNNING
            throw e
        }
    }

    /**
     * 检查服务是否正在运行
     *
     * @return true 如果服务正在运行
     */
    fun isServiceRunning(): Boolean {
        return NetViewService.isServiceRunning(context)
    }

    /**
     * 获取当前服务状态
     *
     * @return 当前服务状态
     */
    fun getServiceStatus(): ServiceStatus {
        return _serviceStatus.value
    }

    /**
     * 更新服务状态
     * 当服务状态发生变化时调用此方法更新内部状态
     *
     * @param status 新的服务状态
     */
    fun updateServiceStatus(status: ServiceStatus) {
        _serviceStatus.value = status
    }

    /**
     * 重置服务状态
     * 当确认服务已停止时调用此方法重置状态
     */
    fun resetServiceStatus() {
        _serviceStatus.value = ServiceStatus.STOPPED
    }
}
