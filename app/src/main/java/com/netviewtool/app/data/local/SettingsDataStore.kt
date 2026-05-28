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

package com.netviewtool.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * 设置数据存储管理器
 * 使用 DataStore Preferences 存储应用的配置数据
 *
 * @property context 应用程序上下文
 */
class SettingsDataStore(private val context: Context) {

    // 扩展 Context 以支持 DataStore
    private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = DATA_STORE_NAME)

    companion object {
        // DataStore 的名称
        private const val DATA_STORE_NAME = "netviewtool_settings"

        // 透明度设置对应的 Key
        private val TRANSPARENCY_KEY = floatPreferencesKey("window_transparency")

        // 背景颜色设置对应的 Key
        private val BACKGROUND_COLOR_KEY = intPreferencesKey("window_background_color")

        // 开机自启动设置对应的 Key
        private val AUTO_START_KEY = booleanPreferencesKey("auto_start_enabled")

        // 默认透明度值（0.0 - 1.0，1.0为完全不透明）
        private const val DEFAULT_TRANSPARENCY = 0.8f

        // 默认背景颜色（白色）
        private const val DEFAULT_BACKGROUND_COLOR = 0xFFFFFFFF.toInt()

        // 默认开机自启动状态（启用）
        private const val DEFAULT_AUTO_START = true

        // 单例实例
        @Volatile
        private var INSTANCE: SettingsDataStore? = null

        /**
         * 获取 SettingsDataStore 单例实例
         *
         * @param context 应用程序上下文
         * @return SettingsDataStore 单例实例
         */
        fun getInstance(context: Context): SettingsDataStore {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: SettingsDataStore(context.applicationContext).also {
                    INSTANCE = it
                }
            }
        }
    }

    /**
     * 保存浮窗透明度设置
     * 将透明度值持久化到 DataStore
     *
     * @param alpha 透明度值，范围 0.0（完全透明）到 1.0（完全不透明）
     */
    suspend fun saveTransparency(alpha: Float) {
        // 确保 alpha 值在有效范围内
        val validAlpha = alpha.coerceIn(0f, 1f)
        context.dataStore.edit { preferences ->
            preferences[TRANSPARENCY_KEY] = validAlpha
        }
    }

    /**
     * 保存浮窗背景颜色设置
     * 将颜色值持久化到 DataStore
     *
     * @param color 颜色值（ARGB格式的整数）
     */
    suspend fun saveBackgroundColor(color: Int) {
        context.dataStore.edit { preferences ->
            preferences[BACKGROUND_COLOR_KEY] = color
        }
    }

    /**
     * 保存开机自启动设置
     * 将开机自启动状态持久化到 DataStore
     *
     * @param enabled 是否启用开机自启动
     */
    suspend fun saveAutoStartEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[AUTO_START_KEY] = enabled
        }
    }

    /**
     * 获取浮窗透明度设置的 Flow
     * 当透明度设置发生变化时会自动 emit 新值
     *
     * @return 包含透明度值的 Flow
     */
    fun getTransparency(): Flow<Float> {
        return context.dataStore.data.map { preferences ->
            preferences[TRANSPARENCY_KEY] ?: DEFAULT_TRANSPARENCY
        }
    }

    /**
     * 获取浮窗背景颜色设置的 Flow
     * 当背景颜色设置发生变化时会自动 emit 新值
     *
     * @return 包含背景颜色值的 Flow
     */
    fun getBackgroundColor(): Flow<Int> {
        return context.dataStore.data.map { preferences ->
            preferences[BACKGROUND_COLOR_KEY] ?: DEFAULT_BACKGROUND_COLOR
        }
    }

    /**
     * 获取开机自启动设置的 Flow
     * 当开机自启动设置发生变化时会自动 emit 新值
     *
     * @return 包含开机自启动状态的 Flow
     */
    fun getAutoStartEnabled(): Flow<Boolean> {
        return this.context.dataStore.data.map { preferences ->
            preferences[AUTO_START_KEY] ?: DEFAULT_AUTO_START
        }
    }

    /**
     * 清除所有设置
     * 重置为默认值
     */
    suspend fun clearSettings() {
        context.dataStore.edit { preferences ->
            preferences.clear()
        }
    }

    /**
     * 批量保存设置
     * 同时保存透明度和背景颜色
     *
     * @param alpha 透明度值
     * @param color 背景颜色值
     */
    suspend fun saveSettings(alpha: Float, color: Int) {
        val validAlpha = alpha.coerceIn(0f, 1f)
        context.dataStore.edit { preferences ->
            preferences[TRANSPARENCY_KEY] = validAlpha
            preferences[BACKGROUND_COLOR_KEY] = color
        }
    }
}
