package com.tagpot.app

import android.app.Dialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import com.tagpot.app.databinding.ActivityDetailBinding
import com.tagpot.app.databinding.DialogPickerBinding
import com.tagpot.app.databinding.ItemLoraBinding
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.Executors

/** 图片详情：竖屏下图片在上、详情在下滚动查看；支持复制提示词、编辑模型 / Lora。 */
class DetailActivity : AppCompatActivity() {

    private lateinit var b: ActivityDetailBinding
    private val io = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    private var mode = "remote"
    private var key = ""
    private var title = ""
    private var path = ""
    private var uri = ""
    private var api: Api? = null

    private var loaded = false
    private var metaLoaded = false
    private var finishing = false
    private var noteSrcKey = "srcProperty"
    private var originalNote = ""
    private var originalModel = ""
    private var originalLorasJson = "[]"
    private var noteTouched = false
    private var applyingNote = false

    private var vocab: Vocab? = null

    private data class Vocab(
        val models: List<String>,
        val loras: List<String>,
        val strengthMap: Map<String, List<String>>,
        val strengthDefault: Map<String, String>
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        I18n.init(this)
        b = ActivityDetailBinding.inflate(layoutInflater)
        setContentView(b.root)

        mode = intent.getStringExtra("mode") ?: "remote"
        key = intent.getStringExtra("key") ?: ""
        title = intent.getStringExtra("title") ?: ""
        path = intent.getStringExtra("path") ?: ""
        uri = intent.getStringExtra("uri") ?: ""

        b.dTitle.text = title
        applyTexts()

        b.dBack.setOnClickListener { finishWithSave() }
        b.copyBtn.setOnClickListener { copyPrompt() }
        b.dNote.doAfterTextChanged { if (!applyingNote) noteTouched = true }
        b.dModel.setOnClickListener { pickModel() }
        b.dAddLora.setOnClickListener { addLoraRow("", "", true) }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                finishWithSave()
            }
        })

        if (mode == "local") setupLocal() else setupRemote()
    }

    private fun applyTexts() {
        b.lblDate.text = I18n.t("created")
        b.lblRes.text = I18n.t("resolution")
        b.lblSize.text = I18n.t("size")
        b.lblFmt.text = I18n.t("format")
        b.lblModel.text = I18n.t("model")
        b.lblPrompt.text = I18n.t("prompt")
        b.dModel.hint = I18n.t("notDetected")
        b.dNote.hint = I18n.t("promptPh")
        b.dAddLora.text = I18n.t("addLora")
        b.dNoteSrc.text = I18n.t(noteSrcKey)
        b.copyBtn.contentDescription = I18n.t("copyPrompt")
    }

    /* ------------------------------------------------------------ 本地图片 */
    private fun setupLocal() {
        b.genCard.visibility = View.VISIBLE
        noteSrcKey = "srcLocal"
        b.dNoteSrc.text = I18n.t(noteSrcKey)
        val size = intent.getLongExtra("size", 0)
        val ctime = intent.getLongExtra("ctime", 0)
        val w = intent.getIntExtra("w", 0)
        val h = intent.getIntExtra("h", 0)
        b.dDate.text = fmtDate(ctime)
        b.dSize.text = fmtSize(size)
        b.dFmt.text = intent.getStringExtra("format") ?: ""
        if (w > 0 && h > 0) {
            b.dRes.text = "$w × $h"
        } else {
            b.dRes.text = "—"
            val docUri = Uri.parse(uri)
            io.execute {
                val bounds = ImageLoader.localBounds(this, docUri)
                main.post {
                    if (!isFinishing && bounds != null) b.dRes.text = "${bounds.first} × ${bounds.second}"
                }
            }
        }
        val note = Prefs.localNote(this, key)
        val savedGen = Prefs.localGen(this, key)
        applyingNote = true
        b.dNote.setText(note)
        applyingNote = false
        noteTouched = false
        originalNote = note

        // 模型 / Lora：优先用 App 内保存过的（上次检测或手动修改），否则留空等自动检测
        b.dModel.setText(savedGen?.model ?: "")
        originalModel = savedGen?.model ?: ""
        renderLoras(savedGen?.loras?.map { it.first to fmtStrength(it.second) } ?: emptyList())
        originalLorasJson = collectLoras().toString()

        loaded = true
        rebuildLocalVocab(null)
        // 没有保存过模型 / Lora，或还没有备注：自动检测图片里的生成参数（只读，不改文件）
        if (savedGen == null || note.isEmpty()) detectLocalMeta()

        val reqW = resources.displayMetrics.widthPixels.coerceAtLeast(720)
        ImageLoader.bind(b.dImg, "local-full:$key#$reqW") {
            ImageLoader.decodeLocal(this, Uri.parse(uri), reqW)
        }
    }

    private fun fmtStrength(d: Double): String =
        if (d == Math.floor(d) && !d.isInfinite()) d.toLong().toString() else d.toString()

    /** 本机相册的候选词表：来自 App 内保存过的模型 / Lora + 当前图片检测到的值（与电脑端一样带预选强度）。 */
    private fun rebuildLocalVocab(det: LocalGenMeta.Detected?) {
        val modelCounts = LinkedHashMap<String, Int>()
        val loraCounts = LinkedHashMap<String, Int>()
        val byName = LinkedHashMap<String, LinkedHashMap<Double, Int>>()

        fun addModel(m: String) {
            val n = m.trim()
            if (n.isNotEmpty()) modelCounts[n] = (modelCounts[n] ?: 0) + 1
        }

        fun addLora(nm: String, st: Double) {
            val n = nm.trim()
            if (n.isEmpty()) return
            loraCounts[n] = (loraCounts[n] ?: 0) + 1
            val m = byName.getOrPut(n) { LinkedHashMap() }
            m[st] = (m[st] ?: 0) + 1
        }

        for ((_, g) in Prefs.localGens(this)) {
            g.model.split(",").forEach { addModel(it) }
            g.loras.forEach { addLora(it.first, it.second) }
        }
        if (det != null) {
            addModel(det.model)
            det.loras.forEach { addLora(it.first, it.second) }
        }
        val models = modelCounts.entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key }).map { it.key }
        val loras = loraCounts.entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key }).map { it.key }
        val strengthMap = HashMap<String, List<String>>()
        val strengthDefault = HashMap<String, String>()
        for ((nm, cnt) in byName) {
            strengthMap[nm] = cnt.keys.sorted().map { fmtStrength(it) }
            val best = cnt.entries.sortedWith(
                compareByDescending<Map.Entry<Double, Int>> { it.value }
                    .thenBy { Math.abs(it.key - 1.0) }
                    .thenByDescending { it.key }
            ).first().key
            strengthDefault[nm] = fmtStrength(best)
        }
        vocab = Vocab(models, loras, strengthMap, strengthDefault)
    }

    /* ------------------------------------------------------------ 电脑图片 */
    private fun setupRemote() {
        b.genCard.visibility = View.VISIBLE
        val conn = Prefs.conn(this)
        api = conn?.let { Api(it) }
        val a = api
        if (a == null) {
            b.dNoteSrc.text = I18n.t("connectFail", "")
            return
        }
        val reqW = resources.displayMetrics.widthPixels.coerceAtLeast(720)
        ImageLoader.bind(b.dImg, "remote-full:$path#$reqW") {
            ImageLoader.decodeBytes(a.getBytes("/api/full?path=" + Api.enc(path)), reqW)
        }
        io.execute {
            try {
                val meta = a.getJson("/api/meta?path=" + Api.enc(path))
                val v = a.getJson("/api/genvocab?path=" + Api.enc(path))
                main.post { populateRemote(meta, v) }
            } catch (e: Exception) {
                main.post {
                    if (!isFinishing) {
                        toast(I18n.t("loadFail", e.message ?: ""))
                        loaded = true
                    }
                }
            }
        }
    }

    private fun parseVocab(v: JSONObject): Vocab {
        fun strings(arr: JSONArray): List<String> {
            val out = ArrayList<String>()
            for (i in 0 until arr.length()) out.add(arr.opt(i)?.toString() ?: "")
            return out.filter { it.isNotEmpty() }
        }
        val sm = HashMap<String, List<String>>()
        v.optJSONObject("strengthMap")?.let { jo ->
            for (k in jo.keys()) sm[k] = strings(jo.optJSONArray(k) ?: JSONArray())
        }
        val sd = HashMap<String, String>()
        v.optJSONObject("strengthDefault")?.let { jo ->
            for (k in jo.keys()) sd[k] = jo.opt(k)?.toString() ?: ""
        }
        return Vocab(
            models = strings(v.arr("models")),
            loras = strings(v.arr("loras")),
            strengthMap = sm,
            strengthDefault = sd
        )
    }

    private fun populateRemote(meta: JSONObject, v: JSONObject) {
        if (isFinishing) return
        vocab = parseVocab(v)
        title = meta.str("name")
        if (title.isNotEmpty()) b.dTitle.text = title
        b.dDate.text = fmtDate(meta.optLong("ctime", 0))
        val w = meta.optInt("w", 0)
        val h = meta.optInt("h", 0)
        b.dRes.text = if (w > 0 && h > 0) "$w × $h" else "—"
        b.dSize.text = fmtSize(meta.optLong("size", 0))
        b.dFmt.text = meta.str("format")
        noteSrcKey = when (meta.str("commentSource")) {
            "exif" -> "srcExif"
            "generated" -> "srcGenerated"
            "sidecar" -> "srcSidecar"
            else -> "srcProperty"
        }
        b.dNoteSrc.text = I18n.t(noteSrcKey)
        val note = meta.str("comment")
        b.dNote.setText(note)
        originalNote = note

        val gen = meta.optJSONObject("gen") ?: JSONObject()
        val model = gen.str("model")
        b.dModel.setText(model)
        originalModel = model

        val arr = gen.arr("loras")
        val pairs = ArrayList<Pair<String, String>>()
        for (i in 0 until arr.length()) {
            val jo = arr.optJSONObject(i) ?: continue
            val nm = jo.str("name")
            if (nm.isEmpty()) continue
            val st = jo.opt("strength")
            val stText = when (st) {
                null, JSONObject.NULL -> ""
                is Number -> {
                    val d = st.toDouble()
                    if (d == Math.floor(d) && !d.isInfinite()) d.toLong().toString() else d.toString()
                }
                else -> st.toString()
            }
            pairs.add(nm to stText)
        }
        renderLoras(pairs)
        originalLorasJson = collectLoras().toString()
        metaLoaded = true
        loaded = true
    }

    /* ------------------------------------------------------------ Lora 行 */
    private fun defaultStrengthFor(name: String): String {
        val v = vocab ?: return "1"
        val d = v.strengthDefault[name.trim()]
        return if (d.isNullOrBlank()) "1" else d
    }

    private fun addLoraRow(name: String, strength: String, focus: Boolean) {
        val v = ItemLoraBinding.inflate(layoutInflater, b.dLoras, false)
        v.loraName.hint = I18n.t("loraName")
        v.loraStr.hint = "1"
        v.loraName.setText(name)
        v.loraStr.setText(strength)
        v.loraName.setOnClickListener { pickLora(v.loraName, v.loraStr) }
        v.loraStr.setOnClickListener { pickStrength(v.loraName, v.loraStr) }
        v.loraRemove.setOnClickListener { b.dLoras.removeView(v.root) }
        b.dLoras.addView(v.root)
        if (focus) v.loraName.requestFocus()
    }

    private fun renderLoras(list: List<Pair<String, String>>) {
        b.dLoras.removeAllViews()
        if (list.isEmpty()) addLoraRow("", "", false)
        else list.forEach { addLoraRow(it.first, it.second, false) }
    }

    private fun collectLoras(): JSONArray {
        val out = JSONArray()
        for (i in 0 until b.dLoras.childCount) {
            val row = b.dLoras.getChildAt(i)
            val name = row.findViewById<EditText>(R.id.loraName).text.toString().trim()
            if (name.isEmpty()) continue
            val strText = row.findViewById<EditText>(R.id.loraStr).text.toString().trim()
            val strength = strText.toDoubleOrNull() ?: defaultStrengthFor(name).toDoubleOrNull() ?: 1.0
            out.put(JSONObject().put("name", name).put("strength", strength))
        }
        return out
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    /** 底部抽屉式选择器：模型 / Lora / 强度 共用，点一项立即生效。 */
    private fun chooseFrom(titleKey: String, options: List<String>, current: String, onPick: (String) -> Unit) {
        if (options.isEmpty()) {
            toast(I18n.t("noCandidates"))
            return
        }
        val dlg = Dialog(this)
        val v = DialogPickerBinding.inflate(layoutInflater)
        dlg.setContentView(v.root)
        v.pkTitle.text = I18n.t(titleKey)
        v.pkSub.text = I18n.t("pickerCount", options.size)
        v.pkHint.text = I18n.t("pickerHint")
        v.pkClose.contentDescription = I18n.t("cancel")
        v.pkClose.setOnClickListener { dlg.dismiss() }

        val iconRes = when (titleKey) {
            "pickModel" -> R.drawable.ic_model
            "pickLora" -> R.drawable.ic_lora
            else -> R.drawable.ic_strength
        }
        val cBlue = ContextCompat.getColor(this, R.color.blue_600)
        val cInk = ContextCompat.getColor(this, R.color.ink)
        val cInk2 = ContextCompat.getColor(this, R.color.ink_2)
        val cInk3 = ContextCompat.getColor(this, R.color.ink_3)

        options.forEach { opt ->
            val selected = opt == current
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            val rlp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52))
            rlp.bottomMargin = dp(2)
            row.layoutParams = rlp
            row.setPadding(dp(10), 0, dp(14), 0)
            row.setBackgroundResource(if (selected) R.drawable.bg_pick_selected else R.drawable.bg_pick_row)
            row.isClickable = true
            row.setOnClickListener {
                dlg.dismiss()
                onPick(opt)
            }

            val badge = ImageView(this)
            badge.layoutParams = LinearLayout.LayoutParams(dp(34), dp(34))
            badge.setBackgroundResource(if (selected) R.drawable.bg_pick_badge_on else R.drawable.bg_pick_badge)
            badge.setPadding(dp(8), dp(8), dp(8), dp(8))
            badge.setImageResource(iconRes)
            badge.imageTintList = ColorStateList.valueOf(if (selected) cBlue else cInk3)
            row.addView(badge)

            val tv = TextView(this)
            tv.text = opt
            tv.textSize = 14.5f
            tv.isSingleLine = true
            tv.ellipsize = TextUtils.TruncateAt.MIDDLE
            tv.setTextColor(if (selected) cInk else cInk2)
            if (selected) tv.setTypeface(null, Typeface.BOLD)
            val tlp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            tlp.leftMargin = dp(12)
            tv.layoutParams = tlp
            row.addView(tv)

            if (selected) {
                val check = ImageView(this)
                check.layoutParams = LinearLayout.LayoutParams(dp(20), dp(20))
                check.setImageResource(R.drawable.ic_check)
                check.imageTintList = ColorStateList.valueOf(cBlue)
                row.addView(check)
            }
            v.pkList.addView(row)
        }

        // 候选很多时限制列表高度（可滚动），少时紧贴内容
        val maxH = (resources.displayMetrics.heightPixels * 0.55f).toInt()
        val spec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        v.pkList.measure(spec, spec)
        if (v.pkList.measuredHeight > maxH) {
            v.pkScroll.layoutParams = v.pkScroll.layoutParams.apply { height = maxH }
        }

        dlg.window?.let { w ->
            w.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            val screenW = resources.displayMetrics.widthPixels
            val dlgW = minOf(screenW - dp(16), dp(480))
            w.setLayout(dlgW, ViewGroup.LayoutParams.WRAP_CONTENT)
            w.setGravity(Gravity.CENTER)
            w.setDimAmount(0.42f)
            w.setWindowAnimations(R.style.PickerDialogAnim)
        }
        dlg.show()
    }

    private fun pickModel() {
        val v = vocab ?: return
        chooseFrom("pickModel", v.models, b.dModel.text.toString().trim()) { b.dModel.setText(it) }
    }

    private fun pickLora(nameEt: EditText, strEt: EditText) {
        val v = vocab ?: return
        chooseFrom("pickLora", v.loras, nameEt.text.toString().trim()) { picked ->
            nameEt.setText(picked)
            // 选中预选 Lora：强度默认跟随它记录过的预选强度（如 0.8），不是固定 1
            strEt.setText(defaultStrengthFor(picked))
        }
    }

    private fun pickStrength(nameEt: EditText, strEt: EditText) {
        val v = vocab ?: return
        val nm = nameEt.text.toString().trim()
        if (nm.isEmpty()) return
        val used = v.strengthMap[nm] ?: emptyList()
        chooseFrom("pickStrength", used, strEt.text.toString().trim()) { strEt.setText(it) }
    }

    /* ------------------------------------------------------------ 复制 / 保存 */
    private fun copyPrompt() {
        val txt = b.dNote.text.toString()
        if (txt.trim().isEmpty()) {
            toast(I18n.t("nothingToCopy"))
            return
        }
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("prompt", txt))
        toast(I18n.t("promptCopied"))
    }

    /** 自动检测本机图片的生成参数（ComfyUI / NovelAI / A1111）：提示词、模型、Lora 一并填入，只读图片不改文件。 */
    private fun detectLocalMeta() {
        val u = try {
            Uri.parse(uri)
        } catch (_: Exception) {
            return
        }
        io.execute {
            val det = try {
                LocalGenMeta.detect(contentResolver, u)
            } catch (_: Exception) {
                null
            }
            main.post {
                if (isFinishing || det == null) return@post
                var applied = false
                // 提示词：用户没输入、且当前没有内容时才填
                if (det.prompt.isNotBlank() && !noteTouched && b.dNote.text.isNullOrEmpty()) {
                    applyingNote = true
                    b.dNote.setText(det.prompt)
                    applyingNote = false
                    applied = true
                }
                // 模型 / Lora：当前还没填（没保存过、也没手动改）时才填
                val genUntouched = b.dModel.text.isNullOrEmpty() && collectLoras().length() == 0
                if (genUntouched && (det.model.isNotBlank() || det.loras.isNotEmpty())) {
                    if (det.model.isNotBlank()) b.dModel.setText(det.model)
                    if (det.loras.isNotEmpty()) {
                        renderLoras(det.loras.map { it.first to fmtStrength(it.second) })
                    }
                    applied = true
                }
                if (applied) {
                    noteSrcKey = "srcLocalDetected"
                    b.dNoteSrc.text = I18n.t(noteSrcKey)
                }
                rebuildLocalVocab(det)
            }
        }
    }

    private fun save(showToast: Boolean, done: (() -> Unit)? = null) {
        if (!loaded) {
            done?.invoke()
            return
        }
        val note = b.dNote.text.toString()
        if (mode == "local") {
            val model = b.dModel.text.toString().trim()
            val loras = collectLoras()
            val lorasStr = loras.toString()
            if (note != originalNote || model != originalModel || lorasStr != originalLorasJson) {
                Prefs.setLocalNote(this, key, note)
                Prefs.setLocalGen(this, key, model, loras)
                originalNote = note
                originalModel = model
                originalLorasJson = lorasStr
            }
            if (showToast) toast(I18n.t("saved"))
            done?.invoke()
            return
        }
        val a = api
        if (a == null || !metaLoaded) {
            done?.invoke()
            return
        }
        val model = b.dModel.text.toString().trim()
        val loras = collectLoras()
        val lorasStr = loras.toString()
        val needNote = note != originalNote
        val needGen = model != originalModel || lorasStr != originalLorasJson
        if (!needNote && !needGen) {
            if (showToast) toast(I18n.t("saved"))
            done?.invoke()
            return
        }
        io.execute {
            var err: String? = null
            try {
                if (needNote) {
                    a.postJson("/api/comment", JSONObject().put("path", path).put("comment", note))
                }
                if (needGen) {
                    val body = JSONObject().put("path", path)
                    if (model.isEmpty()) body.put("model", JSONObject.NULL) else body.put("model", model)
                    body.put("loras", loras)
                    a.postJson("/api/annotation", body)
                }
            } catch (e: Exception) {
                err = e.message ?: ""
            }
            main.post {
                if (err == null) {
                    originalNote = note
                    originalModel = model
                    originalLorasJson = lorasStr
                    if (showToast) toast(I18n.t("saved"))
                } else {
                    toast(I18n.t("saveFail", err ?: ""))
                }
                done?.invoke()
            }
        }
    }

    private fun finishWithSave() {
        if (finishing) return
        finishing = true
        save(showToast = false) {
            finishing = false
            finish()
        }
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }
}
