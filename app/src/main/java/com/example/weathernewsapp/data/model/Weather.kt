package com.example.weathernewsapp.data.model

/**
 * ═══════════════════════════════════════════════════════════════════════════
 * Weather —— UI 层的天气领域模型
 * ═══════════════════════════════════════════════════════════════════════════
 *
 * 【与 WeatherResponseDto 的关系】
 *   DTO 描述"服务器返回的形状",Weather 描述"UI 想展示的形状"。
 *   Repository 负责在两者之间转换。
 *
 * 【字段设计】
 *   · temperatureText:已经带上单位的字符串(如 "28.5°C"),UI 直接 setText
 *   · weatherDesc:根据 weather_code 映射的人类可读文字("多云")
 *   · windSpeedText:带单位的风速字符串
 *   · updateTime:响应里 current.time 的原始 ISO8601 字符串
 * ═══════════════════════════════════════════════════════════════════════════
 */
data class Weather(
    val cityName: String,          // 城市名(本日暂时写死"北京")
    val temperatureText: String,   // "28.5°C"
    val weatherCode: Int,          // 原始 WMO code(未来做图标映射用)
    val weatherDesc: String,       // "多云"
    val windSpeedText: String,     // "12.3 km/h"
    val updateTime: String         // "2026-07-28T10:00"
)