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

import android.app.Application
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.netviewtool.app.data.local.SettingsDataStore
import com.netviewtool.app.service.FloatWindowService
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
 * 设置页面视图模型
 * 负责管理浮窗设置的状态和业务逻辑
 *
 * 功能：
 * - 管理浮窗透明度设置
 * - 管理浮窗背景颜色设置
 * - 提供预设颜色列表
 * - 保存设置到 DataStore
 * - 实时预览设置效果
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    application: Application,
    private val settingsDataStore: SettingsDataStore
) : AndroidViewModel(application) {

    /** 透明度状态流 */
    private val _transparency = MutableStateFlow(0.8f)
    val transparency: StateFlow<Float> = _transparency.asStateFlow()

    /** 背景颜色状态流 */
    private val _backgroundColor = MutableStateFlow(Color(0xFF424242))
    val backgroundColor: StateFlow<Color> = _backgroundColor.asStateFlow()

    /** 预设颜色列表 */
    private val _presetColors = MutableStateFlow<List<Color>>(emptyList())
    val presetColors: StateFlow<List<Color>> = _presetColors.asStateFlow()

    /** 保存状态 */
    private val _isSaved = MutableStateFlow(false)
    val isSaved: StateFlow<Boolean> = _isSaved.asStateFlow()

    /** 加载状态 */
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    companion object {
        /** 预设颜色值列表 */
        val PRESET_COLORS = listOf(
            Color(0xFF2196F3), // 蓝色
            Color(0xFF757575), // 灰色
            Color(0xFF424242), // 深灰色（默认）
            Color(0xFF212121), // 近黑色
            Color(0xFFFFFFFF), // 白色
            Color(0x00000000) // 透明色（特殊处理）
        )

        /** 透明度范围 */
        const val MIN_TRANSPARENCY = 0.1f
        const val MAX_TRANSPARENCY = 1.0f

        /** 透明度默认值 */
        const val DEFAULT_TRANSPARENCY = 0.8f

        /** 透明度默认值（颜色） */
        val DEFAULT_BACKGROUND_COLOR = Color(0xFF424242)
    }

    init {
        initializePresetColors()
        loadSettings()
    }

    /**
     * 初始化预设颜色列表
     * 设置颜色显示名称和对应的颜色值
     */
    private fun initializePresetColors() {
        _presetColors.value = PRESET_COLORS
    }

    /**
     * 加载设置
     * 从 DataStore 读取保存的透明度和颜色设置
     */
    private fun loadSettings() {
        _isLoading.value = true

        viewModelScope.launch {
            settingsDataStore.getTransparency()
                .onEach { alpha ->
                    _transparency.value = alpha
                    _isLoading.value = false
                }
                .catch {
                    _transparency.value = DEFAULT_TRANSPARENCY
                    _isLoading.value = false
                }
                .launchIn(viewModelScope)
        }

        viewModelScope.launch {
            settingsDataStore.getBackgroundColor()
                .onEach { color ->
                    _backgroundColor.value = Color(color)
                }
                .catch {
                    _backgroundColor.value = DEFAULT_BACKGROUND_COLOR
                }
                .launchIn(viewModelScope)
        }
    }

    /**
     * 设置透明度
     * 更新透明度状态，范围为 0.1 到 1.0
     *
     * @param alpha 新的透明度值
     */
    fun setTransparency(alpha: Float) {
        val clampedAlpha = alpha.coerceIn(MIN_TRANSPARENCY, MAX_TRANSPARENCY)
        _transparency.value = clampedAlpha
    }

    /**
     * 设置背景颜色
     * 更新背景颜色状态
     *
     * @param color 新的背景颜色
     */
    fun setBackgroundColor(color: Color) {
        _backgroundColor.value = color
    }

    /**
     * 保存设置
     * 将透明度和背景颜色保存到 DataStore
     * 保存后更新浮窗服务的设置
     */
    fun saveSettings() {
        viewModelScope.launch {
            try {
                val colorValue = _backgroundColor.value.toArgb()
                settingsDataStore.saveSettings(_transparency.value, colorValue)

                _isSaved.value = true

                // 通知浮窗服务更新设置
                FloatWindowService.updateSettings(getApplication())

                // 延迟重置保存状态
                kotlinx.coroutines.delay(2000)
                _isSaved.value = false
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    /**
     * 重置为默认设置
     * 将透明度和颜色重置为默认值
     */
    fun resetToDefaults() {
        _transparency.value = DEFAULT_TRANSPARENCY
        _backgroundColor.value = DEFAULT_BACKGROUND_COLOR
        saveSettings()
    }

    /**
     * 获取透明度百分比
     * 将透明度值转换为百分比显示
     *
     * @return 透明度百分比字符串
     */
    fun getTransparencyPercentage(): Int {
        return ((_transparency.value - MIN_TRANSPARENCY) / (MAX_TRANSPARENCY - MIN_TRANSPARENCY) * 100).toInt()
    }

    /**
     * 获取颜色预览文本
     * 根据当前颜色返回描述性文本
     *
     * @return 颜色描述
     */
    fun getColorPreviewText(): String {
        return when (_backgroundColor.value) {
            Color(0xFF2196F3) -> "蓝色"
            Color(0xFF757575) -> "灰色"
            Color(0xFF424242) -> "深灰色"
            Color(0xFF212121) -> "近黑色"
            Color(0xFFFFFFFF) -> "白色"
            Color(0x00000000) -> "透明"
            else -> "自定义"
        }
    }

    /**
     * 检查是否为透明颜色
     *
     * @return true 如果当前颜色是完全透明的
     */
    fun isTransparentColor(): Boolean {
        return _backgroundColor.value.alpha == 0f
    }

    /**
     * 获取预览用的实际透明度
     * 将设置的透明度转换为视图可以使用的值
     *
     * @return 实际透明度值（0-1）
     */
    fun getPreviewAlpha(): Float {
        return _transparency.value
    }
}
