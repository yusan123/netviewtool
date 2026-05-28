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

import com.netviewtool.app.data.model.AppNetworkUsage
import com.netviewtool.app.data.repository.NetworkRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * 获取应用网络使用情况用例
 * 负责从仓库获取应用网络数据并进行排序处理
 *
 * @property networkRepository 网络数据仓库接口
 */
class GetAppNetworkUsageUseCase @Inject constructor(
    private val networkRepository: NetworkRepository
) {

    /**
     * 获取按总速度降序排列的应用网络使用情况数据流
     * 总速度 = 下载速度 + 上传速度
     *
     * @return 包含应用网络使用信息的 Flow，数据按总速度降序排列
     */
    fun getAppNetworkUsageFlow(): Flow<List<AppNetworkUsage>> {
        return networkRepository.getAppNetworkUsageFlow()
            .map { appList ->
                appList.sortedByDescending { it.downloadSpeed + it.uploadSpeed }
            }
    }
}
