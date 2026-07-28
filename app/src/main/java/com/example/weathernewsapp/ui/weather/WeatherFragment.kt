package com.example.weathernewsapp.ui.weather

// ============ import 分区(按 Android 官方约定:android → androidx → 项目) ============
import android.os.Bundle                                           // View 状态保存/恢复入参
import android.view.View                                           // Fragment 根 View
import android.widget.TextView                                     // 文本控件(占位文字用)
import com.example.weathernewsapp.R                                // 资源 id 引用
import com.example.weathernewsapp.common.LifecycleLoggingFragment  // 生命周期日志基类

/**
 * ═══════════════════════════════════════════════════════════════════════════
 * WeatherFragment —— 天气页占位实现
 * ═══════════════════════════════════════════════════════════════════════════
 *
 * 【当前职责】
 *   只显示一段"天气页 - 开发中"的文字,让底部导航切换有反馈。
 *
 * 【未来演进(Day06)】
 *   - fragment_weather.xml:真实布局(城市名、温度、湿度、天气图标)
 *   - WeatherFragment:用 Retrofit + coroutines 调用 Open-Meteo API
 *   - WeatherViewModel:管 UI 状态、缓存最近天气
 *
 * 【复用 fragment_placeholder 的意义】
 *   Day05 只是搭"底部导航能切换"的骨架,内容不重要。用一份占位布局
 *   同时喂 WeatherFragment 与 MineFragment,节省时间聚焦于导航学习。
 *
 * 【继承 LifecycleLoggingFragment 的意义】
 *   切 Tab 时 Logcat 能看到完整的 attach → detach 日志链,
 *   直观感受"Fragment 双生命周期"。
 * ═══════════════════════════════════════════════════════════════════════════
 */
class WeatherFragment : LifecycleLoggingFragment(R.layout.fragment_placeholder) {

    /**
     * onViewCreated —— View 已 inflate,可以安全操作控件。
     * 这里只做一件事:把占位 TextView 的文本换成"天气页 - 开发中"。
     */
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)   // ⚠️ 先调 super,让基类打日志

        // view.findViewById 从 Fragment 根 View 里找控件。
        // .setText(资源 id) 是 TextView 的方法,直接接受 @StringRes,
        //   等价于 setText(getString(R.string.placeholder_weather)),但更简洁。
        view.findViewById<TextView>(R.id.tvPlaceholder)
            .setText(R.string.placeholder_weather)
    }
}