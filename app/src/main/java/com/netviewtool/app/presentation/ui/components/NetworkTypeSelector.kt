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

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.netviewtool.app.data.model.NetworkType

/**
 * 网络类型选择器组件
 * 提供三个选项：全部、移动网络、WLAN
 * 使用分段按钮的苹果风格设计
 *
 * @param selectedType 当前选中的网络类型
 * @param onTypeSelected 选择网络类型时的回调
 * @param modifier 组件修饰符
 */
@Composable
fun NetworkTypeSelector(
    selectedType: NetworkType,
    onTypeSelected: (NetworkType) -> Unit,
    modifier: Modifier = Modifier
) {
    val options = listOf(
        NetworkOption(NetworkType.NONE, "全部"),
        NetworkOption(NetworkType.MOBILE, "移动网络"),
        NetworkOption(NetworkType.WIFI, "WLAN")
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                shape = RoundedCornerShape(12.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEach { option ->
                NetworkTypeChip(
                    option = option,
                    isSelected = selectedType == option.type,
                    onClick = { onTypeSelected(option.type) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/**
 * 网络类型选项数据类
 *
 * @property type 网络类型
 * @property label 显示标签
 */
private data class NetworkOption(
    val type: NetworkType,
    val label: String
)

/**
 * 网络类型选项组件
 * 苹果风格的圆角选择按钮
 *
 * @param option 网络类型选项
 * @param isSelected 是否选中
 * @param onClick 点击回调
 * @param modifier 组件修饰符
 */
@Composable
private fun NetworkTypeChip(
    option: NetworkOption,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backgroundColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        animationSpec = tween(durationMillis = 200),
        label = "backgroundColor"
    )

    val textColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(durationMillis = 200),
        label = "textColor"
    )

    Box(
        modifier = modifier
            .padding(2.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(backgroundColor)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = option.label,
            style = MaterialTheme.typography.bodyMedium,
            color = textColor
        )
    }
}
