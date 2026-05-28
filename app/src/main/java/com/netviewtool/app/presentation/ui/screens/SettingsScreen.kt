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

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.netviewtool.app.R
import com.netviewtool.app.presentation.viewmodel.SettingsViewModel

/**
 * 设置页面
 * 提供浮窗透明度和背景颜色的设置界面
 * 采用苹果风格设计，简洁现代
 *
 * @param viewModel 设置视图模型
 * @param onNavigateBack 返回导航回调
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit = {}
) {
    val transparency by viewModel.transparency.collectAsState()
    val backgroundColor by viewModel.backgroundColor.collectAsState()
    val presetColors by viewModel.presetColors.collectAsState()
    val isSaved by viewModel.isSaved.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.settings),
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // 页面标题
            Text(
                text = stringResource(R.string.float_window_settings),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(bottom = 24.dp)
            )

            // 透明度设置卡片
            TransparencyCard(
                transparency = transparency,
                onTransparencyChange = { viewModel.setTransparency(it) },
                viewModel = viewModel
            )

            Spacer(modifier = Modifier.height(20.dp))

            // 颜色设置卡片
            ColorSettingsCard(
                selectedColor = backgroundColor,
                presetColors = presetColors,
                onColorSelected = { viewModel.setBackgroundColor(it) }
            )

            Spacer(modifier = Modifier.height(20.dp))

            // 预览卡片
            PreviewCard(
                transparency = transparency,
                backgroundColor = backgroundColor
            )

            Spacer(modifier = Modifier.height(20.dp))

            // 保存按钮
            SaveButton(
                isSaved = isSaved,
                onClick = { viewModel.saveSettings() }
            )

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

/**
 * 透明度设置卡片
 * 包含滑块控制和百分比显示
 *
 * @param transparency 当前透明度值
 * @param onTransparencyChange 透明度改变回调
 * @param viewModel 视图模型
 */
@Composable
private fun TransparencyCard(
    transparency: Float,
    onTransparencyChange: (Float) -> Unit,
    viewModel: SettingsViewModel
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            // 标题和数值
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.transparency),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = "${viewModel.getTransparencyPercentage()}%",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 透明度滑块
            Slider(
                value = transparency,
                onValueChange = onTransparencyChange,
                valueRange = SettingsViewModel.MIN_TRANSPARENCY..SettingsViewModel.MAX_TRANSPARENCY,
                modifier = Modifier.fillMaxWidth(),
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )

            // 滑块范围标签
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "10%",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "100%",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * 颜色设置卡片
 * 显示预设颜色选择器
 *
 * @param selectedColor 当前选中的颜色
 * @param presetColors 预设颜色列表
 * @param onColorSelected 颜色选择回调
 */
@Composable
private fun ColorSettingsCard(
    selectedColor: Color,
    presetColors: List<Color>,
    onColorSelected: (Color) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(
                text = stringResource(R.string.background_color),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.preset_colors),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            // 颜色选择器网格
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                presetColors.forEach { color ->
                    ColorItem(
                        color = color,
                        isSelected = selectedColor == color,
                        onClick = { onColorSelected(color) }
                    )
                }
            }
        }
    }
}

/**
 * 颜色项
 * 单个颜色选择按钮
 *
 * @param color 颜色值
 * @param isSelected 是否选中
 * @param onClick 点击回调
 */
@Composable
private fun ColorItem(
    color: Color,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
        label = "borderColor"
    )

    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.1f else 1f,
        label = "scale"
    )

    Box(
        modifier = Modifier
            .size((40 * scale).dp)
            .shadow(if (isSelected) 4.dp else 2.dp, CircleShape)
            .clip(CircleShape)
            .background(color)
            .border(3.dp, borderColor, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (isSelected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = stringResource(R.string.selected),
                tint = if (color == Color.White || color == Color(0xFF2196F3)) Color.Black else Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * 预览卡片
 * 实时预览浮窗效果
 *
 * @param transparency 透明度
 * @param backgroundColor 背景颜色
 */
@Composable
private fun PreviewCard(
    transparency: Float,
    backgroundColor: Color
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(
                text = stringResource(R.string.preview),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 预览容器
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.surfaceVariant,
                                MaterialTheme.colorScheme.background
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                // 浮窗预览
                FloatWindowPreview(
                    transparency = transparency,
                    backgroundColor = backgroundColor
                )
            }
        }
    }
}

/**
 * 浮窗预览组件
 * 显示模拟的浮窗效果
 *
 * @param transparency 透明度
 * @param backgroundColor 背景颜色
 */
@Composable
private fun FloatWindowPreview(
    transparency: Float,
    backgroundColor: Color
) {
    val previewAlpha by animateFloatAsState(
        targetValue = 1 - transparency,
        label = "previewAlpha"
    )

    val actualColor = if (backgroundColor == Color.Transparent) {
        backgroundColor.copy(alpha = previewAlpha)
    } else {
        backgroundColor.copy(alpha = previewAlpha)
    }

    Column(
        modifier = Modifier
            .width(140.dp)
            .shadow(8.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(actualColor)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 网络类型图标
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.3f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "📶",
                fontSize = 16.sp
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 网络类型文字
        Text(
            text = "WLAN",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White,
            fontWeight = FontWeight.Medium
        )

        Spacer(modifier = Modifier.height(12.dp))

        // 示例应用数据
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PreviewDataItem(appName = "App1", download = "1.2MB/s", upload = "0.5MB/s")
            PreviewDataItem(appName = "App2", download = "0.8MB/s", upload = "0.2MB/s")
            PreviewDataItem(appName = "App3", download = "0.5MB/s", upload = "0.1MB/s")
        }
    }
}

/**
 * 预览数据项
 * 显示示例的应用网络数据
 *
 * @param appName 应用名称
 * @param download 下载速度
 * @param upload 上传速度
 */
@Composable
private fun PreviewDataItem(
    appName: String,
    download: String,
    upload: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = appName,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.8f),
            fontSize = 10.sp,
            modifier = Modifier.weight(1f)
        )

        Text(
            text = "↓$download",
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFF4CAF50),
            fontSize = 10.sp
        )

        Spacer(modifier = Modifier.width(4.dp))

        Text(
            text = "↑$upload",
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFFF44336),
            fontSize = 10.sp
        )
    }
}

/**
 * 保存按钮
 * 保存设置到 DataStore
 *
 * @param isSaved 是否已保存（显示成功提示）
 * @param onClick 点击回调
 */
@Composable
private fun SaveButton(
    isSaved: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isSaved) Color(0xFF4CAF50) else MaterialTheme.colorScheme.primary
        )
    ) {
        Text(
            text = if (isSaved) stringResource(R.string.settings_saved) else stringResource(R.string.save_settings),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}
