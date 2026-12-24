package com.tagpot.app

import android.animation.ValueAnimator
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.DocumentsContract
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import com.tagpot.app.databinding.ActivityMainBinding
import com.tagpot.app.databinding.DialogManualBinding
import com.tagpot.app.databinding.ItemTileBinding
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private lateinit var b: ActivityMainBinding
    private val io = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    private var mode = "remote"                 // remote | local
    private var api: Api? = null
    private var roots: List<Folder> = emptyList()
    private var curFolder = ""
    private var curName = ""
    private var dirs: List<Folder> = emptyList()
    private val items = ArrayList<GridItem>()
    private val adapter = TileAdapter()
    private var reqSeq = 0
    private var firstResume = true
    private var localFolderName = ""

    private val scanLauncher = registerForActivityResult(ScanContract()) { result ->
        val contents = result?.contents
        if (contents.isNullOrBlank()) return@registerForActivityResult
        val saved = Prefs.conn(this)
        val conn = parseConn(contents, saved?.port ?: 8765, saved?.token ?: "")
        if (conn == null) {
            toast(I18n.t("badQr"))
            return@registerForActivityResult
        }
        connectWith(conn)
    }

    /** 本机相册：手动用系统文件夹选择器挑一个手机文件夹（不扫描整机相册） */
    private val folderPicker = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri == null) return@registerForActivityResult
        try {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: Exception) {
        }
        Prefs.setLocalTree(this, uri.toString())
        localFolderName = ""
        if (mode == "local") loadLocal()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        I18n.init(this)
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)

        b.grid.layoutManager = GridLayoutManager(this, 2)
        b.grid.adapter = adapter

        b.langBtn.setOnClickListener { onLangClick() }
        b.phoneBtn.setOnClickListener { showManualDialog() }
        b.modeRemote.setOnClickListener { switchMode("remote") }
        b.modeLocal.setOnClickListener { switchMode("local") }
        b.folderBtn.setOnClickListener { onFolderBtn() }
        b.refreshBtn.setOnClickListener { refresh() }
        b.btnScan.setOnClickListener { onPrimaryAction() }
        b.btnManual.setOnClickListener { showManualDialog() }

        applyTexts()
        val conn = Prefs.conn(this)
        if (conn != null) connectWith(conn) else showEmpty(I18n.t("notConnected"), I18n.t("notConnectedHint"), true)
    }

    override fun onResume() {
        super.onResume()
        if (firstResume) {
            firstResume = false
            return
        }
        // 从详情页回来：刷新当前列表（缩略图缓存已按 key 命中）
        if (mode == "remote" && api != null && curFolder.isNotEmpty()) reloadFolder(curFolder, false)
        if (mode == "local" && items.isNotEmpty()) adapter.notifyDataSetChanged()
    }

    /* ------------------------------------------------------------ 文案 / 语言 */
    private fun applyTexts() {
        b.modeRemote.text = I18n.t("modeRemote")
        b.modeLocal.text = I18n.t("modeLocal")
        b.btnScan.text = I18n.t("scan")
        b.btnManual.text = I18n.t("manual")
        styleLang()
        updateModeUi()
    }

    private fun styleLang() {
        val blue = ContextCompat.getColor(this, R.color.blue_600)
        val gray = ContextCompat.getColor(this, R.color.ink_3)
        val s = SpannableString("文/A")
        s.setSpan(ForegroundColorSpan(if (I18n.lang == "zh") blue else gray), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        s.setSpan(ForegroundColorSpan(gray), 1, 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        s.setSpan(ForegroundColorSpan(if (I18n.lang == "en") blue else gray), 2, 3, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        b.langPair.text = s
        b.langCap.text = if (I18n.lang == "zh") "中文" else "English"
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private val langRevert = Runnable {
        animateLangWidth(dp(46))
        b.langCap.animate().alpha(0f).setDuration(120).start()
        b.langPair.animate().alpha(1f).setDuration(150).start()
        b.langBtn.setBackgroundResource(R.drawable.bg_lang)
    }

    private fun animateLangWidth(target: Int) {
        val from = b.langBtn.layoutParams.width
        if (from <= 0) {
            val lp = b.langBtn.layoutParams
            lp.width = target
            b.langBtn.layoutParams = lp
            return
        }
        val anim = ValueAnimator.ofInt(from, target)
        anim.duration = 300
        anim.interpolator = DecelerateInterpolator()
        anim.addUpdateListener { v ->
            val lp = b.langBtn.layoutParams
            lp.width = v.animatedValue as Int
            b.langBtn.layoutParams = lp
        }
        anim.start()
    }

    private fun onLangClick() {
        I18n.toggle(this)
        applyTexts()
        // 就地展开胶囊显示当前语言 1s 后回弹
        b.langBtn.removeCallbacks(langRevert)
        b.langBtn.setBackgroundResource(R.drawable.bg_lang_pill)
        b.langPair.animate().alpha(0f).setDuration(120).start()
        b.langCap.alpha = 0f
        b.langCap.animate().alpha(1f).setDuration(160).start()
        animateLangWidth(dp(92))
        b.langBtn.postDelayed(langRevert, 1000)
        // 动态文案
        updateModeUi()
        if (items.isEmpty()) {
            if (mode == "remote") {
                if (api == null) showEmpty(I18n.t("notConnected"), I18n.t("notConnectedHint"), true)
                else if (curFolder.isNotEmpty()) showEmpty(I18n.t("noImages"), I18n.t("noImagesHint"), false)
            } else {
                showLocalEmpty()
            }
        }
        adapter.notifyDataSetChanged()
    }

    /* ------------------------------------------------------------ 顶部状态 */
    private fun updateModeUi() {
        val remote = mode == "remote"
        setChip(b.modeRemote, remote)
        setChip(b.modeLocal, !remote)
        b.localSub.visibility = View.GONE
        if (remote) {
            val connected = api != null
            b.folderBar.visibility = if (connected) View.VISIBLE else View.GONE
            if (connected) {
                b.folderName.text = curName
                b.folderPath.text = curFolder
            }
            b.phoneBtn.alpha = if (connected) 1f else 0.85f
        } else {
            // 本机相册：显示用户选定的文件夹（未选时提示去选）
            val tree = Prefs.localTree(this)
            b.folderBar.visibility = View.VISIBLE
            b.folderName.text = when {
                tree.isEmpty() -> I18n.t("localFolderNone")
                localFolderName.isNotEmpty() -> localFolderName
                else -> I18n.t("loading")
            }
            b.folderPath.text = if (tree.isEmpty()) I18n.t("localPickHint") else I18n.t("localSub", items.size)
            b.phoneBtn.alpha = 0.85f
        }
    }

    private fun onFolderBtn() {
        if (mode == "local") folderPicker.launch(null) else openFolderDialog()
    }

    private fun onPrimaryAction() {
        if (mode == "local") folderPicker.launch(null) else launchScan()
    }

    private fun showLocalEmpty() {
        val tree = Prefs.localTree(this)
        showEmpty(
            I18n.t(if (tree.isEmpty()) "localFolderNone" else "localEmpty"),
            I18n.t(if (tree.isEmpty()) "localPickHint" else "localEmptyHint"),
            false
        )
        b.btnScan.visibility = View.VISIBLE
        b.btnScan.text = I18n.t("pickLocalFolder")
        b.btnManual.visibility = View.GONE
    }

    private fun setChip(tv: TextView, on: Boolean) {
        tv.setBackgroundResource(if (on) R.drawable.bg_chip_on else R.drawable.bg_chip)
        tv.setTextColor(ContextCompat.getColor(this, if (on) R.color.blue_700 else R.color.ink_2))
    }

    private fun showEmpty(title: String, hint: String, showConnectBtns: Boolean) {
        b.emptyBox.visibility = View.VISIBLE
        b.emptyTitle.text = title
        b.emptyHint.text = hint
        b.emptyHint.visibility = if (hint.isEmpty()) View.GONE else View.VISIBLE
        b.btnScan.visibility = if (showConnectBtns) View.VISIBLE else View.GONE
        b.btnManual.visibility = if (showConnectBtns) View.VISIBLE else View.GONE
        if (showConnectBtns) b.btnScan.text = I18n.t("scan")
    }

    private fun hideEmpty() {
        b.emptyBox.visibility = View.GONE
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }

    /* ------------------------------------------------------------ 连接电脑 */
    private fun launchScan() {
        val opts = ScanOptions()
            .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
            .setPrompt(I18n.t("scan"))
            .setBeepEnabled(false)
            .setOrientationLocked(false)
            .setCaptureActivity(PortraitCaptureActivity::class.java)
            .setBarcodeImageEnabled(false)
        try {
            scanLauncher.launch(opts)
        } catch (e: Exception) {
            toast(I18n.t("connectFail", e.message ?: ""))
        }
    }

    private fun connectWith(conn: Conn) {
        Prefs.setConn(this, conn)
        api = Api(conn)
        mode = "remote"
        items.clear()
        adapter.notifyDataSetChanged()
        updateModeUi()
        showEmpty(I18n.t("connecting"), "", false)
        val seq = ++reqSeq
        io.execute {
            try {
                val st = api!!.getJson("/api/state")
                val rs = parseRoots(st)
                if (rs.isEmpty()) {
                    main.post { if (seq == reqSeq) { api = null; updateModeUi(); showEmpty(I18n.t("noRoots"), I18n.t("noRootsHint"), false) } }
                    return@execute
                }
                var target = Prefs.lastFolder(this)
                if (target.isEmpty()) target = rs[0].path
                else if (rs.none { pathStartsWith(target, it.path) }) target = rs[0].path
                val data = api!!.getJson("/api/images?path=" + Api.enc(target))
                main.post {
                    if (seq != reqSeq) return@post
                    roots = rs
                    applyImages(data)
                }
            } catch (e: Exception) {
                main.post {
                    if (seq != reqSeq) return@post
                    api = null
                    updateModeUi()
                    showEmpty(I18n.t("connectFail", e.message ?: ""), I18n.t("notConnectedHint"), true)
                }
            }
        }
    }

    private fun reloadFolder(path: String, showLoading: Boolean) {
        val a = api ?: return
        if (showLoading) showEmpty(I18n.t("loading"), "", false)
        val seq = ++reqSeq
        io.execute {
            try {
                val data = a.getJson("/api/images?path=" + Api.enc(path))
                main.post { if (seq == reqSeq) applyImages(data) }
            } catch (e: Exception) {
                main.post { if (seq == reqSeq) { toast(I18n.t("loadFail", e.message ?: "")); updateModeUi() } }
            }
        }
    }

    private fun applyImages(data: org.json.JSONObject) {
        curFolder = data.str("path")
        curName = data.str("name")
        dirs = parseFolders(data.arr("dirs"))
        Prefs.setLastFolder(this, curFolder)
        items.clear()
        val arr = data.arr("images")
        for (i in 0 until arr.length()) {
            val jo = arr.optJSONObject(i) ?: continue
            val p = jo.str("path")
            if (p.isEmpty()) continue
            items.add(
                GridItem(
                    key = p,
                    title = jo.str("name"),
                    path = p,
                    w = jo.optInt("w", 0),
                    h = jo.optInt("h", 0),
                    size = jo.optLong("size", 0),
                    ctime = jo.optLong("ctime", 0),
                    format = extFormat(p)
                )
            )
        }
        adapter.notifyDataSetChanged()
        if (items.isEmpty()) {
            b.folderBar.visibility = View.VISIBLE
            b.folderName.text = curName
            b.folderPath.text = curFolder
            showEmpty(I18n.t("noImages"), I18n.t("noImagesHint"), false)
        } else {
            hideEmpty()
        }
        updateModeUi()
    }

    private fun refresh() {
        if (mode == "remote") {
            val a = api
            if (a == null) {
                val c = Prefs.conn(this)
                if (c != null) connectWith(c) else showEmpty(I18n.t("notConnected"), I18n.t("notConnectedHint"), true)
            } else if (curFolder.isNotEmpty()) {
                reloadFolder(curFolder, false)
            }
        } else {
            loadLocal()
        }
    }

    private fun openFolderDialog() {
        val a = api ?: return
        if (roots.isEmpty()) return
        FolderDialog(this, a, roots, if (curFolder.isEmpty()) roots[0].path else curFolder) { f ->
            mode = "remote"
            reloadFolder(f.path, true)
        }.show()
    }

    private fun showManualDialog() {
        val saved = Prefs.conn(this)
        val dlgBinding = DialogManualBinding.inflate(layoutInflater)
        dlgBinding.mTitle.text = I18n.t("manualTitle")
        dlgBinding.mLblAddr.text = I18n.t("manualAddr")
        dlgBinding.mAddr.hint = I18n.t("manualAddrPh")
        dlgBinding.mLblPort.text = I18n.t("manualPort")
        dlgBinding.mLblToken.text = I18n.t("manualToken")
        dlgBinding.mToken.hint = I18n.t("manualTokenPh")
        dlgBinding.mPort.setText((saved?.port ?: 8765).toString())
        dlgBinding.mToken.setText(saved?.token ?: "")
        dlgBinding.mHint.text = I18n.t("manualHint")
        if (saved != null) {
            dlgBinding.mAddr.setText(saved.host)
            dlgBinding.mDisconnect.visibility = View.VISIBLE
            dlgBinding.mDisconnect.text = I18n.t("disconnect")
        }

        val dlg = AlertDialog.Builder(this)
            .setView(dlgBinding.root)
            .setNegativeButton(I18n.t("cancel"), null)
            .setPositiveButton(I18n.t("connect"), null)
            .create()
        dlg.show()
        dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val raw = dlgBinding.mAddr.text.toString().trim()
            if (raw.isEmpty()) {
                toast(I18n.t("manualInvalid"))
                return@setOnClickListener
            }
            val port = dlgBinding.mPort.text.toString().trim().toIntOrNull() ?: 8765
            val tok = dlgBinding.mToken.text.toString().trim()
            val conn = parseConn(raw, port, tok) ?: run {
                toast(I18n.t("manualInvalid"))
                return@setOnClickListener
            }
            dlg.dismiss()
            connectWith(conn)
        }
        dlgBinding.mDisconnect.setOnClickListener {
            dlg.dismiss()
            Prefs.clearConn(this)
            api = null
            roots = emptyList()
            curFolder = ""
            curName = ""
            items.clear()
            adapter.notifyDataSetChanged()
            updateModeUi()
            showEmpty(I18n.t("notConnected"), I18n.t("notConnectedHint"), true)
        }
    }

    /* ------------------------------------------------------------ 手机本地相册 */
    private fun switchMode(m: String) {
        if (mode == m) return
        mode = m
        items.clear()
        adapter.notifyDataSetChanged()
        hideEmpty()
        updateModeUi()
        if (m == "local") {
            loadLocal()
        } else {
            if (api != null) {
                if (curFolder.isNotEmpty()) reloadFolder(curFolder, true)
            } else {
                val c = Prefs.conn(this)
                if (c != null) connectWith(c) else showEmpty(I18n.t("notConnected"), I18n.t("notConnectedHint"), true)
            }
        }
    }

    private fun isImageName(name: String): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase()
        return ext in setOf("jpg", "jpeg", "jpe", "png", "webp", "gif", "bmp", "tif", "tiff", "heic", "heif", "avif")
    }

    /** 在用户选定的 SAF 文件夹（含子文件夹）里找图片；不碰手机其它目录。 */
    private fun listTreeImages(treeUri: Uri): Pair<String, List<GridItem>> {
        val rootDocId = try {
            DocumentsContract.getTreeDocumentId(treeUri)
        } catch (e: Exception) {
            return "" to emptyList()
        }
        val rootName = rootDocId.substringAfterLast('/').substringAfterLast(':').ifEmpty { rootDocId }
        val out = ArrayList<GridItem>()
        val queue = ArrayDeque<Pair<String, Int>>()
        queue.add(rootDocId to 0)
        val proj = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED
        )
        var visited = 0
        while (queue.isNotEmpty() && visited++ < 400) {
            val (docId, depth) = queue.removeFirst()
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
            val cur = try {
                contentResolver.query(childrenUri, proj, null, null, null)
            } catch (e: Exception) {
                null
            } ?: continue
            cur.use { c ->
                while (c.moveToNext()) {
                    val id = c.getString(0) ?: continue
                    val name = c.getString(1) ?: ""
                    val mime = c.getString(2) ?: ""
                    val size = if (c.isNull(3)) 0L else c.getLong(3)
                    val modified = if (c.isNull(4)) 0L else c.getLong(4)
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        if (depth < 8 && out.size < 3000) queue.add(id to depth + 1)
                    } else if (mime.startsWith("image/") || isImageName(name)) {
                        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, id)
                        out.add(
                            GridItem(
                                key = docUri.toString(),
                                title = name,
                                uri = docUri.toString(),
                                size = size,
                                ctime = modified,
                                format = extFormat(name)
                            )
                        )
                    }
                }
            }
        }
        val sorted = out.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
        return rootName to sorted
    }

    private fun loadLocal() {
        val tree = Prefs.localTree(this)
        if (tree.isEmpty()) {
            localFolderName = ""
            items.clear()
            adapter.notifyDataSetChanged()
            updateModeUi()
            showLocalEmpty()
            return
        }
        showEmpty(I18n.t("loading"), "", false)
        val seq = ++reqSeq
        io.execute {
            val (name, list) = try {
                listTreeImages(Uri.parse(tree))
            } catch (e: Exception) {
                "" to emptyList()
            }
            main.post {
                if (seq != reqSeq || mode != "local") return@post
                if (name.isNotEmpty()) localFolderName = name
                items.clear()
                items.addAll(list)
                adapter.notifyDataSetChanged()
                updateModeUi()
                if (items.isEmpty()) showLocalEmpty() else hideEmpty()
            }
        }
    }

    /* ------------------------------------------------------------ 网格 */
    private inner class TileHolder(val v: ItemTileBinding) : RecyclerView.ViewHolder(v.root)

    private inner class TileAdapter : RecyclerView.Adapter<TileHolder>() {
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TileHolder {
            val v = ItemTileBinding.inflate(layoutInflater, parent, false)
            return TileHolder(v)
        }

        override fun getItemCount(): Int = items.size

        override fun onBindViewHolder(holder: TileHolder, position: Int) {
            val item = items[position]
            val reqW = 420
            val key = item.key + "#" + reqW
            val local = mode == "local"
            ImageLoader.bind(holder.v.tileImg, key) {
                if (local) {
                    ImageLoader.decodeLocal(this@MainActivity, Uri.parse(item.uri), reqW)
                } else {
                    val a = api
                    if (a == null) null
                    else ImageLoader.decodeBytes(a.getBytes("/api/thumb?path=" + Api.enc(item.path) + "&w=" + reqW), reqW)
                }
            }
            holder.v.root.setOnClickListener {
                val intent = Intent(this@MainActivity, DetailActivity::class.java)
                intent.putExtra("mode", mode)
                intent.putExtra("key", item.key)
                intent.putExtra("title", item.title)
                intent.putExtra("path", item.path)
                intent.putExtra("uri", item.uri)
                intent.putExtra("size", item.size)
                intent.putExtra("ctime", item.ctime)
                intent.putExtra("w", item.w)
                intent.putExtra("h", item.h)
                intent.putExtra("format", item.format)
                startActivity(intent)
            }
        }
    }
}
