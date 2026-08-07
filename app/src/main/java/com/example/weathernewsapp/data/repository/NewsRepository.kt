package com.example.weathernewsapp.data.repository

import android.util.Log
import com.example.weathernewsapp.BuildConfig
import com.example.weathernewsapp.common.ErrorType
import com.example.weathernewsapp.common.NetworkResult
import com.example.weathernewsapp.common.retryOnNetworkError
import com.example.weathernewsapp.data.FakeNewsData
import com.example.weathernewsapp.data.remote.NewsApi
import com.example.weathernewsapp.data.remote.RetrofitProvider
import com.example.weathernewsapp.data.remote.dto.NewsItemDto
import com.example.weathernewsapp.model.News

class NewsRepository(
    private val api: NewsApi = RetrofitProvider.newsApi,
    private val apiKey: String = BuildConfig.TIANAPI_KEY,
    private val channel: String = "keji"
) {

    suspend fun getNews(): NetworkResult<List<News>> {
        if (apiKey.isBlank()) {
            return NetworkResult.Error(
                ErrorType.Client(401),
                IllegalStateException("TIANAPI_KEY 未配置，请在 local.properties 中设置")
            )
        }

        return try {
            val response = retryOnNetworkError {
                api.getNews(channel = channel, key = apiKey, num = 20)
            }

            if (response.code != 200) {
                Log.w(TAG, "TianAPI business error: code=${response.code} msg=${response.msg}")
                NetworkResult.Error(
                    ErrorType.Client(response.code),
                    RuntimeException(response.msg ?: "业务错误 code=${response.code}")
                )
            } else {
                val list = response.newsList
                    ?.mapNotNull { it.toDomainOrNull() }
                    ?.sortedWith(
                        compareByDescending<News> { it.isTop }
                            .thenByDescending { it.readCount }
                    )
                    ?: emptyList()

                if (list.isEmpty()) {
                    NetworkResult.Error(ErrorType.Parse, RuntimeException("新闻列表为空"))
                } else {
                    NetworkResult.Success(list)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "getNews failed, fallback to fake data", e)
            NetworkResult.Success(
                FakeNewsData.newsList.sortedWith(
                    compareByDescending<News> { it.isTop }
                        .thenByDescending { it.readCount }
                )
            )
        }
    }

    private fun NewsItemDto.toDomainOrNull(): News? {
        val safeTitle = title?.takeIf { it.isNotBlank() } ?: return null
        return News(
            id = id?.hashCode() ?: safeTitle.hashCode(),
            title = safeTitle,
            summary = description.orEmpty(),
            author = source.orEmpty().ifBlank { "天行数据" },
            time = ctime.orEmpty().ifBlank { "刚刚" },
            imageUrl = picUrl,
            url = url,
            category = "科技",
            isTop = false,
            readCount = 0
        )
    }

    companion object {
        private const val TAG = "NewsRepository"
    }
}