package com.example.weathernewsapp.ui.weather

// ============ import 分区(android → androidx → kotlinx → 项目) ============
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import androidx.constraintlayout.widget.Group
import androidx.lifecycle.lifecycleScope                                // Fragment View 生命周期作用域
import com.example.weathernewsapp.R
import com.example.weathernewsapp.common.LifecycleLoggingFragment
import com.example.weathernewsapp.data.model.Weather
import com.example.weathernewsapp.data.repository.WeatherRepository
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.launch                                        // 启动协程
import kotlinx.coroutines.Job

/**
 * ═══════════════════════════════════════════════════════════════════════════
 * WeatherFragment —— 天气页,展示真实 Open-Meteo 数据
 * ═══════════════════════════════════════════════════════════════════════════
 *
 * 【今日改造点(vs Day05 占位版)】
 *   1. 布局换成 fragment_weather.xml(三态:loading/content/error)
 *   2. 引入 WeatherRepository,通过协程发网络请求
 *   3. 用 viewLifecycleOwner.lifecycleScope 启动协程,
 *      保证 View 销毁时协程自动取消,避免内存泄漏
 *
 * 【为什么用 viewLifecycleOwner.lifecycleScope 而不是 lifecycleScope?】
 *   Fragment 有两条生命周期:
 *     · lifecycleScope           跟 Fragment 实例生命周期(onCreate ~ onDestroy)
 *     · viewLifecycleOwner.lifecycleScope
 *                                跟 Fragment View 生命周期(onCreateView ~ onDestroyView)
 *   加载 UI 数据必须用后者 —— 当 Fragment 被回退栈保留(View 销毁,实例还活着)时,
 *   前者不会取消协程,后台仍在跑,回来后 View 已重建,拿旧数据刷 UI 会崩。
 *
 * 【Day 11 之后会重构】
 *   现在把"发请求 + 管状态"都写在 Fragment 里,是"最简可运行"的过渡实现。
 *   Day 11 引入 ViewModel + StateFlow 后,状态管理会迁到 WeatherViewModel,
 *   Fragment 只负责"观察状态、渲染 UI"。
 * ═══════════════════════════════════════════════════════════════════════════
 */
class WeatherFragment : LifecycleLoggingFragment(R.layout.fragment_weather) {

    // Repository 实例:Day 14 之前手动 new,Day 14 之后由 Hilt 注入
    private val repository = WeatherRepository()

    private var loadJob: Job? = null

    // View 引用集合(可空,onDestroyView 时置空避免内存泄漏)
    private var progressBar: ProgressBar? = null
    private var contentGroup: Group? = null
    private var errorGroup: Group? = null
    private var tvCityName: TextView? = null
    private var tvTemperature: TextView? = null
    private var tvWeatherDesc: TextView? = null
    private var tvWindSpeed: TextView? = null
    private var tvUpdateTime: TextView? = null
    private var tvError: TextView? = null
    private var btnRetry: MaterialButton? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // ═══════════════════════════════════════════════════════════════
        // ① 绑定 View
        // ═══════════════════════════════════════════════════════════════
        progressBar    = view.findViewById(R.id.progressBar)
        contentGroup   = view.findViewById(R.id.contentGroup)
        errorGroup     = view.findViewById(R.id.errorGroup)
        tvCityName     = view.findViewById(R.id.tvCityName)
        tvTemperature  = view.findViewById(R.id.tvTemperature)
        tvWeatherDesc  = view.findViewById(R.id.tvWeatherDesc)
        tvWindSpeed    = view.findViewById(R.id.tvWindSpeed)
        tvUpdateTime   = view.findViewById(R.id.tvUpdateTime)
        tvError        = view.findViewById(R.id.tvError)
        btnRetry       = view.findViewById(R.id.btnRetry)

        // 重试按钮:点击重新加载
        btnRetry?.setOnClickListener { loadWeather() }

        // ② 首次加载
        loadWeather()
    }

    /**
     * 加载天气数据。用 viewLifecycleOwner.lifecycleScope 启动协程,
     * View 销毁时协程自动取消。
     */
    private fun loadWeather() {
        loadJob?.cancel()
        showLoading()

        loadJob = viewLifecycleOwner.lifecycleScope.launch {
            try {
                // suspend 调用,协程在此挂起等待网络返回,期间主线程不阻塞
                val weather = repository.getCurrentWeather(
                    cityName = "北京",
                    lat = 39.9042,
                    lng = 116.4074
                )
                // 回到主线程(lifecycleScope 默认 Dispatchers.Main.immediate)刷 UI
                showContent(weather)
            } catch (e: Exception) {
                Log.e(TAG, "loadWeather failed", e)
                showError(e.message ?: "未知错误")
            }
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // 三态切换辅助函数
    // ═══════════════════════════════════════════════════════════════

    private fun showLoading() {
        progressBar?.visibility = View.VISIBLE
        contentGroup?.visibility = View.GONE
        errorGroup?.visibility = View.GONE
    }

    private fun showContent(weather: Weather) {
        progressBar?.visibility = View.GONE
        contentGroup?.visibility = View.VISIBLE
        errorGroup?.visibility = View.GONE

        tvCityName?.text     = weather.cityName
        tvTemperature?.text  = weather.temperatureText
        tvWeatherDesc?.text  = weather.weatherDesc
        tvWindSpeed?.text    = "风速:${weather.windSpeedText}"
        tvUpdateTime?.text   = "更新时间:${weather.updateTime}"
    }

    private fun showError(message: String) {
        progressBar?.visibility = View.GONE
        contentGroup?.visibility = View.GONE
        errorGroup?.visibility = View.VISIBLE
        tvError?.text = "加载失败:$message"
    }

    override fun onDestroyView() {
        loadJob = null

        // View 销毁时置空所有 View 引用,避免 Fragment 实例被回退栈保留时的内存泄漏
        progressBar = null
        contentGroup = null
        errorGroup = null
        tvCityName = null
        tvTemperature = null
        tvWeatherDesc = null
        tvWindSpeed = null
        tvUpdateTime = null
        tvError = null
        btnRetry = null
        super.onDestroyView()
    }

    companion object {
        private const val TAG = "WeatherFragment"
    }
}