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

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.netviewtool.app.MainActivity
import com.netviewtool.app.R
import com.netviewtool.app.data.collector.NetworkStatsCollector
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * 网络监控前台服务
 * 作为前台服务持续监控网络流量数据
 */
class NetViewService : Service() {

    companion object {
        const val NOTIFICATION_ID = 1001
        const val CHANNEL_ID = "network_monitor_channel"
        const val ACTION_START = "com.netviewtool.app.action.START_MONITORING"
        const val ACTION_STOP = "com.netviewtool.app.action.STOP_MONITORING"
        const val ACTION_NETWORK_DATA = "com.netviewtool.app.action.NETWORK_DATA"
        const val EXTRA_APP_NETWORK_USAGE = "app_network_usage"

        fun startService(context: Context) {
            val intent = Intent(context, NetViewService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopService(context: Context) {
            val intent = Intent(context, NetViewService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }

        fun isServiceRunning(context: Context): Boolean {
            val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
            @Suppress("DEPRECATION")
            val runningServices = activityManager.getRunningServices(Integer.MAX_VALUE)
            return runningServices.any { it.service.className == NetViewService::class.java.name }
        }
    }

    private lateinit var collector: NetworkStatsCollector
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var isRunning = false
    private var monitoringJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        collector = NetworkStatsCollector(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                startForeground(NOTIFICATION_ID, createNotification())
                startMonitoring()
            }
            ACTION_STOP -> {
                stopMonitoring()
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        stopMonitoring()
        scope.cancel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "网络监控服务",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "持续监控应用网络使用情况"
                setShowBadge(false)
            }
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("NetViewTool")
            .setContentText("网络监控服务运行中")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun startMonitoring() {
        if (isRunning) return

        isRunning = true
        monitoringJob = scope.launch {
            while (isActive && isRunning) {
                try {
                    collectNetworkData()
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                delay(1000L)
            }
        }
    }

    private fun stopMonitoring() {
        isRunning = false
        monitoringJob?.cancel()
        monitoringJob = null
        collector.clearCache()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private suspend fun collectNetworkData() {
        try {
            val usageList = collector.getAllAppsNetworkUsage()
            
            val intent = Intent(ACTION_NETWORK_DATA).apply {
                putExtra(EXTRA_APP_NETWORK_USAGE, ArrayList(usageList))
                setPackage(packageName)
            }
            sendBroadcast(intent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}