package com.tagpot.app

import android.content.ContentResolver
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.zip.Inflater

/**
 * 手机本机图片的生成参数检测（只读，不改图片）：
 * 从 PNG 文本块里读出 ComfyUI / NovelAI / A1111 的参数并提取提示词，
 * 与电脑端 server.py 的检测规则保持一致（只做读取，不写回文件）。
 */
object LocalGenMeta {

    data class Detected(
        val engine: String,
        val prompt: String,
        val model: String = "",
        val loras: List<Pair<String, Double>> = emptyList(),
        val negative: String = ""
    )

    private val MODEL_EXTS = setOf(".safetensors", ".pt", ".pth", ".ckpt", ".bin", ".gguf", ".onnx", ".sft")
    private val LORA_RE = Regex("<lora:([^:>]+):(-?\\d+\\.?\\d*)>")

    fun detect(resolver: ContentResolver, uri: Uri): Detected? {
        val text = try {
            resolver.openInputStream(uri)?.use { readPngText(it) } ?: emptyMap()
        } catch (_: Exception) {
            emptyMap()
        }
        return detectFromMap(text)
    }

    /** 纯逻辑入口（便于单元测试）：从 PNG 文本块键值里识别生成参数。 */
    internal fun detectFromMap(text: Map<String, String>): Detected? {
        if (text.isEmpty()) return null
        return try {
            extractComfy(text) ?: extractNai(text) ?: extractA1111(text) ?: extractWorkflow(text)
        } catch (_: Exception) {
            null
        }
    }

    /* ------------------------------------------------------------ PNG 文本块 */

    internal fun readPngText(input: InputStream): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        run {
            val stream = input
            val sig = readN(stream, 8) ?: return out
            if (sig.size < 4 || sig[0] != 0x89.toByte() || sig[1] != 'P'.code.toByte()
                || sig[2] != 'N'.code.toByte() || sig[3] != 'G'.code.toByte()
            ) return out
            var guard = 0
            while (guard++ < 600) {
                val head = readN(stream, 8) ?: break
                val length = ((head[0].toLong() and 0xFF) shl 24 or ((head[1].toLong() and 0xFF) shl 16)
                    or ((head[2].toLong() and 0xFF) shl 8) or (head[3].toLong() and 0xFF)).toInt()
                val ctype = String(head, 4, 4, Charsets.ISO_8859_1)
                val isText = ctype == "tEXt" || ctype == "zTXt" || ctype == "iTXt"
                if (length < 0 || length > 64 * 1024 * 1024) break
                if (isText) {
                    val data = readN(stream, length) ?: break
                    skipFully(stream, 4)                       // CRC
                    try {
                        putChunk(out, ctype, data)
                    } catch (_: Exception) {
                    }
                } else {
                    skipFully(stream, length.toLong() + 4)
                }
                if (ctype == "IEND") break
            }
        }
        return out
    }

    private fun putChunk(out: MutableMap<String, String>, ctype: String, data: ByteArray) {
        val zero = indexOfByte(data, 0, 0)
        if (zero <= 0) return
        val key = String(data, 0, zero, Charsets.ISO_8859_1).trim()
        var value: ByteArray = ByteArray(0)
        when (ctype) {
            "tEXt" -> value = data.copyOfRange(zero + 1, data.size)
            "zTXt" -> {
                if (zero + 2 > data.size) return
                val compressed = data.copyOfRange(zero + 2, data.size)   // 跳过 keyword\0 与压缩方法字节
                value = inflate(compressed) ?: return
            }
            "iTXt" -> {
                var p = zero + 1
                if (p + 2 > data.size) return
                val compFlag = data[p].toInt() and 0xFF
                p += 2                                                   // 压缩标记 + 压缩方法
                val langEnd = indexOfByte(data, 0, p)
                if (langEnd < 0) return
                p = langEnd + 1
                val transEnd = indexOfByte(data, 0, p)
                if (transEnd < 0) return
                p = transEnd + 1
                var txt = data.copyOfRange(p, data.size)
                if (compFlag == 1) txt = inflate(txt) ?: return
                value = txt
            }
        }
        val v = String(value, Charsets.UTF_8)
        if (key.isNotEmpty() && v.isNotBlank() && !out.containsKey(key)) out[key] = v
    }

    private fun inflate(data: ByteArray): ByteArray? {
        return try {
            val inf = Inflater()
            inf.setInput(data)
            val bos = ByteArrayOutputStream()
            val buf = ByteArray(8192)
            while (!inf.finished()) {
                val n = inf.inflate(buf)
                if (n == 0) {
                    if (inf.needsInput() || inf.needsDictionary()) break
                } else bos.write(buf, 0, n)
            }
            inf.end()
            bos.toByteArray()
        } catch (_: Exception) {
            null
        }
    }

    private fun readN(input: InputStream, n: Int): ByteArray? {
        if (n < 0) return null
        val buf = ByteArray(n)
        var off = 0
        while (off < n) {
            val r = input.read(buf, off, n - off)
            if (r < 0) return null
            off += r
        }
        return buf
    }

    private fun indexOfByte(data: ByteArray, b: Byte, from: Int = 0): Int {
        for (i in from until data.size) if (data[i] == b) return i
        return -1
    }

    private fun skipFully(input: InputStream, n: Long) {
        var left = n
        val buf = ByteArray(8192)
        while (left > 0) {
            val r = input.read(buf, 0, minOf(left, buf.size.toLong()).toInt())
            if (r < 0) return
            left -= r
        }
    }

    /* ------------------------------------------------------------ 通用工具 */

    private fun prettyName(v: String?): String {
        val base = (v ?: "").replace('\\', '/').substringAfterLast('/')
        val i = base.lastIndexOf('.')
        if (i > 0 && base.substring(i).lowercase() in MODEL_EXTS) return base.substring(0, i)
        return base
    }

    private fun dbl(v: Any?, def: Double = 1.0): Double {
        return when (v) {
            is Number -> v.toDouble()
            is String -> v.trim().toDoubleOrNull() ?: def
            else -> def
        }
    }

    private fun JSONObject.optStr(key: String): String {
        val v = opt(key)
        return if (v == null || v == JSONObject.NULL) "" else if (v is String) v else ""
    }

    private fun parseLoraList(val0: Any?): List<Pair<String, Double>> {
        var arr: JSONArray? = null
        when (val0) {
            is JSONArray -> arr = val0
            is String -> if (val0.trim().startsWith("[")) {
                try {
                    arr = JSONArray(val0)
                } catch (_: Exception) {
                }
            }
        }
        val out = ArrayList<Pair<String, Double>>()
        if (arr == null) return out
        for (i in 0 until arr.length()) {
            val it = arr.optJSONObject(i) ?: continue
            if (it.has("enabled") && !it.optBoolean("enabled", true)) continue
            val name = prettyName(it.optStr("name"))
            if (name.isEmpty()) continue
            val strength = dbl(it.opt("strength"), 1.0)
            if (strength != 0.0) out.add(name to strength)
        }
        return out
    }

    /* ------------------------------------------------------------ ComfyUI（prompt 块） */

    private val FOLLOW_KEYS = listOf(
        "positive", "conditioning", "conditioning_1", "conditioning_to",
        "conditioning_from", "clip", "text_from", "value", "conditioning_2"
    )
    private val TEXT_KEYS = listOf("text", "text_g", "text_l", "string", "positive_prompt", "prompt")
    private val ANIMA_FIELDS = listOf(
        "quality_prompt", "artist_tags", "character_tags",
        "clothing_tags", "pose_tags", "background_tags", "extra_prompt"
    )

    private fun followText(nodes: JSONObject, link: Any?, seen: MutableSet<String>, depth: Int): String {
        if (depth > 6) return ""
        if (link !is JSONArray || link.length() != 2) return ""
        val first = link.opt(0)
        val nid = when (first) {
            is String -> first
            is Number -> first.toLong().toString()
            else -> return ""
        }
        if (!seen.add(nid)) return ""
        val node = nodes.optJSONObject(nid) ?: return ""
        val inputs = node.optJSONObject("inputs") ?: return ""
        for (k in TEXT_KEYS) {
            val s = inputs.optStr(k)
            if (s.isNotBlank()) return s
        }
        for (k in FOLLOW_KEYS) {
            if (inputs.has(k)) {
                val got = followText(nodes, inputs.opt(k), seen, depth + 1)
                if (got.isNotEmpty()) return got
            }
        }
        for (k in inputs.keys()) {
            val v = inputs.opt(k)
            if (v is JSONArray && v.length() == 2 && v.opt(0) is String) {
                val got = followText(nodes, v, seen, depth + 1)
                if (got.isNotEmpty()) return got
            }
        }
        return ""
    }

    private fun comfyPrompts(nodes: JSONObject): Pair<String, String> {
        for (nid in nodes.keys()) {
            val node = nodes.optJSONObject(nid) ?: continue
            val inputs = node.optJSONObject("inputs") ?: continue
            if (!inputs.has("positive")) continue
            val pos = followText(nodes, inputs.opt("positive"), HashSet(), 0)
            val neg = followText(nodes, inputs.opt("negative"), HashSet(), 0)
            if (pos.isNotEmpty() || neg.isNotEmpty()) return pos to neg
        }
        for (nid in nodes.keys()) {
            val node = nodes.optJSONObject(nid) ?: continue
            val ct = node.optStr("class_type").lowercase()
            if (ct.contains("sampler")) {
                val inputs = node.optJSONObject("inputs") ?: continue
                val got = followText(nodes, inputs.opt("positive"), HashSet(), 0)
                if (got.isNotEmpty()) return got to ""
            }
        }
        var longest = ""
        for (nid in nodes.keys()) {
            val node = nodes.optJSONObject(nid) ?: continue
            val t = node.optJSONObject("inputs")?.optStr("text") ?: ""
            if (t.isNotBlank() && t.length > longest.length) longest = t
        }
        return longest to ""
    }

    private fun segmentedPrompt(nodes: JSONObject): String {
        val ids = nodes.keys().asSequence().toList().sortedWith(compareBy({ it.length }, { it }))
        val parts = ArrayList<String>()
        for (pid in ids) {
            val node = nodes.optJSONObject(pid) ?: continue
            val inputs = node.optJSONObject("inputs") ?: continue
            if (ANIMA_FIELDS.none { inputs.has(it) }) continue
            for (k in ANIMA_FIELDS) {
                val v = inputs.optStr(k)
                if (v.isNotBlank()) parts.add(v)
            }
        }
        val out = ArrayList<String>()
        for (p in parts) for (item in p.split(",")) {
            val t = item.trim()
            if (t.isNotEmpty()) out.add(t)
        }
        return out.joinToString(", ")
    }

    private fun extractComfy(text: Map<String, String>): Detected? {
        val raw = text["prompt"] ?: return null
        if (!raw.trim().startsWith("{")) return null
        val nodes = try {
            JSONObject(raw)
        } catch (_: Exception) {
            return null
        }
        if (nodes.length() == 0) return null
        val sample = nodes.optJSONObject(nodes.keys().next()) ?: return null
        if (!sample.has("class_type")) return null

        var model = ""
        val loras = ArrayList<Pair<String, Double>>()
        for (nid in nodes.keys()) {
            val node = nodes.optJSONObject(nid) ?: continue
            val ct = node.optStr("class_type")
            val inputs = node.optJSONObject("inputs") ?: continue
            if (model.isEmpty() && ct in setOf("CheckpointLoaderSimple", "CheckpointLoader", "ImageOnlyCheckpointLoader")) {
                model = prettyName(inputs.optStr("ckpt_name"))
            }
            if (model.isEmpty() && ct in setOf("UNETLoader", "UnetLoaderGGUF")) {
                model = prettyName(inputs.optStr("unet_name"))
            }
            if (ct == "LoraLoader" || ct == "LoraLoaderModelOnly") {
                val name = prettyName(inputs.optStr("lora_name"))
                val strength = dbl(inputs.opt("strength_model"), 1.0)
                if (name.isNotEmpty() && strength != 0.0) loras.add(name to strength)
            }
            for (k in inputs.keys()) {
                if (!k.lowercase().contains("lora")) continue
                loras.addAll(parseLoraList(inputs.opt(k)))
            }
        }
        val (pos0, neg) = comfyPrompts(nodes)
        val pos = if (pos0.isNotBlank()) pos0 else segmentedPrompt(nodes)
        return Detected("comfyui", pos, model, loras, neg)
    }

    /* ------------------------------------------------------------ NovelAI */

    private fun extractNai(text: Map<String, String>): Detected? {
        val software = (text["Software"] ?: "").trim()
        val source = (text["Source"] ?: "").trim()
        val raw = text["Comment"] ?: text["comment"] ?: ""
        var data: JSONObject? = null
        if (raw.trim().startsWith("{")) {
            try {
                data = JSONObject(raw)
            } catch (_: Exception) {
            }
        }
        val d = data
        val looks = software.contains("novelai", true) || source.contains("novelai", true) ||
            (d != null && d.has("uc") && d.has("steps")) ||
            (d != null && d.has("noise_schedule")) ||
            (d != null && d.has("v4_prompt"))
        if (!looks) return null

        var ver = Regex("[Vv](\\d+(?:\\.\\d+)?)").find(source)?.groupValues?.getOrNull(1) ?: ""
        if (ver.isEmpty() && d != null && d.has("v4_prompt")) ver = "4"
        if (ver.isEmpty() && source.lowercase().contains("xl")) ver = "3"
        val model = if (ver.isNotEmpty()) "Nai $ver" else "Nai"

        if (d == null) return Detected("novelai", raw.trim(), model)

        val prompt: String
        val v4 = d.optJSONObject("v4_prompt")
        val cap = v4?.optJSONObject("caption")
        if (cap != null) {
            val parts = ArrayList<String>()
            val base = cap.optStr("base_caption")
            if (base.isNotBlank()) parts.add(base)
            val chars = cap.optJSONArray("char_captions")
            if (chars != null) {
                for (i in 0 until chars.length()) {
                    val cc = chars.optJSONObject(i)?.optStr("char_caption") ?: ""
                    if (cc.isNotBlank()) parts.add(cc)
                }
            }
            prompt = parts.joinToString("\n\n")
        } else {
            prompt = d.optStr("prompt")
        }
        return Detected("novelai", prompt, model)
    }

    /* ------------------------------------------------------------ A1111 WebUI */

    private fun extractA1111(text: Map<String, String>): Detected? {
        val raw = text["parameters"] ?: return null
        if (!raw.contains("Steps:")) return null
        val promptLines = ArrayList<String>()
        val negLines = ArrayList<String>()
        val params = HashMap<String, String>()
        var state = 0
        for (ln in raw.split("\n")) {
            val t = ln.trim()
            if (state == 0 && t.startsWith("Negative prompt:")) {
                state = 1
                negLines.add(t.removePrefix("Negative prompt:").trim())
                continue
            }
            if (state == 1 && t.startsWith("Steps:") && t.contains(":")) {
                for (part in t.split(",")) {
                    val idx = part.indexOf(':')
                    if (idx > 0) {
                        params[part.substring(0, idx).trim().lowercase()] = part.substring(idx + 1).trim()
                    }
                }
                continue
            }
            if (state == 0) promptLines.add(ln) else negLines.add(ln)
        }
        val prompt = promptLines.joinToString("\n").trim()
        val neg = negLines.joinToString("\n").trim()
        if (prompt.isEmpty() && params.isEmpty()) return null
        val model = prettyName((params["model"] ?: "").substringBefore(" [").trim())
        val loras = ArrayList<Pair<String, Double>>()
        for (m in LORA_RE.findAll(prompt)) {
            val nm = prettyName(m.groupValues[1])
            val st = m.groupValues[2].toDoubleOrNull() ?: continue
            if (nm.isNotEmpty() && st != 0.0) loras.add(nm to st)
        }
        return Detected("a1111", prompt, model, loras, neg)
    }

    /* ------------------------------------------------------------ ComfyUI（workflow 界面图块兜底） */

    private fun extractWorkflow(text: Map<String, String>): Detected? {
        val raw = text["workflow"] ?: return null
        if (!raw.trim().startsWith("{")) return null
        val wf = try {
            JSONObject(raw)
        } catch (_: Exception) {
            return null
        }
        val nodesById = HashMap<String, JSONObject>()
        val nodesArr = wf.optJSONArray("nodes")
        if (nodesArr != null) {
            for (i in 0 until nodesArr.length()) {
                val n = nodesArr.optJSONObject(i) ?: continue
                val id = n.opt("id")?.toString() ?: continue
                nodesById[id] = n
            }
        }
        if (nodesById.isEmpty()) return null
        val links = HashMap<String, String>()          // link id -> 源节点 id
        val linksArr = wf.optJSONArray("links")
        if (linksArr != null) {
            for (i in 0 until linksArr.length()) {
                val l = linksArr.optJSONArray(i) ?: continue
                val lid = l.opt(0)?.toString() ?: continue
                val src = l.opt(1)?.toString() ?: continue
                links[lid] = src
            }
        }

        fun textOf(nid: String, depth: Int): String {
            if (depth > 6) return ""
            val n = nodesById[nid] ?: return ""
            val wv = n.optJSONArray("widgets_values")
            if (wv != null && wv.length() > 0) {
                val first = wv.opt(0)
                if (first is String && first.isNotBlank()) return first
            }
            val inputs = n.optJSONArray("inputs") ?: return ""
            for (i in 0 until inputs.length()) {
                val inp = inputs.optJSONObject(i) ?: continue
                val lid = inp.opt("link")?.toString() ?: continue
                val src = links[lid] ?: continue
                val got = textOf(src, depth + 1)
                if (got.isNotEmpty()) return got
            }
            return ""
        }

        var model = ""
        val loras = ArrayList<Pair<String, Double>>()
        var pos = ""
        var neg = ""
        for (n in nodesById.values) {
            val type = n.optStr("type").lowercase()
            val wv = n.optJSONArray("widgets_values")
            if (model.isEmpty() && (type.contains("checkpoint") || type.contains("unet")) && wv != null && wv.length() > 0) {
                model = prettyName(wv.opt(0) as? String)
            }
            if (type.replace(" ", "").contains("loraloader") && wv != null) {
                for (i in 0 until wv.length()) {
                    val w = wv.opt(i)
                    if (w is String) loras.addAll(parseLoraList(w))
                }
                val first = wv.opt(0)
                if (first is String && !first.trim().startsWith("[")) {
                    val nm = prettyName(first)
                    val st = dbl(if (wv.length() > 1) wv.opt(1) else null, 1.0)
                    if (nm.isNotEmpty() && st != 0.0) loras.add(nm to st)
                }
            }
            if (type.contains("sampler")) {
                val inputs = n.optJSONArray("inputs") ?: continue
                for (i in 0 until inputs.length()) {
                    val inp = inputs.optJSONObject(i) ?: continue
                    val nm = inp.optStr("name")
                    val lid = inp.opt("link")?.toString() ?: continue
                    if (nm == "positive" || nm == "negative") {
                        val src = links[lid] ?: continue
                        val got = textOf(src, 0)
                        if (nm == "positive" && got.isNotEmpty()) pos = got
                        if (nm == "negative" && got.isNotEmpty()) neg = got
                    }
                }
            }
        }
        if (pos.isEmpty() && model.isEmpty() && loras.isEmpty()) return null
        return Detected("comfyui", pos, model, loras, neg)
    }
}
