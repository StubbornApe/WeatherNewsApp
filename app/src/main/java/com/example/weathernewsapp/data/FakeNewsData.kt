package com.example.weathernewsapp.data

import com.example.weathernewsapp.model.News

object FakeNewsData {
    val newsList: List<News> = listOf(
        News(1, "Android 15 正式发布", "Google 推出 Android 15，新增预测性返回手势……", "新华社", "2 小时前"),
        News(2, "Kotlin 2.0 稳定版发布", "K2 编译器带来大幅性能提升……", "InfoQ", "5 小时前"),
        News(3, "Jetpack Compose 里程碑", "Compose 现已支持全部主流 View 组件……", "掘金", "1 天前"),
        News(4, "AAOS 12 新特性解读", "车载 Android 12 强化多用户模型……", "汽车之家", "2 天前"),
        News(5, "Google I/O 2026 前瞻", "AI 与端侧模型将成为主角……", "36氪", "3 天前"),
        News(6, "Android Studio Koala 稳定版", "带来 Gemini 编码助手……", "开发者头条", "5 天前"),
        News(7, "Rust for Android 系统层", "Google 持续推动 Rust 替代 C/C++……", "cnBeta", "1 周前"),
        News(8, "Room 3.0 支持 KMP", "开始向 Kotlin Multiplatform 靠拢……", "Kotlin Blog", "1 周前"),
        News(9, "Room 4.0 支持 KMP", "开始向 Kotlin Multiplatform 靠拢……", "Kotlin Blog", "1 周前"),
    )
}