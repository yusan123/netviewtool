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

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.netviewtool.app.MainActivity
import com.netviewtool.app.R
import com.netviewtool.app.data.local.SettingsDataStore
import com.netviewtool.app.data.model.AppNetworkUsage
import com.netviewtool.app.data.model.NetworkType
import com.netviewtool.app.data.repository.NetworkRepository
import com.netviewtool.app.domain.usecase.GetAppNetworkUsageUseCase
import com.netviewtool.app.domain.usecase.MonitorNetworkUseCase
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 浮窗服务
 * 提供系统浮窗功能，实时显示网络监控信息
 *
 * 功能特性：
 * - 创建和管理系统浮窗
 * - 支持最小化和展开两种状态
 * - 实现浮窗拖拽功能
 * - 展开/收起动画效果
 * - 从 DataStore 读取设置
 * - 实时显示网络监控数据
 */
@AndroidEntryPoint
class FloatWindowService : Service() {

    @Inject
    lateinit var settingsDataStore: SettingsDataStore

    @Inject
    lateinit var getAppNetworkUsageUseCase: GetAppNetworkUsageUseCase

    @Inject
    lateinit var networkRepository: NetworkRepository

    @Inject
    lateinit var monitorNetworkUseCase: MonitorNetworkUseCase

    private lateinit var windowManager: WindowManager
    private var floatWindowView: View? = null
    private var expandedWindowView: View? = null

    private var isExpanded = false

    // 自定义 CoroutineScope，替代 LifecycleService 的 serviceScope
    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.Main + serviceJob)
    private var currentTransparency = 0.8f
    private var currentBackgroundColor = 0xFF424242.toInt()
    private var updateJob: Job? = null
    private var networkTypeJob: Job? = null
    private val handler = Handler(Looper.getMainLooper())

    private var layoutParams: WindowManager.LayoutParams? = null
    private var expandedLayoutParams: WindowManager.LayoutParams? = null

    // 缓存网络数据用于显示
    private var currentNetworkUsageList: List<AppNetworkUsage> = emptyList()

    companion object {
        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "float_window_service_channel"
        private const val CHANNEL_NAME = "浮窗服务"

        const val ACTION_SHOW_FLOAT_WINDOW = "com.netviewtool.app.ACTION_SHOW_FLOAT_WINDOW"
        const val ACTION_HIDE_FLOAT_WINDOW = "com.netviewtool.app.ACTION_HIDE_FLOAT_WINDOW"
        const val ACTION_TOGGLE_EXPAND = "com.netviewtool.app.ACTION_TOGGLE_EXPAND"
        const val ACTION_UPDATE_SETTINGS = "com.netviewtool.app.ACTION_UPDATE_SETTINGS"

        private const val FLOAT_WINDOW_WIDTH = 48 // 最小化浮窗宽度（dp）
        private const val FLOAT_WINDOW_HEIGHT = 48 // 最小化浮窗高度（dp）
        private const val EXPANDED_WINDOW_WIDTH = 200 // 展开浮窗宽度（dp）
        private const val EXPANDED_WINDOW_HEIGHT = 280 // 展开浮窗高度（dp）
        private const val EXPANDED_CORNER_RADIUS = 16 // 圆角半径（dp）
        private const val UPDATE_INTERVAL = 1000L // 数据更新间隔（毫秒）
        private const val ANIMATION_DURATION = 300L // 动画时长（毫秒）

        fun startService(context: Context) {
            val intent = Intent(context, FloatWindowService::class.java).apply {
                action = ACTION_SHOW_FLOAT_WINDOW
            }
            context.startForegroundService(intent)
        }

        fun stopService(context: Context) {
            val intent = Intent(context, FloatWindowService::class.java).apply {
                action = ACTION_HIDE_FLOAT_WINDOW
            }
            context.startService(intent)
        }

        fun updateSettings(context: Context) {
            val intent = Intent(context, FloatWindowService::class.java).apply {
                action = ACTION_UPDATE_SETTINGS
            }
            context.startService(intent)
        }
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        createNotificationChannel()
        loadSettings()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)

        when (intent?.action) {
            ACTION_SHOW_FLOAT_WINDOW -> {
                startForeground(NOTIFICATION_ID, createNotification())
                if (!Settings.canDrawOverlays(this)) {
                    requestOverlayPermission()
                } else {
                    showFloatWindow()
                    startDataCollection()
                }
            }
            ACTION_HIDE_FLOAT_WINDOW -> {
                hideFloatWindow()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
            ACTION_TOGGLE_EXPAND -> {
                toggleExpanded()
            }
            ACTION_UPDATE_SETTINGS -> {
                loadSettings()
                updateWindowAppearance()
            }
        }

        return START_STICKY
    }

    override fun onBind(intent: Intent): IBinder? {
        return null
    }

    override fun onDestroy() {
        super.onDestroy()
        hideFloatWindow()
        serviceScope.cancel()
        updateJob?.cancel()
        networkTypeJob?.cancel()
    }

    /**
     * 创建通知渠道
     * Android 8.0+ 必须创建通知渠道才能显示通知
     */
    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "用于浮窗服务的常驻通知"
            setShowBadge(false)
        }

        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.createNotificationChannel(channel)
    }

    /**
     * 创建前台服务通知
     *
     * @return 通知对象
     */
    private fun createNotification(): Notification {
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("NetViewTool")
            .setContentText("网络监控浮窗服务运行中")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    /**
     * 请求悬浮窗权限
     * 检查用户是否授权了 SYSTEM_ALERT_WINDOW 权限
     */
    private fun requestOverlayPermission() {
        if (!Settings.canDrawOverlays(this)) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                android.net.Uri.parse("package:$packageName")
            )
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
        }
    }

    /**
     * 加载设置
     * 从 DataStore 读取透明度和背景颜色设置
     */
    private fun loadSettings() {
        serviceScope.launch {
            settingsDataStore.getTransparency()
                .catch { emit(0.8f) }
                .collect { transparency ->
                    currentTransparency = transparency
                    updateWindowAppearance()
                }
        }

        serviceScope.launch {
            settingsDataStore.getBackgroundColor()
                .catch { emit(0xFF424242.toInt()) }
                .collect { color ->
                    currentBackgroundColor = color
                    updateWindowAppearance()
                }
        }
    }

    /**
     * 显示浮窗
     * 创建并显示最小化状态的浮窗
     */
    @SuppressLint("ClickableViewAccessibility", "InflateParams")
    private fun showFloatWindow() {
        if (floatWindowView != null) return

        val inflater = getSystemService(Context.LAYOUT_INFLATER_SERVICE) as LayoutInflater
        floatWindowView = inflater.inflate(R.layout.layout_float_window, null)

        val params = WindowManager.LayoutParams().apply {
            type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            format = PixelFormat.TRANSLUCENT
            flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            gravity = Gravity.TOP or Gravity.START
            width = dpToPx(FLOAT_WINDOW_WIDTH)
            height = dpToPx(FLOAT_WINDOW_HEIGHT)
            x = dpToPx(100)
            y = dpToPx(200)
        }

        layoutParams = params

        setupFloatWindowView()
        setupDragFunctionality(floatWindowView!!, params)

        try {
            windowManager.addView(floatWindowView, params)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * 配置浮窗视图
     * 设置网络类型图标和点击事件
     */
    private fun setupFloatWindowView() {
        floatWindowView?.let { view ->
            val networkIcon = view.findViewById<ImageView>(R.id.ivNetworkIcon)

            networkIcon.setOnClickListener {
                toggleExpanded()
            }

            updateNetworkIcon(networkIcon, NetworkType.WIFI)
        }
    }

    /**
     * 设置拖拽功能
     * 实现浮窗的拖动和位置保存
     *
     * @param view 可拖拽的视图
     * @param params 窗口布局参数
     */
    @SuppressLint("ClickableViewAccessibility")
    private fun setupDragFunctionality(view: View, params: WindowManager.LayoutParams) {
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var isMoving = false

        view.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    isMoving = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val deltaX = (event.rawX - initialTouchX).toInt()
                    val deltaY = (event.rawY - initialTouchY).toInt()

                    if (Math.abs(deltaX) > 10 || Math.abs(deltaY) > 10) {
                        isMoving = true
                    }

                    if (isMoving) {
                        params.x = initialX + deltaX
                        params.y = initialY + deltaY
                        windowManager.updateViewLayout(view, params)
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!isMoving) {
                        view.performClick()
                    }
                    true
                }
                else -> false
            }
        }
    }

    /**
     * 切换展开/收起状态
     * 带有动画效果的展开和收起浮窗
     */
    private fun toggleExpanded() {
        if (isExpanded) {
            collapseWindow()
        } else {
            expandWindow()
        }
    }

    /**
     * 展开浮窗
     * 显示详细的网络监控信息
     */
    @SuppressLint("InflateParams")
    private fun expandWindow() {
        if (expandedWindowView != null) return

        val inflater = getSystemService(Context.LAYOUT_INFLATER_SERVICE) as LayoutInflater
        expandedWindowView = inflater.inflate(R.layout.layout_expanded_window, null)

        val params = WindowManager.LayoutParams().apply {
            type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            format = PixelFormat.TRANSLUCENT
            flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            gravity = Gravity.TOP or Gravity.START
            width = dpToPx(EXPANDED_WINDOW_WIDTH)
            height = dpToPx(EXPANDED_WINDOW_HEIGHT)
            x = layoutParams?.x ?: dpToPx(100)
            y = layoutParams?.y ?: dpToPx(200)
        }

        expandedLayoutParams = params

        setupExpandedWindowView()
        applyWindowStyle(expandedWindowView!!)

        try {
            windowManager.addView(expandedWindowView, params)
            animateExpansion(true)
            isExpanded = true

            floatWindowView?.visibility = View.GONE
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * 收起浮窗
     * 关闭展开的浮窗，恢复到最小化状态
     */
    private fun collapseWindow() {
        if (expandedWindowView == null) return

        try {
            animateExpansion(false)

            handler.postDelayed({
                try {
                    windowManager.removeView(expandedWindowView)
                    expandedWindowView = null
                    expandedLayoutParams = null
                    isExpanded = false

                    floatWindowView?.visibility = View.VISIBLE
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }, ANIMATION_DURATION)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * 配置展开窗口视图
     * 设置收起按钮和初始数据
     */
    private fun setupExpandedWindowView() {
        expandedWindowView?.let { view ->
            val btnCollapse = view.findViewById<LinearLayout>(R.id.btnCollapse)

            btnCollapse?.setOnClickListener {
                collapseWindow()
            }

            // 立即更新数据显示
            updateAppList(view.findViewById(R.id.llAppContainer), currentNetworkUsageList)
        }
    }

    /**
     * 应用窗口样式
     * 设置背景颜色、透明度、圆角等
     *
     * @param view 目标视图
     */
    private fun applyWindowStyle(view: View) {
        val alpha = ((1 - currentTransparency) * 255).toInt()
        val baseColor = currentBackgroundColor

        val backgroundColor = Color.argb(
            alpha,
            Color.red(baseColor),
            Color.green(baseColor),
            Color.blue(baseColor)
        )

        val background = GradientDrawable().apply {
            setColor(backgroundColor)
            cornerRadius = dpToPx(EXPANDED_CORNER_RADIUS).toFloat()
        }

        view.background = background
    }

    /**
     * 更新窗口外观
     * 根据设置刷新窗口的透明度和颜色
     */
    private fun updateWindowAppearance() {
        if (isExpanded && expandedWindowView != null) {
            applyWindowStyle(expandedWindowView!!)
        }

        floatWindowView?.let { view ->
            val alpha = ((1 - currentTransparency) * 255).toInt()
            val baseColor = currentBackgroundColor

            val backgroundColor = Color.argb(
                alpha,
                Color.red(baseColor),
                Color.green(baseColor),
                Color.blue(baseColor)
            )

            val background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(backgroundColor)
            }

            view.background = background
        }
    }

    /**
     * 动画展开/收起效果
     *
     * @param expand true 表示展开，false 表示收起
     */
    private fun animateExpansion(expand: Boolean) {
        val targetWidth = if (expand) dpToPx(EXPANDED_WINDOW_WIDTH) else dpToPx(FLOAT_WINDOW_WIDTH)
        val targetHeight = if (expand) dpToPx(EXPANDED_WINDOW_HEIGHT) else dpToPx(FLOAT_WINDOW_HEIGHT)

        val currentParams = if (expand) layoutParams ?: return else expandedLayoutParams ?: return

        val startWidth = currentParams.width
        val startHeight = currentParams.height

        val animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = ANIMATION_DURATION
            addUpdateListener { animation ->
                val fraction = animation.animatedFraction
                currentParams.width = (startWidth + (targetWidth - startWidth) * fraction).toInt()
                currentParams.height = (startHeight + (targetHeight - startHeight) * fraction).toInt()

                try {
                    if (expand) {
                        windowManager.updateViewLayout(expandedWindowView, currentParams)
                    } else {
                        windowManager.updateViewLayout(expandedWindowView, currentParams)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }

        animator.start()
    }

    /**
     * 开始数据收集
     * 实时监听网络数据变化并更新浮窗
     */
    private fun startDataCollection() {
        // 先启动网络监控
        try {
            monitorNetworkUseCase.startMonitoring()
        } catch (e: Exception) {
            // 可能已经在运行，忽略异常
        }

        // 订阅网络数据更新
        updateJob = getAppNetworkUsageUseCase.getAppNetworkUsageFlow()
            .onEach { usageList ->
                currentNetworkUsageList = usageList
                handler.post {
                    updateFloatWindowData(usageList)
                    if (isExpanded) {
                        expandedWindowView?.let { view ->
                            updateAppList(view.findViewById(R.id.llAppContainer), usageList)
                        }
                    }
                }
            }
            .catch { e ->
                e.printStackTrace()
            }
            .launchIn(serviceScope)

        // 订阅网络类型更新
        networkTypeJob = networkRepository.getNetworkTypeFlow()
            .onEach { type ->
                handler.post {
                    updateNetworkIcon(floatWindowView?.findViewById(R.id.ivNetworkIcon), type)
                    if (isExpanded) {
                        updateNetworkTypeLabel(type)
                    }
                }
            }
            .catch { e ->
                e.printStackTrace()
            }
            .launchIn(serviceScope)
    }

    /**
     * 更新浮窗数据
     * 在最小化状态下显示网络类型信息
     *
     * @param usageList 应用网络使用列表
     */
    private fun updateFloatWindowData(usageList: List<AppNetworkUsage>) {
        floatWindowView?.let { view ->
            val tvNetworkType = view.findViewById<TextView>(R.id.tvNetworkType)
            tvNetworkType?.text = getNetworkTypeShortLabel()
        }
    }

    /**
     * 更新展开窗口数据
     * 显示应用网络占用列表
     */
    private fun updateExpandedWindowData() {
        expandedWindowView?.let { view ->
            val container = view.findViewById<LinearLayout>(R.id.llAppContainer)
            updateAppList(container, currentNetworkUsageList)
        }
    }

    /**
     * 更新应用列表
     * 按速度降序显示前5个应用
     *
     * @param container 应用列表容器
     * @param usageList 应用网络使用列表
     */
    private fun updateAppList(container: LinearLayout?, usageList: List<AppNetworkUsage>) {
        container?.removeAllViews()

        // 先获取有网络活动的应用
        val activeApps = usageList
            .filter { it.downloadSpeed > 0 || it.uploadSpeed > 0 }
            .sortedByDescending { it.downloadSpeed + it.uploadSpeed }

        // 如果没有活动应用，显示最近可能有网络活动的应用（即使速度为0）
        val displayList = if (activeApps.isNotEmpty()) {
            activeApps.take(5)
        } else {
            // 显示前5个应用（即使速度为0，用于首次采集时显示）
            usageList.take(5)
        }

        displayList.forEach { usage ->
            val itemView = createAppItemView(usage)
            container?.addView(itemView)
        }

        if (displayList.isEmpty()) {
            val emptyText = TextView(this).apply {
                text = "暂无网络数据"
                setTextColor(Color.WHITE)
                textSize = 12f
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(0, dpToPx(20), 0, 0)
                }
            }
            container?.addView(emptyText)
        }
    }

    /**
     * 创建应用项视图
     *
     * @param usage 应用网络使用信息
     * @return 应用项视图
     */
    private fun createAppItemView(usage: AppNetworkUsage): View {
        val itemLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, dpToPx(4), 0, dpToPx(4))
            }
            gravity = Gravity.CENTER_VERTICAL
        }

        val downloadIcon = TextView(this).apply {
            text = "↓"
            setTextColor(Color.parseColor("#4CAF50"))
            textSize = 14f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 0, dpToPx(4), 0)
            }
        }

        val downloadText = TextView(this).apply {
            text = formatSpeed(usage.downloadSpeed)
            setTextColor(Color.WHITE)
            textSize = 11f
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
        }

        val uploadIcon = TextView(this).apply {
            text = "↑"
            setTextColor(Color.parseColor("#F44336"))
            textSize = 14f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(dpToPx(8), 0, dpToPx(4), 0)
            }
        }

        val uploadText = TextView(this).apply {
            text = formatSpeed(usage.uploadSpeed)
            setTextColor(Color.WHITE)
            textSize = 11f
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
        }

        val appNameText = TextView(this).apply {
            text = usage.appName
            setTextColor(Color.parseColor("#CCCCCC"))
            textSize = 10f
            maxLines = 1
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                2f
            )
        }

        itemLayout.addView(appNameText)
        itemLayout.addView(downloadIcon)
        itemLayout.addView(downloadText)
        itemLayout.addView(uploadIcon)
        itemLayout.addView(uploadText)

        return itemLayout
    }

    /**
     * 更新网络图标
     * 根据网络类型显示不同的图标
     *
     * @param iconView 图标视图
     * @param type 网络类型
     */
    private fun updateNetworkIcon(iconView: ImageView?, type: NetworkType) {
        iconView?.let {
            val iconRes = when (type) {
                NetworkType.WIFI -> android.R.drawable.ic_menu_share
                NetworkType.MOBILE -> android.R.drawable.ic_dialog_info
                NetworkType.NONE -> android.R.drawable.ic_menu_close_clear_cancel
            }
            it.setImageResource(iconRes)
        }
    }

    /**
     * 更新网络类型标签
     *
     * @param type 网络类型
     */
    private fun updateNetworkTypeLabel(type: NetworkType) {
        expandedWindowView?.let { view ->
            val tvNetworkType = view.findViewById<TextView>(R.id.tvExpandedNetworkType)
            tvNetworkType?.text = getNetworkTypeLabel(type)
        }
    }

    /**
     * 获取网络类型标签
     *
     * @param type 网络类型
     * @return 网络类型的中文标签
     */
    private fun getNetworkTypeLabel(type: NetworkType): String {
        return when (type) {
            NetworkType.WIFI -> "WLAN"
            NetworkType.MOBILE -> "移动网络"
            NetworkType.NONE -> "无网络"
        }
    }

    /**
     * 获取网络类型短标签
     *
     * @return 短标签字符串
     */
    private fun getNetworkTypeShortLabel(): String {
        return when {
            networkRepository.getNetworkType() == NetworkType.WIFI -> "WiFi"
            networkRepository.getNetworkType() == NetworkType.MOBILE -> "4G/5G"
            else -> "--"
        }
    }

    /**
     * 格式化速度显示
     * 将字节/秒转换为可读的速度字符串
     *
     * @param bytesPerSec 速度（字节/秒）
     * @return 格式化后的速度字符串
     */
    private fun formatSpeed(bytesPerSec: Long): String {
        return when {
            bytesPerSec >= 1024 * 1024 -> String.format("%.1fMB/s", bytesPerSec / (1024.0 * 1024.0))
            bytesPerSec >= 1024 -> String.format("%.1fKB/s", bytesPerSec / 1024.0)
            bytesPerSec > 0 -> String.format("%dB/s", bytesPerSec)
            else -> "0B/s"
        }
    }

    /**
     * 隐藏浮窗
     * 移除所有浮窗视图
     */
    private fun hideFloatWindow() {
        try {
            floatWindowView?.let {
                windowManager.removeView(it)
                floatWindowView = null
            }
            expandedWindowView?.let {
                windowManager.removeView(it)
                expandedWindowView = null
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * dp 转 px
     * 将 dp 单位转换为像素单位
     *
     * @param dp dp 值
     * @return 像素值
     */
    private fun dpToPx(dp: Int): Int {
        val density = resources.displayMetrics.density
        return (dp * density).toInt()
    }
}