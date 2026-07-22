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
import androidx.recyclerview.widget.DividerItemDecoration      // 列表分隔线
import androidx.recyclerview.widget.LinearLayoutManager        // 线性布局管理器（垂直/水平列表）
import androidx.recyclerview.widget.RecyclerView               // 高性能可复用列表控件
import com.example.weathernewsapp.adapter.NewsAdapter          // 我们自己写的 Adapter
import com.example.weathernewsapp.data.FakeNewsData            // 我们自己写的假数据

/**
 * MainActivity —— App 的入口 Activity（启动页面）
 *
 * 继承自 AppCompatActivity：
 *   - AppCompat 系列会自动做旧版本兼容
 *   - 提供 Material Design 主题、ActionBar 等能力
 *   - Android Studio 默认新建 Empty Views Activity 就是它
 */
class MainActivity : AppCompatActivity() {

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

        // 1) 找到 XML 中声明的 RecyclerView（id=recyclerViewNews）
        //    findViewById<T>(id) 是 Kotlin 泛型写法，比 Java 的 (RecyclerView) findViewById() 更简洁
        val recyclerView = findViewById<RecyclerView>(R.id.recyclerViewNews)

        // 2) 设置 LayoutManager —— 决定 item 怎么排列
        //    LinearLayoutManager(this) 默认垂直方向（VERTICAL）
        //    → 参数 this = 当前 Context（Activity 本身就是 Context）
        //    → 如果不设置 LayoutManager，RecyclerView 什么都不显示！(最常见的坑)
        recyclerView.layoutManager = LinearLayoutManager(this)

        // 3) 设置 Adapter —— 把数据"喂"给列表
        //    NewsAdapter 是我们自己写的适配器（在 adapter/NewsAdapter.kt）
        //    FakeNewsData.newsList 是准备好的 8 条假新闻（在 data/FakeNewsData.kt）
        recyclerView.adapter = NewsAdapter(FakeNewsData.newsList)

        // 4) 添加分隔线装饰 —— 让每条新闻之间有一条细线
        //    DividerItemDecoration(context, orientation)
        //      - context：用于加载默认分隔线 drawable（?android:listDivider）
        //      - orientation：VERTICAL 表示"垂直列表用的水平分隔线"（分隔上下两个 item）
        //    这是 RecyclerView 的通用装饰机制，可以叠加多个
        recyclerView.addItemDecoration(
            DividerItemDecoration(this, DividerItemDecoration.VERTICAL)
        )

        // onCreate 到此结束
        // 后续 Activity 会自动进入 onStart → onResume 生命周期
    }
}