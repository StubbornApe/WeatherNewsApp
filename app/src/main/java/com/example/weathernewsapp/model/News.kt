package com.example.weathernewsapp.model

data class News(
    val id: Int,
    val title: String,
    val summary: String,
    val author: String,
    val time: String,
    val imageUrl: String? = null   // 暂时用不到网络图，先留占位
)