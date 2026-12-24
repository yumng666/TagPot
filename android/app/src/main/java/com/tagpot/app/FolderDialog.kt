package com.tagpot.app

import android.app.Dialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.tagpot.app.databinding.DialogFolderBinding
import java.util.concurrent.Executors

/**
 * 电脑端文件夹选择（与电脑端左侧树一致）：
 * - 点文件夹行 = 选中该文件夹，自动退出选择并回到图库显示它
 * - 点右侧箭头 = 就地展开 / 收起子文件夹（不退出；没有子文件夹的不显示箭头、也不展开）
 * - 打开时自动展开到上次选中的文件夹并滚动到它（记忆选择）
 * - 子文件夹排序与电脑端一致（修改时间新的在前，同时间按名称）
 */
class FolderDialog(
    private val act: AppCompatActivity,
    private val api: Api,
    private val roots: List<Folder>,
    startPath: String,
    private val onPick: (Folder) -> Unit
) {
    private val dialog = Dialog(act)
    private val b = DialogFolderBinding.inflate(act.layoutInflater)
    private val io = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    private var selectedPath = startPath
    private val expanded = HashSet<String>()
    private val childrenCache = HashMap<String, List<Folder>>()
    private val noDirs = HashSet<String>()            // 实测没有子文件夹的路径
    private val loadingPaths = HashSet<String>()
    private val loadTokens = HashMap<String, Int>()
    private var loadSeq = 0
    private var query = ""
    private var selectedRowView: View? = null

    private data class Row(
        val folder: Folder,
        val depth: Int,
        val hasChildren: Boolean,
        val isExpanded: Boolean,
        val isLoading: Boolean,
        val isSelected: Boolean
    )

    private fun dp(v: Int): Int = (v * act.resources.displayMetrics.density).toInt()

    fun show() {
        dialog.setContentView(b.root)
        dialog.window?.let { w ->
            w.setLayout((act.resources.displayMetrics.widthPixels * 0.94f).toInt(), ViewGroup.LayoutParams.WRAP_CONTENT)
            w.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        }
        dialog.show()
        b.fTitle.text = I18n.t("folders")
        b.fSearch.hint = I18n.t("searchPh")
        b.fClose.setOnClickListener { dialog.dismiss() }
        b.fSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                query = s?.toString() ?: ""
                render()
            }
        })
        render()
        // 记忆选择：展开到上次选中的文件夹，让它可见并被高亮
        val root = roots.firstOrNull { pathStartsWith(selectedPath, it.path) } ?: roots.firstOrNull()
        if (root != null) expandChain(root.path, selectedPath)
    }

    /** 一次拉完 root 到 target 各级祖先的目录并展开（不含 target 自身），最后滚动到选中项。 */
    private fun expandChain(rootPath: String, target: String) {
        val chain = ArrayList<String>()
        chain.add(rootPath)
        if (pathStartsWith(target, rootPath) && !target.equals(rootPath, ignoreCase = true)) {
            val rParts = rootPath.replace('\\', '/').trimEnd('/').split('/').filter { it.isNotEmpty() }
            val tParts = target.replace('\\', '/').trimEnd('/').split('/').filter { it.isNotEmpty() }
            if (tParts.size > rParts.size) {
                val sep = if (target.contains('\\')) '\\' else '/'
                var cur = rootPath.trimEnd('\\', '/')
                for (i in rParts.size until tParts.size - 1) {
                    cur = cur + sep + tParts[i]
                    chain.add(cur)
                }
            }
        }
        io.execute {
            val loaded = ArrayList<Pair<String, List<Folder>>>()
            for (p in chain) {
                try {
                    val d = api.getJson("/api/dirs?path=" + Api.enc(p))
                    loaded.add(p to sortDirsNewest(parseFolders(d.arr("dirs"))))
                } catch (_: Exception) {
                }
            }
            main.post {
                for ((p, list) in loaded) {
                    childrenCache[p] = list
                    if (list.isEmpty()) {
                        noDirs.add(p)
                        expanded.remove(p)
                    } else {
                        expanded.add(p)
                    }
                }
                render()
                scrollToSelected()
            }
        }
    }

    private fun scrollToSelected() {
        b.fScroll.post {
            val v = selectedRowView ?: return@post
            b.fScroll.scrollTo(0, maxOf(0, v.top - dp(8)))
        }
    }

    private fun hasChildren(f: Folder): Boolean {
        if (noDirs.contains(f.path)) return false
        if (childrenCache.containsKey(f.path)) return childrenCache[f.path]!!.isNotEmpty()
        return f.hasDirs
    }

    /** 点文件夹行：选中并退出选择，回到图库显示选择的文件夹。 */
    private fun choose(f: Folder) {
        selectedPath = f.path
        onPick(f)
        dialog.dismiss()
    }

    /** 点箭头：展开 / 收起；展开时按需拉取子文件夹（返回空则不再展开）。 */
    private fun toggle(path: String) {
        if (expanded.contains(path)) {
            expanded.remove(path)
            render()
            return
        }
        expand(path, focus = true)
    }

    private fun expand(path: String, focus: Boolean) {
        val cached = childrenCache[path]
        if (cached != null) {
            if (cached.isNotEmpty()) expanded.add(path) else noDirs.add(path)
            render()
            return
        }
        if (loadingPaths.contains(path)) return
        loadingPaths.add(path)
        if (focus) b.fNote.text = I18n.t("loading")
        render()
        val token = ++loadSeq
        loadTokens[path] = token
        io.execute {
            try {
                val d = api.getJson("/api/dirs?path=" + Api.enc(path))
                // 排序与电脑端一致：mtime 新的在前，其次按名称
                val list = sortDirsNewest(parseFolders(d.arr("dirs")))
                main.post {
                    loadingPaths.remove(path)
                    if (loadTokens[path] != token) return@post
                    childrenCache[path] = list
                    if (list.isEmpty()) {
                        // 里面没有子文件夹：不展开
                        noDirs.add(path)
                        expanded.remove(path)
                        if (query.isBlank()) b.fNote.text = I18n.t("noSub")
                    } else {
                        expanded.add(path)
                        if (query.isBlank()) b.fNote.text = ""
                    }
                    render()
                }
            } catch (e: Exception) {
                main.post {
                    loadingPaths.remove(path)
                    if (loadTokens[path] != token) return@post
                    b.fNote.text = e.message ?: ""
                    render()
                }
            }
        }
    }

    private fun collectRows(f: Folder, depth: Int, out: MutableList<Row>) {
        val hc = hasChildren(f)
        val isOpen = expanded.contains(f.path)
        out.add(Row(f, depth, hc, isOpen, loadingPaths.contains(f.path), selectedPath == f.path))
        if (isOpen) {
            childrenCache[f.path]?.forEach { collectRows(it, depth + 1, out) }
        }
    }

    private fun allKnownFolders(): List<Folder> {
        val out = ArrayList<Folder>()
        fun walk(f: Folder) {
            out.add(f)
            childrenCache[f.path]?.forEach { walk(it) }
        }
        roots.forEach { walk(it) }
        return out
    }

    private fun render() {
        b.fList.removeAllViews()
        selectedRowView = null
        b.fPath.text = selectedPath
        b.fPath.visibility = if (selectedPath.isEmpty()) View.GONE else View.VISIBLE
        val q = query.trim().lowercase()
        if (q.isNotEmpty()) {
            val hits = allKnownFolders().filter { it.name.lowercase().contains(q) }
            b.fNote.text = if (hits.isEmpty()) I18n.t("noMatch") else ""
            hits.forEach { f ->
                b.fList.addView(buildRow(Row(f, 0, false, false, false, selectedPath == f.path), isSearch = true))
            }
            return
        }
        val rows = ArrayList<Row>()
        roots.forEach { collectRows(it, 0, rows) }
        rows.forEach { r ->
            val v = buildRow(r, isSearch = false)
            if (r.isSelected) selectedRowView = v
            b.fList.addView(v)
        }
    }

    private fun buildRow(row: Row, isSearch: Boolean): View {
        val f = row.folder
        val line = LinearLayout(act)
        line.orientation = LinearLayout.HORIZONTAL
        line.gravity = Gravity.CENTER_VERTICAL
        line.setPadding(dp(8) + if (isSearch) 0 else row.depth * dp(18), 0, dp(2), 0)
        line.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(42))
        line.setBackgroundResource(if (row.isSelected) R.drawable.bg_tree_selected else R.drawable.bg_row_ripple)
        line.isClickable = true
        line.setOnClickListener {
            if (isSearch) {
                query = ""
                b.fSearch.setText("")
            }
            choose(f)
        }

        val icon = ImageView(act)
        icon.setImageResource(R.drawable.ic_folder)
        icon.layoutParams = LinearLayout.LayoutParams(dp(20), dp(20))
        line.addView(icon)

        val tv = TextView(act)
        tv.text = f.name
        tv.textSize = 13.5f
        tv.setSingleLine(true)
        tv.ellipsize = TextUtils.TruncateAt.MIDDLE
        tv.setTextColor(ContextCompat.getColor(act, if (row.isSelected) R.color.blue_700 else R.color.ink))
        if (row.isSelected) tv.setTypeface(null, Typeface.BOLD)
        val lp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        lp.leftMargin = dp(9)
        tv.layoutParams = lp
        line.addView(tv)

        if (row.isLoading) {
            val ld = TextView(act)
            ld.text = "…"
            ld.textSize = 13f
            ld.gravity = Gravity.CENTER
            ld.setTextColor(ContextCompat.getColor(act, R.color.ink_3))
            ld.layoutParams = LinearLayout.LayoutParams(dp(34), dp(42))
            line.addView(ld)
        } else if (row.hasChildren && !isSearch) {
            // 只有有子文件夹的才显示展开箭头；点箭头展开/收起，不退出选择
            val caret = TextView(act)
            caret.text = "›"
            caret.textSize = 20f
            caret.gravity = Gravity.CENTER
            caret.setTextColor(ContextCompat.getColor(act, if (row.isExpanded) R.color.blue_600 else R.color.ink_3))
            caret.layoutParams = LinearLayout.LayoutParams(dp(38), dp(42))
            caret.rotation = if (row.isExpanded) 90f else 0f
            caret.isClickable = true
            caret.setOnClickListener {
                if (expanded.contains(f.path)) {
                    expanded.remove(f.path)
                    render()
                } else {
                    expand(f.path, focus = true)
                }
            }
            line.addView(caret)
        }
        return line
    }
}
