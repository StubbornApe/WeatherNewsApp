package com.example.weathernewsapp.ui.news

// ============ import 分区(按 Android 官方约定:android → androidx → 项目) ============
import android.os.Bundle                                           // View 状态保存/恢复入参
import android.view.View                                           // Fragment 的 View 树
import androidx.recyclerview.widget.LinearLayoutManager            // 线性列表管理器
import androidx.recyclerview.widget.RecyclerView                   // 列表控件本体
import com.example.weathernewsapp.NewsDetailActivity               // 详情页(Day04)
import com.example.weathernewsapp.R                                // 资源 id
import com.example.weathernewsapp.adapter.NewsAdapter              // 新闻列表 Adapter(Day02)
import com.example.weathernewsapp.common.LifecycleLoggingFragment  // 生命周期日志基类
import com.example.weathernewsapp.data.FakeNewsData                // 假数据源(Day03)
import com.example.weathernewsapp.model.News                       // 新闻实体(Day03,用于排序时明确泛型)

/**
 * ═══════════════════════════════════════════════════════════════════════════
 * NewsFragment —— 从 MainActivity 迁移过来的新闻列表页
 * ═══════════════════════════════════════════════════════════════════════════
 *
 * 【今日改造:MainActivity → NewsFragment】
 *   Day04 时列表在 MainActivity 里,Day05 引入底部导航后,
 *   MainActivity 变成"宿主",每个 Tab 是一个独立 Fragment。
 *   本类就是新闻 Tab 的具体页面,承接 Day02~04 的列表逻辑。
 *
 * 【继承 LifecycleLoggingFragment 的收益】
 *   1) 主构造传 R.layout.fragment_news:父类接管 onCreateView 自动 inflate
 *   2) 12 个生命周期回调自动打日志:切 Tab 时 Logcat 能看到 attach → detach
 *      的完整链路(过滤 "LC")
 *
 * 【Fragment 与 Activity 写代码的 3 个关键差异】
 *   ┌──────────────────────────┬────────────────────────────────┐
 *   │ Fragment 里                │ 对应 Activity 里                │
 *   ├──────────────────────────┼────────────────────────────────┤
 *   │ requireContext()          │ this                           │
 *   │ requireActivity()         │ this                           │
 *   │ view.findViewById(id)     │ findViewById(id)               │
 *   │ viewLifecycleOwner        │ this(Activity 本身是 LifecycleOwner)│
 *   └──────────────────────────┴────────────────────────────────┘
 *   requireXxx() 是官方推荐:比可空 `context` / `activity` 更明确表达
 *   "此时机点这个不该为空,若为空就是 bug 应立刻崩溃"。
 *
 * 【为什么代码全在 onViewCreated 而不是 onCreate?】
 *   onCreate 时 View 还没 inflate 完,view.findViewById 会拿到 null。
 *   onViewCreated 是"View 已 ready"的第一个安全点,可以放心 findViewById、
 *   装 Adapter、注册监听。
 * ═══════════════════════════════════════════════════════════════════════════
 */
class NewsFragment : LifecycleLoggingFragment(R.layout.fragment_news) {

    /**
     * View 生命周期起点 —— View 已 inflate 完成,可以安全操作控件。
     *
     * 参数说明:
     *   view                 系统传入的 Fragment 根 View(即 fragment_news.xml 的 RecyclerView)
     *   savedInstanceState   进程被杀重建时,可从这里恢复状态(本例不需要)
     */
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)   // ⚠️ 必须先调 super,让基类打生命周期日志

        // ═══════════════════════════════════════════════════════════════
        // ① 从 view 拿 RecyclerView
        // ═══════════════════════════════════════════════════════════════
        // 为什么必须用 view.findViewById 而不是 findViewById?
        //   Fragment 类本身没有 findViewById(那是 Activity 的方法),
        //   必须通过参数 view(等价于 requireView())来查找子控件。
        //   ⚠️ 常见错误:写 activity?.findViewById → 拿到的是 Activity 布局里的
        //   同名控件(如果有的话),不是当前 Fragment 的控件。
        val recyclerView = view.findViewById<RecyclerView>(R.id.recyclerView)

        // ═══════════════════════════════════════════════════════════════
        // ② 排序:置顶优先 + 阅读量降序(Day03 逻辑,保持不变)
        // ═══════════════════════════════════════════════════════════════
        //
        // compareByDescending<News> { it.isTop }
        //   Boolean 的降序:true > false → 置顶新闻(isTop=true)排在前面。
        //   ⚠️ 必须显式声明泛型 <News>,否则 Kotlin 无法推断出后续
        //      thenByDescending 的接收者类型。
        //
        // .thenByDescending { it.readCount }
        //   第二排序键:阅读量高的排前面(同为置顶或同为非置顶时按此排序)。
        //
        // 组合效果:
        //   [置顶且阅读量高] → [置顶且阅读量低] → [非置顶且阅读量高] → [非置顶且阅读量低]
        val displayList: List<News> = FakeNewsData.newsList.sortedWith(
            compareByDescending<News> { it.isTop }
                .thenByDescending { it.readCount }
        )

        // ═══════════════════════════════════════════════════════════════
        // ③ 装配 RecyclerView(与 Day04 逻辑一致,只是 context 换法)
        // ═══════════════════════════════════════════════════════════════
        //
        // LayoutManager:决定 item 的排列方式。LinearLayoutManager = 竖向单列。
        //   requireContext() 拿宿主 Activity 的 Context —— Fragment 类没有直接
        //   实现 Context,必须走宿主。
        recyclerView.layoutManager = LinearLayoutManager(requireContext())

        // Adapter + 点击回调(Day02 NewsAdapter 已经支持传 lambda 作为点击监听):
        //   NewsAdapter(list) { news -> ... } 里的 news 就是被点击的新闻实体
        recyclerView.adapter = NewsAdapter(displayList) { news ->
            // 点击某条新闻 → 用 Day04 的 companion object 工厂方法造 Intent,再跳转
            //   startActivity 是 Fragment 从父类继承的方法,内部会转发到宿主 Activity
            //   requireContext() 保证 Context 非空(context 是可空的,直接用会有 !! 感叹号)
            startActivity(NewsDetailActivity.newIntent(requireContext(), news))
        }
    }
}