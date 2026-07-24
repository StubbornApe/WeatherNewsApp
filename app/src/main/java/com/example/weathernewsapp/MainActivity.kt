// ============================================================
// 包声明：告诉编译器这个类属于 com.example.weathernewsapp 包
// 包名要与项目结构、AndroidManifest 中的 package 一致
// ============================================================
package com.example.weathernewsapp

// ============================================================
// import 区：引入需要用到的类
// ============================================================
import android.os.Bundle                                       // 系统传递给 onCreate 的状态包
import androidx.activity.enableEdgeToEdge                      // 开启"边到边"显示（内容延伸到系统栏）
import androidx.appcompat.app.AppCompatActivity                // Activity 父类（兼容旧版本 API）
import androidx.core.view.ViewCompat                           // 兼容库，处理各版本 View 差异
import androidx.core.view.WindowInsetsCompat                   // 系统栏边距（状态栏/导航栏）
import androidx.recyclerview.widget.LinearLayoutManager        // 线性布局管理器（垂直/水平列表）
import androidx.recyclerview.widget.RecyclerView               // 高性能可复用列表控件
import com.example.weathernewsapp.adapter.NewsAdapter          // 我们自己写的 Adapter
import com.example.weathernewsapp.data.FakeNewsData            // 我们自己写的假数据
import com.example.weathernewsapp.model.News
import android.util.Log
/**
 * MainActivity —— App 的入口 Activity（启动页面）
 *
 * 继承自 AppCompatActivity：
 *   - AppCompat 系列会自动做旧版本兼容
 *   - 提供 Material Design 主题、ActionBar 等能力
 *   - Android Studio 默认新建 Empty Views Activity 就是它
 */
class MainActivity : AppCompatActivity() {

    private val TAG = "LC"
    /**
     * onCreate —— Activity 的第一个生命周期回调
     *
     * 触发时机：Activity 首次创建时（进入页面）
     * 主要职责：
     *   1) 调用父类实现
     *   2) 设置布局 setContentView
     *   3) 初始化 View、绑定数据、注册监听
     *
     * @param savedInstanceState 上次销毁前保存的状态（旋转屏幕、系统回收时会有值，正常首次进入为 null）
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        // 必须先调用父类，否则会崩溃
        super.onCreate(savedInstanceState)
        Log.d(TAG, "MainActivity -> onCreate")
        // 开启"边到边显示"（Android 15+ 推荐做法）
        //   - 内容可以延伸到状态栏、导航栏区域
        //   - 视觉上更沉浸
        //   - 需要下面 setOnApplyWindowInsetsListener 配合处理内边距，避免被系统栏遮挡
        enableEdgeToEdge()

        // 加载 layout：将 activity_main.xml 作为当前 Activity 的界面
        //   - R.layout.activity_main 是编译器自动生成的资源 ID
        //   - 系统会 inflate 这个 XML，并把根 View 挂到 Activity 的 ContentFrameLayout 中
        setContentView(R.layout.activity_main)

        // ---- 处理系统栏 insets：给根布局加上等于状态栏/导航栏高度的 padding ----
        // ViewCompat.setOnApplyWindowInsetsListener 是兼容库封装的写法，
        // 会在系统栏变化（如旋转、显示/隐藏键盘）时回调 lambda。
        // 参数：
        //   1) 目标 View：找到根布局（id=main）
        //   2) lambda：接收 (view, insets)，返回 insets
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            // 取"系统栏"这一类的 insets（状态栏 + 导航栏 + Caption 栏）
            // WindowInsetsCompat.Type.systemBars() 返回一个整型 mask
            // getInsets(mask) 返回 Insets 对象，含 left/top/right/bottom 四个数值
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())

            // 把这四个方向的 insets 应用到根布局的 padding
            //   → 内容就不会被状态栏/导航栏遮挡
            //   → v 就是 lambda 传入的 View（根布局 main）
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)

            // 必须返回 insets，让事件继续向子 View 分发（否则子 View 收不到）
            insets
        }

        // ==================== 绑定 RecyclerView ====================

        // ============================================================
        // 步骤 ①:处理数据 —— 用"复合 Comparator"实现两级排序
        // ============================================================
        // 需求:
        //   优先级 1 -> 置顶新闻(isTop=true)排在最前
        //   优先级 2 -> 同为置顶或同为普通时,按阅读量从高到低排
        //
        // Kotlin 组合排序 API:
        //   compareByDescending<T> { key }   → 生成 Comparator<T>,按 key 降序
        //   .thenBy / .thenByDescending      → 前一级相等时的次级排序
        //
        // ⚠️ 布尔比较规则:true > false(Boolean 实现了 Comparable)
        //    所以 compareByDescending { it.isTop } 会把 true 放前面 ✅
        //
        // sortedWith(comparator) 与 sortedBy { key } 的区别:
        //   - sortedBy 只能按一个 key 单级排序
        //   - sortedWith 接收 Comparator,支持任意复合规则
        val displayList = FakeNewsData.newsList
            .sortedWith(
                compareByDescending<News> { it.isTop }        // 一级:置顶(true) 排前
                    .thenByDescending { it.readCount }        // 二级:阅读量降序
            )

        // ============================================================
        // 步骤 ②:日志验证排序结果
        // ============================================================
        // Log.d(tag, msg) 是 Android 系统日志,可在 Android Studio 底部
        //   Logcat 面板过滤 "Day03" 查看
        // take(3) 取前 3 条,map { it.title } 取标题拼成 List<String>
        android.util.Log.d("Day03", "Top3 = ${displayList.take(3).map { it.title }}")

        // ============================================================
        // 步骤 ③:绑定到 RecyclerView
        // ============================================================
        // findViewById<T>(id) 是 Kotlin 泛型版本,不用像 Java 那样强转
        val recyclerView = findViewById<RecyclerView>(R.id.recyclerViewNews)
        // 必须给 RecyclerView 设置 LayoutManager,否则界面空白
        //   LinearLayoutManager  = 线性列表(默认竖向,横向要传 HORIZONTAL)
        //   GridLayoutManager    = 网格
        //   StaggeredGridLayoutManager = 瀑布流
        recyclerView.layoutManager = LinearLayoutManager(this)
        // 把 Adapter 挂上去,RecyclerView 就会开始渲染
        recyclerView.adapter = NewsAdapter(displayList) { news ->
            // ⭐ 用 companion object 里的启动器,一行搞定
            startActivity(NewsDetailActivity.newIntent(this, news))
        }

        // onCreate 到此结束
        // 后续 Activity 会自动进入 onStart → onResume 生命周期
    }

    override fun onStart()   { super.onStart();   Log.d(TAG, "MainActivity -> onStart") }
    override fun onResume()  { super.onResume();  Log.d(TAG, "MainActivity -> onResume") }
    override fun onPause()   { super.onPause();   Log.d(TAG, "MainActivity -> onPause") }
    override fun onStop()    { super.onStop();    Log.d(TAG, "MainActivity -> onStop") }
    override fun onRestart() { super.onRestart(); Log.d(TAG, "MainActivity -> onRestart") }
    override fun onDestroy() { super.onDestroy(); Log.d(TAG, "MainActivity -> onDestroy") }
}