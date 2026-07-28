package com.example.weathernewsapp

// ============ import 分区(按 Android 官方约定:android → androidx → 第三方 → 项目) ============
import android.os.Bundle                                            // Activity 状态保存/恢复入参
import androidx.activity.enableEdgeToEdge                           // Android 15+ 边到边模式(3.8 节)
import androidx.core.view.ViewCompat                                // WindowInsets 兼容 API
import androidx.core.view.WindowInsetsCompat                        // 系统栏 Inset 类型枚举
import androidx.navigation.fragment.NavHostFragment                 // Navigation:承载 Fragment 的宿主
import androidx.navigation.ui.setupWithNavController                // NavigationUI 扩展函数:一行绑定 BottomNav
import com.example.weathernewsapp.common.LifecycleLoggingActivity   // 生命周期日志基类(day05 抽取)
import com.google.android.material.bottomnavigation.BottomNavigationView  // Material 底部导航栏

/**
 * ═══════════════════════════════════════════════════════════════════════════
 * MainActivity —— App 的宿主 Activity
 * ═══════════════════════════════════════════════════════════════════════════
 *
 * 【今日角色变化(vs Day04)】
 *   Day04:自己 findViewById RecyclerView + 装 NewsAdapter + 处理点击跳转
 *   Day05:所有列表逻辑迁到 NewsFragment,本类只负责两件事——
 *          ① 装载 NavHostFragment
 *          ② 把 BottomNavigationView 与 NavController 绑定
 *
 * 【继承 LifecycleLoggingActivity 的意义】
 *   - 免写 7 个 onXxx 回调,日志自动打印(Logcat 过滤 "LC" 可见)
 *   - 类名由基类通过 `this::class.java.simpleName` 自动获取,
 *     日志会显示 "MainActivity -> onCreate"
 *
 * 【为什么 MainActivity 只做宿主?】
 *   遵循单一职责原则:Activity 负责"应用外壳"(状态栏、底部导航、
 *   NavHost),Fragment 负责"每个业务页面"。这样后续新增业务页时,
 *   只需要建新 Fragment + 在 nav_graph 加一个 destination,
 *   不用改 MainActivity。
 * ═══════════════════════════════════════════════════════════════════════════
 */
class MainActivity : LifecycleLoggingActivity() {

    /**
     * Activity 唯一生命周期入口。
     * 注意:由于继承了 LifecycleLoggingActivity,基类已经在 super.onCreate
     * 里打印过日志,这里就不用再写 Log.d 了。
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        // ═══════════════════════════════════════════════════════════════
        // ① enableEdgeToEdge() —— 开启"沉浸式"边到边模式
        // ═══════════════════════════════════════════════════════════════
        //   等价于旧 API:
        //     window.setDecorFitsSystemWindows(false)
        //     WindowCompat.setDecorFitsSystemWindows(window, false)
        //   开启后:
        //     · 状态栏 / 导航栏变透明,内容延伸到全屏
        //     · Android 15 之后是**默认行为**,不主动 opt-in 也会强制开启
        //   ⚠️ 必须在 super.onCreate 之前调用(Activity 主题相关),否则不生效。
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)          // ⚠️ 必须先调 super,保证基类日志、
                                                    //     ViewModel、SavedState 正常初始化
        setContentView(R.layout.activity_main)      // 加载 3.3 节创建的宿主布局

        // ═══════════════════════════════════════════════════════════════
        // ② 给 BottomNav 加 padding,避免被系统导航条遮挡
        // ═══════════════════════════════════════════════════════════════
        //
        // 【WindowInsets 是什么?】
        //   系统告诉 App "你的 View 上下左右分别有多少 dp 被系统 UI(状态栏、
        //   导航栏、输入法)占用"的元数据。
        //
        // 【setOnApplyWindowInsetsListener 的作用】
        //   注册一个回调,系统在 dispatch WindowInsets 时会传给我们,
        //   由我们决定如何"消费"这些 inset(通常是加 padding 或 margin)。
        //
        // 【Type.systemBars()】
        //   同时包含状态栏 + 导航栏。三指手势条也算在导航栏里。
        //
        // 【为什么只加左右 + 底部 padding,不加顶部?】
        //   BottomNav 在屏幕底部,只有下方会被导航栏遮挡,左右可能被曲面屏
        //   或折叠屏侧边遮挡,而顶部不需要给状态栏让位。
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.bottomNav)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            // 保留 View 原有的 top padding,只覆盖 left/right/bottom
            v.setPadding(bars.left, v.paddingTop, bars.right, bars.bottom)
            insets   // 返回原 insets(不 consume,允许子 View 继续接收)
        }

        // ═══════════════════════════════════════════════════════════════
        // ③ 给 NavHost 加顶部 padding,避免 Fragment 顶部内容被状态栏挡住
        // ═══════════════════════════════════════════════════════════════
        //   可选步骤:如果 Fragment 顶部就是列表且不介意穿透到状态栏(比如
        //   希望滚动内容从状态栏后面滑过),就不需要这段。
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.navHostFragment)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(v.paddingLeft, bars.top, v.paddingRight, v.paddingBottom)
            insets
        }

        // ═══════════════════════════════════════════════════════════════
        // ④ 拿到 NavHostFragment 实例 → 再拿 NavController
        // ═══════════════════════════════════════════════════════════════
        //
        // 为什么不能直接 findViewById<FragmentContainerView>(id).navController?
        //   FragmentContainerView 只是"外壳 View",真正的 Fragment 实例由
        //   FragmentManager 管理。想拿 NavController,必须先从 FragmentManager
        //   拿到里面的 NavHostFragment,再取它的 navController。
        //
        // as NavHostFragment:
        //   findFragmentById 返回的是 Fragment?(可空、且是父类型),
        //   我们已经知道它就是 NavHostFragment,所以用非空强转 as。
        //   ⚠️ 如果 activity_main.xml 里 android:name 写错(不是
        //      androidx.navigation.fragment.NavHostFragment),这行会
        //      抛 ClassCastException,是个常见坑。
        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.navHostFragment) as NavHostFragment

        // 每个 NavHost 对应一个 NavController(导航控制器)。
        // NavController 提供:
        //   - navigate(destId)  跳转
        //   - popBackStack()    退栈
        //   - currentDestination 观察当前所在页面
        val navController = navHostFragment.navController

        // ═══════════════════════════════════════════════════════════════
        // ⑤ 一行绑定 BottomNav ↔ NavController
        // ═══════════════════════════════════════════════════════════════
        //
        // setupWithNavController 内部做的三件事(读源码 NavigationUI.kt):
        //   1. bottomNav.setOnItemSelectedListener { item ->
        //        onNavDestinationSelected(item, navController)  // 按 item id 跳转
        //      }
        //   2. navController.addOnDestinationChangedListener { _, dest, _ ->
        //        bottomNav.menu.findItem(dest.id)?.isChecked = true  // 同步选中态
        //      }
        //   3. bottomNav.setOnItemReselectedListener { /* 默认拦截,防止重复切换 */ }
        //
        // 换句话说:点 Tab → 切 Fragment;切 Fragment(比如深链/代码 navigate) →
        // 更新 Tab 高亮。⭐ 全靠 menu item id 与 nav_graph destination id 相同来匹配。
        findViewById<BottomNavigationView>(R.id.bottomNav)
            .setupWithNavController(navController)
    }
}