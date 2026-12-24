/* ============================================================
   Tag Pot · 前端逻辑
   ============================================================ */
'use strict';

const $ = (s, r = document) => r.querySelector(s);
const enc = encodeURIComponent;

/* ------------------------------------------------------------ 中英双语 */
const I18N = {
  zh: {
    title: 'Tag Pot · 相册',
    addFolder: '添加文件夹', phoneBtn: '手机连接', langBtn: '切换语言',
    refresh: '立即刷新', prev: '上一张', next: '下一张', close: '关闭',
    mDate: '创建日期', mRes: '分辨率', mSize: '文件大小', mFmt: '格式',
    model: '模型', notDetected: '未检测到', prompt: '提示词', copyPrompt: '复制提示词',
    notePh: '记录这张图的提示词…',
    noteSrcProperty: '图片属性 · 关闭弹窗自动保存',
    noteSrcExif: '图片属性（EXIF）· 关闭弹窗自动保存',
    noteSrcGenerated: '自动读取自生成参数 · 关闭弹窗自动保存',
    noteSrcSidecar: '该格式无法写入文件属性，提示词只存在应用内',
    noteReading: '读取中…', noteReadFail: '提示词读取失败',
    promptCopied: '已复制提示词', nothingToCopy: '提示词是空的，没有可复制的内容',
    copyFailed: '复制失败，请手动选择文本复制',
    promptSaved: '提示词已保存', promptStoredLocal: '已存到应用内：这张图无法写入文件属性',
    promptSaveFail: '提示词保存失败：{err}', genSaveFail: '模型 / Lora 保存失败：{err}',
    countPhotos: '{n} 张',
    noFolder: '未选择文件夹', pickFolderHint: '在左侧添加或选择一个文件夹',
    emptyNoFolders: '还没有文件夹',
    emptyNoFoldersHint: '点左上角「添加文件夹」，或把文件夹直接拖到那个按钮上',
    emptyRemoved: '已移除该文件夹',
    folderNoImages: '这个文件夹没有图片',
    folderInSubfolders: '图片都在子文件夹里，点左侧的子文件夹看看',
    folderEmptyHint: '把图片放进来后点右上角刷新，或换一个文件夹',
    confirm: '确认', ok: '确定', cancel: '取消',
    removeTitle: '从 Tag Pot 移除「{name}」？',
    removeMsg: '只从左侧列表移除，不会删除磁盘上的文件。', remove: '移除',
    loraNamePh: 'Lora 名称', loraStrength: 'Lora 强度', addLora: '添加一个 Lora',
    serverTimeout: '后端响应超时',
    addedFolder: '已添加文件夹', alreadyInList: '该文件夹已在列表中',
    pkSub: '选一个文件夹加进左侧列表，也可以把文件夹直接拖到「添加文件夹」按钮上',
    pkInputPh: '输入完整路径后回车，例如 D:\\Photos\\2026', pkGo: '前往',
    pkWillAdd: '将添加', pkAdd: '添加此文件夹',
    pkThisPC: '此电脑', pkPlaces: '位置', pkDrives: '磁盘', pkUp: '返回上一级',
    pkLoading: '读取中…', pkUnreachable: '无法访问该文件夹',
    pkNoSub: '这个文件夹没有子文件夹，可以直接添加当前文件夹',
    dropNoFolder: '没识别到文件夹，换个位置再试试',
    dropNoPath: '读不到拖入文件夹的路径，请改用「添加文件夹」',
    dropReady: '松手即可添加', dropToAdd: '把文件夹拖到左侧「添加文件夹」按钮上',
    connectFail: '无法连接服务：{err}',
    searchPh: '搜索子文件夹…', searchTitle: '搜索当前文件夹的子文件夹',
    searchEmpty: '这个文件夹下没有子文件夹', searchNoMatch: '没有匹配的子文件夹',
    connTitle: '手机连接',
    connSub: '用 Tag Pot 手机 App 扫码连接电脑，即可在手机上浏览这台电脑的图库',
    connAddr: '当前地址', connCopy: '复制链接', connCopied: '链接已复制',
    connFoot: '同一 Wi-Fi 下直接扫码；异地可先用 Tailscale 等工具组网，再选择下方的 Tailscale 地址扫码。',
    connNoteLan: '手机和电脑连着同一个 Wi-Fi 时，直接用 App 扫这个二维码。',
    connNoteTailscale: '异地连接：手机和电脑都登录 Tailscale 后，用 App 扫这个二维码即可。',
    connLoadFail: '获取连接信息失败：{err}', connNoQr: '二维码生成失败，请手动填写地址',
    connLanTag: '局域网', connOtherTag: '其他',
    connNoNet: '未找到可用的网络地址，请先连接 Wi-Fi 或局域网'
  },
  en: {
    title: 'Tag Pot · Gallery',
    addFolder: 'Add Folder', phoneBtn: 'Connect phone', langBtn: 'Switch language',
    refresh: 'Refresh now', prev: 'Previous', next: 'Next', close: 'Close',
    mDate: 'Created', mRes: 'Resolution', mSize: 'File size', mFmt: 'Format',
    model: 'Model', notDetected: 'Not detected', prompt: 'Prompt', copyPrompt: 'Copy prompt',
    notePh: 'Write the prompt for this image…',
    noteSrcProperty: 'File property · auto-saved on close',
    noteSrcExif: 'File property (EXIF) · auto-saved on close',
    noteSrcGenerated: 'Read from generation metadata · auto-saved on close',
    noteSrcSidecar: 'This format cannot store file properties; prompt kept in app only',
    noteReading: 'Loading…', noteReadFail: 'Failed to read prompt',
    promptCopied: 'Prompt copied', nothingToCopy: 'Nothing to copy',
    copyFailed: 'Copy failed, select and copy manually',
    promptSaved: 'Prompt saved', promptStoredLocal: 'Saved in app: this file cannot store properties',
    promptSaveFail: 'Failed to save prompt: {err}', genSaveFail: 'Failed to save model / Lora: {err}',
    countPhotos: '{n} photos',
    noFolder: 'No folder selected', pickFolderHint: 'Add or pick a folder on the left',
    emptyNoFolders: 'No folders yet',
    emptyNoFoldersHint: 'Click “Add Folder” at top-left, or drag a folder onto that button',
    emptyRemoved: 'Folder removed',
    folderNoImages: 'No images in this folder',
    folderInSubfolders: 'Images are in subfolders — open them on the left',
    folderEmptyHint: 'Put images here then hit refresh, or pick another folder',
    confirm: 'Confirm', ok: 'OK', cancel: 'Cancel',
    removeTitle: 'Remove “{name}” from Tag Pot?',
    removeMsg: 'Only removes it from the left list. Nothing on disk is deleted.', remove: 'Remove',
    loraNamePh: 'Lora name', loraStrength: 'Lora strength', addLora: 'Add a Lora',
    serverTimeout: 'Server response timed out',
    addedFolder: 'Folder added', alreadyInList: 'Folder is already in the list',
    pkSub: 'Pick a folder to add to the list, or drag a folder onto the “Add Folder” button',
    pkInputPh: 'Type a full path and press Enter, e.g. D:\\Photos\\2026', pkGo: 'Go',
    pkWillAdd: 'Will add', pkAdd: 'Add this folder',
    pkThisPC: 'This PC', pkPlaces: 'Places', pkDrives: 'Drives', pkUp: 'Up one level',
    pkLoading: 'Loading…', pkUnreachable: 'Cannot access this folder',
    pkNoSub: 'No subfolders here — you can add this folder directly',
    dropNoFolder: 'No folder detected, try again',
    dropNoPath: 'Cannot read the dropped folder path, use “Add Folder” instead',
    dropReady: 'Release to add', dropToAdd: 'Drop a folder onto the “Add Folder” button',
    connectFail: 'Cannot reach the service: {err}',
    searchPh: 'Search subfolders…', searchTitle: 'Search subfolders of this folder',
    searchEmpty: 'No subfolders in this folder', searchNoMatch: 'No matching subfolders',
    connTitle: 'Connect Phone',
    connSub: 'Scan with the Tag Pot mobile app to browse this computer’s gallery on your phone',
    connAddr: 'Current address', connCopy: 'Copy link', connCopied: 'Link copied',
    connFoot: 'Scan directly on the same Wi-Fi. For remote access, join Tailscale on both devices and scan the Tailscale address below.',
    connNoteLan: 'Phone and computer are on the same Wi-Fi: scan this QR code with the app.',
    connNoteTailscale: 'Remote: sign in to Tailscale on both devices, then scan this QR code with the app.',
    connLoadFail: 'Failed to get connection info: {err}', connNoQr: 'QR generation failed, enter the address manually',
    connLanTag: 'LAN', connOtherTag: 'Other',
    connNoNet: 'No network address found. Connect to Wi-Fi / a network first'
  }
};

/* 后端中文报错 → 英文（其余消息原样透传） */
const SERVER_EN = {
  '路径不可访问': 'Path not accessible',
  '目录不可访问': 'Folder not accessible',
  '文件不可访问': 'File not accessible',
  '无法读取': 'Unable to read',
  '读取失败': 'Read failed',
  '缩略图生成失败': 'Thumbnail failed',
  '路径为空': 'Path is empty',
  '不是一个有效的文件夹': 'Not a valid folder',
  '没有可保存的内容': 'Nothing to save',
  '需要连接令牌': 'Connection token required',
  'not found': 'Not found'
};

function detectLang() {
  try {
    const saved = localStorage.getItem('tagpot.lang');
    if (saved === 'zh' || saved === 'en') return saved;
  } catch (e) { /* 忽略 */ }
  const nav = (navigator.languages && navigator.languages[0]) || navigator.language || '';
  return /^zh/i.test(nav) ? 'zh' : 'en';
}

let LANG = detectLang();

function t(key, vars) {
  let s = (I18N[LANG] && I18N[LANG][key]) || I18N.zh[key] || key;
  if (vars) {
    for (const k in vars) s = s.split('{' + k + '}').join(String(vars[k]));
  }
  return s;
}

function trMsg(msg) {
  const s = String(msg == null ? '' : msg);
  if (LANG !== 'en') return s;
  if (SERVER_EN[s]) return SERVER_EN[s];
  if (s.startsWith('写入失败：')) return 'Write failed: ' + s.slice(5);
  return s;
}

/* 手机通过局域网 / 虚拟网卡访问时，二维码链接里带着令牌（?t=...） */
const TOKEN = (() => {
  try {
    const q = new URLSearchParams(location.search).get('t');
    if (q) {
      localStorage.setItem('tagpot.t', q);
      return q;
    }
    return localStorage.getItem('tagpot.t') || '';
  } catch (e) { return ''; }
})();

function withToken(url) {
  if (!TOKEN || !url || url.startsWith('http')) return url;
  return url + (url.indexOf('?') >= 0 ? '&' : '?') + 't=' + enc(TOKEN);
}

const SVG_FOLDER =
  '<svg class="ico" viewBox="0 0 24 24" fill="none"><path d="M3 7.6A2.6 2.6 0 0 1 5.6 5h3c.55 0 1.08.22 1.47.61L11.3 6.8h7.1A2.6 2.6 0 0 1 21 9.4v7A2.6 2.6 0 0 1 18.4 19H5.6A2.6 2.6 0 0 1 3 16.4V7.6Z" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round"/></svg>';
const SVG_CARET =
  '<svg class="caret" viewBox="0 0 16 16" fill="none"><path d="M6 3.6L10.4 8 6 12.4" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"/></svg>';
const SVG_X =
  '<svg viewBox="0 0 12 12" fill="none"><path d="M3 3l6 6M9 3L3 9" stroke="currentColor" stroke-width="1.5" stroke-linecap="round"/></svg>';
const SVG_SEARCH =
  '<svg viewBox="0 0 16 16" fill="none"><circle cx="7" cy="7" r="4.1" stroke="currentColor" stroke-width="1.5"/><path d="M10.2 10.2 13.4 13.4" stroke="currentColor" stroke-width="1.5" stroke-linecap="round"/></svg>';

const S = {
  roots: [],
  nodes: new Map(),      // path -> node
  active: null,
  images: [],
  tiles: new Map(),      // path -> {el, img, item}
  folderPath: null,
  loadToken: 0,
  metaToken: 0,
  modalOpen: false,
  modalIdx: -1,
  noteOriginal: '',
  timer: null,
  selEl: null,
  chaseRaf: 0,
  chaseUntil: 0,
  vocab: null,          // 当前文件夹的模型 / Lora / 强度词表（检测值 + 标注值）
  vocabLoading: false
};

/* ------------------------------------------------------------ HTTP */
async function api(url, opt = {}) {
  const init = Object.assign({}, opt);
  if (init.body) init.headers = { 'Content-Type': 'application/json' };
  if (TOKEN) init.headers = Object.assign({ 'X-TagPot-Token': TOKEN }, init.headers || {});
  // 后端偶尔会卡（例如属性写入被系统阻塞）：加超时，别让界面一直「读取中」
  const ac = new AbortController();
  const timer = setTimeout(() => ac.abort(), init.timeout || 25000);
  init.signal = ac.signal;
  try {
    const res = await fetch(withToken(url), init);
    const ct = res.headers.get('content-type') || '';
    const data = ct.includes('json') ? await res.json().catch(() => ({})) : await res.text();
    if (!res.ok) throw new Error(trMsg((data && data.error) || ('HTTP ' + res.status)));
    return data;
  } catch (e) {
    if (e && e.name === 'AbortError') throw new Error(t('serverTimeout'));
    throw e;
  } finally {
    clearTimeout(timer);
  }
}

/* ------------------------------------------------------------ 工具 */
function fmtDate(ms) {
  if (!ms) return '—';
  const d = new Date(ms);
  const p = n => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}`;
}

function fmtSize(b) {
  if (!b && b !== 0) return '—';
  if (b < 1024) return b + ' B';
  if (b < 1024 * 1024) return (b / 1024).toFixed(1) + ' KB';
  if (b < 1024 * 1024 * 1024) return (b / 1024 / 1024).toFixed(2) + ' MB';
  return (b / 1024 / 1024 / 1024).toFixed(2) + ' GB';
}

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

function relPos(el, container) {
  let x = 0, y = 0, n = el;
  while (n && n !== container) {
    x += n.offsetLeft;
    y += n.offsetTop;
    n = n.offsetParent;
    if (!n) break;
  }
  return { x, y, w: el.offsetWidth, h: el.offsetHeight };
}

function afterHeight(el, cb) {
  let done = false;
  const finish = () => {
    if (done) return;
    done = true;
    el.removeEventListener('transitionend', onEnd);
    cb();
  };
  const onEnd = e => {
    if (e.target === el && e.propertyName === 'height') finish();
  };
  el.addEventListener('transitionend', onEnd);
  setTimeout(finish, 560);
}

let _toastEl = null, _toastTimer = 0;
function toast(msg, kind) {
  if (!_toastEl) {
    _toastEl = document.createElement('div');
    _toastEl.className = 'toast';
    document.body.appendChild(_toastEl);
  }
  _toastEl.textContent = msg;
  _toastEl.classList.toggle('bad', kind === 'bad');
  _toastEl.classList.add('on');
  clearTimeout(_toastTimer);
  _toastTimer = setTimeout(() => _toastEl.classList.remove('on'), 2200);
}

/* ------------------------------------------------------------ 复制到剪贴板 */
async function copyText(text) {
  try {
    if (navigator.clipboard && window.isSecureContext) {
      await navigator.clipboard.writeText(text);
      return true;
    }
  } catch (e) { /* 退回到 execCommand */ }
  try {
    const ta = document.createElement('textarea');
    ta.value = text;
    ta.setAttribute('readonly', '');
    ta.style.cssText = 'position:fixed;left:-9999px;top:0;opacity:0';
    document.body.appendChild(ta);
    ta.select();
    ta.setSelectionRange(0, ta.value.length);
    const ok = document.execCommand('copy');
    ta.remove();
    return ok;
  } catch (e) {
    return false;
  }
}

/* ------------------------------------------------------------ 静态文案应用 */
function applyStaticI18n() {
  document.documentElement.lang = LANG === 'zh' ? 'zh-CN' : 'en';
  document.body.dataset.lang = LANG;
  document.title = t('title');
  document.querySelectorAll('[data-i18n]').forEach((el) => {
    const k = el.getAttribute('data-i18n');
    if (I18N[LANG][k] !== undefined) el.textContent = t(k);
  });
  document.querySelectorAll('[data-i18n-ph]').forEach((el) => {
    el.setAttribute('placeholder', t(el.getAttribute('data-i18n-ph')));
  });
  document.querySelectorAll('[data-i18n-title]').forEach((el) => {
    el.setAttribute('title', t(el.getAttribute('data-i18n-title')));
  });
  const cap = $('#langCap');
  if (cap) cap.textContent = LANG === 'zh' ? '中文' : 'English';
  const lbl = document.querySelector('#addBtn .add-label');
  if (lbl && !$('#addBtn').classList.contains('drop-on')) lbl.textContent = t('addFolder');
}

function applyLang() {
  applyStaticI18n();
  closeGenPicker();
  if (typeof refreshUiTexts === 'function') refreshUiTexts();
}

/* ------------------------------------------------------------ 侧栏：节点 */
function createNode(o) {
  return {
    id: o.id || null,
    // 根目录与子目录可能指向同一路径，键空间必须分开
    key: (o.depth === 0 ? 'r:' : 'c:') + o.path,
    name: o.name,
    path: o.path,
    depth: o.depth,
    hasDirs: o.hasDirs !== false,
    parent: o.parent || null,
    dirs: null,
    rendered: false,
    loaded: false,
    loading: false,
    open: false,
    el: null,
    itemEl: null,
    subEl: null,
    innerEl: null
  };
}

function buildNodeEl(node) {
  const group = document.createElement('div');
  group.className = 'group' + (node.depth ? ' depth-' + Math.min(node.depth, 2) : '');
  group.dataset.path = node.path;

  const item = document.createElement('div');
  item.className = 'item';
  item.dataset.path = node.path;
  item.title = node.path;
  item.innerHTML =
    SVG_FOLDER +
    '<span class="label"></span>' +
    (node.depth === 0 ? '<button class="rm sear" type="button" title="' + t('searchTitle') + '">' + SVG_SEARCH + '</button>' : '') +
    (node.depth === 0 ? '<button class="rm rm-root" type="button" title="从列表移除">' + SVG_X + '</button>' : '') +
    (node.hasDirs ? SVG_CARET : SVG_CARET.replace('class="caret"', 'class="caret" style="opacity:0"'));
  item.querySelector('.label').textContent = node.name;
  const rmTitleEl = item.querySelector('.rm-root');
  if (rmTitleEl) rmTitleEl.title = LANG === 'zh' ? '从列表移除' : 'Remove from list';

  const sub = document.createElement('div');
  sub.className = 'sub';
  const inner = document.createElement('div');
  inner.className = 'sub-inner';
  sub.appendChild(inner);

  group.appendChild(item);
  group.appendChild(sub);

  node.el = group;
  node.itemEl = item;
  node.subEl = sub;
  node.innerEl = inner;

  item.addEventListener('click', e => {
    if (e.target.closest('.rm')) return;
    onItemClick(node);
  });

  const sear = item.querySelector('.rm.sear');
  if (sear) {
    sear.addEventListener('click', (e) => {
      e.stopPropagation();
      toggleDirSearch(node, item, sear);
    });
  }

  const rm = item.querySelector('.rm-root');
  if (rm) {
    rm.addEventListener('click', async e => {
      e.stopPropagation();
      const okGo = await askConfirm({
        title: t('removeTitle', { name: node.name }),
        message: t('removeMsg'),
        okText: t('remove'),
        danger: true
      });
      if (!okGo) return;
      try {
        const r = await api('/api/roots/remove', {
          method: 'POST',
          body: JSON.stringify({ id: node.id })
        });
        group.style.transition = 'opacity .2s, transform .2s';
        group.style.opacity = '0';
        group.style.transform = 'translateX(-8px)';
        setTimeout(() => {
          group.remove();
          S.nodes.delete(node.key);
          if (S.active === node) {
            S.active = null;
            S.selEl.style.opacity = '0';
            renderEmpty('emptyRemoved');
          }
        }, 200);
        S.roots = r.roots;
      } catch (err) {
        toast(err.message, 'bad');
      }
    });
  }

  return group;
}

function buildRoots(roots) {
  S.roots = roots;
  S.nodes.clear();
  S.active = null;
  const menu = $('#menu');
  menu.innerHTML = '<div class="sel" id="sel"></div>';
  S.selEl = $('#sel');
  roots.forEach(r => addRootNode(r));
}

function addRootNode(r) {
  const node = createNode({
    id: r.id,
    name: r.name,
    path: r.path,
    depth: 0,
    hasDirs: r.hasDirs !== false
  });
  S.nodes.set(node.key, node);
  $('#menu').appendChild(buildNodeEl(node));
  return node;
}

/* ------------------------------------------------------------ 弹性跟随的选中块 */
function placeSel() {
  const node = S.active;
  if (!node || !S.selEl) return;
  const p = relPos(node.itemEl, $('#menu'));
  const st = S.selEl.style;
  st.left = p.x + 'px';
  st.width = p.w + 'px';
  st.height = p.h + 'px';
  st.transform = `translateY(${p.y}px)`;
  st.opacity = '1';
}

/**
 * 折叠/展开会让后续栏目位移，选中块需要一路跟随，
 * 所以在动画期间用 rAF 持续把目标位置喂给同一个过渡元素。
 */
function chase(ms = 780) {
  S.chaseUntil = performance.now() + ms;
  if (S.chaseRaf) return;
  const step = () => {
    S.chaseRaf = 0;
    if (!S.active) return;
    placeSel();
    if (performance.now() < S.chaseUntil) S.chaseRaf = requestAnimationFrame(step);
  };
  S.chaseRaf = requestAnimationFrame(step);
}

/* ------------------------------------------------------------ 选中 / 展开 */
function selectNode(node) {
  if (S.active === node) {
    placeSel();
    return;
  }
  if (S.active) S.active.itemEl.classList.remove('active');
  S.active = node;
  node.itemEl.classList.add('active');
  placeSel();
  chase();
  node.itemEl.scrollIntoView({ block: 'nearest' });
  loadFolder(node);
  api('/api/active', { method: 'POST', body: JSON.stringify({ id: node.id }) }).catch(() => {});
}

/* ------------------------------------------------------------ 确认弹窗 */
let confirmResolve = null;

function askConfirm(opts) {
  return new Promise((resolve) => {
    confirmResolve = resolve;
    $('#cfTitle').textContent = opts.title || t('confirm');
    const msg = $('#cfMsg');
    msg.textContent = opts.message || '';
    msg.style.display = opts.message ? '' : 'none';
    $('#cfOk').textContent = opts.okText || t('ok');
    $('#confirmCard').classList.toggle('danger', !!opts.danger);
    $('#confirmMask').classList.add('on');
    setTimeout(() => { try { $('#cfCancel').focus(); } catch (e) { } }, 130);
  });
}

function settleConfirm(ok) {
  if (!confirmResolve) return;
  const done = confirmResolve;
  confirmResolve = null;
  $('#confirmMask').classList.remove('on');
  done(ok);
}

function onItemClick(node) {
  selectNode(node);
  // 已经展开就收起；否则每次都去问一次目录，这样后来才出现的子项也能展开
  if (node.open) collapse(node);
  else expand(node);
}

function isAncestor(a, b) {
  let p = b.parent;
  while (p) {
    if (p === a) return true;
    p = p.parent;
  }
  return false;
}

function closeOthers(keep) {
  for (const n of S.nodes.values()) {
    if (n.open && n !== keep && !isAncestor(n, keep)) collapse(n);
  }
}

function normalizeAncestors(node) {
  let p = node.parent;
  while (p) {
    if (p.open && p.subEl.style.height !== 'auto') p.subEl.style.height = 'auto';
    p = p.parent;
  }
}

function setCaret(node, on) {
  const c = node.itemEl.querySelector('.caret');
  if (c) c.style.opacity = on ? '' : '0';
}

function renderChildren(node) {
  node.rendered = true;
  (node.dirs || []).forEach((d, i) => {
    const child = createNode({
      name: d.name,
      path: d.path,
      depth: node.depth + 1,
      hasDirs: d.hasDirs,
      parent: node
    });
    S.nodes.set(child.key, child);
    const el = buildNodeEl(child);
    el.style.setProperty('--i', i);
    node.innerEl.appendChild(el);
  });
}

function purgeNode(node) {
  (node.dirs || []).forEach(d => {
    const c = S.nodes.get('c:' + d.path);
    if (c) purgeNode(c);
  });
  if (node.el && node.el.parentNode) node.el.remove();
  S.nodes.delete(node.key);
}

/**
 * 子文件夹有增删时就地更新子菜单：只动变化的那几行，不重建整棵树，
 * 容器高度跟着过渡，后面的栏目位置同步平移。
 */
function sortDirsNewest(dirs) {
  /* 子文件夹按修改时间排序，最新改动的在最上面；同时间的按名字排。 */
  return (dirs || []).slice().sort((a, b) =>
    (b.mtime || 0) - (a.mtime || 0) ||
    String(a.name).localeCompare(String(b.name), 'zh'));
}

function reconcileChildren(node, dirs) {
  const oldPaths = (node.dirs || []).map(d => d.path);
  const newPaths = dirs.map(d => d.path);
  if (oldPaths.join('\u0000') === newPaths.join('\u0000')) return false;

  const before = node.open ? node.innerEl.offsetHeight : 0;
  let activeLost = false;

  oldPaths.forEach(p => {
    if (newPaths.indexOf(p) >= 0) return;
    const child = S.nodes.get('c:' + p);
    if (!child) return;
    if (!activeLost && (S.active === child || isAncestor(child, S.active))) activeLost = true;
    purgeNode(child);
  });

  dirs.forEach((d, idx) => {
    if (S.nodes.has('c:' + d.path)) return;
    const child = createNode({
      name: d.name,
      path: d.path,
      depth: node.depth + 1,
      hasDirs: d.hasDirs,
      parent: node
    });
    S.nodes.set(child.key, child);
    const el = buildNodeEl(child);
    el.classList.add('just-added');
    el.addEventListener('animationend', () => el.classList.remove('just-added'), { once: true });
    node.innerEl.insertBefore(el, node.innerEl.children[idx] || null);
  });

  // 顺序可能变了（按修改时间排序后会换位）：把已有子项挪到新位置
  dirs.forEach((d, idx) => {
    const child = S.nodes.get('c:' + d.path);
    if (!child || !child.el) return;
    if (node.innerEl.children[idx] !== child.el) {
      node.innerEl.insertBefore(child.el, node.innerEl.children[idx] || null);
    }
  });

  node.dirs = dirs;
  node.hasDirs = dirs.length > 0;
  setCaret(node, dirs.length > 0);

  // 选中的就是被删掉的那一项（或它的子孙）：退回父级
  if (activeLost) selectNode(node);

  if (!node.open) return true;

  if (!dirs.length) {
    collapse(node);
    return true;
  }

  const after = node.innerEl.offsetHeight;
  if (before && before !== after) {
    node.subEl.style.height = before + 'px';
    void node.subEl.offsetHeight;
    node.subEl.style.height = after + 'px';
    afterHeight(node.subEl, () => {
      if (node.open) node.subEl.style.height = 'auto';
    });
  } else {
    node.subEl.style.height = 'auto';
  }
  placeSel();
  chase(620);
  return true;
}

async function expand(node) {
  if (node.loading) return;
  node.loading = true;
  let dirs = null;
  try {
    const d = await api('/api/dirs?path=' + enc(node.path));
    dirs = d.dirs || [];
  } catch (e) {
    node.loading = false;
    toast(e.message, 'bad');
    return;
  }
  node.loading = false;
  node.loaded = true;

  dirs = sortDirsNewest(dirs);
  if (!node.rendered) {
    node.dirs = dirs;
    renderChildren(node);
  } else {
    reconcileChildren(node, dirs);
  }

  if (!dirs.length) {
    node.hasDirs = false;
    setCaret(node, false);
    if (node.open) collapse(node);
    else closeOthers(node);
    return;
  }

  node.hasDirs = true;
  setCaret(node, true);

  closeOthers(node);
  normalizeAncestors(node);

  node.open = true;
  node.itemEl.classList.add('open');
  node.subEl.style.height = node.innerEl.scrollHeight + 'px';
  requestAnimationFrame(() => {
    if (node.open) node.subEl.classList.add('open');
  });
  afterHeight(node.subEl, () => {
    if (node.open) node.subEl.style.height = 'auto';
  });
  chase(500);
}

function collapse(node) {
  if (!node.open) return;
  node.open = false;
  node.itemEl.classList.remove('open');
  node.subEl.classList.remove('open');
  node.subEl.style.height = node.subEl.offsetHeight + 'px';
  void node.subEl.offsetHeight;
  node.subEl.style.height = '0px';
  afterHeight(node.subEl, () => {
    if (!node.open) node.subEl.style.height = '0px';
  });
  (node.dirs || []).forEach(d => {
    const c = S.nodes.get('c:' + d.path);
    if (c && c.open) collapse(c);
  });
  chase(500);
}

/**
 * 让展开中的子菜单跟着磁盘变化刷新。dirsHint 是这一轮已经拿到的目录列表，
 * 免得同一个目录重复请求。
 */
let treeBusy = false;
async function syncTree(hintPath, dirsHint) {
  if (treeBusy) return;
  const opened = [];
  for (const n of S.nodes.values()) {
    if (n.open && n.rendered) opened.push(n);
  }
  if (!opened.length) return;

  treeBusy = true;
  try {
    for (const node of opened) {
      if (!node.open || node.loading) continue;
      let dirs = null;
      if (dirsHint && hintPath && node.path === hintPath) {
        dirs = dirsHint;
      } else {
        try {
          dirs = (await api('/api/dirs?path=' + enc(node.path))).dirs || [];
        } catch (e) {
          continue;
        }
      }
      dirs = sortDirsNewest(dirs);
      if (!node.open) continue;
      reconcileChildren(node, dirs);
    }
  } finally {
    treeBusy = false;
  }
}

/* ------------------------------------------------------------ 右侧：瀑布流 */
async function loadFolder(node) {
  const token = ++S.loadToken;
  if (node.path !== S.folderPath) {
    // 换到别的文件夹：滚动位置回到最顶部
    const stage = document.querySelector('.stage');
    if (stage) stage.scrollTop = 0;
  }
  try {
    const d = await api('/api/images?path=' + enc(node.path));
    if (token !== S.loadToken) return;
    S.folderPath = d.path;
    $('#stageName').textContent = d.name;
    $('#stageSub').textContent = d.path;
    syncImages(d.images || [], true);
    api('/api/autowrite', {
      method: 'POST',
      body: JSON.stringify({ path: d.path })
    }).catch(() => { });
    if (!(d.images || []).length && token === S.loadToken) {
      // 这个文件夹本身没有图片：看看图片是不是都在子文件夹里
      try {
        const dd = await api('/api/dirs?path=' + enc(node.path));
        if (token !== S.loadToken) return;
        if ((dd.dirs || []).length) {
          setEmptyCopy('folderNoImages', 'folderInSubfolders');
        } else {
          setEmptyCopy('folderNoImages', 'folderEmptyHint');
        }
      } catch (e) { }
    }
  } catch (e) {
    toast(e.message, 'bad');
  }
}

function thumbUrl(it) {
  return withToken(`/api/thumb?path=${enc(it.path)}&w=560&v=${it.mtime}`);
}

function createTile(it) {
  const el = document.createElement('div');
  el.className = 'tile';

  const inner = document.createElement('div');
  inner.className = 'tile-inner';

  const img = document.createElement('img');
  img.alt = it.name;
  img.decoding = 'async';
  img.loading = 'lazy';
  img.src = thumbUrl(it);
  img.addEventListener('load', () => {
    img.classList.add('ready');
    if (!it.w || !it.h) {
      it.w = img.naturalWidth;
      it.h = img.naturalHeight;
      layout();
    }
  });
  img.addEventListener('error', () => {
    inner.style.background = 'repeating-linear-gradient(45deg,#eef4fd,#eef4fd 8px,#e6eefa 8px,#e6eefa 16px)';
  });

  const cap = document.createElement('div');
  cap.className = 'tile-cap';
  cap.textContent = it.name;

  inner.appendChild(img);
  inner.appendChild(cap);
  el.appendChild(inner);
  inner.addEventListener('click', () => openModal(it.path));

  const rec = { el, img, inner, item: it };
  S.tiles.set(it.path, rec);
  $('#masonry').appendChild(el);

  requestAnimationFrame(() => requestAnimationFrame(() => el.classList.add('show')));
  return rec;
}

function syncImages(images, reset) {
  if (reset) {
    S.tiles.forEach(rec => rec.el.remove());
    S.tiles.clear();
    S.images = [];
  }
  const next = images;
  const nextPaths = new Set(next.map(i => i.path));

  for (const [p, rec] of Array.from(S.tiles)) {
    if (!nextPaths.has(p)) {
      rec.el.classList.add('out');
      S.tiles.delete(p);
      setTimeout(() => rec.el.remove(), 340);
    }
  }

  const added = [];
  next.forEach(it => {
    const rec = S.tiles.get(it.path);
    if (rec) {
      // mtime/size 变化通常只是元数据被外部工具更新，
      // 像素没变，不重载缩略图；像素真的变了用右上角「刷新」
      rec.item = it;
    } else {
      createTile(it);
      if (!reset) added.push(it.path);
    }
  });

  if (added.length) {
    // 打开着的文件夹里新出现的图：只把这几张交给后台写备注
    api('/api/autowrite', {
      method: 'POST',
      body: JSON.stringify({ paths: added })
    }).catch(() => { });
  }

  S.images = next;
  layout();
  updateHeader();
}

function layout() {
  const masonry = $('#masonry');
  const W = masonry.clientWidth;
  if (!W) return;
  const gap = 16;
  // 按目标列宽铺满可用宽度：窗口越大列越多，不再固定最多 6 列
  const TARGET = 236;
  let cols = Math.round((W + gap) / (TARGET + gap));
  cols = Math.max(2, Math.min(12, cols));
  const colW = (W - gap * (cols - 1)) / cols;
  const hs = new Array(cols).fill(0);
  const capH = Math.round(colW * 1.55);   // 竖图限高，避免单列被拉得过高

  S.images.forEach(it => {
    const rec = S.tiles.get(it.path);
    if (!rec) return;
    const ratio = (it.w && it.h) ? it.h / it.w : 1.32;
    const h = Math.min(capH, Math.max(96, Math.round(colW * ratio)));
    let c = 0;
    for (let i = 1; i < cols; i++) if (hs[i] < hs[c] - 0.5) c = i;
    const x = Math.round(c * (colW + gap));
    const y = Math.round(hs[c]);
    hs[c] = y + h + gap;
    const st = rec.el.style;
    st.width = colW + 'px';
    st.height = h + 'px';
    st.transform = `translate3d(${x}px, ${y}px, 0)`;
  });

  const maxH = hs.length ? Math.max.apply(null, hs) : 0;
  masonry.style.height = Math.max(0, maxH - gap) + 'px';
}

function countLabel(n) {
  if (LANG === 'en' && n === 1) return '1 photo';
  return t('countPhotos', { n });
}

function updateHeader() {
  const n = S.images.length;
  $('#countPill').textContent = countLabel(n);
  $('#empty').classList.toggle('on', n === 0);
}

function renderEmpty(msgKey) {
  S.images = [];
  S.tiles.forEach(rec => rec.el.remove());
  S.tiles.clear();
  S.folderPath = null;
  S.emptyCustom = msgKey || '';
  $('#stageName').textContent = msgKey ? t(msgKey) : t('noFolder');
  $('#stageSub').textContent = t('pickFolderHint');
  $('#countPill').textContent = countLabel(0);
  setEmptyCopy('emptyNoFolders', 'emptyNoFoldersHint');
  $('#empty').classList.add('on');
  layout();
}

function setEmptyCopy(titleKey, hintKey) {
  S.emptyKeys = [titleKey, hintKey];
  $('#emptyTitle').textContent = t(titleKey);
  $('#emptyHint').textContent = t(hintKey);
}

/* ------------------------------------------------------------ 轮询刷新 */
function startPoll() {
  stopPoll();
  S.timer = setInterval(async () => {
    if (document.hidden || S.modalOpen || !S.active) return;
    let d = null;
    try {
      d = await api('/api/images?path=' + enc(S.active.path));
    } catch (e) {
      // 当前目录被删或掉盘：仍然去同步树，让栏目自己发现并退回父级
      syncTree(null, null);
      return;
    }
    if (d.path !== S.folderPath) return;
    syncImages(d.images || [], false);
    syncTree(d.path, d.dirs);
  }, 2000);
}

function stopPoll() {
  if (S.timer) clearInterval(S.timer);
  S.timer = null;
}

/* ------------------------------------------------------------ 弹窗 */
/* ------------------------------------------------------------ 选项选择器（同文件夹词表） */
async function loadVocab(path) {
  S.vocab = { models: [], loras: [], strengths: [], strengthMap: {}, strengthDefault: {} };
  S.vocabLoading = true;
  try {
    const v = await api('/api/genvocab?path=' + enc(path));
    S.vocab = {
      models: v.models || [],
      loras: v.loras || [],
      strengths: v.strengths || [],
      strengthMap: v.strengthMap || {},
      strengthDefault: v.strengthDefault || {}
    };
  } catch (e) {
    /* 取不到就当成空词表：单击不弹，直接手输 */
  } finally {
    S.vocabLoading = false;
  }
}

/** 某个 Lora 记录过的「预选强度」；没有记录就退回 1 */
function defaultStrengthFor(name) {
  const m = (S.vocab && S.vocab.strengthDefault) || {};
  const v = m[String(name || '').trim()];
  if (v === null || v === undefined || v === '') return '1';
  return String(v);
}

let _pickEl = null;

function pickerEl() {
  if (_pickEl) return _pickEl;
  const box = document.createElement('div');
  box.className = 'gen-pick';
  box.id = 'genPick';
  box.hidden = true;
  document.body.appendChild(box);
  _pickEl = box;
  return box;
}

function closeGenPicker() {
  if (_pickEl && !_pickEl.hidden) _pickEl.hidden = true;
}

function placePicker(input) {
  const box = pickerEl();
  const r = input.getBoundingClientRect();
  const h = Math.min(box.scrollHeight, 320);
  let top = r.bottom + 6;
  if (top + h > window.innerHeight - 8) top = Math.max(8, r.top - h - 6);
  box.style.left = Math.round(r.left) + 'px';
  box.style.top = Math.round(top) + 'px';
  box.style.minWidth = Math.round(r.width) + 'px';
}

function showPicker(input, items, onPick) {
  const box = pickerEl();
  box.textContent = '';
  if (!items.length) {
    box.hidden = true;
    return;
  }
  items.slice(0, 300).forEach((value) => {
    const row = document.createElement('div');
    row.className = 'gen-pick-item';
    row.textContent = String(value);
    // 用 mousedown：先于输入框失焦，避免刚点就被 blur 收走
    row.addEventListener('mousedown', (e) => {
      e.preventDefault();
      input.value = String(value);
      input.dispatchEvent(new Event('input', { bubbles: true }));
      if (onPick) onPick(String(value));
      closeGenPicker();
      input.focus();
    });
    box.appendChild(row);
  });
  box.hidden = false;
  placePicker(input);
}

/**
 * 给输入框挂上「单击弹选项 / 双击转手输」的行为。
 * kind: 'model' | 'lora' | 'strength'
 */
function attachPicker(input, kind, nameOf, onPick) {
  let timer = 0;

  const options = () => {
    if (!S.vocab) return [];
    if (kind === 'model') return S.vocab.models || [];
    if (kind === 'lora') return S.vocab.loras || [];
    // 强度跟随同行的 Lora 名字：只列这个名字用过的值；没名字就不出选项
    const nm = nameOf ? String(nameOf() || '').trim() : '';
    if (!nm) return [];
    const used = (S.vocab.strengthMap || {})[nm] || [];
    return used.map((v) => String(v));
  };

  input.addEventListener('click', () => {
    clearTimeout(timer);
    timer = setTimeout(() => showPicker(input, options(), onPick), 240);
  });

  // 直接打字时收起候选（列表只在"挑选"时出现，不挡着输入）
  input.addEventListener('input', () => {
    clearTimeout(timer);
    closeGenPicker();
  });

  input.addEventListener('keydown', (e) => {
    if (e.key === 'Escape') closeGenPicker();
  });
}

document.addEventListener('mousedown', (e) => {
  const box = pickerEl();
  if (box.hidden) return;
  if (box.contains(e.target)) return;
  if (e.target.closest && e.target.closest('.gen-input')) return;
  closeGenPicker();
}, true);

window.addEventListener('resize', closePicker);
window.addEventListener('scroll', closePicker, true);

/* ------------------------------------------------------------ 生成参数（模型 / Lora） */
const LORA_PLUS_SVG =
  '<svg viewBox="0 0 12 12" fill="none"><path d="M6 1.7v8.6M1.7 6h8.6" stroke="currentColor"'
  + ' stroke-width="1.6" stroke-linecap="round"/></svg>';

function makeLoraRow(item) {
  const row = document.createElement('div');
  row.className = 'lora-item';

  const name = document.createElement('input');
  name.type = 'text';
  name.className = 'gen-input lora-name';
  name.spellcheck = false;
  name.autocomplete = 'off';
  name.placeholder = t('loraNamePh');
  name.value = item.name || '';

  const str = document.createElement('input');
  str.type = 'number';
  str.step = '0.05';
  str.className = 'gen-input gen-str lora-str';
  str.autocomplete = 'off';
  str.title = t('loraStrength');
  const v = item.strength;
  str.value = (v === null || v === undefined || v === '') ? '' : v;

  // 填了名字、强度还空着时：跟着这个 Lora 的「预选强度」走（没记录才补 1）
  // 已填的强度不动；清空名字再把自动补的强度一起清掉
  const autoStrength = () => {
    const nm = name.value.trim();
    if (nm && String(str.value).trim() === '') {
      str.value = defaultStrengthFor(nm);
      row.dataset.autoStr = '1';
      return;
    }
    if (!nm && row.dataset.autoStr === '1') {
      str.value = '';
      delete row.dataset.autoStr;
    }
  };
  name.addEventListener('input', autoStrength);
  str.addEventListener('blur', autoStrength);
  str.addEventListener('input', () => { delete row.dataset.autoStr; });

  // 从候选里选中一个预选 Lora：强度直接填成它记录过的强度（如 0.8），而不是固定 1
  attachPicker(name, 'lora', null, (picked) => {
    str.value = defaultStrengthFor(picked);
    row.dataset.autoStr = '1';
  });
  attachPicker(str, 'strength', () => name.value);

  row.appendChild(name);
  row.appendChild(str);
  return row;
}

function makeLoraAdd() {
  const btn = document.createElement('button');
  btn.type = 'button';
  btn.className = 'lora-add';
  btn.title = t('addLora');
  btn.innerHTML = LORA_PLUS_SVG;
  btn.addEventListener('click', () => {
    const box = $('#loraList');
    const wrap = box.querySelector('.lora-add-row');
    const row = makeLoraRow({ name: '', strength: null });
    box.insertBefore(row, wrap || null);
    row.querySelector('.lora-name').focus();
    box.scrollTop = box.scrollHeight;
  });
  return btn;
}

function renderLoras(loras) {
  const box = $('#loraList');
  box.textContent = '';
  const list = Array.isArray(loras) ? loras.filter((l) => l && l.name) : [];
  if (!list.length) {
    box.appendChild(makeLoraRow({ name: '', strength: null }));
  } else {
    list.forEach((it) => box.appendChild(makeLoraRow(it)));
  }
  const wrap = document.createElement('div');
  wrap.className = 'lora-add-row';
  wrap.appendChild(makeLoraAdd());
  box.appendChild(wrap);
}

function collectLoras() {
  const out = [];
  $('#loraList').querySelectorAll('.lora-item').forEach((row) => {
    const name = row.querySelector('.lora-name').value.trim();
    if (!name) return;
    const txt = String(row.querySelector('.lora-str').value || '').trim();
    const raw = txt === '' ? Number(defaultStrengthFor(name)) : Number(txt);
    out.push({ name, strength: isFinite(raw) ? raw : 1 });
  });
  return out;
}

let _modelPicked = false;

function bindModelPicker() {
  if (_modelPicked) return;
  _modelPicked = true;
  attachPicker($('#mModel'), 'model');
}

function fillGen(gen) {
  const g = gen || {};
  $('#genBlock').classList.toggle('nai', g.engine === 'novelai');
  $('#mModel').value = g.model || '';
  renderLoras(g.loras || []);
  S.genSnap = { model: $('#mModel').value, loras: collectLoras() };
}

function resetGen() {
  $('#genBlock').classList.remove('nai');
  $('#mModel').value = '';
  $('#loraList').textContent = '';
  S.genSnap = null;
}

async function saveGen(path) {
  if (!S.genSnap) return;
  const model = $('#mModel').value.trim();
  const loras = collectLoras();
  const snap = S.genSnap;
  const patch = { path };
  let dirty = false;
  if (model !== snap.model) {
    // 名字留空 = 没有自定义，撤销覆盖（有检测值就回到检测值）
    patch.model = model || null;
    dirty = true;
  }
  if (JSON.stringify(loras) !== JSON.stringify(snap.loras)) {
    patch.loras = loras;
    dirty = true;
  }
  if (!dirty) return;
  const token = S.metaToken;
  try {
    await api('/api/annotation', { method: 'POST', body: JSON.stringify(patch) });
    if (token === S.metaToken) S.genSnap = { model, loras };
  } catch (e) {
    toast(t('genSaveFail', { err: e.message }), 'bad');
  }
}

async function openModal(path) {
  const idx = S.images.findIndex(i => i.path === path);
  if (idx < 0) return;
  S.modalOpen = true;
  $('#mask').classList.add('on');
  await showModal(idx);
}

async function showModal(i) {
  const it = S.images[i];
  if (!it) return;
  S.modalIdx = i;
  const img = $('#mImg');
  img.classList.remove('ready');
  img.src = withToken(`/api/full?path=${enc(it.path)}`);

  $('#mName').textContent = it.name;
  $('#mDate').textContent = fmtDate(it.ctime);
  $('#mRes').textContent = it.w && it.h ? `${it.w} × ${it.h}` : '—';
  $('#mSize').textContent = fmtSize(it.size);
  $('#mFmt').textContent = (it.name.split('.').pop() || '').toUpperCase();

  const note = $('#mNote');
  note.value = '';
  note.placeholder = t('noteReading');
  S.notePlaceholderKey = 'noteReading';
  S.noteOriginal = '';
  S.noteSrcKey = 'noteSrcProperty';
  $('#mNoteSrc').textContent = t('noteSrcProperty');
  $('#mState').classList.remove('on');
  resetGen();

  bindModelPicker();
  loadVocab(it.path);        // 当前文件夹的模型 / Lora / 强度词表（不阻塞弹窗）

  const token = ++S.metaToken;
  try {
    const m = await api('/api/meta?path=' + enc(it.path));
    if (token !== S.metaToken) return;
    note.value = m.comment || '';
    note.placeholder = t('notePh');
    S.notePlaceholderKey = 'notePh';
    S.noteOriginal = m.comment || '';
    $('#mDate').textContent = fmtDate(m.ctime);
    if (m.w && m.h) $('#mRes').textContent = `${m.w} × ${m.h}`;
    $('#mSize').textContent = fmtSize(m.size);
    $('#mFmt').textContent = m.format || '';
    const srcKey = {
      property: 'noteSrcProperty',
      exif: 'noteSrcExif',
      generated: 'noteSrcGenerated',
      sidecar: 'noteSrcSidecar'
    };
    S.noteSrcKey = srcKey[m.commentSource] || 'noteSrcProperty';
    $('#mNoteSrc').textContent = t(S.noteSrcKey);
    fillGen(m.gen);
  } catch (e) {
    if (token === S.metaToken) {
      note.placeholder = t('noteReadFail');
      S.notePlaceholderKey = 'noteReadFail';
    }
  }
}

async function closeModal() {
  if (!S.modalOpen) return;
  S.modalOpen = false;
  closeGenPicker();
  $('#mask').classList.remove('on');
  await persistModal();
}

/** 保存当前弹窗里的提示词与模型/Lora，切图或关闭时调用 */
async function persistModal() {
  const it = S.images[S.modalIdx];
  if (!it) return;
  const path = it.path;
  const note = $('#mNote').value;

  if (note !== S.noteOriginal) {
    try {
      const r = await api('/api/comment', {
        method: 'POST',
        body: JSON.stringify({ path, comment: note })
      });
      it.comment = note;
      if (S.images[S.modalIdx] && S.images[S.modalIdx].path === path) S.noteOriginal = note;
      if (r && r.where && r.where !== 'property') {
        toast(t('promptStoredLocal'), 'bad');
      } else {
        toast(t('promptSaved'));
      }
    } catch (e) {
      toast(t('promptSaveFail', { err: e.message }), 'bad');
    }
  }
  await saveGen(path);
}

function step(delta) {
  if (!S.images.length) return;
  const n = S.images.length;
  persistModal();
  showModal((S.modalIdx + delta + n) % n);
}

/* ------------------------------------------------------------ 添加文件夹 */
async function addByPath(path) {
  const p = (path || '').trim().replace(/^"|"$/g, '');
  if (!p) return;
  try {
    const r = await api('/api/roots', { method: 'POST', body: JSON.stringify({ path: p }) });
    const existing = new Set(S.roots.map(x => x.path));
    (r.roots || []).forEach(root => {
      if (!existing.has(root.path) && !S.nodes.has('r:' + root.path)) addRootNode(root);
    });
    S.roots = r.roots || S.roots;
    if (r.added) {
      const node = Array.from(S.nodes.values()).find(n => n.id === r.added);
      if (node) {
        selectNode(node);
        setTimeout(() => { if (node.hasDirs) expand(node); }, 60);
      }
      toast(t('addedFolder'));
    } else {
      toast(t('alreadyInList'));
    }
  } catch (e) {
    toast(e.message, 'bad');
  }
}

/* ------------------------------------------------------------ 内置文件夹选择器 */
const PK = { path: '', parent: '', sel: null, open: false, drives: [], places: [], last: null, noteText: '', noteBad: false };

function parentOf(p) {
  if (!p) return '';
  const m = p.replace(/[\\/]+$/, '');
  const i = Math.max(m.lastIndexOf('\\'), m.lastIndexOf('/'));
  if (i < 0) return '';
  const head = m.slice(0, i);
  if (/^[A-Za-z]:$/.test(head)) return head + '\\';
  return head;
}

async function openPicker(startAt) {
  PK.open = true;
  PK.sel = null;
  $('#pkNote').textContent = '';
  $('#pkNote').classList.remove('bad');
  $('#pickMask').classList.add('on');
  try {
    if (!PK.drives.length) {
      const d = await api('/api/fs/places');
      PK.drives = d.drives || [];
      PK.places = d.places || [];
    }
  } catch (e) { /* 侧栏拿不到不影响浏览 */ }
  const start = startAt !== undefined
    ? startAt
    : (S.active ? parentOf(S.active.path) : '');
  await pkLoad(start);
  setTimeout(() => {
    const inp = $('#pkInput');
    inp.focus();
    inp.select();
  }, 240);
}

function closePicker() {
  PK.open = false;
  $('#pickMask').classList.remove('on');
}

async function pkLoad(path) {
  const note = $('#pkNote');
  note.classList.remove('bad');
  note.textContent = t('pkLoading');
  PK.noteText = t('pkLoading');
  PK.noteBad = false;
  try {
    const d = await api('/api/fs/list?path=' + enc(path || ''));
    if (!PK.open) return;
    PK.path = d.path || '';
    PK.parent = d.parent || '';
    PK.sel = null;
    PK.last = d;
    $('#pkInput').value = PK.path;
    renderCrumbs(d);
    renderPkQuick();
    renderPkSide();
    renderPkList(d);
    if (d.ok === false) {
      PK.noteText = trMsg(d.error || t('pkUnreachable'));
      PK.noteBad = true;
      note.textContent = PK.noteText;
      note.classList.add('bad');
    } else if (d.path && !(d.dirs || []).length) {
      PK.noteText = t('pkNoSub');
      note.textContent = PK.noteText;
    } else {
      PK.noteText = '';
      note.textContent = '';
    }
    updatePkSel();
    $('#pkList').scrollTop = 0;
  } catch (e) {
    PK.noteText = e.message;
    PK.noteBad = true;
    note.textContent = e.message;
    note.classList.add('bad');
  }
}

function renderCrumbs(d) {
  const box = $('#pkCrumbs');
  box.textContent = '';
  const crumb = (label, path, cur) => {
    const el = document.createElement('span');
    el.className = 'pk-crumb' + (cur ? ' cur' : '');
    el.textContent = label;
    el.title = path || t('pkThisPC');
    el.addEventListener('click', () => pkLoad(path));
    box.appendChild(el);
  };
  const sep = () => {
    const el = document.createElement('span');
    el.className = 'pk-crumb-sep';
    el.textContent = '›';
    box.appendChild(el);
  };
  if (!d.path) {
    crumb(t('pkThisPC'), '', true);
    return;
  }
  crumb(t('pkThisPC'), '', false);
  const segs = d.path.replace(/[\\/]+$/, '').split(/[\\/]/);
  let acc = '';
  segs.forEach((seg, i) => {
    acc = i === 0 ? seg + '\\' : acc.replace(/[\\/]+$/, '') + '\\' + seg;
    sep();
    crumb(seg, acc, i === segs.length - 1);
  });
}

const SVG_DRIVE =
  '<svg viewBox="0 0 24 24" fill="none"><rect x="3" y="6" width="18" height="12" rx="2.5" stroke="currentColor" stroke-width="1.6"/><path d="M6.5 14.5h4" stroke="currentColor" stroke-width="1.6" stroke-linecap="round"/></svg>';
const SVG_STAR =
  '<svg viewBox="0 0 24 24" fill="none"><path d="M3 7.6A2.6 2.6 0 0 1 5.6 5h3c.55 0 1.08.22 1.47.61L11.3 6.8h7.1A2.6 2.6 0 0 1 21 9.4v7A2.6 2.6 0 0 1 18.4 19H5.6A2.6 2.6 0 0 1 3 16.4V7.6Z" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round"/></svg>';
const SVG_UP =
  '<svg viewBox="0 0 24 24" fill="none"><path d="M12 19V6M6 11.5 12 5.5l6 6" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"/></svg>';

function renderPkSide() {
  const box = $('#pkSide');
  box.textContent = '';
  const sec = (title) => {
    const el = document.createElement('div');
    el.className = 'pk-sec';
    el.textContent = title;
    box.appendChild(el);
  };
  const item = (name, path, icon, tag) => {
    const el = document.createElement('div');
    el.className = 'pk-side-item' + (PK.path === path ? ' on' : '');
    el.innerHTML = icon + '<span class="nm"></span>' + (tag ? '<span class="tag"></span>' : '');
    el.querySelector('.nm').textContent = name;
    if (tag) el.querySelector('.tag').textContent = tag;
    el.title = path || t('pkThisPC');
    el.addEventListener('click', () => pkLoad(path));
    box.appendChild(el);
  };

  sec(t('pkPlaces'));
  item(t('pkThisPC'), '', SVG_DRIVE);

  if (PK.drives.length) {
    sec(t('pkDrives'));
    PK.drives.forEach((d) => item(d.name, d.path, SVG_DRIVE, d.label));
  }

}

function renderPkQuick() {
  const box = $('#pkQuick');
  box.textContent = '';
  PK.places.forEach((p) => {
    const el = document.createElement('div');
    el.className = 'pk-chip' + (PK.path === p.path ? ' on' : '');
    el.innerHTML = SVG_STAR + '<span></span>';
    el.querySelector('span').textContent = p.name;
    el.title = p.path;
    el.addEventListener('click', () => pkLoad(p.path));
    box.appendChild(el);
  });
}

function renderPkList(d) {
  const box = $('#pkList');
  box.textContent = '';
  if (d.path && d.parent !== null && d.parent !== undefined) {
    const up = document.createElement('div');
    up.className = 'pk-row up';
    up.innerHTML = SVG_UP + '<span class="nm"></span>';
    up.querySelector('.nm').textContent = t('pkUp');
    up.addEventListener('click', () => pkLoad(d.parent));
    box.appendChild(up);
  }
  (d.dirs || []).forEach((it) => {
    const row = document.createElement('div');
    row.className = 'pk-row';
    row.dataset.path = it.path;
    row.innerHTML = SVG_FOLDER + '<span class="nm"></span>';
    row.querySelector('.nm').textContent = it.name;
    row.title = it.path;
    row.addEventListener('click', () => {
      box.querySelectorAll('.pk-row.on').forEach((e) => e.classList.remove('on'));
      row.classList.add('on');
      PK.sel = it.path;
      updatePkSel();
    });
    row.addEventListener('dblclick', () => pkLoad(it.path));
    box.appendChild(row);
  });
}

function updatePkSel() {
  const target = PK.sel || PK.path;
  $('#pkSelPath').textContent = target || '—';
  $('#pkSelPath').title = target || '';
  $('#pkOk').disabled = !target;
}

function pkConfirm() {
  const target = PK.sel || PK.path;
  if (!target) return;
  closePicker();
  addByPath(target);
}

/* ------------------------------------------------------------ 文件夹子项搜索（放大镜） */
const DS = { open: false, node: null, anchor: null, items: [], filtered: [], idx: -1, el: null, token: 0 };

const SVG_MAG =
  '<svg viewBox="0 0 16 16" fill="none"><circle cx="7" cy="7" r="4.1" stroke="currentColor" stroke-width="1.5"/><path d="M10.2 10.2 13.4 13.4" stroke="currentColor" stroke-width="1.5" stroke-linecap="round"/></svg>';

function dsEl() {
  if (DS.el) return DS.el;
  const box = document.createElement('div');
  box.className = 'dir-search';
  box.id = 'dirSearch';
  box.hidden = true;
  box.innerHTML =
    '<div class="ds-bar">' + SVG_MAG + '<input type="text" spellcheck="false" autocomplete="off"></div>' +
    '<div class="ds-list"></div>' +
    '<div class="ds-note"></div>';
  document.body.appendChild(box);
  DS.el = box;
  const input = box.querySelector('input');
  input.addEventListener('input', () => { DS.idx = -1; applyDsFilter(); });
  input.addEventListener('keydown', (e) => {
    if (e.key === 'Escape') { e.preventDefault(); closeDirSearch(); }
    else if (e.key === 'ArrowDown') { e.preventDefault(); dsMove(1); }
    else if (e.key === 'ArrowUp') { e.preventDefault(); dsMove(-1); }
    else if (e.key === 'Enter') {
      e.preventDefault();
      const pick = DS.filtered[DS.idx >= 0 ? DS.idx : 0];
      if (pick) dsJump(pick);
    }
  });
  return box;
}

function closeDirSearch() {
  DS.open = false;
  DS.node = null;
  DS.anchor = null;
  DS.items = [];
  DS.filtered = [];
  DS.idx = -1;
  DS.token++;
  if (DS.el) DS.el.hidden = true;
  document.querySelectorAll('.item .rm.sear.on').forEach((el) => el.classList.remove('on'));
}

function placeDirSearch() {
  if (!DS.el || !DS.anchor || DS.el.hidden) return;
  const r = DS.anchor.getBoundingClientRect();
  const sideEl = document.querySelector('.sidebar');
  const side = sideEl.getBoundingClientRect();
  const w = Math.min(272, Math.max(220, side.width - 16));
  const left = Math.max(8, Math.round(side.left + 8));
  DS.el.style.width = w + 'px';
  DS.el.style.left = left + 'px';
  let top = Math.round(r.bottom + 6);
  const h = Math.min(DS.el.scrollHeight || 180, 340);
  if (top + h > window.innerHeight - 8) top = Math.max(8, Math.round(r.top - h - 6));
  DS.el.style.top = top + 'px';
}

async function toggleDirSearch(node, itemEl, btn) {
  if (DS.open && DS.node === node) {
    closeDirSearch();
    return;
  }
  closeDirSearch();
  DS.open = true;
  DS.node = node;
  DS.anchor = btn;
  btn.classList.add('on');
  const box = dsEl();
  box.hidden = false;
  const input = box.querySelector('input');
  input.value = '';
  input.placeholder = t('searchPh');
  box.querySelector('.ds-list').textContent = '';
  box.querySelector('.ds-note').textContent = t('pkLoading');
  placeDirSearch();
  input.focus();
  const token = ++DS.token;
  try {
    const d = await api('/api/dirs?path=' + enc(node.path));
    if (token !== DS.token || !DS.open) return;
    DS.items = (d.dirs || []).slice();
    applyDsFilter();
    placeDirSearch();
  } catch (e) {
    if (token !== DS.token || !DS.open) return;
    box.querySelector('.ds-note').textContent = e.message;
  }
}

function applyDsFilter() {
  if (!DS.el) return;
  const input = DS.el.querySelector('input');
  const q = String(input.value || '').trim().toLowerCase();
  const list = !q ? DS.items : DS.items.filter((d) => String(d.name || '').toLowerCase().includes(q));
  DS.filtered = list;
  if (DS.idx >= list.length) DS.idx = -1;
  const box = DS.el.querySelector('.ds-list');
  box.textContent = '';
  list.slice(0, 80).forEach((d, i) => {
    const row = document.createElement('div');
    row.className = 'ds-item' + (i === DS.idx ? ' on' : '');
    row.innerHTML = SVG_FOLDER + '<span class="nm"></span>';
    row.querySelector('.nm').textContent = d.name;
    row.title = d.path;
    row.addEventListener('mousedown', (e) => {
      e.preventDefault();
      dsJump(d);
    });
    row.addEventListener('mouseenter', () => { DS.idx = i; dsHighlight(); });
    box.appendChild(row);
  });
  const note = DS.el.querySelector('.ds-note');
  if (!DS.items.length) note.textContent = t('searchEmpty');
  else if (!list.length) note.textContent = t('searchNoMatch');
  else note.textContent = '';
}

function dsHighlight() {
  if (!DS.el) return;
  const rows = DS.el.querySelectorAll('.ds-item');
  rows.forEach((r, i) => r.classList.toggle('on', i === DS.idx));
  const cur = rows[DS.idx];
  if (cur) cur.scrollIntoView({ block: 'nearest' });
}

function dsMove(delta) {
  if (!DS.filtered.length) return;
  let i = DS.idx + delta;
  if (i < 0) i = DS.filtered.length - 1;
  if (i >= DS.filtered.length) i = 0;
  DS.idx = i;
  dsHighlight();
}

async function dsJump(d) {
  const root = DS.node;
  closeDirSearch();
  if (!root) return;
  if (!root.open || !root.rendered) {
    try { await expand(root); } catch (e) { return; }
  }
  let child = S.nodes.get('c:' + d.path);
  if (!child) {
    try { await expand(root); } catch (e) { /* 下次再查 */ }
    child = S.nodes.get('c:' + d.path);
  }
  if (!child) {
    toast(t('pkUnreachable'), 'bad');
    return;
  }
  selectNode(child);
  if (child.el) child.el.scrollIntoView({ block: 'nearest' });
}

document.addEventListener('mousedown', (e) => {
  if (!DS.open) return;
  if (DS.el && DS.el.contains(e.target)) return;
  if (e.target.closest && e.target.closest('.item .rm.sear')) return;
  closeDirSearch();
}, true);

/* ------------------------------------------------------------ 手机连接（二维码） */
const CONN = { open: false, info: null, sel: 0 };

function connPickDefault(urls) {
  let best = 0, bestScore = 99;
  urls.forEach((u, i) => {
    let s = 9;
    if (u.kind === 'LAN') {
      if (/^192\.168\./.test(u.ip)) s = 0;
      else if (/^172\.(1[6-9]|2\d|3[01])\./.test(u.ip)) s = 2;
      else s = 1;
    } else if (u.kind === 'Tailscale') {
      s = 3;
    }
    if (s < bestScore) { bestScore = s; best = i; }
  });
  return best;
}

async function openConnect() {
  CONN.open = true;
  $('#connMask').classList.add('on');
  $('#connQr').innerHTML = '<span class="conn-loading">' + t('pkLoading') + '</span>';
  $('#connAddr').textContent = '—';
  $('#connIps').textContent = '';
  $('#connNote').textContent = '';
  try {
    const info = await api('/api/connect/info');
    if (!CONN.open) return;
    CONN.info = info;
    CONN.sel = connPickDefault(info.urls || []);
    renderConnect();
  } catch (e) {
    if (!CONN.open) return;
    CONN.info = null;
    $('#connQr').innerHTML = '<div class="conn-noqr"></div>';
    $('#connQr').querySelector('.conn-noqr').textContent = t('connLoadFail', { err: e.message });
  }
}

function closeConnect() {
  CONN.open = false;
  $('#connMask').classList.remove('on');
}

function renderConnect() {
  const info = CONN.info;
  if (!info) return;
  const urls = info.urls || [];
  const cur = urls[CONN.sel] || null;
  const qr = $('#connQr');
  if (cur && cur.qr) qr.innerHTML = cur.qr;
  else {
    qr.innerHTML = '<div class="conn-noqr"></div>';
    qr.querySelector('.conn-noqr').textContent = t('connNoQr');
  }
  $('#connAddr').textContent = cur ? cur.url : '—';
  $('#connAddr').title = cur ? cur.url : '';
  const ips = $('#connIps');
  ips.textContent = '';
  urls.forEach((u, i) => {
    const b = document.createElement('button');
    b.type = 'button';
    b.className = 'conn-ip' + (i === CONN.sel ? ' on' : '');
    b.innerHTML = '<span class="ci-tag"></span><span class="ci-ip"></span>';
    const tag = u.kind === 'Tailscale' ? 'Tailscale' : (u.kind === 'LAN' ? t('connLanTag') : t('connOtherTag'));
    b.querySelector('.ci-tag').textContent = tag;
    b.querySelector('.ci-ip').textContent = u.ip;
    b.title = u.url;
    b.addEventListener('click', () => {
      CONN.sel = i;
      renderConnect();
    });
    ips.appendChild(b);
  });
  const note = $('#connNote');
  if (!cur) note.textContent = t('connNoNet');
  else if (cur.kind === 'Tailscale') note.textContent = t('connNoteTailscale');
  else note.textContent = t('connNoteLan');
  $('#connCopy').disabled = !cur;
}

/* ------------------------------------------------------------ 切换语言后刷新动态文案 */
function refreshUiTexts() {
  if (S.active) {
    loadFolder(S.active);
  } else {
    renderEmpty(S.emptyCustom || '');
  }
  if (S.modalOpen) {
    $('#mNoteSrc').textContent = t(S.noteSrcKey || 'noteSrcProperty');
    if (S.notePlaceholderKey) $('#mNote').placeholder = t(S.notePlaceholderKey);
    document.querySelectorAll('#loraList .lora-name').forEach((el) => { el.placeholder = t('loraNamePh'); });
    document.querySelectorAll('#loraList .lora-str').forEach((el) => { el.title = t('loraStrength'); });
    document.querySelectorAll('#loraList .lora-add').forEach((el) => { el.title = t('addLora'); });
  }
  document.querySelectorAll('.item .rm.sear').forEach((el) => { el.title = t('searchTitle'); });
  document.querySelectorAll('.item .rm-root').forEach((el) => {
    el.title = LANG === 'zh' ? '从列表移除' : 'Remove from list';
  });
  if (PK.open) {
    const note = $('#pkNote');
    note.textContent = PK.noteText || '';
    note.classList.toggle('bad', !!PK.noteBad);
    renderPkSide();
    if (PK.last) {
      renderCrumbs(PK.last);
      renderPkList(PK.last);
      renderPkQuick();
    }
    updatePkSel();
  }
  if (CONN.open) {
    if (CONN.info) renderConnect();
    else if (CONN.open) {
      const q = $('#connQr .conn-noqr');
      if (q) q.textContent = t('connLoadFail', { err: '' });
    }
  }
  if (DS.open && DS.el) {
    DS.el.querySelector('input').placeholder = t('searchPh');
    applyDsFilter();
    placeDirSearch();
  }
  const cfOk = $('#cfOk'), cfCancel = $('#cfCancel');
  if (cfOk) cfOk.textContent = t('ok');
  if (cfCancel) cfCancel.textContent = t('cancel');
}

/* ------------------------------------------------------------ 拖文件夹进「添加」 */
async function handleDropped(dt) {
  const files = dt && dt.files;
  if (!files || !files.length) {
    toast(t('dropNoFolder'), 'bad');
    return;
  }
  const wv = window.chrome && window.chrome.webview;
  if (wv && wv.postMessageWithAdditionalObjects) {
    try {
      wv.postMessageWithAdditionalObjects('TagPotDrop', files);
    } catch (e) { /* 继续走回退 */ }
    for (let i = 0; i < 16; i++) {
      await sleep(130);
      try {
        const r = await api('/api/drop/take');
        if (r.paths && r.paths.length) {
          await addByPath(r.paths[0]);
          return;
        }
      } catch (e) { /* 继续等 */ }
    }
  }
  const guess = files[0] && files[0].path;
  if (guess) return addByPath(guess);
  toast(t('dropNoPath'), 'bad');
}

function initDropTarget() {
  const btn = $('#addBtn');
  const label = btn.querySelector('.add-label');
  let depth = 0;

  btn.addEventListener('dragenter', (e) => {
    e.preventDefault();
    e.stopPropagation();
    depth++;
    btn.classList.add('drop-on');
    label.textContent = t('dropReady');
  });
  btn.addEventListener('dragover', (e) => {
    e.preventDefault();
    e.stopPropagation();
    if (e.dataTransfer) e.dataTransfer.dropEffect = 'copy';
  });
  btn.addEventListener('dragleave', (e) => {
    e.preventDefault();
    depth--;
    if (depth <= 0) {
      depth = 0;
      btn.classList.remove('drop-on');
      label.textContent = t('addFolder');
    }
  });
  btn.addEventListener('drop', async (e) => {
    e.preventDefault();
    e.stopPropagation();
    depth = 0;
    btn.classList.remove('drop-on');
    label.textContent = t('addFolder');
    await handleDropped(e.dataTransfer);
  });
}

/* ------------------------------------------------------------ 绑定 */
function bindUI() {
  $('#cfOk').addEventListener('click', () => settleConfirm(true));
  $('#cfCancel').addEventListener('click', () => settleConfirm(false));
  $('#confirmMask').addEventListener('click', (e) => {
    if (e.target === $('#confirmMask')) settleConfirm(false);
  });

  $('#addBtn').addEventListener('click', () => openPicker());
  initDropTarget();

  // 语言切换：文/A 按钮，就地展开胶囊显示当前语言 1s 后回弹
  $('#langBtn').addEventListener('click', () => {
    LANG = LANG === 'zh' ? 'en' : 'zh';
    try { localStorage.setItem('tagpot.lang', LANG); } catch (e) { /* 忽略 */ }
    applyLang();
    const btn = $('#langBtn');
    btn.classList.remove('show-cap');
    void btn.offsetWidth;
    btn.classList.add('show-cap');
    clearTimeout(btn._capT);
    btn._capT = setTimeout(() => btn.classList.remove('show-cap'), 1000);
  });

  // 手机连接二维码
  $('#phoneBtn').addEventListener('click', openConnect);
  $('#connClose').addEventListener('click', closeConnect);
  $('#connMask').addEventListener('click', (e) => {
    if (e.target === $('#connMask')) closeConnect();
  });
  $('#connCopy').addEventListener('click', async () => {
    const cur = (CONN.info && CONN.info.urls || [])[CONN.sel];
    if (!cur) return;
    const ok = await copyText(cur.url);
    toast(ok ? t('connCopied') : t('copyFailed'), ok ? '' : 'bad');
  });

  // 提示词复制
  $('#copyNote').addEventListener('click', async () => {
    const val = $('#mNote').value || '';
    if (!val.trim()) {
      toast(t('nothingToCopy'), 'bad');
      return;
    }
    const ok = await copyText(val);
    toast(ok ? t('promptCopied') : t('copyFailed'), ok ? '' : 'bad');
  });

  // 文件夹选择器
  $('#pkClose').addEventListener('click', closePicker);
  $('#pkCancel').addEventListener('click', closePicker);
  $('#pkOk').addEventListener('click', pkConfirm);
  $('#pickMask').addEventListener('click', (e) => {
    if (e.target === $('#pickMask')) closePicker();
  });
  const goInput = () => {
    const v = $('#pkInput').value.trim().replace(/^"|"$/g, '');
    pkLoad(v);
  };
  $('#pkGo').addEventListener('click', goInput);
  $('#pkInput').addEventListener('keydown', (e) => {
    if (e.key === 'Enter') {
      e.preventDefault();
      goInput();
    }
    if (e.key === 'Escape') {
      e.preventDefault();
      closePicker();
    }
  });
  $('#pkList').addEventListener('dblclick', (e) => {
    const row = e.target.closest('.pk-row');
    if (row && row.dataset.path) pkLoad(row.dataset.path);
  });

  $('#refreshBtn').addEventListener('click', async () => {
    const b = $('#refreshBtn');
    b.classList.add('spin');
    setTimeout(() => b.classList.remove('spin'), 460);
    if (S.active) await loadFolder(S.active);
  });

  // 弹窗
  $('#mask').addEventListener('click', e => {
    if (e.target === $('#mask')) closeModal();
  });
  $('#mClose').addEventListener('click', closeModal);
  $('#mPrev').addEventListener('click', e => { e.stopPropagation(); step(-1); });
  $('#mNext').addEventListener('click', e => { e.stopPropagation(); step(1); });
  $('#mImg').addEventListener('load', () => $('#mImg').classList.add('ready'));
  $('#mImg').addEventListener('click', e => e.stopPropagation());

  document.addEventListener('keydown', e => {
    if (confirmResolve) {
      if (e.key === 'Escape') { e.preventDefault(); settleConfirm(false); }
      if (e.key === 'Enter') { e.preventDefault(); settleConfirm(true); }
      return;
    }
    if (e.key === 'Escape') {
      if (DS.open) { closeDirSearch(); return; }
      if (CONN.open) { closeConnect(); return; }
      if (PK.open) { closePicker(); return; }
      if (S.modalOpen) closeModal();
      return;
    }
    if (!S.modalOpen) return;
    if (e.key === 'ArrowLeft') step(-1);
    if (e.key === 'ArrowRight') step(1);
  });

  let rt = 0;
  const relayout = () => {
    clearTimeout(rt);
    rt = setTimeout(() => {
      placeSel();
      layout();
      placeDirSearch();
    }, 80);
  };
  window.addEventListener('resize', relayout);
  // 桌面壳里窗口最大化/还原不一定会触发 window.resize，盯住容器本身
  if (window.ResizeObserver) {
    const ro = new ResizeObserver(relayout);
    const stage = document.querySelector('.stage');
    if (stage) ro.observe(stage);
  }
}

/* ------------------------------------------------------------ 桌面外壳适配 */
const DESKTOP = new URLSearchParams(location.search).get('shell') === 'desktop';

// 中键自动滚动（WebView2/Edge 内核自带）：会弹出圆形小箭头并让视图跟着鼠标跑。
// 本应用里中键没有别的用途，直接全部拦掉。
['mousedown', 'auxclick'].forEach(evt =>
  window.addEventListener(evt, e => {
    if (e.button === 1) {
      e.preventDefault();
      e.stopPropagation();
    }
  }, true)
);

function shellTweaks() {
  // 桌面窗口里不需要浏览器那套默认右键菜单
  if (DESKTOP) document.addEventListener('contextmenu', e => e.preventDefault());
  // 拖文件进来时不要让内核直接跳转到该文件；具体落点由「添加」按钮接管
  ['dragover', 'drop'].forEach(evt =>
    window.addEventListener(evt, e => {
      if (e.target.closest && e.target.closest('#addBtn')) return;
      e.preventDefault();
      const files = evt === 'drop' && e.dataTransfer && e.dataTransfer.files;
      if (files && files.length) toast(t('dropToAdd'));
    })
  );
}

/* ------------------------------------------------------------ 启动 */
async function init() {
  applyStaticI18n();
  shellTweaks();
  bindUI();
  try {
    const st = await api('/api/state');
    buildRoots(st.roots || []);
    const target =
      S.nodes.get('r:' + (st.roots.find(r => r.id === st.active) || {}).path) ||
      Array.from(S.nodes.values())[0];
    if (target) {
      selectNode(target);
      if (target.hasDirs) setTimeout(() => expand(target), 140);
    } else {
      renderEmpty();
    }
  } catch (e) {
    toast(t('connectFail', { err: e.message }), 'bad');
  }
  startPoll();

  // 首屏数字动画收尾时校正一次选中块
  setTimeout(() => { placeSel(); layout(); }, 500);

  // 初始化完成标记（便于自查：控制台执行 document.documentElement.dataset.appReady）
  document.documentElement.dataset.appReady = 'true';
}

init();
