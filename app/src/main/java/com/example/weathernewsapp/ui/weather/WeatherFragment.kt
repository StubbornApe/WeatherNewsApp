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

// ⭐ Day 10 新增 import
import com.example.weathernewsapp.data.datastore.SettingsDataStore
import com.example.weathernewsapp.data.model.TempUnit
import com.example.weathernewsapp.data.model.Weather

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

    // ⭐ Day 08:Repository 现在需要 Context 来初始化 Room 数据库。
    //   用 by lazy 是因为:
    //     1. Fragment 构造时 Context 还不存在(attached 之后才有),
    //        requireContext() 在构造期调用会抛 IllegalStateException
    //     2. lazy 默认是 SYNCHRONIZED 模式,第一次访问时才初始化,线程安全
    //     3. 第一次访问仓库是在 onViewCreated -> loadWeather(),此时 Fragment
    //        已经 attached,requireContext() 可用
    //
    //   requireContext().applicationContext 双保险:
    //     · requireContext() 返回 Fragment 附着的 Context(通常是 MainActivity)
    //     · .applicationContext 再取一次应用级 Context,避免 Activity 销毁时的内存泄漏
    //     · (其实 AppDatabase.getInstance 内部也会再转一次 applicationContext)
    private val repository: WeatherRepository by lazy {
        WeatherRepository(requireContext().applicationContext)
    }

    // ⭐ 记录"正在跑的加载任务",重试/切城市时先 cancel 旧的
    private var loadJob: Job? = null

    // ⭐ 当前 UI 状态。目前简单存在字段里,Day 11 会替换为 StateFlow
    private var currentState: WeatherUiState = WeatherUiState.Idle

    // View 引用(与 Day 06 一致,均可空,onDestroyView 置空)
    private var progressBar: ProgressBar? = null
    private var contentGroup: Group? = null
    private var errorGroup: Group? = null
    private var tvCityName: TextView? = null
    private var tvOfflineTag: TextView? = null   // ⭐ Day 08:离线数据标签
    private var tvTemperature: TextView? = null
    private var tvWeatherDesc: TextView? = null
    private var tvWindSpeed: TextView? = null
    private var tvUpdateTime: TextView? = null
    private var tvError: TextView? = null
    private var btnRetry: MaterialButton? = null

    // ⭐ Day 10 新增:DataStore 和当前温度单位
    private val settingsDataStore: SettingsDataStore by lazy {
        SettingsDataStore(requireContext().applicationContext)
    }

    /** 当前温度单位,默认摄氏度 */
    private var currentTempUnit: TempUnit = TempUnit.CELSIUS

    /** 记住当前天气数据,单位变化时重新格式化 */
    private var currentWeather: Weather? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // 绑定 View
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

        btnRetry?.setOnClickListener { loadWeather() }

        loadWeather()

        // ⭐ Day 10 新增:监听温度单位变化
        observeTempUnit()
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
            // ⭐ Day 09:从 DataStore 读用户设置的默认城市,不再硬编码
            val result = repository.getDefaultWeather()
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
                currentWeather = w   // ⭐ Day 10:记住当前天气,供单位切换时使用

                tvCityName?.text     = w.cityName
                // ⭐ Day 10 修改:用 Formatter 按当前单位格式化,而不是直接显示 temperatureText
                updateTemperatureText(w)
                tvWeatherDesc?.text  = w.weatherDesc
                tvWindSpeed?.text    = "风速:${w.windSpeedText}"
                tvUpdateTime?.text   = "更新时间:${w.updateTime}"

                // ⭐ Day 08:离线标签显隐
                //   · w.isFromCache = true  → VISIBLE:显示橙色"📴 离线"标签
                //     (此时数据来自 Room 缓存,网络请求失败)
                //   · w.isFromCache = false → GONE:正常的实时数据,不显示
                //   由于 tvOfflineTag 已经被加入 contentGroup 的 constraint_referenced_ids,
                //   Loading/Error 状态下 contentGroup=GONE 时它会自动隐藏,
                //   这里只需要处理 Success 内部的"显示/隐藏"切换即可。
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
     * 监听 DataStore 中的温度单位设置.
     * 用户在设置页切换 °C/°F 后,这个 Flow 会自动发射新值,
     * 天气页不需要重新请求网络,只重新格式化温度文本即可.
     */
    private fun observeTempUnit() {
        viewLifecycleOwner.lifecycleScope.launch {
            settingsDataStore.tempUnitFlow.collect { unit ->
                currentTempUnit = unit
                // 如果已有天气数据,用新单位重新格式化温度
                currentWeather?.let { weather ->
                    updateTemperatureText(weather)
                }
            }
        }
    }

    /**
     * 用当前温度单位格式化并更新温度 TextView.
     */
    private fun updateTemperatureText(weather: Weather) {
        tvTemperature?.text = WeatherTextFormatter.formatTemperature(
            celsius = weather.temperatureCelsius,
            unit = currentTempUnit
        )
    }

    override fun onDestroyView() {
        loadJob = null   // Scope 会自动 cancel,这里只是清引用
        currentWeather = null    // ⭐ Day 10 新增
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

    companion object {
        private const val TAG = "WeatherFragment"
    }
}