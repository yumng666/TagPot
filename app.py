# -*- coding: utf-8 -*-
"""Tag Pot 桌面版启动器。

用 WebView2 起一个原生窗口承载界面，不打开浏览器、不显示地址栏与标签页。
后端仍然是 server.py 里的本地 HTTP 服务：本机 WebView 走 127.0.0.1 免令牌，
同时监听所有网卡（局域网 / Tailscale 虚拟网卡）供手机 App 扫码连接（带令牌校验）。
"""

import ctypes
import json
import os
import shutil
import sys
import threading
import time

FROZEN = bool(getattr(sys, "frozen", False))
if FROZEN:
    BASE = os.path.dirname(sys.executable)
else:
    BASE = os.path.dirname(os.path.abspath(__file__))

_vendor = os.path.join(BASE, "vendor")
if os.path.isdir(_vendor):
    sys.path.insert(0, _vendor)
os.chdir(BASE)

import server  # noqa: E402  （先把它要的 vendor 路径准备好）

try:
    import webview  # noqa: E402
except Exception as exc:  # pragma: no cover
    webview = None
    _IMPORT_ERROR = exc
else:
    _IMPORT_ERROR = None

VERSION = "1.1.8"
TITLE = "Tag Pot"
ICON = os.path.join(server.RES_DIR, "assets", "tagpot.ico")
DROP_MSG = "TagPotDrop"


def _install_webview2_hooks():
    """打开 WebView2 的外部拖放，并把拖入项的真实绝对路径交给后端暂存。

    HTML5 拖放拿不到绝对路径，只有 WebView2 的 AdditionalObjects 能给出
    CoreWebView2File.Path；这里截获页面发来的 TagPotDrop 消息。
    """
    try:
        from webview.platforms import edgechromium as ec
    except Exception:
        return False

    original_notify = ec.EdgeChrome.on_script_notify

    def on_script_notify(self, sender, args):
        try:
            if args.get_WebMessageAsJson() == '"%s"' % DROP_MSG:
                objs = args.get_AdditionalObjects()
                for f in list(objs or []):
                    path = getattr(f, "Path", None)
                    if path:
                        server.push_drop(path)
                return
        except Exception:
            pass
        return original_notify(self, sender, args)

    ec.EdgeChrome.on_script_notify = on_script_notify

    original_init = ec.EdgeChrome.__init__

    def __init__(self, *a, **kw):
        original_init(self, *a, **kw)
        ok = False
        try:
            self.webview.AllowExternalDrop = True
            ok = bool(self.webview.AllowExternalDrop)
        except Exception as exc:
            ok = "ERR %r" % (exc,)
        if os.environ.get("TAGPOT_LOG"):
            server._log("[dnd] AllowExternalDrop=%s" % ok)

    ec.EdgeChrome.__init__ = __init__
    return True


def _install_webview2_hooks():
    """打开 WebView2 的外部拖放，并把拖入项的真实绝对路径交给后端暂存。

    HTML5 拖放拿不到绝对路径，只有 WebView2 的 AdditionalObjects 能给出
    CoreWebView2File.Path；这里截获页面发来的 TagPotDrop 消息。
    """
    try:
        from webview.platforms import edgechromium as ec
    except Exception:
        return False

    original_notify = ec.EdgeChrome.on_script_notify

    def on_script_notify(self, sender, args):
        try:
            if args.get_WebMessageAsJson() == '"%s"' % DROP_MSG:
                objs = args.get_AdditionalObjects()
                for f in list(objs or []):
                    path = getattr(f, "Path", None)
                    if path:
                        server.push_drop(path)
                return
        except Exception:
            pass
        return original_notify(self, sender, args)

    ec.EdgeChrome.on_script_notify = on_script_notify

    original_init = ec.EdgeChrome.__init__

    def __init__(self, *a, **kw):
        original_init(self, *a, **kw)
        ok = False
        try:
            self.webview.AllowExternalDrop = True
            ok = bool(self.webview.AllowExternalDrop)
        except Exception as exc:
            ok = "ERR %r" % (exc,)
        if os.environ.get("TAGPOT_LOG"):
            server._log("[dnd] AllowExternalDrop=%s" % ok)

    ec.EdgeChrome.__init__ = __init__
    return True


def _seed_demo():
    """首次运行时把随包演示素材复制到 data/demo，并写好配置。

    用 .seeded 标记防止重复播种；若用户已经有自己的根目录，绝不覆盖。
    （配置意外被清空时，这里能让演示相册回来。）
    """
    try:
        marker = os.path.join(server.DATA_DIR, ".seeded")
        cfg = server._load_json(server.CONFIG_PATH, None) or {}
        if cfg.get("roots"):
            open(marker, "w").write("1")
            return
        if os.path.exists(marker):
            return
        src = server.DEMO_DIR
        if not os.path.isdir(src):
            return
        dst = os.path.join(server.DATA_DIR, "demo")
        if not os.path.isdir(dst):
            shutil.copytree(src, dst)
        roots = []
        for name in sorted(os.listdir(dst)):
            p = os.path.join(dst, name)
            if os.path.isdir(p):
                roots.append({"id": server._rid(p), "path": p})
        if roots and not cfg.get("roots"):
            # 优先选中带子文件夹的那个，首屏就能看到展开效果
            active = roots[0]["id"]
            for r in roots:
                try:
                    if any(os.path.isdir(os.path.join(r["path"], n)) for n in os.listdir(r["path"])):
                        active = r["id"]
                        break
                except Exception:
                    pass
            server._save_json(server.CONFIG_PATH, {"roots": roots, "active": active})
        open(marker, "w").write("1")
    except Exception:
        pass



def _msgbox(text, error=True):
    try:
        ctypes.windll.user32.MessageBoxW(None, text, TITLE, 0x10 if error else 0x40)
    except Exception:
        print(text)


def _app_id():
    """让任务栏把它当成独立应用，而不是 python 进程。"""
    try:
        ctypes.windll.shell32.SetCurrentProcessExplicitAppUserModelID("TagPot.Gallery.1")
    except Exception:
        pass


def _dress_titlebar(delay=1.0):
    """把系统标题栏染成与蓝白主题一致的浅色（Win11，失败自动忽略）。"""

    def run():
        time.sleep(delay)
        try:
            u32 = ctypes.windll.user32
            hwnd = u32.FindWindowW(None, TITLE)
            if not hwnd:
                return
            dwm = ctypes.windll.dwmapi

            def setv(attr, val):
                v = ctypes.c_int(val)
                dwm.DwmSetWindowAttribute(ctypes.c_void_p(hwnd), attr, ctypes.byref(v), 4)

            setv(20, 0)            # 关掉深色标题栏
            setv(35, 0x00F8F4F0)   # 标题栏底色 #F0F4F8 左右
            setv(36, 0x00331A0D)   # 标题文字 #0D1A33
        except Exception:
            pass

    threading.Thread(target=run, daemon=True).start()


def _window_size():
    """按屏幕逻辑尺寸取一个合适的初始窗口大小，避免小屏上超出边界。"""
    try:
        u32 = ctypes.windll.user32
        try:
            u32.SetProcessDpiAwarenessContext(ctypes.c_void_p(-4))  # PER_MONITOR_AWARE_V2
        except Exception:
            pass
        sw, sh = u32.GetSystemMetrics(0), u32.GetSystemMetrics(1)
        dpi = u32.GetDpiForSystem() if hasattr(u32, "GetDpiForSystem") else 96
        scale = (dpi or 96) / 96.0
        lw, lh = sw / scale, sh / scale
        return (
            int(min(1360, max(1000, lw - 120))),
            int(min(880, max(640, lh - 140))),
        )
    except Exception:
        return 1360, 880


# ---------------------------------------------------------------- 窗口位置记忆
POS_PATH = os.path.join(server.DATA_DIR, "window.json")


def _screen_metrics():
    """整块虚拟桌面的范围（逻辑像素，与 _window_size / create_window 同一套换算）。"""
    try:
        u32 = ctypes.windll.user32
        vx, vy = u32.GetSystemMetrics(76), u32.GetSystemMetrics(77)     # X/YVIRTUALSCREEN
        vw, vh = u32.GetSystemMetrics(78), u32.GetSystemMetrics(79)     # CX/CYVIRTUALSCREEN
        if not vw or not vh:
            vw, vh = u32.GetSystemMetrics(0), u32.GetSystemMetrics(1)
            vx = vy = 0
        dpi = u32.GetDpiForSystem() if hasattr(u32, "GetDpiForSystem") else 96
        scale = (dpi or 96) / 96.0
        return vx / scale, vy / scale, vw / scale, vh / scale
    except Exception:
        return 0.0, 0.0, 1360.0, 880.0


def _position_ok(x, y, w, h):
    """位置是否还能用：窗口至少有一块落在当前桌面上，且足够抓取标题栏。"""
    vx, vy, vw, vh = _screen_metrics()
    vis_w = min(x + w, vx + vw) - max(x, vx)
    vis_h = min(y + h, vy + vh) - max(y, vy)
    return vis_w >= 240 and vis_h >= 120 and y >= vy - 4


def _read_window_pos(w, h):
    """读上次的位置；文件不存在、损坏、越界都返回 None（交给默认居中）。"""
    try:
        with open(POS_PATH, "r", encoding="utf-8") as f:
            d = json.load(f)
        x, y = int(d["x"]), int(d["y"])
        if abs(x) > 100000 or abs(y) > 100000 or not _position_ok(x, y, w, h):
            raise ValueError("位置不可用")
        return x, y
    except FileNotFoundError:
        return None
    except Exception:
        try:
            os.remove(POS_PATH)        # 损坏或失效的记录直接清掉，下次不再回退
        except Exception:
            pass
        return None


def _save_window_pos(x, y):
    try:
        vx, vy, vw, vh = _screen_metrics()
        tmp = POS_PATH + ".tmp"
        with open(tmp, "w", encoding="utf-8") as f:
            json.dump({"x": int(x), "y": int(y),
                       "screen": [round(vx), round(vy), round(vw), round(vh)]}, f)
        os.replace(tmp, POS_PATH)
    except Exception:
        pass        # 位置存不下不影响正常关闭


def _window_is_normal():
    """窗口当前是否处于普通状态（最大化/最小化时坐标不可靠，不记）。"""
    try:
        from ctypes import wintypes
        u32 = ctypes.windll.user32
        mine = os.getpid()
        found = []
        WNDENUMPROC = ctypes.WINFUNCTYPE(wintypes.BOOL, wintypes.HWND, wintypes.LPARAM)

        def cb(hwnd, _lp):
            pid = wintypes.DWORD()
            u32.GetWindowThreadProcessId(hwnd, ctypes.byref(pid))
            if pid.value == mine and u32.IsWindowVisible(hwnd) and u32.GetWindowTextLengthW(hwnd) > 0:
                found.append(hwnd)
            return True

        u32.EnumWindows(WNDENUMPROC(cb), 0)
        if not found:
            return False

        class WINDOWPLACEMENT(ctypes.Structure):
            _fields_ = [("length", ctypes.c_uint), ("flags", ctypes.c_uint),
                        ("showCmd", ctypes.c_uint), ("ptMin", wintypes.POINT),
                        ("ptMax", wintypes.POINT), ("rcNormal", wintypes.RECT)]

        wp = WINDOWPLACEMENT()
        wp.length = ctypes.sizeof(WINDOWPLACEMENT)
        if not u32.GetWindowPlacement(found[0], ctypes.byref(wp)):
            return False
        return wp.showCmd == 1          # SW_SHOWNORMAL
    except Exception:
        return False


def _selftest():
    """TAGPOT_SELFTEST=1 时，在真实窗口里跑一遍断言后自动关闭。"""
    print("SELFTEST-BOOT", flush=True)
    time.sleep(4.0)
    print("SELFTEST-WAKE windows=%d" % len(webview.windows), flush=True)
    w = webview.windows[0] if webview.windows else None
    try:
        if w is None:
            print("SELFTEST-ERROR no window", flush=True)
            return
        r = w.evaluate_js(
            "JSON.stringify({"
            "ready: document.documentElement.dataset.appReady || '',"
            "roots: document.querySelectorAll('#menu > .group').length,"
            "subOpen: (document.querySelector('#menu .sub') || {}).offsetHeight || 0,"
            "tiles: document.querySelectorAll('#masonry .tile').length,"
            "decoded: [...document.querySelectorAll('#masonry img')].filter(i => i.naturalWidth > 0).length,"
            "hasActive: !!document.querySelector('#menu .item.active'),"
            "path: document.getElementById('pathText').textContent,"
            "vw: innerWidth, vh: innerHeight"
            "})"
        )
        print("SELFTEST " + str(r), flush=True)
    except Exception as exc:
        print("SELFTEST-ERROR " + repr(exc), flush=True)
    finally:
        try:
            if w is not None:
                w.destroy()
        except Exception:
            pass


def _wait_port(port, timeout=10.0):
    """等服务真正能连上再开窗口，否则 WebView2 有可能先导航到错误页。"""
    import socket
    t0 = time.time()
    while time.time() - t0 < timeout:
        try:
            with socket.create_connection(("127.0.0.1", port), 0.3):
                return True
        except OSError:
            time.sleep(0.05)
    return False


_MUTEX_HANDLE = None          # 保持引用，进程活着就一直占着
_INSTANCE_MUTEX = "Local\\TagPot_SingleInstance"


def _own_process_names():
    names = {"tagpot.exe"}
    try:
        names.add(os.path.basename(sys.executable).lower())
    except Exception:
        pass
    return names


def _find_running_window():
    """找同进程名（TagPot.exe）的可见顶层窗口。"""
    from ctypes import wintypes
    u32 = ctypes.windll.user32
    k32 = ctypes.windll.kernel32
    hits = []
    own = _own_process_names()

    WNDENUMPROC = ctypes.WINFUNCTYPE(wintypes.BOOL, wintypes.HWND, wintypes.LPARAM)

    def cb(hwnd, _lp):
        try:
            if not u32.IsWindowVisible(hwnd) or u32.GetWindowTextLengthW(hwnd) <= 0:
                return True
            pid = wintypes.DWORD()
            u32.GetWindowThreadProcessId(hwnd, ctypes.byref(pid))
            h = k32.OpenProcess(0x1000, False, pid.value)      # QUERY_LIMITED_INFORMATION
            if h:
                buf = ctypes.create_unicode_buffer(1024)
                size = wintypes.DWORD(1024)
                if k32.QueryFullProcessImageNameW(h, 0, buf, ctypes.byref(size)):
                    if os.path.basename(buf.value).lower() in own:
                        hits.append(hwnd)
                k32.CloseHandle(h)
        except Exception:
            pass
        return True

    u32.EnumWindows(WNDENUMPROC(cb), 0)
    return hits[0] if hits else None


def _activate_window(hwnd):
    """还原并置顶旧窗口；系统拒绝置顶时闪任务栏提示。"""
    u32 = ctypes.windll.user32
    k32 = ctypes.windll.kernel32
    try:
        try:
            k32.AllowSetForegroundWindow(-1)          # ASFW_ANY：本进程有前台权时放开限制
        except Exception:
            pass
        if u32.IsIconic(hwnd):
            u32.ShowWindow(hwnd, 9)                   # SW_RESTORE
        u32.ShowWindow(hwnd, 5)                       # SW_SHOW
        u32.BringWindowToTop(hwnd)
        u32.SetForegroundWindow(hwnd)

        class FLASHWINFO(ctypes.Structure):
            _fields_ = [("cbSize", ctypes.c_uint), ("hwnd", ctypes.c_void_p),
                        ("dwFlags", ctypes.c_uint), ("uCount", ctypes.c_uint),
                        ("dwTimeout", ctypes.c_uint)]

        fi = FLASHWINFO(ctypes.sizeof(FLASHWINFO), ctypes.c_void_p(int(hwnd)),
                        0x2 | 0xC, 3, 0)              # FLASHW_TRAY | FLASHW_TIMERNOFG
        u32.FlashWindowEx(ctypes.byref(fi))
        return True
    except Exception:
        return False


def _claim_single_instance():
    """第一个实例返回 True；已有实例则把它的窗口调到前台并返回 False。"""
    global _MUTEX_HANDLE
    k32 = ctypes.windll.kernel32
    k32.CreateMutexW.restype = ctypes.c_void_p
    _MUTEX_HANDLE = k32.CreateMutexW(None, False, _INSTANCE_MUTEX)
    if k32.GetLastError() != 183:          # ERROR_ALREADY_EXISTS
        return True
    # 已有实例：尽力把它叫到前面，然后自己退出
    for _ in range(6):                     # 窗口可能还在启动中，短暂重试
        hwnd = _find_running_window()
        if hwnd and _activate_window(hwnd):
            return False
        time.sleep(0.25)
    return False


def _bind_position_memory(win):
    """关闭前记住位置；拖动过程中也做一次防抖保存（防强杀丢失）。"""
    pending = {"t": None}

    def save_now(x=None, y=None):
        try:
            if not _window_is_normal():
                return
            if x is None:
                x, y = win.x, win.y
            _save_window_pos(x, y)
        except Exception:
            pass

    def on_closing():
        save_now()

    def on_moved(x, y):
        t = pending.get("t")
        if t is not None:
            t.cancel()
        timer = threading.Timer(0.8, lambda: save_now(x, y))
        timer.daemon = True
        pending["t"] = timer
        timer.start()

    try:
        win.events.closing += on_closing
        win.events.moved += on_moved
    except Exception:
        pass


def main():
    if not _claim_single_instance():
        return 0                           # 已在运行：已切到旧窗口，本进程直接退出
    if webview is None:
        _msgbox(
            "缺少桌面窗口依赖 pywebview。\n\n请在命令行执行：\n"
            'pip install --target "%s" pywebview\n\n%s' % (os.path.join(BASE, "vendor"), _IMPORT_ERROR)
        )
        return 1

    _app_id()
    _install_webview2_hooks()

    httpd, port = server.build_httpd(8765)
    for r in server.STATE["roots"]:
        server._queue_autowrite(r["path"])   # 启动即后台批量写入备注（已有备注的会跳过）
    if httpd is None:
        _msgbox("没有可用端口（8765 起 12 个都被占用）。")
        return 1

    threading.Thread(target=httpd.serve_forever, daemon=True).start()
    if not _wait_port(port):
        _msgbox("本地服务没有启动起来（端口 %d）。" % port)
        return 1
    url = "http://127.0.0.1:%d/?shell=desktop" % port

    w, h = _window_size()
    # 关掉内核自带的中键自动滚动（页面里也有一层 JS 拦截，双保险）
    os.environ.setdefault("WEBVIEW2_ADDITIONAL_BROWSER_ARGUMENTS",
                          "--disable-features=MiddleClickAutoscroll")
    pos = _read_window_pos(w, h)      # 无记录 / 损坏 / 越界 → None（默认居中）
    win = webview.create_window(
        TITLE,
        url,
        width=w,
        height=h,
        x=pos[0] if pos else None,
        y=pos[1] if pos else None,
        min_size=(960, 600),
        background_color="#f5f8ff",
        text_select=False,
        zoomable=False,
    )
    _bind_position_memory(win)
    _dress_titlebar()

    try:
        webview.start(
            func=_selftest if os.environ.get("TAGPOT_SELFTEST") else None,
            icon=ICON if os.path.exists(ICON) else None,
            private_mode=False,
            storage_path=os.path.join(server.DATA_DIR, "webview"),
        )
    finally:
        try:
            httpd.shutdown()
        except Exception:
            pass
    return 0


if __name__ == "__main__":
    try:
        sys.exit(main())
    except Exception:
        import traceback
        log = os.path.join(server.DATA_DIR, "error.log")
        try:
            os.makedirs(server.DATA_DIR, exist_ok=True)
            with open(log, "w", encoding="utf-8") as f:
                f.write(traceback.format_exc())
        except Exception:
            log = "(无法写入日志)"
        _msgbox("Tag Pot 启动失败。\n日志：%s\n\n%s" % (log, traceback.format_exc()[-600:]))
        sys.exit(1)
