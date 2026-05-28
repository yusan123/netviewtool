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

package com.netviewtool.app.data.collector

import android.content.Context
import android.content.pm.PackageManager
import android.net.TrafficStats
import com.netviewtool.app.data.model.AppNetworkUsage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 网络数据采集器
 * 负责从系统API收集网络流量统计数据
 * 使用 TrafficStats API 获取应用的网络流量
 *
 * @property context 应用程序上下文
 */
class NetworkStatsCollector(private val context: Context) {

    // 缓存上次的字节数和时间戳，用于计算速度
    // 结构: uid -> Pair(Pair(下载字节, 上传字节), 时间戳)
    private val speedCache = HashMap<Int, Pair<Pair<Long, Long>, Long>>()

    // 包管理器的缓存
    private val packageManager: PackageManager = context.packageManager

    // 最后一次采集的总字节数，用于计算总网速
    private var lastTotalRxBytes = 0L
    private var lastTotalTxBytes = 0L
    private var lastTotalTime = 0L

    /**
     * 根据包名获取用户ID
     */
    fun getUidForPackageName(packageName: String): Int {
        return try {
            val applicationInfo = packageManager.getApplicationInfo(packageName, 0)
            applicationInfo.uid
        } catch (e: PackageManager.NameNotFoundException) {
            -1
        }
    }

    /**
     * 获取指定应用的网络使用信息
     */
    fun getAppNetworkUsage(packageName: String): AppNetworkUsage {
        val uid = getUidForPackageName(packageName)
        if (uid == -1) {
            return AppNetworkUsage(
                packageName = packageName,
                appName = "Unknown",
                downloadSpeed = 0L,
                uploadSpeed = 0L,
                uid = -1,
                icon = null
            )
        }

        val appName = try {
            val appInfo = packageManager.getApplicationInfo(packageName, 0)
            packageManager.getApplicationLabel(appInfo).toString()
        } catch (e: PackageManager.NameNotFoundException) {
            packageName
        }

        val icon = try {
            packageManager.getApplicationIcon(packageName)
        } catch (e: PackageManager.NameNotFoundException) {
            null
        }

        // 获取当前的网络字节数
        val (downloadBytes, uploadBytes) = getNetworkBytesForUid(uid)

        // 计算速度
        val (downloadSpeed, uploadSpeed) = calculateSpeed(uid, downloadBytes, uploadBytes)

        return AppNetworkUsage(
            packageName = packageName,
            appName = appName,
            downloadSpeed = downloadSpeed,
            uploadSpeed = uploadSpeed,
            uid = uid,
            icon = icon
        )
    }

    /**
     * 获取所有已安装应用的网络使用信息列表
     */
    suspend fun getAllAppsNetworkUsage(): List<AppNetworkUsage> = withContext(Dispatchers.IO) {
        val installedPackages = packageManager.getInstalledApplications(PackageManager.GET_META_DATA)
        
        installedPackages
            .map { appInfo ->
                getAppNetworkUsage(appInfo.packageName)
            }
            .filter { it.uid != -1 && it.appName != "Unknown" }
            .sortedByDescending { it.downloadSpeed + it.uploadSpeed }
    }

    /**
     * 获取指定UID的网络字节数
     * 使用 TrafficStats API 获取应用的网络流量
     */
    private fun getNetworkBytesForUid(uid: Int): Pair<Long, Long> {
        return try {
            val rxBytes = TrafficStats.getUidRxBytes(uid)
            val txBytes = TrafficStats.getUidTxBytes(uid)

            // 检查是否为 UNSUPPORTED 或无效值
            if (rxBytes == TrafficStats.UNSUPPORTED.toLong() ||
                txBytes == TrafficStats.UNSUPPORTED.toLong() ||
                rxBytes < 0 || txBytes < 0) {
                Pair(0L, 0L)
            } else {
                Pair(rxBytes, txBytes)
            }
        } catch (e: Exception) {
            Pair(0L, 0L)
        }
    }

    /**
     * 计算网络速度
     * 使用当前字节数减去上次记录的字节数，再除以时间间隔
     */
    private fun calculateSpeed(uid: Int, downloadBytes: Long, uploadBytes: Long): Pair<Long, Long> {
        val currentTime = System.currentTimeMillis()
        val cached = speedCache[uid]

        return if (cached != null) {
            val (lastBytes, lastTime) = cached
            val timeDiff = currentTime - lastTime

            // 时间间隔太短或无变化时返回0
            if (timeDiff < 100 || downloadBytes < lastBytes.first || uploadBytes < lastBytes.second) {
                Pair(0L, 0L)
            } else {
                val downloadSpeed = ((downloadBytes - lastBytes.first) * 1000 / timeDiff).coerceAtLeast(0L)
                val uploadSpeed = ((uploadBytes - lastBytes.second) * 1000 / timeDiff).coerceAtLeast(0L)
                Pair(downloadSpeed, uploadSpeed)
            }
        } else {
            // 首次记录，返回0速度
            Pair(0L, 0L)
        }.also {
            // 更新缓存
            speedCache[uid] = Pair(Pair(downloadBytes, uploadBytes), currentTime)
        }
    }

    /**
     * 清除速度缓存
     */
    fun clearCache() {
        speedCache.clear()
    }
}