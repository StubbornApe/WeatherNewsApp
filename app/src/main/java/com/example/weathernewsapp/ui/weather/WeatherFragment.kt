package com.example.weathernewsapp.ui.weather

import android.os.Bundle
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import androidx.constraintlayout.widget.Group
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.weathernewsapp.R
import com.example.weathernewsapp.common.LifecycleLoggingFragment
import com.example.weathernewsapp.data.datastore.SettingsDataStore
import com.example.weathernewsapp.data.model.TempUnit
import com.example.weathernewsapp.data.model.Weather
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.launch

class WeatherFragment : LifecycleLoggingFragment(R.layout.fragment_weather) {

    // ⭐ Day 11:天气加载逻辑全部交给 ViewModel
    private val viewModel: WeatherViewModel by viewModels()

    private var progressBar: ProgressBar? = null
    private var contentGroup: Group? = null
    private var errorGroup: Group? = null
    private var tvCityName: TextView? = null
    private var tvOfflineTag: TextView? = null
    private var tvTemperature: TextView? = null
    private var tvWeatherDesc: TextView? = null
    private var tvWindSpeed: TextView? = null
    private var tvUpdateTime: TextView? = null
    private var tvError: TextView? = null
    private var btnRetry: MaterialButton? = null

    // 温度单位相关仍是"纯展示逻辑",今天暂留 Fragment;Day 12 会用 combine 整合进 ViewModel
    private val settingsDataStore: SettingsDataStore by lazy {
        SettingsDataStore(requireContext().applicationContext)
    }
    private var currentTempUnit: TempUnit = TempUnit.CELSIUS
    private var currentWeather: Weather? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        progressBar    = view.findViewById(R.id.progressBar)
        contentGroup   = view.findViewById(R.id.contentGroup)
        errorGroup     = view.findViewById(R.id.errorGroup)
        tvCityName     = view.findViewById(R.id.tvCityName)
        tvOfflineTag   = view.findViewById(R.id.tvOfflineTag)
        tvTemperature  = view.findViewById(R.id.tvTemperature)
        tvWeatherDesc  = view.findViewById(R.id.tvWeatherDesc)
        tvWindSpeed    = view.findViewById(R.id.tvWindSpeed)
        tvUpdateTime   = view.findViewById(R.id.tvUpdateTime)
        tvError        = view.findViewById(R.id.tvError)
        btnRetry       = view.findViewById(R.id.btnRetry)

        btnRetry?.setOnClickListener { viewModel.loadWeather() }

        // 先订阅再触发。注意:首次加载由 ViewModel.init 自动调用,
        // 这里不再手动 loadWeather(),否则旋转屏幕会重新请求、闪 Loading。
        // 重试按钮仍然走 viewModel.loadWeather()。
        observeUiState()
        observeTempUnit()
    }

    /**
     * 观察 ViewModel 的 uiState。
     * 用 repeatOnLifecycle(STARTED) 保证只在界面可见时收集,
     * 退到后台自动取消 collect,回前台自动恢复,避免后台无谓刷新。
     */
    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state -> render(state) }
            }
        }
    }

    /**
     * 纯 UI 渲染:根据状态切换可见性、填充文字。
     * 这里不做任何网络/协程/业务判断。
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
                currentWeather = w

                tvCityName?.text    = w.cityName
                updateTemperatureText(w)
                tvWeatherDesc?.text = w.weatherDesc
                tvWindSpeed?.text   = "风速:${w.windSpeedText}"
                tvUpdateTime?.text  = "更新时间:${w.updateTime}"
                tvOfflineTag?.visibility = if (w.isFromCache) View.VISIBLE else View.GONE
            }
            is WeatherUiState.Error -> {
                progressBar?.visibility = View.GONE
                contentGroup?.visibility = View.GONE
                errorGroup?.visibility = View.VISIBLE
                tvError?.text = state.type.userMessage
            }
        }
    }

    /**
     * 监听温度单位变化(Day 10 功能,保留在 Fragment)。
     */
    private fun observeTempUnit() {
        viewLifecycleOwner.lifecycleScope.launch {
            settingsDataStore.tempUnitFlow.collect { unit ->
                currentTempUnit = unit
                currentWeather?.let { updateTemperatureText(it) }
            }
        }
    }

    private fun updateTemperatureText(weather: Weather) {
        tvTemperature?.text = WeatherTextFormatter.formatTemperature(
            celsius = weather.temperatureCelsius,
            unit = currentTempUnit
        )
    }

    override fun onDestroyView() {
        // ViewModel 由系统管理,这里只清 View 引用
        currentWeather = null
        progressBar = null
        contentGroup = null
        errorGroup = null
        tvCityName = null
        tvOfflineTag = null
        tvTemperature = null
        tvWeatherDesc = null
        tvWindSpeed = null
        tvUpdateTime = null
        tvError = null
        btnRetry = null
        super.onDestroyView()
    }
}