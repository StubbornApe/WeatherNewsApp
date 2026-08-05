package com.example.weathernewsapp.ui.news

import androidx.lifecycle.ViewModel
import com.example.weathernewsapp.data.FakeNewsData
import com.example.weathernewsapp.model.News
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * NewsViewModel —— 新闻页的 ViewModel（Day 11）
 *
 * 为什么用普通 ViewModel() 而不是 AndroidViewModel?
 *   新闻数据来自内存里的 FakeNewsData,不需要 Context、不需要 Repository,
 *   没有任何理由持有 Application。这正好对比 WeatherViewModel:
 *   需要 Context 才用 AndroidViewModel,否则用普通 ViewModel。
 *
 * 为什么没有 viewModelScope.launch?
 *   排序是同步瞬时操作,直接在 init 里给 _newsList.value 赋值即可。
 *   等 Day 13 新闻接入网络后,才需要协程和 Loading/Error 状态。
 */
class NewsViewModel : ViewModel() {

    // 可变状态流(内部可写):下划线前缀命名约定
    private val _newsList = MutableStateFlow<List<News>>(emptyList())

    // 只读状态流(对外暴露):Fragment 只能 collect,不能改
    val newsList: StateFlow<List<News>> = _newsList.asStateFlow()

    init {
        // 假数据:置顶优先 + 阅读量降序(逻辑从 NewsFragment 搬过来)
        // compareByDescending<News> { it.isTop }  →  Boolean 降序:true 在前
        // .thenByDescending { it.readCount }      →  同组内按阅读量降序
        _newsList.value = FakeNewsData.newsList.sortedWith(
            compareByDescending<News> { it.isTop }
                .thenByDescending { it.readCount }
        )
    }
}