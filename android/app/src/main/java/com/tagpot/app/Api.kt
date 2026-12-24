package com.tagpot.app

import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class ApiException(message: String) : Exception(message)

fun JSONObject.str(key: String): String = if (isNull(key)) "" else optString(key, "")
fun JSONObject.arr(key: String): JSONArray = optJSONArray(key) ?: JSONArray()

/** 电脑端 HTTP 接口（带连接令牌）。所有方法都是同步调用，请在后台线程执行。 */
class Api(val conn: Conn) {
    private val base = "http://${conn.host}:${conn.port}"

    fun fullUrl(pathAndQuery: String): String = base + pathAndQuery

    private fun open(pathAndQuery: String, method: String, body: ByteArray? = null): HttpURLConnection {
        val c = URL(base + pathAndQuery).openConnection() as HttpURLConnection
        c.requestMethod = method
        c.connectTimeout = 6000
        c.readTimeout = 30000
        c.instanceFollowRedirects = false
        if (conn.token.isNotEmpty()) c.setRequestProperty("X-TagPot-Token", conn.token)
        if (body != null) {
            c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json")
            c.setFixedLengthStreamingMode(body.size)
            c.outputStream.use { it.write(body) }
        }
        return c
    }

    private fun fail(c: HttpURLConnection): Nothing {
        val code = c.responseCode
        var msg = "HTTP $code"
        try {
            val text = c.errorStream?.bufferedReader()?.use { it.readText() } ?: ""
            val jo = JSONObject(text)
            val e = jo.str("error")
            if (e.isNotEmpty()) msg = e
        } catch (_: Exception) {
        }
        throw ApiException(translateServerError(msg))
    }

    fun getJson(pathAndQuery: String): JSONObject {
        val c = open(pathAndQuery, "GET")
        try {
            if (c.responseCode !in 200..299) fail(c)
            val text = c.inputStream.bufferedReader().use { it.readText() }
            return JSONObject(text)
        } finally {
            c.disconnect()
        }
    }

    fun postJson(pathAndQuery: String, body: JSONObject): JSONObject {
        val c = open(pathAndQuery, "POST", body.toString().toByteArray(Charsets.UTF_8))
        try {
            if (c.responseCode !in 200..299) fail(c)
            val text = c.inputStream.bufferedReader().use { it.readText() }
            return JSONObject(text)
        } finally {
            c.disconnect()
        }
    }

    fun getBytes(pathAndQuery: String): ByteArray {
        val c = open(pathAndQuery, "GET")
        try {
            if (c.responseCode !in 200..299) fail(c)
            return c.inputStream.use { it.readBytes() }
        } finally {
            c.disconnect()
        }
    }

    companion object {
        fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")
    }
}

private val SERVER_EN = mapOf(
    "路径不可访问" to "Path not accessible",
    "目录不可访问" to "Folder not accessible",
    "文件不可访问" to "File not accessible",
    "无法读取" to "Unable to read",
    "读取失败" to "Read failed",
    "缩略图生成失败" to "Thumbnail failed",
    "路径为空" to "Path is empty",
    "不是一个有效的文件夹" to "Not a valid folder",
    "没有可保存的内容" to "Nothing to save",
    "需要连接令牌" to "Connection token required",
    "not found" to "Not found"
)

fun translateServerError(msg: String): String {
    if (I18n.lang != "en") return msg
    SERVER_EN[msg]?.let { return it }
    if (msg.startsWith("写入失败：")) return "Write failed: " + msg.removePrefix("写入失败：")
    return msg
}
