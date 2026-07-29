package com.example.weathernewsapp.data.repository

import com.example.weathernewsapp.common.NetworkResult
import com.example.weathernewsapp.common.retryOnNetworkError
import com.example.weathernewsapp.common.toErrorType
import com.example.weathernewsapp.data.model.Weather
import com.example.weathernewsapp.data.model.WeatherCodeMapper
import com.example.weathernewsapp.data.remote.RetrofitProvider
import com.example.weathernewsapp.data.remote.WeatherApi
import com.example.weathernewsapp.data.remote.dto.WeatherResponseDto
import kotlinx.coroutines.CancellationException

/**
 * ═══════════════════════════════════════════════════════════════════════════
 * WeatherRepository —— 天气数据层门面(Day 07 版本)
 * ═══════════════════════════════════════════════════════════════════════════
 *
 * 【本日改造点】
 *   1. 返回 NetworkResult<Weather>,不再抛异常(除 CancellationException)
 *   2. 内部用 retryOnNetworkError 包裹,提供 2 次重试
 *   3. catch 里用 toErrorType() 统一分类
 *
 * 【CancellationException 必须原样抛出】
 *   若把它当"错误"包成 NetworkResult.Error,协程状态机会被破坏,
 *   导致取消信号无法向上传播 → 内存泄漏 / 崩溃。
 *   我们精确 catch(Exception),把 CancellationException 排除在外。
 * ═══════════════════════════════════════════════════════════════════════════
 */
class WeatherRepository(
    private val api: WeatherApi = RetrofitProvider.weatherApi
) {

    suspend fun getCurrentWeather(
        cityName: String,
        lat: Double,
        lng: Double
    ): NetworkResult<Weather> {
        return try {
            val dto = retryOnNetworkError(times = 2) {
                api.getCurrentWeather(
                    lat = lat,
                    lng = lng,
                    current = "temperature_2m,weather_code,wind_speed_10m",
                    timezone = "Asia/Shanghai"
                )
            }
            NetworkResult.Success(dto.toDomain(cityName))
        } catch (e: CancellationException) {
            // 必须原样抛出,不能吞
            throw e
        } catch (e: Exception) {
            NetworkResult.Error(type = e.toErrorType(), throwable = e)
        }
    }

    /** DTO → Domain 转换扩展 */
    private fun WeatherResponseDto.toDomain(cityName: String): Weather {
        val cur = current
        return Weather(
            cityName        = cityName,
            temperatureText = "${cur.temperature}${currentUnits.temperature}",
            weatherCode     = cur.weatherCode,
            weatherDesc     = WeatherCodeMapper.desc(cur.weatherCode),
            windSpeedText   = "${cur.windSpeed} ${currentUnits.windSpeed}",
            updateTime      = cur.time
        )
    }
}