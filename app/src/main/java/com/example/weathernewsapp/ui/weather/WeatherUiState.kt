package com.example.weathernewsapp.ui.weather

import com.example.weathernewsapp.common.ErrorType
import com.example.weathernewsapp.data.model.Weather

/**
 * ═══════════════════════════════════════════════════════════════════════════
 * WeatherUiState —— 天气页 UI 状态的统一表达
 * ═══════════════════════════════════════════════════════════════════════════
 *
 * 【为什么用 sealed class?】
 *   · UI 只需要 render(state) 一个函数,when 分支完全覆盖所有情况
 *   · 新增一个状态时(如 Empty / Refreshing),漏处理编译器会报错
 *   · 与 StateFlow 天然搭配(Day 12 会看到)
 *
 * 【本次先设计 4 态】
 *   · Loading  加载中(转圈)
 *   · Success  加载成功,携带 Weather
 *   · Error    加载失败,携带 ErrorType(带用户友好文案)
 *   · Idle     初始态,尚未发起过请求(可选,用于覆盖首次进入还没 loadWeather 的一瞬间)
 * ═══════════════════════════════════════════════════════════════════════════
 */
sealed class WeatherUiState {
    object Idle : WeatherUiState()
    object Loading : WeatherUiState()
    data class Success(val weather: Weather) : WeatherUiState()
    data class Error(val type: ErrorType) : WeatherUiState()
}