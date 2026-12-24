package com.tagpot.app

import android.content.Context
import java.util.Locale

/** 中英双语：自动检测系统语言（首次），手动切换后记住。 */
object I18n {
    var lang: String = "zh"
        private set

    fun init(ctx: Context) {
        val saved = ctx.getSharedPreferences("tagpot", Context.MODE_PRIVATE).getString("lang", null)
        lang = saved ?: if (Locale.getDefault().language.startsWith("zh")) "zh" else "en"
    }

    fun setLang(ctx: Context, l: String) {
        lang = l
        ctx.getSharedPreferences("tagpot", Context.MODE_PRIVATE).edit().putString("lang", l).apply()
    }

    fun toggle(ctx: Context): String {
        setLang(ctx, if (lang == "zh") "en" else "zh")
        return lang
    }

    fun t(key: String, vararg args: Any?): String {
        val dict = if (lang == "zh") ZH else EN
        var s = dict[key] ?: ZH[key] ?: key
        args.forEachIndexed { i, a -> s = s.replace("{$i}", a.toString()) }
        return s
    }

    private val ZH = mapOf(
        "modeRemote" to "电脑图库",
        "modeLocal" to "本机相册",
        "scan" to "扫一扫连接电脑",
        "manual" to "手动输入地址",
        "notConnected" to "还没有连接电脑",
        "notConnectedHint" to "在电脑端点「手机连接」显示二维码，用这里扫一扫；或手动输入地址（如 Tailscale 虚拟 IP）连接。",
        "connecting" to "连接中…",
        "connectFail" to "连接失败：{0}",
        "badQr" to "无法识别这个二维码",
        "folders" to "选择文件夹",
        "refresh" to "刷新",
        "searchPh" to "搜索子文件夹…",
        "noSub" to "这个文件夹下没有子文件夹",
        "noMatch" to "没有匹配的子文件夹",
        "noImages" to "这个文件夹没有图片",
        "noImagesHint" to "图片都在子文件夹里，点右上角文件夹图标切换",
        "localSub" to "本机相册 · {0} 张（只读，备注存在 App 内）",
        "permTitle" to "需要相册权限",
        "permMsg" to "允许访问相册后才能浏览本机图片",
        "grant" to "去授权",
        "copyPrompt" to "复制提示词",
        "promptCopied" to "已复制提示词",
        "nothingToCopy" to "提示词是空的",
        "prompt" to "提示词",
        "promptPh" to "记录这张图的提示词…",
        "model" to "模型",
        "notDetected" to "未检测到",
        "loraName" to "Lora 名称",
        "loraStrength" to "Lora 强度",
        "addLora" to "+ 添加 Lora",
        "save" to "保存",
        "saved" to "已保存",
        "saveFail" to "保存失败：{0}",
        "created" to "创建日期",
        "resolution" to "分辨率",
        "size" to "文件大小",
        "format" to "格式",
        "srcProperty" to "图片属性 · 点保存写回电脑",
        "srcExif" to "图片属性（EXIF）· 点保存写回电脑",
        "srcGenerated" to "自动读取自生成参数 · 点保存写回电脑",
        "srcSidecar" to "该格式无法写入文件属性，提示词只存在电脑应用内",
        "srcLocal" to "本机图片备注 · 只保存在 App 内",
        "srcLocalDetected" to "自动检测到生成参数 · 备注存在 App 内（不改图片）",
        "manualTitle" to "手动连接",
        "manualAddr" to "地址（IP / 主机名，或粘贴电脑端完整链接）",
        "manualAddrPh" to "例如 100.64.0.5 或 http://192.168.3.5:8765/?t=…",
        "manualPort" to "端口",
        "manualToken" to "连接令牌",
        "manualTokenPh" to "扫码后自动记住",
        "connect" to "连接",
        "cancel" to "取消",
        "ok" to "确定",
        "manualInvalid" to "请填写地址",
        "loading" to "加载中…",
        "loadFail" to "加载失败：{0}",
        "imgFail" to "图片加载失败",
        "back" to "返回",
        "pickModel" to "选择模型",
        "pickLora" to "选择 Lora",
        "pickStrength" to "选择强度",
        "noCandidates" to "没有候选",
        "pickerCount" to "共 {0} 个候选",
        "pickerHint" to "点一项立即选择 · 点空白处取消",
        "disconnect" to "断开连接",
        "connectedTo" to "已连接 {0}",
        "connected" to "已连接",
        "noRoots" to "电脑端还没有添加文件夹",
        "pickLocalFolder" to "选择手机文件夹",
        "localFolderNone" to "未选择手机文件夹",
        "localPickHint" to "点右上角文件夹按钮，手动选择手机里的一个文件夹",
        "localEmpty" to "这个文件夹里没有图片",
        "localEmptyHint" to "换一个文件夹试试",
        "noRootsHint" to "先在电脑上添加文件夹，再回到这里刷新",
        "manualHint" to "同一 Wi-Fi 可直接填电脑的局域网 IP；异地可先组网（如 Tailscale），填虚拟 IP。令牌可在电脑端「手机连接」弹窗的链接里找到，扫过一次码后会记住。"
    )

    private val EN = mapOf(
        "modeRemote" to "Computer",
        "modeLocal" to "On Phone",
        "scan" to "Scan QR to connect",
        "manual" to "Enter address manually",
        "notConnected" to "Not connected to a computer",
        "notConnectedHint" to "Open “Connect Phone” on the desktop to show the QR code and scan it here; or enter an address (e.g. a Tailscale IP) manually.",
        "connecting" to "Connecting…",
        "connectFail" to "Connection failed: {0}",
        "badQr" to "Unrecognized QR code",
        "folders" to "Choose folder",
        "refresh" to "Refresh",
        "searchPh" to "Search subfolders…",
        "noSub" to "No subfolders here",
        "noMatch" to "No matching subfolders",
        "noImages" to "No images in this folder",
        "noImagesHint" to "Images live in subfolders — use the folder icon at the top right",
        "localSub" to "On this phone · {0} photos (read-only, notes kept in app)",
        "permTitle" to "Photo permission needed",
        "permMsg" to "Allow access to photos to browse this phone’s images",
        "grant" to "Allow",
        "copyPrompt" to "Copy prompt",
        "promptCopied" to "Prompt copied",
        "nothingToCopy" to "Nothing to copy",
        "prompt" to "Prompt",
        "promptPh" to "Write the prompt for this image…",
        "model" to "Model",
        "notDetected" to "Not detected",
        "loraName" to "Lora name",
        "loraStrength" to "Lora strength",
        "addLora" to "+ Add Lora",
        "save" to "Save",
        "saved" to "Saved",
        "saveFail" to "Save failed: {0}",
        "created" to "Created",
        "resolution" to "Resolution",
        "size" to "File size",
        "format" to "Format",
        "srcProperty" to "File property · saved back to the computer",
        "srcExif" to "File property (EXIF) · saved back to the computer",
        "srcGenerated" to "Read from generation metadata · saved back to the computer",
        "srcSidecar" to "This format cannot store properties; prompt kept in the desktop app only",
        "srcLocal" to "Local note · stored in this app only",
        "srcLocalDetected" to "Auto-detected from generation metadata · note kept in app (file untouched)",
        "manualTitle" to "Connect manually",
        "manualAddr" to "Address (IP / host, or paste the full desktop link)",
        "manualAddrPh" to "e.g. 100.64.0.5 or http://192.168.3.5:8765/?t=…",
        "manualPort" to "Port",
        "manualToken" to "Token",
        "manualTokenPh" to "Remembered after scanning",
        "connect" to "Connect",
        "cancel" to "Cancel",
        "ok" to "OK",
        "manualInvalid" to "Enter an address",
        "loading" to "Loading…",
        "loadFail" to "Load failed: {0}",
        "imgFail" to "Image failed to load",
        "back" to "Back",
        "pickModel" to "Pick model",
        "pickLora" to "Pick Lora",
        "pickStrength" to "Pick strength",
        "noCandidates" to "No candidates",
        "pickerCount" to "{0} candidates",
        "pickerHint" to "Tap an item to pick · tap outside to cancel",
        "disconnect" to "Disconnect",
        "connectedTo" to "Connected to {0}",
        "connected" to "Connected",
        "noRoots" to "No folders on the computer yet",
        "pickLocalFolder" to "Choose phone folder",
        "localFolderNone" to "No phone folder selected",
        "localPickHint" to "Tap the folder button at top right to pick a folder on this phone",
        "localEmpty" to "No images in this folder",
        "localEmptyHint" to "Try another folder",
        "noRootsHint" to "Add a folder on the desktop first, then refresh here",
        "manualHint" to "On the same Wi-Fi, enter the computer’s LAN IP. Remotely, join a mesh VPN such as Tailscale first and enter the virtual IP. The token is in the link inside the desktop “Connect Phone” dialog — it is remembered after the first scan."
    )
}
