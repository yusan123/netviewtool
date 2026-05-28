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

package com.netviewtool.app.presentation.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.netviewtool.app.R
import com.netviewtool.app.data.model.NetworkType
import com.netviewtool.app.presentation.ui.components.AppNetworkItem
import com.netviewtool.app.presentation.ui.components.NetworkTypeSelector
import com.netviewtool.app.presentation.viewmodel.MainViewModel

/**
 * 主页面
 * 应用的主界面，用于显示应用网络使用情况的列表和服务控制按钮
 *
 * @param viewModel 主页面视图模型
 * @param onStartFloatWindow 启动浮窗回调
 * @param onStopFloatWindow 停止浮窗回调
 * @param onStartNetworkMonitor 启动网络监控回调
 * @param onStopNetworkMonitor 停止网络监控回调
 * @param isFloatWindowRunning 浮窗服务是否正在运行
 * @param isNetworkMonitorRunning 网络监控服务是否正在运行
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: MainViewModel = hiltViewModel(),
    onStartFloatWindow: () -> Unit = {},
    onStopFloatWindow: () -> Unit = {},
    onStartNetworkMonitor: () -> Unit = {},
    onStopNetworkMonitor: () -> Unit = {},
    isFloatWindowRunning: Boolean = false,
    isNetworkMonitorRunning: Boolean = false
) {
    val appNetworkUsage by viewModel.appNetworkUsage.collectAsState()
    val networkType by viewModel.networkType.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(errorMessage) {
        errorMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearError()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.network_monitor),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
        ) {
            NetworkTypeSelector(
                selectedType = viewModel.selectedNetworkType.value ?: NetworkType.NONE,
                onTypeSelected = { type ->
                    viewModel.setNetworkFilter(type)
                }
            )

            Spacer(modifier = Modifier.height(8.dp))

            ServiceControlPanel(
                isFloatWindowRunning = isFloatWindowRunning,
                isNetworkMonitorRunning = isNetworkMonitorRunning,
                onStartFloatWindow = onStartFloatWindow,
                onStopFloatWindow = onStopFloatWindow,
                onStartNetworkMonitor = {
                    viewModel.startNetworkMonitorService()
                    onStartNetworkMonitor()
                },
                onStopNetworkMonitor = {
                    viewModel.stopNetworkMonitorService()
                    onStopNetworkMonitor()
                }
            )

            Spacer(modifier = Modifier.height(8.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                if (isLoading) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                } else if (appNetworkUsage.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.no_network_data),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    AppNetworkList(
                        appList = appNetworkUsage,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

/**
 * 服务控制面板
 * 提供浮窗服务和网络监控服务的启动/停止按钮
 *
 * @param isFloatWindowRunning 浮窗服务是否正在运行
 * @param isNetworkMonitorRunning 网络监控服务是否正在运行
 * @param onStartFloatWindow 启动浮窗回调
 * @param onStopFloatWindow 停止浮窗回调
 * @param onStartNetworkMonitor 启动网络监控回调
 * @param onStopNetworkMonitor 停止网络监控回调
 */
@Composable
private fun ServiceControlPanel(
    isFloatWindowRunning: Boolean,
    isNetworkMonitorRunning: Boolean,
    onStartFloatWindow: () -> Unit,
    onStopFloatWindow: () -> Unit,
    onStartNetworkMonitor: () -> Unit,
    onStopNetworkMonitor: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.float_window_service),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.width(8.dp))

            if (isFloatWindowRunning) {
                Button(
                    onClick = onStopFloatWindow,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(text = stringResource(R.string.stop))
                }
            } else {
                Button(
                    onClick = onStartFloatWindow,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text(text = stringResource(R.string.start))
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.network_monitor_service),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.width(8.dp))

            if (isNetworkMonitorRunning) {
                Button(
                    onClick = onStopNetworkMonitor,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(text = stringResource(R.string.stop))
                }
            } else {
                Button(
                    onClick = onStartNetworkMonitor,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text(text = stringResource(R.string.start))
                }
            }
        }
    }
}

/**
 * 应用网络列表组件
 * 使用 LazyColumn 高效显示应用网络使用情况列表
 *
 * @param appList 应用网络使用列表
 * @param modifier 组件修饰符
 */
@Composable
private fun AppNetworkList(
    appList: List<com.netviewtool.app.data.model.AppNetworkUsage>,
    modifier: Modifier = Modifier
) {
    androidx.compose.foundation.lazy.LazyColumn(
        modifier = modifier,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 8.dp)
    ) {
        items(
            items = appList,
            key = { app -> app.packageName }
        ) { app ->
            AppNetworkItem(appNetworkUsage = app)
        }
    }
}
