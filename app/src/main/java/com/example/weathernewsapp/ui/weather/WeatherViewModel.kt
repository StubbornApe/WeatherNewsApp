package com.example.weathernewsapp.ui.weather

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.weathernewsapp.common.NetworkResult
import com.example.weathernewsapp.data.repository.WeatherRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class WeatherViewModel(app: Application) : AndroidViewModel(app) {

    companion object {
        private const val TAG = "WeatherVM"
    }

    // Repository 需要 Context;用 AndroidViewModel 提供的 Application,
    // 再取 applicationContext,避免持有 Activity/Fragment 导致泄漏。
    private val repository: WeatherRepository by lazy {
        WeatherRepository(app.applicationContext)
    }

    // 可变状态流(内部可写):下划线前缀命名约定
    private val _uiState = MutableStateFlow<WeatherUiState>(WeatherUiState.Idle)

    // 只读状态流(对外暴露):Fragment 只能 collect,不能改
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    // 记录正在跑的加载任务,重试时先 cancel 旧的(防竞态,与 Day 07 一致)
    private var loadJob: Job? = null

    init {
        // 用 identityHashCode 区分不同实例,验证旋转时是否重建
        Log.d(TAG, "ViewModel created @ ${System.identityHashCode(this)}")

        // 观察用户设置的默认城市:首次进入会发射当前城市,之后在设置页切换城市时
        // 也会发射新城市名。每次发射都重新加载天气,实现"改城市自动刷新"。
        //
        // 这个 collect 跑在 viewModelScope 里,ViewModel 销毁时自动取消,
        // 不会泄漏。配置变更(旋转)后 ViewModel 实例保留,collect 继续生效,
        // 但不会重新订阅(因为 init 不再执行),所以不会重复请求。
        viewModelScope.launch {
            repository.defaultCityFlow.collect { city ->
                Log.d(TAG, "default city changed -> $city, reloading weather")
                loadWeather()
            }
        }
    }

    /**
     * 加载天气。
     * - 首次进入 / 切换城市:由 init 中的 defaultCityFlow.collect 自动触发
     * - 点击重试按钮:由 Fragment 主动调用
     */
    fun loadWeather() {
        loadJob?.cancel()
        Log.d(TAG, "loadWeather: -> Loading")
        _uiState.value = WeatherUiState.Loading

        loadJob = viewModelScope.launch {
            val result = repository.getDefaultWeather()
            when (result) {
                is NetworkResult.Success -> {
                    // ⭐ 缓存保护:若当前已显示"同城市的新鲜数据",这次返回的却是缓存,
                    //    说明是"旧请求失败走了缓存兜底",不要用旧缓存覆盖新鲜数据。
                    //    只有"没有新鲜数据可保护"时才允许缓存数据上屏(首次进入断网兜底等)。
                    val current = _uiState.value
                    val shouldIgnore =
                        result.data.isFromCache &&
                        current is WeatherUiState.Success &&
                        current.weather.cityName == result.data.cityName &&
                        !current.weather.isFromCache

                    if (shouldIgnore) {
                        Log.d(TAG, "已显示同城市新鲜数据,忽略缓存的旧数据(city=${result.data.cityName})")
                    } else {
                        Log.d(TAG, "loadWeather: -> Success(city=${result.data.cityName})")
                        _uiState.value = WeatherUiState.Success(result.data)
                    }
                }
                is NetworkResult.Error -> {
                    Log.d(TAG, "loadWeather: -> Error(${result.type.userMessage})")
                    _uiState.value = WeatherUiState.Error(result.type)
                }
                NetworkResult.Loading -> {
                    _uiState.value = WeatherUiState.Loading
                }
            }
        }
    }


    override fun onCleared() {
        super.onCleared()
        Log.d(TAG, "onCleared")
        loadJob = null
    }
}