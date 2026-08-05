package com.example.weathernewsapp.ui.news

// ============ import 分区(按 Android 官方约定:android → androidx → 项目) ============
import android.os.Bundle                                           // View 状态保存/恢复入参
import android.view.View                                           // Fragment 的 View 树
import androidx.fragment.app.viewModels                            // by viewModels() 属性委托(Day 11)
import androidx.lifecycle.Lifecycle                                   // Lifecycle.State.STARTED
import androidx.lifecycle.lifecycleScope                              // Fragment 协程作用域
import androidx.lifecycle.repeatOnLifecycle                           // 可见时收集、后台自动取消
import androidx.recyclerview.widget.LinearLayoutManager            // 线性列表管理器
import androidx.recyclerview.widget.RecyclerView                   // 列表控件本体
import com.example.weathernewsapp.NewsDetailActivity               // 详情页(Day04)
import com.example.weathernewsapp.R                                // 资源 id
import com.example.weathernewsapp.adapter.NewsAdapter              // 新闻列表 Adapter(Day02)
import com.example.weathernewsapp.common.LifecycleLoggingFragment  // 生命周期日志基类
import kotlinx.coroutines.launch                                    // launch 协程构建器

/**
 * ═══════════════════════════════════════════════════════════════════════════
 * NewsFragment —— 新闻列表页（Day 11 MVVM 重构版）
 * ═══════════════════════════════════════════════════════════════════════════
 *
 * 【Day 11 改造:排序逻辑上移到 NewsViewModel】
 *   - 删除:FakeNewsData 排序、News import(排序用)、直接 new NewsAdapter(displayList)
 *   - 新增:by viewModels() 获取 NewsViewModel
 *   - 新增:observeNewsList() 用 repeatOnLifecycle collect newsList
 *   - 保留:RecyclerView 装配、LayoutManager、点击跳转(startActivity 属于 View 导航职责)
 *
 * 【为什么点击跳转留在 Fragment?】
 *   startActivity 需要 Context,ViewModel 不能持有 View/Context(会泄漏),
 *   所以"用户点击 → 跳详情页"这种导航操作天然属于 View 层。
 *   ViewModel 只负责"列表数据是什么",不负责"点了之后去哪"。
 *
 * 【继承 LifecycleLoggingFragment 的收益】
 *   1) 主构造传 R.layout.fragment_news:父类接管 onCreateView 自动 inflate
 *   2) 12 个生命周期回调自动打日志(过滤 "LC")
 * ═══════════════════════════════════════════════════════════════════════════
 */
class NewsFragment : LifecycleLoggingFragment(R.layout.fragment_news) {

    // ⭐ Day 11:新闻数据交给 ViewModel。by viewModels() 在配置变更后返回同一实例
    private val viewModel: NewsViewModel by viewModels()

    // 改成成员字段,方便 onDestroyView 置空防泄漏
    private var recyclerView: RecyclerView? = null
    private var adapter: NewsAdapter? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // ① 从 view 拿 RecyclerView 并装配 LayoutManager
        recyclerView = view.findViewById(R.id.recyclerView)
        recyclerView?.layoutManager = LinearLayoutManager(requireContext())

        // ② 先装一个"空列表" Adapter,collect 到数据后再 updateData
        //    点击回调仍在 Fragment:用 NewsDetailActivity 工厂方法造 Intent 跳转
        adapter = NewsAdapter(emptyList()) { news ->
            startActivity(NewsDetailActivity.newIntent(requireContext(), news))
        }
        recyclerView?.adapter = adapter

        // ③ 观察 ViewModel 的新闻列表
        observeNewsList()
    }

    /**
     * 收集 viewModel.newsList。
     * 用 repeatOnLifecycle(STARTED) 保证只在界面可见时收集,
     * 退到后台自动取消 collect,回前台自动恢复,避免后台无谓刷新 UI。
     */
    private fun observeNewsList() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.newsList.collect { list ->
                    // 用新列表替换 Adapter 数据(Adapter 内部 notifyDataSetChanged)
                    adapter?.updateData(list)
                }
            }
        }
    }

    override fun onDestroyView() {
        // View 销毁时清引用,防内存泄漏(与 Day 06 起的约定一致)
        recyclerView = null
        adapter = null
        super.onDestroyView()
    }
}