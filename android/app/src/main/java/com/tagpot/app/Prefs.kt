package com.tagpot.app

import android.content.Context
import android.net.Uri
import org.json.JSONObject

data class Conn(val host: String, val port: Int, val token: String)

object Prefs {
    private fun sp(c: Context) = c.getSharedPreferences("tagpot", Context.MODE_PRIVATE)

    fun conn(c: Context): Conn? {
        val p = sp(c)
        val host = p.getString("host", "") ?: ""
        if (host.isBlank()) return null
        return Conn(host, p.getInt("port", 8765), p.getString("token", "") ?: "")
    }

    fun setConn(c: Context, conn: Conn) {
        sp(c).edit()
            .putString("host", conn.host)
            .putInt("port", conn.port)
            .putString("token", conn.token)
            .apply()
    }

    fun clearConn(c: Context) {
        sp(c).edit().remove("host").remove("port").remove("token").remove("lastFolder").apply()
    }

    fun lastFolder(c: Context): String = sp(c).getString("lastFolder", "") ?: ""

    /** 手机本机相册：用户手动通过系统文件夹选择器指定的目录（SAF tree uri） */
    fun localTree(c: Context): String = sp(c).getString("localTree", "") ?: ""

    fun setLocalTree(c: Context, uri: String) {
        sp(c).edit().putString("localTree", uri).apply()
    }

    fun setLastFolder(c: Context, path: String) {
        sp(c).edit().putString("lastFolder", path).apply()
    }

    fun localNotes(c: Context): MutableMap<String, String> {
        val out = HashMap<String, String>()
        try {
            val raw = sp(c).getString("localNotes", "{}") ?: "{}"
            val jo = JSONObject(raw)
            for (k in jo.keys()) out[k] = jo.optString(k, "")
        } catch (_: Exception) {
        }
        return out
    }

    fun localNote(c: Context, key: String): String = localNotes(c)[key] ?: ""

    fun setLocalNote(c: Context, key: String, note: String) {
        val all = localNotes(c)
        if (note.isBlank()) all.remove(key) else all[key] = note
        val jo = JSONObject()
        for ((k, v) in all) jo.put(k, v)
        sp(c).edit().putString("localNotes", jo.toString()).apply()
    }
}

/** 解析扫码 / 手动输入的连接信息：支持完整链接 http://ip:port/?t=token、ip:port、纯 IP。 */
fun parseConn(raw: String, defaultPort: Int = 8765, defaultToken: String = ""): Conn? {
    val s = raw.trim().trim('"')
    if (s.isEmpty()) return null
    if (s.startsWith("http://", true) || s.startsWith("https://", true)) {
        return try {
            val u = Uri.parse(s)
            val host = u.host ?: return null
            val port = if (u.port > 0) u.port else 80
            val tok = u.getQueryParameter("t") ?: defaultToken
            Conn(host, port, tok)
        } catch (_: Exception) {
            null
        }
    }
    val noScheme = s.removePrefix("//")
    val parts = noScheme.split("/")
    val hostPort = parts[0]
    var host = hostPort
    var port = defaultPort
    val idx = hostPort.lastIndexOf(':')
    if (idx > 0 && hostPort.indexOf(':') == idx) {
        val p = hostPort.substring(idx + 1).toIntOrNull()
        if (p != null) {
            host = hostPort.substring(0, idx)
            port = p
        }
    }
    if (host.isBlank()) return null
    return Conn(host, port, defaultToken)
}

/** 手机本机图片保存的模型 / Lora（只存 App 内，不写图片文件）。 */
data class SavedLocalGen(val model: String, val loras: List<Pair<String, Double>>)

fun Prefs.localGens(c: android.content.Context): MutableMap<String, SavedLocalGen> {
    val out = LinkedHashMap<String, SavedLocalGen>()
    val p = c.getSharedPreferences("tagpot", android.content.Context.MODE_PRIVATE)
    try {
        val jo = JSONObject(p.getString("localGens", "{}") ?: "{}")
        for (k in jo.keys()) {
            val o = jo.optJSONObject(k) ?: continue
            val model = o.optString("model", "")
            val loras = ArrayList<Pair<String, Double>>()
            val arr = o.optJSONArray("loras")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val it = arr.optJSONObject(i) ?: continue
                    val nm = it.optString("name", "").trim()
                    if (nm.isEmpty()) continue
                    loras.add(nm to (it.optDouble("strength", 1.0)))
                }
            }
            out[k] = SavedLocalGen(model, loras)
        }
    } catch (_: Exception) {
    }
    return out
}

fun Prefs.localGen(c: android.content.Context, key: String): SavedLocalGen? = localGens(c)[key]

fun Prefs.setLocalGen(c: android.content.Context, key: String, model: String, loras: org.json.JSONArray) {
    val all = localGens(c)
    if (model.isBlank() && loras.length() == 0) {
        all.remove(key)
    } else {
        val pairs = ArrayList<Pair<String, Double>>()
        for (i in 0 until loras.length()) {
            val it = loras.optJSONObject(i) ?: continue
            val nm = it.optString("name", "").trim()
            if (nm.isEmpty()) continue
            pairs.add(nm to it.optDouble("strength", 1.0))
        }
        all[key] = SavedLocalGen(model, pairs)
    }
    val jo = JSONObject()
    for ((k, g) in all) {
        val larr = org.json.JSONArray()
        for ((nm, st) in g.loras) larr.put(JSONObject().put("name", nm).put("strength", st))
        jo.put(k, JSONObject().put("model", g.model).put("loras", larr))
    }
    c.getSharedPreferences("tagpot", android.content.Context.MODE_PRIVATE).edit()
        .putString("localGens", jo.toString()).apply()
}
