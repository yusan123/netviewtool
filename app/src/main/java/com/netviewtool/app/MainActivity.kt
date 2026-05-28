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

package com.netviewtool.app

import android.Manifest
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.netviewtool.app.presentation.ui.screens.MainScreen
import com.netviewtool.app.presentation.ui.screens.SettingsScreen
import com.netviewtool.app.service.FloatWindowService
import com.netviewtool.app.service.NetViewService
import com.netviewtool.app.ui.theme.NetViewToolTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * 主活动
 * 应用的主入口点，包含导航、浮窗服务控制和网络监控服务控制功能
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    /** 权限请求启动器 */
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        // 权限请求结果回调
        val allGranted = permissions.values.all { it }
        if (allGranted) {
            // 所有权限都已授予，可以启动服务
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 检查并请求必要的权限
        checkAndRequestPermissions()

        // 检查服务状态
        checkServiceStatus()

        setContent {
            NetViewToolTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainNavigation(
                        onStartFloatWindow = { startFloatWindowService() },
                        onStopFloatWindow = { stopFloatWindowService() },
                        onStartNetworkMonitor = { startNetworkMonitorService() },
                        onStopNetworkMonitor = { stopNetworkMonitorService() }
                    )
                }
            }
        }
    }

    /**
     * 检查并请求必要的权限
     */
    private fun checkAndRequestPermissions() {
        val permissions = mutableListOf<String>()

        // 添加通知权限（Android 13+）
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                permissions.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        // 如果有待请求的权限，则发起请求
        if (permissions.isNotEmpty()) {
            permissionLauncher.launch(permissions.toTypedArray())
        }

        // 检查 PACKAGE_USAGE_STATS 权限（需要用户在设置中手动授予）
        checkPackageUsageStatsPermission()
    }

    /**
     * 检查 PACKAGE_USAGE_STATS 权限
     * 如果没有权限，引导用户到设置页面
     */
    private fun checkPackageUsageStatsPermission() {
        val appOpsManager = getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOpsManager.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            android.os.Process.myUid(),
            packageName
        )

        if (mode != AppOpsManager.MODE_ALLOWED) {
            // 没有权限，引导用户到设置页面
            val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
        }
    }

    /**
     * 检查是否有 PACKAGE_USAGE_STATS 权限
     */
    fun hasPackageUsageStatsPermission(): Boolean {
        val appOpsManager = getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOpsManager.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            android.os.Process.myUid(),
            packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    /**
     * 检查服务状态
     * 根据服务运行状态更新 UI
     */
    private fun checkServiceStatus() {
        // 检查网络监控服务是否正在运行
        if (NetViewService.isServiceRunning(this)) {
            // 服务正在运行
        }
    }

    /**
     * 启动浮窗服务
     */
    private fun startFloatWindowService() {
        FloatWindowService.startService(this)
    }

    /**
     * 停止浮窗服务
     */
    private fun stopFloatWindowService() {
        FloatWindowService.stopService(this)
    }

    /**
     * 启动网络监控服务
     */
    private fun startNetworkMonitorService() {
        NetViewService.startService(this)
    }

    /**
     * 停止网络监控服务
     */
    private fun stopNetworkMonitorService() {
        NetViewService.stopService(this)
    }

    /**
     * 检查网络监控服务是否正在运行
     *
     * @return true 如果服务正在运行
     */
    fun isNetworkMonitorRunning(): Boolean {
        return NetViewService.isServiceRunning(this)
    }
}

/**
 * 主导航组件
 * 管理应用内的页面导航
 *
 * @param onStartFloatWindow 启动浮窗回调
 * @param onStopFloatWindow 停止浮窗回调
 * @param onStartNetworkMonitor 启动网络监控回调
 * @param onStopNetworkMonitor 停止网络监控回调
 */
@Composable
fun MainNavigation(
    onStartFloatWindow: () -> Unit,
    onStopFloatWindow: () -> Unit,
    onStartNetworkMonitor: () -> Unit,
    onStopNetworkMonitor: () -> Unit
) {
    val navController = rememberNavController()
    var isFloatWindowRunning by remember { mutableStateOf(false) }
    var isNetworkMonitorRunning by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (navController.currentDestination?.route == "settings") {
                        navController.popBackStack()
                    } else {
                        navController.navigate("settings")
                    }
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = stringResource(R.string.settings)
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "main",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("main") {
                MainScreen(
                    onStartFloatWindow = {
                        isFloatWindowRunning = true
                        onStartFloatWindow()
                    },
                    onStopFloatWindow = {
                        isFloatWindowRunning = false
                        onStopFloatWindow()
                    },
                    onStartNetworkMonitor = {
                        isNetworkMonitorRunning = true
                        onStartNetworkMonitor()
                    },
                    onStopNetworkMonitor = {
                        isNetworkMonitorRunning = false
                        onStopNetworkMonitor()
                    },
                    isFloatWindowRunning = isFloatWindowRunning,
                    isNetworkMonitorRunning = isNetworkMonitorRunning
                )
            }

            composable("settings") {
                SettingsScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }
        }
    }
}
