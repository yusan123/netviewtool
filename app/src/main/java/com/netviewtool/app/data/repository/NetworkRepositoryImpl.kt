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

package com.netviewtool.app.data.repository

import android.content.Context
import com.netviewtool.app.data.collector.NetworkStatsCollector
import com.netviewtool.app.data.model.AppNetworkUsage
import com.netviewtool.app.data.model.NetworkType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * 网络数据仓库实现类
 * 负责管理和提供网络监控数据的统一访问接口
 */
class NetworkRepositoryImpl(
    private val context: Context
) : NetworkRepository {

    // 网络数据采集器实例
    private val networkStatsCollector = NetworkStatsCollector(context)

    // 应用网络使用信息的 StateFlow
    private val _appNetworkUsageFlow = MutableStateFlow<List<AppNetworkUsage>>(emptyList())
    override fun getAppNetworkUsageFlow(): Flow<List<AppNetworkUsage>> = _appNetworkUsageFlow.asStateFlow()

    // 网络类型保持兼容，但简化实现
    private val _networkTypeFlow = MutableStateFlow(NetworkType.NONE)
    override fun getNetworkTypeFlow(): Flow<NetworkType> = _networkTypeFlow.asStateFlow()

    // 获取当前网络类型（简化版本）
    override fun getNetworkType(): NetworkType = NetworkType.NONE

    // 协程作用域，用于管理协程任务
    private val coroutineScope = CoroutineScope(Dispatchers.Default)

    // 监控任务Job，用于取消监控
    private var monitoringJob: Job? = null

    // 监控更新间隔（毫秒）
    private val updateIntervalMs = 1000L

    /**
     * 开始网络监控
     */
    override fun startMonitoring() {
        if (monitoringJob?.isActive == true) {
            return
        }

        monitoringJob = coroutineScope.launch {
            while (isActive) {
                try {
                    val appNetworkUsageList = networkStatsCollector.getAllAppsNetworkUsage()
                    _appNetworkUsageFlow.value = appNetworkUsageList
                } catch (e: Exception) {
                    e.printStackTrace()
                }

                delay(updateIntervalMs)
            }
        }
    }

    /**
     * 停止网络监控
     */
    override fun stopMonitoring() {
        monitoringJob?.cancel()
        monitoringJob = null
    }

    /**
     * 清除速度缓存
     */
    fun clearSpeedCache() {
        networkStatsCollector.clearCache()
    }

    /**
     * 检查监控是否正在运行
     */
    fun isMonitoring(): Boolean {
        return monitoringJob?.isActive == true
    }
}