package com.example.weathernewsapp.data.repository

// ============ import ============
import com.example.weathernewsapp.data.model.Weather
import com.example.weathernewsapp.data.model.WeatherCodeMapper
import com.example.weathernewsapp.data.remote.RetrofitProvider
import com.example.weathernewsapp.data.remote.WeatherApi
import com.example.weathernewsapp.data.remote.dto.WeatherResponseDto

/**
 * ═══════════════════════════════════════════════════════════════════════════
 * WeatherRepository —— 天气数据层门面
 * ═══════════════════════════════════════════════════════════════════════════
 *
 * 【为什么要 Repository?】
 *   1. 屏蔽数据来源:UI 层不关心数据是来自 API 还是本地缓存,只调
 *      repository.getCurrent(...) 就行
 *   2. 集中做 DTO → Domain 的转换
 *   3. Day 08 加 Room 缓存时,只在 Repository 里改一行(先查缓存,过期再请求),
 *      UI 层完全无感
 *
 * 【构造参数 api 为什么可以有默认值?】
 *   便于单元测试:测试时传入 mock 的 WeatherApi 实现。
 *   生产代码不传参,直接用 RetrofitProvider.weatherApi。
 *   Day 14 引入 Hilt 后,会改成 @Inject constructor,依赖由容器注入。
 * ═══════════════════════════════════════════════════════════════════════════
 */
class WeatherRepository(
    private val api: WeatherApi = RetrofitProvider.weatherApi
) {

    /**
     * 获取指定城市的实况天气。
     *
     * @param cityName 城市名(用于 UI 展示,与 API 请求无关)
     * @param lat      纬度
     * @param lng      经度
     *
     * @throws IOException / HttpException / JsonSyntaxException
     *         异常直接向上传播,由 ViewModel/Fragment 层 try/catch 后转换为
     *         UI 状态(error 提示)。Repository 不吞异常,遵循"谁使用谁处理"原则。
     */
    suspend fun getCurrentWeather(
        cityName: String,
        lat: Double,
        lng: Double
    ): Weather {
        // ① 发起网络请求(suspend 调用,在调用方指定的调度器上执行)
        val dto: WeatherResponseDto = api.getCurrentWeather(
            lat = lat,
            lng = lng,
            current = "temperature_2m,weather_code,wind_speed_10m",
            timezone = "Asia/Shanghai"
        )

        // ② DTO → Domain 转换
        val current = dto.current
        val tempUnit = dto.currentUnits.temperature       // "°C"
        val windUnit = dto.currentUnits.windSpeed         // "km/h"
        return Weather(
            cityName        = cityName,
            temperatureText = "${current.temperature}$tempUnit",
            weatherCode     = current.weatherCode,
            weatherDesc     = WeatherCodeMapper.desc(current.weatherCode),
            windSpeedText   = "${current.windSpeed} $windUnit",
            updateTime      = current.time
        )
    }
}