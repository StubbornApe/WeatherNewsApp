package com.example.weathernewsapp.ui.weather

import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import androidx.constraintlayout.widget.Group
import androidx.lifecycle.lifecycleScope
import com.example.weathernewsapp.R
import com.example.weathernewsapp.common.LifecycleLoggingFragment
import com.example.weathernewsapp.common.NetworkResult
import com.example.weathernewsapp.data.repository.WeatherRepository
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * ═══════════════════════════════════════════════════════════════════════════
 * WeatherFragment —— 天气页(Day 07 版本:UiState + 取消旧任务)
 * ═══════════════════════════════════════════════════════════════════════════
 *
 * 【本日改造点】
 *   1. 引入 WeatherUiState,render(state) 一处渲染
 *   2. 引入 loadJob 字段,重试时先 cancel 旧任务
 *   3. Repository 已改为返回 NetworkResult,不再用 try/catch(除了兜底)
 *
 * 【与 Day 11 ViewModel 的关系】
 *   这里的 state 变量、loadWeather / render 结构,几乎就是 ViewModel + StateFlow
 *   的"手写单机版"。Day 11 只是把 state 提升到 ViewModel,并用 StateFlow 通知
 *   Fragment,今天先把这个"心智"建立起来。
 * ═══════════════════════════════════════════════════════════════════════════
 */
class WeatherFragment : LifecycleLoggingFragment(R.layout.fragment_weather) {

    private val repository = WeatherRepository()

    // ⭐ 记录"正在跑的加载任务",重试/切城市时先 cancel 旧的
    private var loadJob: Job? = null

    // ⭐ 当前 UI 状态。目前简单存在字段里,Day 11 会替换为 StateFlow
    private var currentState: WeatherUiState = WeatherUiState.Idle

    // View 引用(与 Day 06 一致,均可空,onDestroyView 置空)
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

        // 绑定 View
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

        btnRetry?.setOnClickListener { loadWeather() }

        loadWeather()
    }

    /**
     * 加载天气。
     * 1. 先取消旧任务(避免快速重试时的竞态)
     * 2. 更新 state 为 Loading 并渲染
     * 3. 用 viewLifecycleOwner.lifecycleScope 启动新协程
     */
    private fun loadWeather() {
        loadJob?.cancel()   // 结构化并发:上一次的 launch 若还没跑完,主动取消

        updateState(WeatherUiState.Loading)

        loadJob = viewLifecycleOwner.lifecycleScope.launch {
            // Repository 已经把异常收敛为 NetworkResult,这里不再 try/catch
            // (CancellationException 由结构化并发向上传播,不会走到这里的赋值)
            val result = repository.getCurrentWeather(
                cityName = "北京",
                lat = 39.9042,
                lng = 116.4074
            )
            val nextState = when (result) {
                is NetworkResult.Success -> WeatherUiState.Success(result.data)
                is NetworkResult.Error   -> WeatherUiState.Error(result.type)
                NetworkResult.Loading    -> WeatherUiState.Loading   // 目前 Repository 不会返回 Loading,预留
            }
            updateState(nextState)
        }
    }

    private fun updateState(state: WeatherUiState) {
        currentState = state
        Log.d(TAG, "UI state -> ${state::class.simpleName}")
        render(state)
    }

    /**
     * 统一渲染:when 分支穷举所有状态。
     * 新增状态时,若忘了处理,编译器会报 non-exhaustive when → 强制补齐。
     */
    private fun render(state: WeatherUiState) {
        when (state) {
            WeatherUiState.Idle -> {
                progressBar?.visibility = View.GONE
                contentGroup?.visibility = View.GONE
                errorGroup?.visibility = View.GONE
            }
            WeatherUiState.Loading -> {
                progressBar?.visibility = View.VISIBLE
                contentGroup?.visibility = View.GONE
                errorGroup?.visibility = View.GONE
            }
            is WeatherUiState.Success -> {
                progressBar?.visibility = View.GONE
                contentGroup?.visibility = View.VISIBLE
                errorGroup?.visibility = View.GONE

                val w = state.weather
                tvCityName?.text     = w.cityName
                tvTemperature?.text  = w.temperatureText
                tvWeatherDesc?.text  = w.weatherDesc
                tvWindSpeed?.text    = "风速:${w.windSpeedText}"
                tvUpdateTime?.text   = "更新时间:${w.updateTime}"
            }
            is WeatherUiState.Error -> {
                progressBar?.visibility = View.GONE
                contentGroup?.visibility = View.GONE
                errorGroup?.visibility = View.VISIBLE
                tvError?.text = state.type.userMessage
            }
        }
    }

    override fun onDestroyView() {
        loadJob = null   // Scope 会自动 cancel,这里只是清引用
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