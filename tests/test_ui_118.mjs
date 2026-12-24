/**
 * Tag Pot 1.1.8 前端功能验证（零第三方依赖，需要本机 Chrome / Edge）
 *
 *   node tests/test_ui_118.mjs http://127.0.0.1:8790
 *
 * 覆盖：文件夹行放大镜搜索下一层子文件夹并跳转 / 中英切换（文/A 胶囊 1s 回弹）/
 *       手机连接二维码弹窗 / 提示词复制键 / Lora 预选强度跟随 / 竖屏弹窗布局 / 英文模式
 */
import { spawn } from 'node:child_process';
import { existsSync, mkdirSync, mkdtempSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';

const BASE = (process.argv[2] || 'http://127.0.0.1:8790').replace(/\/$/, '');
const PORT = 9334;
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const fails = [];
let checks = 0;

function check(label, cond, extra) {
  checks++;
  const ok = !!cond;
  console.log(`${ok ? '  ok  ' : '  FAIL'} ${label}${extra !== undefined ? ' — ' + JSON.stringify(extra) : ''}`);
  if (!ok) fails.push(label);
}

const jget = (p) => fetch(BASE + p).then((r) => r.json());
const jpost = (p, body) => fetch(BASE + p, {
  method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body),
}).then((r) => r.json());
const enc = encodeURIComponent;

function findChrome() {
  return [
    'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe',
    'C:\\Program Files (x86)\\Google\\Chrome\\Application\\chrome.exe',
    'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe',
    'C:\\Program Files\\Microsoft\\Edge\\Application\\msedge.exe',
  ].find((p) => existsSync(p));
}

class CDP {
  constructor(ws) {
    this.ws = ws; this.nextId = 0; this.pending = new Map(); this.errors = [];
    ws.addEventListener('message', (e) => {
      const m = JSON.parse(e.data);
      if (m.method === 'Runtime.exceptionThrown') {
        this.errors.push((m.params.exceptionDetails || {}).text || 'exception');
      }
      const p = this.pending.get(m.id);
      if (!p) return;
      this.pending.delete(m.id);
      m.error ? p.reject(new Error(JSON.stringify(m.error))) : p.resolve(m.result);
    });
  }
  send(method, params = {}, timeoutMs = 60000) {
    const id = ++this.nextId;
    return new Promise((resolve, reject) => {
      this.pending.set(id, { resolve, reject });
      this.ws.send(JSON.stringify({ id, method, params }));
      setTimeout(() => { if (this.pending.delete(id)) reject(new Error('CDP 超时: ' + method)); }, timeoutMs);
    });
  }
  async eval(expression) {
    const r = await this.send('Runtime.evaluate', { expression, returnByValue: true, awaitPromise: true });
    if (r.exceptionDetails) throw new Error('页面内异常: ' + JSON.stringify(r.exceptionDetails).slice(0, 500));
    return r.result.value;
  }
  async goto(url) {
    await this.send('Page.navigate', { url });
    await this.waitFor('document.documentElement.dataset.appReady === "true"', 8000);
  }
  async waitFor(expr, timeout = 6000) {
    const t0 = Date.now();
    while (Date.now() - t0 < timeout) {
      try { if (await this.eval(expr)) return true; } catch (e) { /* 继续等 */ }
      await sleep(80);
    }
    return false;
  }
  async shot(name) {
    const { data } = await this.send('Page.captureScreenshot', { format: 'png' });
    const dir = join(process.cwd(), 'tests', 'shots');
    mkdirSync(dir, { recursive: true });
    writeFileSync(join(dir, name + '.png'), Buffer.from(data, 'base64'));
  }
  async size(w, h) {
    await this.send('Emulation.setDeviceMetricsOverride', {
      width: w, height: h, deviceScaleFactor: 1, mobile: w < 700,
    });
  }
}

/* ---------------------------------------------------------------- 摸清被测数据 */
const st = await jget('/api/state');
const roots = st.roots || [];
const parent = roots.find((r) => r.name === 'Studio') || roots[0];
if (!parent) { console.error('没有根目录，请先注册 demo/Studio 与 demo/Archive'); process.exit(2); }
const parentDirs = (await jget('/api/dirs?path=' + enc(parent.path))).dirs || [];
const parentImages = (await jget('/api/images?path=' + enc(parent.path))).images || [];
if (!parentDirs.length || parentImages.length < 2) { console.error('演示数据不足'); process.exit(2); }
const imgs = parentImages;
// 造一条带 0.8 强度的 Lora 标注，验证「选中预选 Lora → 强度跟随 0.8」
await jpost('/api/annotation', { path: imgs[0].path, model: 'TestModel', loras: [{ name: 'LoraTestA', strength: 0.8 }] });

const chromePath = findChrome();
if (!chromePath) { console.error('未找到 Chrome / Edge'); process.exit(2); }

const profile = mkdtempSync(join(tmpdir(), 'tagpot-118-'));
const chrome = spawn(chromePath, [
  '--headless=new', `--remote-debugging-port=${PORT}`, `--user-data-dir=${profile}`,
  '--no-first-run', '--no-default-browser-check', '--disable-extensions', '--disable-gpu',
  '--hide-scrollbars', '--force-device-scale-factor=1', '--window-size=1440,900',
  '--lang=zh-CN', 'about:blank',
], { stdio: 'ignore' });

let ws;
try {
  let target = null;
  for (let i = 0; i < 120 && !target; i++) {
    await sleep(250);
    try {
      const list = await (await fetch(`http://127.0.0.1:${PORT}/json/list`)).json();
      target = list.find((t) => t.type === 'page' && t.webSocketDebuggerUrl);
    } catch (e) { /* 等浏览器起来 */ }
  }
  if (!target) throw new Error('无法连接调试端口');
  ws = new WebSocket(target.webSocketDebuggerUrl);
  await new Promise((res, rej) => { ws.addEventListener('open', res); ws.addEventListener('error', rej); });
  const cdp = new CDP(ws);
  await cdp.send('Page.enable');
  await cdp.send('Runtime.enable');
  await cdp.send('Page.bringToFront');
  await cdp.send('Browser.grantPermissions', { permissions: ['clipboardReadWrite', 'clipboardSanitizedWrite'], origin: BASE });
  await cdp.size(1440, 900);
  // 固定中文
  await cdp.send('Page.navigate', { url: BASE + '/' });
  await sleep(700);
  await cdp.eval(`localStorage.setItem('tagpot.lang','zh')`);
  await cdp.goto(BASE + '/');
  await cdp.waitFor(`document.querySelectorAll('#menu .item .label').length > 0`);

  /* ---- 1. 中文界面 + 语言自动/切换按钮 ---- */
  check('默认中文：body[data-lang] = zh', await cdp.eval(`document.body.dataset.lang`) === 'zh');
  check('文/A 按钮存在且“文”为亮蓝色',
    await cdp.eval(`(() => { const el = document.querySelector('.lang-pair .lg-zh'); return !!el && getComputedStyle(el).color === 'rgb(29, 91, 255)'; })()`));
  check('“A” 未点亮（非蓝色）',
    await cdp.eval(`getComputedStyle(document.querySelector('.lang-pair .lg-en')).color !== 'rgb(29, 91, 255)'`));
  check('手机按钮在中英按钮左边', await cdp.eval(`(() => {
    const p = document.getElementById('phoneBtn').getBoundingClientRect();
    const l = document.getElementById('langBtn').getBoundingClientRect();
    return p.right <= l.left + 1 && Math.abs(p.top - l.top) < 4;
  })()`));

  /* ---- 2. 放大镜搜索下一层子文件夹 ---- */
  check('根文件夹行有放大镜按钮且在 ×（移除）左边', await cdp.eval(`(() => {
    const item = document.querySelector('#menu .group .item');
    const s = item.querySelector('.rm.sear'); const x = item.querySelector('.rm-root');
    if (!s || !x) return false;
    return s.getBoundingClientRect().right <= x.getBoundingClientRect().left + 1;
  })()`));
  await cdp.eval(`document.querySelector('#menu .item .rm.sear').click()`);
  await cdp.waitFor(`!document.getElementById('dirSearch').hidden && document.querySelectorAll('#dirSearch .ds-item').length > 0`);
  const allNames = await cdp.eval(`[...document.querySelectorAll('#dirSearch .ds-item .nm')].map(e => e.textContent)`);
  check('放大镜展开后实时列出当前层子文件夹', allNames.length === parentDirs.length, allNames);
  const targetDir = parentDirs[0];
  const keyword = targetDir.name.slice(0, Math.min(3, targetDir.name.length));
  await cdp.eval(`(() => { const i = document.querySelector('#dirSearch input'); i.value = ${JSON.stringify(keyword)}; i.dispatchEvent(new Event('input')); })()`);
  await sleep(200);
  const filtered = await cdp.eval(`[...document.querySelectorAll('#dirSearch .ds-item .nm')].map(e => e.textContent)`);
  check('输入关键字实时过滤候选', filtered.length >= 1 && filtered.every((n) => n.toLowerCase().includes(keyword.toLowerCase())), filtered);
  await cdp.eval(`(() => { const i = document.querySelector('#dirSearch input'); i.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter', bubbles: true })); })()`);
  await cdp.waitFor(`document.getElementById('stageName').textContent === ${JSON.stringify(targetDir.name)}`, 5000);
  check('选中候选后跳转到该子文件夹', await cdp.eval(`document.getElementById('stageName').textContent`) === targetDir.name);
  check('搜索面板已收起', await cdp.eval(`document.getElementById('dirSearch').hidden`));

  /* ---- 回到有图片的根目录，打开弹窗 ---- */
  await cdp.eval(`document.querySelector('#menu .group .item').click()`);
  await cdp.waitFor(`document.getElementById('stageName').textContent === ${JSON.stringify(parent.name)} && document.querySelectorAll('#masonry .tile').length >= 2`, 6000);
  await cdp.eval(`document.querySelector('#masonry .tile .tile-inner').click()`);
  await cdp.waitFor(`document.getElementById('mask').classList.contains('on')`);

  /* ---- 3. 提示词复制键（右上角线性描边） ---- */
  check('提示词区右上角有复制按钮（含 svg 描边图标）', await cdp.eval(`(() => {
    const b = document.getElementById('copyNote');
    return !!b && !!b.querySelector('svg') && b.closest('.note-head') !== null;
  })()`));
  await cdp.eval(`document.getElementById('mNote').value = 'watermark style prompt, ink wash'`);
  await cdp.eval(`document.getElementById('copyNote').click()`);
  await sleep(400);
  const toastText = await cdp.eval(`document.querySelector('.toast') ? document.querySelector('.toast').textContent : ''`);
  check('点击复制按钮给出复制反馈', toastText === '已复制提示词', toastText);
  const clip = await cdp.eval(`navigator.clipboard.readText().catch(() => '')`);
  check('剪贴板内容等于提示词', clip === 'watermark style prompt, ink wash', clip);

  /* ---- 4. 预选 Lora → 强度默认跟随 0.8 ---- */
  await cdp.waitFor(`S.vocab && S.vocab.loras && S.vocab.loras.indexOf('LoraTestA') >= 0`, 4000);
  await cdp.eval(`(() => {
    const row = document.querySelector('#loraList .lora-item');
    const name = row.querySelector('.lora-name');
    name.click();
  })()`);
  await cdp.waitFor(`!document.getElementById('genPick').hidden`, 3000);
  console.log('   [debug2]', await cdp.eval(`fetch('/api/genvocab?path=' + encodeURIComponent(S.images[S.modalIdx].path)).then(r => r.text())`));
  const picked = await cdp.eval(`(() => {
    const items = [...document.querySelectorAll('#genPick .gen-pick-item')];
    const el = items.find(e => e.textContent === 'LoraTestA');
    if (!el) return null;
    el.dispatchEvent(new MouseEvent('mousedown', { bubbles: true, cancelable: true }));
    return document.querySelector('#loraList .lora-item .lora-str').value;
  })()`);
  check('选中预选 Lora 后强度自动填 0.8（不是 1）', picked === '0.8', picked);
  await cdp.eval(`document.getElementById('mClose').click()`);
  await cdp.waitFor(`!document.getElementById('mask').classList.contains('on')`);
  await sleep(350);

  /* ---- 5. 手机连接二维码弹窗 ---- */
  await cdp.eval(`document.getElementById('phoneBtn').click()`);
  await cdp.waitFor(`document.getElementById('connMask').classList.contains('on') && document.querySelectorAll('#connIps .conn-ip').length > 0`, 4000);
  check('手机按钮弹出二维码（SVG）', await cdp.eval(`!!document.querySelector('#connQr svg')`));
  check('弹窗列出可用地址与端口', await cdp.eval(`document.getElementById('connAddr').textContent.startsWith('http://')`));
  check('二维码链接携带连接令牌', await cdp.eval(`/\\?t=/.test(document.getElementById('connAddr').textContent)`));
  await cdp.shot('19-118-connect-zh');
  await cdp.eval(`document.getElementById('connClose').click()`);
  await sleep(300);

  /* ---- 6. 竖屏弹窗：图片在上，详情在下，可滚动 ---- */
  await cdp.size(420, 860);
  await sleep(400);
  await cdp.eval(`document.getElementById('refreshBtn').click()`);
  await cdp.waitFor(`document.querySelectorAll('#masonry .tile').length >= 1`);
  await cdp.eval(`document.querySelector('#masonry .tile .tile-inner').click()`);
  await cdp.waitFor(`document.getElementById('mask').classList.contains('on')`);
  await sleep(500);
  const geo = await cdp.eval(`(() => {
    const p = document.querySelector('.modal-photo').getBoundingClientRect();
    const s = document.querySelector('.modal-side').getBoundingClientRect();
    const side = document.querySelector('.modal-side');
    return { photoBottom: p.bottom, sideTop: s.top, sideScrollH: side.scrollHeight, sideClientH: side.clientHeight,
             overflowY: getComputedStyle(side).overflowY };
  })()`);
  check('竖屏：详情区在图片下方', geo.sideTop >= geo.photoBottom - 2, geo);
  check('竖屏：详情区可独立滚动', geo.overflowY === 'auto' && geo.sideScrollH > geo.sideClientH, geo);
  await cdp.shot('20-118-portrait-modal');
  await cdp.eval(`document.getElementById('mClose').click()`);
  await sleep(300);
  await cdp.size(1440, 900);
  await sleep(400);

  /* ---- 7. 中英切换：胶囊展开 1s 后回弹；英文界面 ---- */
  const before = await cdp.eval(`document.getElementById('langBtn').getBoundingClientRect().width`);
  await cdp.eval(`document.getElementById('langBtn').click()`);
  await sleep(420);
  const mid = await cdp.eval(`(() => {
    const b = document.getElementById('langBtn');
    const cap = document.getElementById('langCap');
    return { cls: b.classList.contains('show-cap'), cap: cap.textContent, color: getComputedStyle(cap).color,
             width: b.getBoundingClientRect().width, radius: getComputedStyle(b).borderRadius,
             body: document.body.dataset.lang };
  })()`);
  check('按下后变成英文且就地展开胶囊显示 English', mid.cls && mid.cap === 'English' && mid.body === 'en', mid);
  check('胶囊比原按钮宽（展开）', mid.width > before + 10, { before, mid: mid.width });
  check('胶囊文字为蓝色', mid.color === 'rgb(29, 91, 255)', mid.color);
  await sleep(900);
  const after = await cdp.eval(`(() => {
    const b = document.getElementById('langBtn');
    const cap = document.getElementById('langCap');
    return { cls: b.classList.contains('show-cap'), width: b.getBoundingClientRect().width,
             enColor: getComputedStyle(document.querySelector('.lang-pair .lg-en')).color };
  })()`);
  check('1s 后回弹回原样', !after.cls && Math.abs(after.width - before) < 2, { before, after });
  check('英文时 “A” 点亮蓝色', after.enColor === 'rgb(29, 91, 255)', after.enColor);
  check('英文界面文案生效（添加按钮 / 页签标题）',
    await cdp.eval(`document.querySelector('#addBtn .add-label').textContent === 'Add Folder' && document.title.indexOf('Gallery') >= 0`));
  await cdp.shot('21-118-english');
  // 切回中文
  await cdp.eval(`document.getElementById('langBtn').click()`);
  await sleep(1100);
  check('切回中文', await cdp.eval(`document.body.dataset.lang`) === 'zh');

  check('无 JS 运行时异常', cdp.errors.length === 0, cdp.errors);

  /* 清理测试标注：恢复成自动检测 */
  await jpost('/api/annotation', { path: imgs[0].path, model: null, loras: null });
} catch (e) {
  console.error('测试脚本异常：', e && e.message);
  fails.push('脚本异常: ' + (e && e.message));
} finally {
  try { if (ws) ws.close(); } catch (e) { /* 忽略 */ }
  try { chrome.kill(); } catch (e) { /* 忽略 */ }
}

console.log(`\n结果：${checks - fails.length}/${checks} 通过` + (fails.length ? `，失败：${fails.join('；')}` : ''));
process.exit(fails.length ? 1 : 0);
