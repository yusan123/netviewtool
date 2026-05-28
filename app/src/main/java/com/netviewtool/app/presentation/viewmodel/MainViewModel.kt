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

package com.netviewtool.app.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.netviewtool.app.data.model.AppNetworkUsage
import com.netviewtool.app.data.model.NetworkType
import com.netviewtool.app.data.repository.NetworkRepository
import com.netviewtool.app.domain.usecase.GetAppNetworkUsageUseCase
import com.netviewtool.app.domain.usecase.MonitorNetworkUseCase
import com.netviewtool.app.service.ServiceManager
import com.netviewtool.app.service.ServiceStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 主页面视图模型
 * 负责管理主页面的 UI 状态和业务逻辑，包括网络监控服务的控制
 *
 * @property getAppNetworkUsageUseCase 获取应用网络使用情况的用例
 * @property networkRepository 网络数据仓库
 * @property monitorNetworkUseCase 网络监控用例
 * @property serviceManager 服务管理器
 */
@HiltViewModel
class MainViewModel @Inject constructor(
    private val getAppNetworkUsageUseCase: GetAppNetworkUsageUseCase,
    private val networkRepository: NetworkRepository,
    private val monitorNetworkUseCase: MonitorNetworkUseCase,
    private val serviceManager: ServiceManager
) : ViewModel() {

    /** 应用网络使用情况数据流 */
    private val _appNetworkUsage = MutableStateFlow<List<AppNetworkUsage>>(emptyList())
    val appNetworkUsage: StateFlow<List<AppNetworkUsage>> = _appNetworkUsage.asStateFlow()

    /** 当前网络类型数据流 */
    private val _networkType = MutableStateFlow(NetworkType.NONE)
    val networkType: StateFlow<NetworkType> = _networkType.asStateFlow()

    /** 选中的网络类型过滤器 */
    private val _selectedNetworkType = MutableStateFlow<NetworkType?>(null)
    val selectedNetworkType: StateFlow<NetworkType?> = _selectedNetworkType.asStateFlow()

    /** 加载状态 */
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    /** 错误消息 */
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    /** 网络监控服务状态 */
    private val _serviceStatus = MutableStateFlow(ServiceStatus.STOPPED)
    val serviceStatus: StateFlow<ServiceStatus> = _serviceStatus.asStateFlow()

    init {
        initializeDataCollection()
        startMonitoring()
    }

    /**
     * 初始化数据收集
     * 开始收集应用网络使用情况和网络类型的数据流
     */
    private fun initializeDataCollection() {
        getAppNetworkUsageUseCase.getAppNetworkUsageFlow()
            .onEach { usageList ->
                _appNetworkUsage.value = filterByNetworkType(usageList)
                _isLoading.value = false
            }
            .catch { exception ->
                _errorMessage.value = "获取网络数据失败: ${exception.message}"
                _isLoading.value = false
            }
            .launchIn(viewModelScope)

        networkRepository.getNetworkTypeFlow()
            .onEach { type ->
                _networkType.value = type
            }
            .catch { exception ->
                _errorMessage.value = "获取网络类型失败: ${exception.message}"
            }
            .launchIn(viewModelScope)

        // 监听服务状态变化
        serviceManager.serviceStatus
            .onEach { status ->
                _serviceStatus.value = status
            }
            .launchIn(viewModelScope)
    }

    /**
     * 根据选中的网络类型过滤应用列表
     *
     * @param appList 完整的应用列表
     * @return 过滤后的应用列表
     */
    private fun filterByNetworkType(appList: List<AppNetworkUsage>): List<AppNetworkUsage> {
        return when (_selectedNetworkType.value) {
            NetworkType.NONE, null -> appList
            NetworkType.WIFI -> appList.filter { it.packageName.contains("wifi", ignoreCase = true) }
            NetworkType.MOBILE -> appList.filter { !it.packageName.contains("wifi", ignoreCase = true) }
        }
    }

    /**
     * 刷新数据
     * 手动触发数据刷新
     */
    fun refreshData() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
        }
    }

    /**
     * 设置网络类型过滤器
     *
     * @param type 要过滤的网络类型
     */
    fun setNetworkFilter(type: NetworkType) {
        _selectedNetworkType.value = type
        refreshData()
    }

    /**
     * 开始网络监控
     */
    private fun startMonitoring() {
        try {
            monitorNetworkUseCase.startMonitoring()
        } catch (e: Exception) {
            _errorMessage.value = "启动监控失败: ${e.message}"
        }
    }

    /**
     * 停止网络监控
     */
    fun stopMonitoring() {
        try {
            monitorNetworkUseCase.stopMonitoring()
        } catch (e: Exception) {
            _errorMessage.value = "停止监控失败: ${e.message}"
        }
    }

    /**
     * 启动网络监控服务
     * 使用服务管理器启动前台服务
     */
    fun startNetworkMonitorService() {
        viewModelScope.launch {
            try {
                serviceManager.startService()
            } catch (e: Exception) {
                _errorMessage.value = "启动服务失败: ${e.message}"
            }
        }
    }

    /**
     * 停止网络监控服务
     * 使用服务管理器停止前台服务
     */
    fun stopNetworkMonitorService() {
        viewModelScope.launch {
            try {
                serviceManager.stopService()
            } catch (e: Exception) {
                _errorMessage.value = "停止服务失败: ${e.message}"
            }
        }
    }

    /**
     * 检查服务是否正在运行
     *
     * @return true 如果服务正在运行
     */
    fun isServiceRunning(): Boolean {
        return serviceManager.isServiceRunning()
    }

    /**
     * 清除错误消息
     */
    fun clearError() {
        _errorMessage.value = null
    }

    override fun onCleared() {
        super.onCleared()
        stopMonitoring()
    }
}
