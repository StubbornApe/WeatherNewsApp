package com.example.weathernewsapp.model

/**
 * News —— 新闻数据模型
 *
 * @property id         新闻唯一 ID
 * @property title      标题
 * @property summary    摘要
 * @property author     作者/来源
 * @property time       发布时间描述（"2 小时前"）
 * @property imageUrl   封面图 URL（可空，后续接入 Retrofit 后使用）
 * @property category   分类（如 "科技" / "汽车" / "AI"）—— 用于分组、过滤
 * @property isTop      是否置顶（true = 顶部显示）
 * @property readCount  阅读量 —— 用于热度排序
 */
data class News(
    val id: Int,
    val title: String,
    val summary: String,
    val author: String,
    val time: String,
    val imageUrl: String? = null,
    val category: String = "综合",
    val isTop: Boolean = false,
    val readCount: Int = 0
)