package com.tagpot.app

import org.json.JSONArray

data class Folder(val name: String, val path: String, val hasDirs: Boolean, val mtime: Long = 0)

data class GridItem(
    val key: String,
    val title: String,
    val path: String = "",
    val uri: String = "",
    val w: Int = 0,
    val h: Int = 0,
    val size: Long = 0,
    val ctime: Long = 0,
    val format: String = ""
)

fun parseFolder(jo: org.json.JSONObject): Folder = Folder(
    name = jo.str("name"),
    path = jo.str("path"),
    hasDirs = jo.optBoolean("hasDirs", true),
    mtime = jo.optLong("mtime", 0)
)

/** 与电脑端 sortDirsNewest 一致：修改时间新的在前，同时间按中文名序。 */
fun sortDirsNewest(dirs: List<Folder>): List<Folder> {
    val collator = java.text.Collator.getInstance(java.util.Locale.CHINA)
    return dirs.sortedWith(Comparator { a, b ->
        val m = b.mtime.compareTo(a.mtime)
        if (m != 0) m else collator.compare(a.name, b.name)
    })
}

fun parseFolders(arr: JSONArray): List<Folder> {
    val out = ArrayList<Folder>()
    for (i in 0 until arr.length()) {
        val jo = arr.optJSONObject(i) ?: continue
        val p = jo.str("path")
        if (p.isNotEmpty()) out.add(parseFolder(jo))
    }
    return out
}

fun parseRoots(jo: org.json.JSONObject): List<Folder> {
    val out = ArrayList<Folder>()
    val arr = jo.arr("roots")
    for (i in 0 until arr.length()) {
        val r = arr.optJSONObject(i) ?: continue
        val p = r.str("path")
        if (p.isEmpty()) continue
        out.add(Folder(name = r.str("name"), path = p, hasDirs = r.optBoolean("hasDirs", true)))
    }
    return out
}

fun fmtDate(ms: Long): String {
    if (ms <= 0) return "—"
    val d = java.util.Date(ms)
    return java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(d)
}

fun fmtSize(b: Long): String {
    if (b < 1024) return "$b B"
    if (b < 1024 * 1024) return String.format(java.util.Locale.US, "%.1f KB", b / 1024.0)
    if (b < 1024L * 1024 * 1024) return String.format(java.util.Locale.US, "%.2f MB", b / 1024.0 / 1024.0)
    return String.format(java.util.Locale.US, "%.2f GB", b / 1024.0 / 1024.0 / 1024.0)
}

fun extFormat(path: String): String {
    val name = path.substringAfterLast('\\').substringAfterLast('/')
    val i = name.lastIndexOf('.')
    return if (i >= 0) name.substring(i + 1).uppercase() else ""
}

/** 路径是否位于 root 之下（兼容 Windows 反斜杠与 Android 正斜杠，忽略大小写）。 */
fun pathStartsWith(path: String, root: String): Boolean {
    if (path.isEmpty() || root.isEmpty()) return false
    val a = path.replace('\\', '/').trimEnd('/').lowercase()
    val b = root.replace('\\', '/').trimEnd('/').lowercase()
    return a == b || a.startsWith("$b/")
}
