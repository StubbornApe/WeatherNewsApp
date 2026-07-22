// ============================================================
// 包声明：位于 adapter 子包下
// 建议按功能分包：model / data / adapter / ui / repository / viewmodel …
// ============================================================
package com.example.weathernewsapp.adapter

// ============================================================
// import 区：本文件使用到的类
// ============================================================
import android.view.LayoutInflater                          // 把 XML 布局"实例化"为 View 树的工具
import android.view.View                                    // Android 所有 UI 组件的基类
import android.view.ViewGroup                               // View 的容器（父布局），如 RecyclerView
import android.widget.TextView                              // 文本控件
import androidx.recyclerview.widget.RecyclerView            // 列表控件本体（含 Adapter/ViewHolder 定义）
import com.example.weathernewsapp.R                         // 编译期自动生成的资源索引（R.layout.xxx / R.id.xxx）
import com.example.weathernewsapp.model.News                // 我们自己写的数据类

/**
 * NewsAdapter —— 新闻列表适配器
 *
 * 职责：作为"数据 ↔ item 视图"之间的桥梁，告诉 RecyclerView：
 *   1) 一共多少条数据（getItemCount）
 *   2) 每条数据长什么样（onCreateViewHolder + item_news.xml）
 *   3) 如何把第 position 条数据填充到视图上（onBindViewHolder）
 *
 * 泛型 <NewsAdapter.NewsViewHolder>：
 *   告诉 RecyclerView：本 Adapter 使用的 ViewHolder 类型是 NewsViewHolder
 *
 * 构造参数：
 *   @param newsList 需要展示的新闻列表；`private val` 表示"仅本类可访问的只读成员"
 *     - private：只有 NewsAdapter 内部可见（外部拿不到，但可以通过 Adapter 提供的方法间接操作）
 *     - val：不可变引用（列表本身不能替换成别的 List，但元素本身可修改；如需替换请写 var + notifyDataSetChanged）
 */
class NewsAdapter(
    private val newsList: List<News>
) : RecyclerView.Adapter<NewsAdapter.NewsViewHolder>() {

    // ============================================================
    // 1) ViewHolder：缓存 item 中的子 View 引用
    //    —— 每个 item 布局对应一个 ViewHolder 实例
    //    —— findViewById 只在 ViewHolder 创建时调用一次，之后复用
    //    —— 这就是 RecyclerView 比 ListView 性能好的核心：无需每次 getView 都 findViewById
    // ============================================================
    class NewsViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        // itemView 就是 inflate 出来的 item_news.xml 根布局 (ConstraintLayout)
        // 通过 findViewById 拿到 3 个子 TextView 的引用并缓存下来
        val tvTitle:   TextView = itemView.findViewById(R.id.tvTitle)   // 新闻标题
        val tvSummary: TextView = itemView.findViewById(R.id.tvSummary) // 摘要
        val tvMeta:    TextView = itemView.findViewById(R.id.tvMeta)    // 作者·时间
        // 注意：这里没有 ivCover，因为暂时用不到图片；后面接入 Glide 时再加
    }

    // ============================================================
    // 2) onCreateViewHolder —— 创建新的 ViewHolder
    //
    //    RecyclerView 何时调用？
    //      - 首次显示、以及缓存池中没有可用 ViewHolder 时
    //      - 通常只在滚动初期调用几次，之后就复用现有 ViewHolder
    //
    //    参数：
    //      parent   —— 即 RecyclerView 本身，作为父容器传入用于 inflate 时测量
    //      viewType —— 多种 item 类型时用来区分（本例只有一种，忽略即可）
    // ============================================================
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NewsViewHolder {
        // 把 item_news.xml 实例化为 View 对象
        //   LayoutInflater.from(parent.context) 拿到 inflater
        //     - parent.context 通常就是 Activity 的 Context
        //   inflate(R.layout.item_news, parent, false)
        //     - 第1参数：layout 资源 ID
        //     - 第2参数：parent，作用是"用父容器的 LayoutParams 来测量子 View 尺寸"
        //     - 第3参数：attachToRoot=false，一定要写 false！
        //       因为 RecyclerView 会自己负责把 item 加到列表中，此处不要提前加
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_news, parent, false)

        // 用 inflate 出的 view 创建一个 NewsViewHolder 并返回
        return NewsViewHolder(view)
    }

    // ============================================================
    // 3) onBindViewHolder —— 把第 position 条数据绑定到给定 ViewHolder
    //
    //    RecyclerView 何时调用？
    //      - item 首次进入屏幕
    //      - 滚动时复用 ViewHolder 显示新数据
    //
    //    注意事项：
    //      - 这里应尽量"轻"：只做取数据 → 赋值 UI，不做耗时操作（如网络、复杂计算）
    //      - 每次都会覆盖上一次的数据，所以别用 += 之类的累加写法
    //
    //    参数：
    //      holder   —— 复用的 ViewHolder（可能是新创建的，也可能是从缓存池取出的）
    //      position —— 当前 item 在列表中的位置（0-based）
    // ============================================================
    override fun onBindViewHolder(holder: NewsViewHolder, position: Int) {
        // 从数据列表中取出对应位置的 News 对象
        val news = newsList[position]

        // 把数据字段分别赋值到 3 个 TextView
        //   holder.tvTitle.text = ... 是 Kotlin 属性赋值语法，
        //   等价于 Java 的 holder.tvTitle.setText(...)
        holder.tvTitle.text   = news.title
        holder.tvSummary.text = news.summary

        // 字符串模板："${...}" 会把变量拼进字符串
        //   例如 author="新华社"，time="2 小时前" → "新华社 · 2 小时前"
        holder.tvMeta.text    = "${news.author} · ${news.time}"

        // 【进阶提示】如果要给整条 item 添加点击事件，可以这样写：
        //   holder.itemView.setOnClickListener {
        //       // 使用 news.id / news.title 等做后续动作，如跳转详情页
        //   }
    }

    // ============================================================
    // 4) getItemCount —— 告诉 RecyclerView 一共有多少条数据
    //    这个值决定滚动条比例、position 范围、footer 位置等
    // ============================================================
    override fun getItemCount(): Int = newsList.size
    // 上面用了 Kotlin 的"单表达式函数"写法（= 号 + 表达式，无 return）
    // 等价于：
    //   override fun getItemCount(): Int {
    //       return newsList.size
    //   }
}