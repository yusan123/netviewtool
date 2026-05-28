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

import com.netviewtool.app.data.model.AppNetworkUsage
import com.netviewtool.app.data.model.NetworkType
import kotlinx.coroutines.flow.Flow

/**
 * 网络数据仓库接口
 * 定义网络监控功能的数据访问抽象
 */
interface NetworkRepository {

    /**
     * 获取应用网络使用信息的数据流
     * Flow 会持续 emit 应用的网络使用数据
     *
     * @return 包含应用网络使用信息的 Flow
     */
    fun getAppNetworkUsageFlow(): Flow<List<AppNetworkUsage>>

    /**
     * 获取当前网络类型的数据流
     * 当网络类型发生变化时会自动 emit 新值
     *
     * @return 包含当前网络类型的 Flow
     */
    fun getNetworkTypeFlow(): Flow<NetworkType>

    /**
     * 获取当前网络类型（同步）
     *
     * @return 当前网络类型
     */
    fun getNetworkType(): NetworkType

    /**
     * 开始网络监控
     * 启动定期采集网络数据的任务
     */
    fun startMonitoring()

    /**
     * 停止网络监控
     * 停止定期采集网络数据的任务
     */
    fun stopMonitoring()
}
