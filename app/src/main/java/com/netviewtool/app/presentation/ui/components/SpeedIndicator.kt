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

package com.netviewtool.app.presentation.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.isSystemInDarkTheme
import com.netviewtool.app.ui.theme.Green40
import com.netviewtool.app.ui.theme.Green80
import com.netviewtool.app.ui.theme.Orange40
import com.netviewtool.app.ui.theme.Orange80

/**
 * 速度指示器组件
 * 用于显示网络速度值和单位
 *
 * @param speed 速度值（字节/秒）
 * @param label 标签（下载/上传）
 * @param isDownload 是否为下载速度
 * @param modifier 组件修饰符
 */
@Composable
fun SpeedIndicator(
    speed: Long,
    label: String,
    isDownload: Boolean,
    modifier: Modifier = Modifier
) {
    val (formattedSpeed, unit) = formatSpeed(speed)
    // 根据主题选择合适的颜色：深色模式用浅色，浅色模式用深色
    val isDarkTheme = isSystemInDarkTheme()
    val color = if (isDownload) {
        if (isDarkTheme) Orange40 else Orange80
    } else {
        if (isDarkTheme) Green40 else Green80
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.Start
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start
        ) {
            SpeedIndicatorDot(
                color = color,
                modifier = Modifier.size(8.dp)
            )

            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp)
            )
        }

        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.Start
        ) {
            Text(
                text = formattedSpeed,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp,
                    color = color
                )
            )

            Text(
                text = unit,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 10.sp,
                    color = color.copy(alpha = 0.8f)
                ),
                modifier = Modifier.padding(start = 2.dp, bottom = 1.dp)
            )
        }
    }
}

/**
 * 速度指示器圆点
 *
 * @param color 圆点颜色
 * @param modifier 组件修饰符
 */
@Composable
private fun SpeedIndicatorDot(
    color: Color,
    modifier: Modifier = Modifier
) {
    androidx.compose.foundation.Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(50))
    ) {
        drawCircle(color = color)
    }
}

/**
 * 格式化速度值
 * 自动选择合适的单位（KB/s 或 MB/s）
 *
 * @param speedBytesPerSec 速度（字节/秒）
 * @return 格式化的速度和单位
 */
private fun formatSpeed(speedBytesPerSec: Long): Pair<String, String> {
    return when {
        speedBytesPerSec >= 1024 * 1024 -> {
            val mbSpeed = speedBytesPerSec / (1024.0 * 1024.0)
            Pair(String.format("%.1f", mbSpeed), "MB/s")
        }
        speedBytesPerSec >= 1024 -> {
            val kbSpeed = speedBytesPerSec / 1024.0
            Pair(String.format("%.1f", kbSpeed), "KB/s")
        }
        else -> {
            Pair(speedBytesPerSec.toString(), "B/s")
        }
    }
}
