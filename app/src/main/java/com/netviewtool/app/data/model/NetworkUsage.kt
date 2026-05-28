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

package com.netviewtool.app.data.model

import android.graphics.drawable.Drawable

/**
 * 应用网络使用信息数据模型
 * 用于存储单个应用的实时网络流量数据
 *
 * @property packageName 应用的包名
 * @property appName 应用名称
 * @property downloadSpeed 当前下载速度（字节/秒）
 * @property uploadSpeed 当前上传速度（字节/秒）
 * @property uid 用户的唯一标识符
 * @property icon 应用图标
 */
data class AppNetworkUsage(
    val packageName: String,
    val appName: String,
    val downloadSpeed: Long,
    val uploadSpeed: Long,
    val uid: Int,
    val icon: Drawable?
)

/**
 * 网络类型枚举
 * 表示设备当前的网络连接状态
 */
enum class NetworkType {
    /** 移动网络连接（如4G/5G） */
    MOBILE,
    /** WLAN（WiFi）连接 */
    WIFI,
    /** 无网络连接 */
    NONE
}

/**
 * 实时网络速度数据模型
 * 用于存储某一时点的网络流量速率
 *
 * @property downloadBytesPerSec 下载速度（字节/秒）
 * @property uploadBytesPerSec 上传速度（字节/秒）
 * @property timestamp 时间戳（毫秒）
 */
data class NetworkSpeed(
    val downloadBytesPerSec: Long,
    val uploadBytesPerSec: Long,
    val timestamp: Long
)
