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

package com.netviewtool.app.domain.usecase

import com.netviewtool.app.data.repository.NetworkRepository
import javax.inject.Inject

/**
 * 网络监控用例异常
 * 用于处理网络监控过程中的错误情况
 *
 * @property message 异常信息
 */
sealed class NetworkMonitorException(message: String) : Exception(message) {
    /** 监控已启动异常 */
    data class MonitoringAlreadyStartedException(
        override val message: String = "网络监控已经在运行中"
    ) : NetworkMonitorException(message)

    /** 监控未启动异常 */
    data class MonitoringNotStartedException(
        override val message: String = "网络监控未启动"
    ) : NetworkMonitorException(message)

    /** 监控启动失败异常 */
    data class MonitoringStartFailedException(
        override val message: String = "网络监控启动失败"
    ) : NetworkMonitorException(message)

    /** 监控停止失败异常 */
    data class MonitoringStopFailedException(
        override val message: String = "网络监控停止失败"
    ) : NetworkMonitorException(message)
}

/**
 * 网络监控用例
 * 负责控制网络监控的开始和停止操作
 *
 * @property networkRepository 网络数据仓库接口
 */
class MonitorNetworkUseCase @Inject constructor(
    private val networkRepository: NetworkRepository
) {
    private var isMonitoring = false

    /**
     * 开始网络监控
     * 启动定期采集网络数据的任务
     *
     * @throws NetworkMonitorException.MonitoringAlreadyStartedException 如果监控已经在运行
     * @throws NetworkMonitorException.MonitoringStartFailedException 如果启动失败
     */
    fun startMonitoring() {
        if (isMonitoring) {
            throw NetworkMonitorException.MonitoringAlreadyStartedException()
        }

        try {
            networkRepository.startMonitoring()
            isMonitoring = true
        } catch (e: Exception) {
            throw NetworkMonitorException.MonitoringStartFailedException(
                "启动网络监控失败: ${e.message}"
            )
        }
    }

    /**
     * 停止网络监控
     * 停止定期采集网络数据的任务
     *
     * @throws NetworkMonitorException.MonitoringNotStartedException 如果监控未启动
     * @throws NetworkMonitorException.MonitoringStopFailedException 如果停止失败
     */
    fun stopMonitoring() {
        if (!isMonitoring) {
            throw NetworkMonitorException.MonitoringNotStartedException()
        }

        try {
            networkRepository.stopMonitoring()
            isMonitoring = false
        } catch (e: Exception) {
            throw NetworkMonitorException.MonitoringStopFailedException(
                "停止网络监控失败: ${e.message}"
            )
        }
    }

    /**
     * 检查监控是否正在运行
     *
     * @return true 如果监控正在运行，否则 false
     */
    fun isMonitoring(): Boolean = isMonitoring
}
