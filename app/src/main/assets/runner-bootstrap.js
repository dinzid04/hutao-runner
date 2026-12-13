'use strict';

const fs = require('fs');
const path = require('path');
const http = require('http');
const dns = require('dns');
const Module = require('module');
const nodeCrypto = require('crypto');
const { PassThrough } = require('stream');
const { Blob } = require('buffer');

process.env.FORCE_COLOR = '3';
process.env.COLORTERM = 'truecolor';
process.env.TERM = 'xterm-256color';

try {
  dns.setServers(['1.1.1.1', '8.8.8.8', '1.0.0.1', '8.8.4.4']);
} catch (_) {}

if (typeof globalThis.crypto === 'undefined' && nodeCrypto.webcrypto) {
  globalThis.crypto = nodeCrypto.webcrypto;
}

if (typeof globalThis.File === 'undefined' && typeof Blob === 'function') {
  globalThis.File = class File extends Blob {
    constructor(parts, name, options = {}) {
      super(parts, options);
      this.name = String(name || '');
      this.lastModified = Number(options.lastModified || Date.now());
    }
  };
}

const BOT_DIR = process.env.HUTAO_BOT_DIR || process.cwd();
const NATIVE_LIB_DIR = process.env.HUTAO_NATIVE_LIB_DIR || '';
const CONTROL_PORT = Number(process.env.HUTAO_CONTROL_PORT || 47291);
const FFMPEG_BIN = NATIVE_LIB_DIR ? path.join(NATIVE_LIB_DIR, 'libffmpeg.so') : 'ffmpeg';
const MEOWCALLER_BIN = NATIVE_LIB_DIR ? path.join(NATIVE_LIB_DIR, 'libmeowcaller.so') : '';

if (fs.existsSync(FFMPEG_BIN)) {
  process.env.FFMPEG_PATH = FFMPEG_BIN;
  process.env.FFMPEG_BIN = FFMPEG_BIN;
}
if (MEOWCALLER_BIN && fs.existsSync(MEOWCALLER_BIN)) {
  process.env.MEOWCALLER_BIN = MEOWCALLER_BIN;
}

const startedAtMs = Date.now();
const startedClock = (() => {
  const d = new Date(startedAtMs);
  return `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`;
})();

const MAX_LOGS = 500;
const logs = [];
let nextLogId = 1;
let onlineState = false;
let botNumber = '';
let botVersion = '';
let pairingCode = '';
let bootError = '';
let awaitingMethodPrompt = false;
let awaitingPhonePrompt = false;
let lineBufferOut = '';
let lineBufferErr = '';

function stripAnsi(input) {
  return String(input || '')
    .replace(/\x1B\[[0-9;?]*[ -/]*[@-~]/g, '')
    .replace(/\x1B\][^\x07]*\x07/g, '')
    .replace(/\r/g, '');
}

function nowHHMM() {
  const d = new Date();
  return `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`;
}

function classifyLog(plainLine, isErr) {
  if (isErr || /error|gagal|exception|unhandled|fatal|crash|syntaxerror/i.test(plainLine)) return 'Error';
  if (/OWNER|PRIVATE|GROUP|Pesan|Pairing|ONLINE|CONNECTED|WA|Kontak|Lokasi|JID/i.test(plainLine)) return 'WA';
  return 'Sistem';
}

function formatPairingCode(raw) {
  const clean = String(raw || '').toUpperCase().replace(/[^A-Z0-9]/g, '');
  if (clean.length === 8) return `${clean.slice(0, 4)}-${clean.slice(4)}`;
  return String(raw || '').trim();
}

function appendLogLine(rawLine, isErr) {
  const cleanRaw = String(rawLine || '').replace(/\r/g, '').replace(/\x1B\[2J|\x1B\[3J|\x1B\[H|\x1Bc/g, '');
  const plain = stripAnsi(cleanRaw);
  const trimmed = plain.trim();
  if (!trimmed && !cleanRaw) return;

  if (/Metode koneksi|1\.\s*Pairing Code/i.test(trimmed)) {
    awaitingMethodPrompt = true;
  }
  if (/Masukkan Nomor WhatsApp/i.test(trimmed)) {
    awaitingMethodPrompt = false;
    awaitingPhonePrompt = true;
  }
  if (/Nomor siap digunakan|Headless Pairing/i.test(trimmed)) {
    awaitingMethodPrompt = false;
    awaitingPhonePrompt = false;
  }

  const explicitMatch = trimmed.match(/PAIRING\s*CODE\s*:\s*([A-Z0-9]{4}-[A-Z0-9]{4}|[A-Z0-9]{8})/i);
  if (explicitMatch) {
    pairingCode = formatPairingCode(explicitMatch[1]);
  } else {
    const codeMatch = trimmed.match(/\b([A-Z0-9]{4}-[A-Z0-9]{4})\b/);
    if (codeMatch && /pair|kode|code/i.test(trimmed)) {
      pairingCode = codeMatch[1];
    } else if (/^[A-Z0-9]{4}-[A-Z0-9]{4}$/.test(trimmed)) {
      pairingCode = trimmed;
    }
  }

  if (/ONLINE\s+HuTao|HuTao\s*-\s*MD\s+Ready|Bot berhasil terhubung/i.test(trimmed)) {
    onlineState = true;
    bootError = '';
  }
  const numMatch = trimmed.match(/Nomor\s*:\s*(\+?\d{8,16})/i);
  if (numMatch) {
    botNumber = numMatch[1];
  }

  logs.push({
    id: nextLogId++,
    time: nowHHMM(),
    tag: classifyLog(trimmed, isErr),
    text: plain.slice(0, 600),
    raw: cleanRaw.slice(0, 1400)
  });
  if (logs.length > MAX_LOGS) {
    logs.splice(0, logs.length - MAX_LOGS);
  }
}

function ingestChunk(rawText, isErr) {
  const text = String(rawText || '');
  if (!text) return;
  if (isErr) {
    lineBufferErr += text;
    const parts = lineBufferErr.split('\n');
    lineBufferErr = parts.pop() || '';
    for (const part of parts) appendLogLine(part, true);
    if (lineBufferErr.length > 0 && /[:>?]\s*$/.test(stripAnsi(lineBufferErr))) {
      appendLogLine(lineBufferErr, true);
      lineBufferErr = '';
    }
  } else {
    lineBufferOut += text;
    const parts = lineBufferOut.split('\n');
    lineBufferOut = parts.pop() || '';
    for (const part of parts) appendLogLine(part, false);
    if (lineBufferOut.length > 0 && /[:>?]\s*$/.test(stripAnsi(lineBufferOut))) {
      appendLogLine(lineBufferOut, false);
      lineBufferOut = '';
    }
  }
}

function pushSystemLog(msg, isErr = false) {
  const color = isErr ? '\x1B[38;2;251;113;133m' : '\x1B[38;2;56;189;248m';
  appendLogLine(`${color}${msg}\x1B[0m`, isErr);
}

const origStdoutWrite = process.stdout.write.bind(process.stdout);
const origStderrWrite = process.stderr.write.bind(process.stderr);

try {
  process.stdout.isTTY = true;
  process.stdout.columns = 64;
  process.stdout.hasColors = () => true;
  process.stdout.getColorDepth = () => 24;
} catch (_) {}

process.stdout.write = (chunk, encoding, cb) => {
  try {
    ingestChunk(Buffer.isBuffer(chunk) ? chunk.toString('utf8') : String(chunk), false);
  } catch (_) {}
  return origStdoutWrite(chunk, encoding, cb);
};

process.stderr.write = (chunk, encoding, cb) => {
  try {
    ingestChunk(Buffer.isBuffer(chunk) ? chunk.toString('utf8') : String(chunk), true);
  } catch (_) {}
  return origStderrWrite(chunk, encoding, cb);
};

const virtualStdin = new PassThrough();
virtualStdin.setEncoding('utf8');
virtualStdin.isTTY = false;
virtualStdin.setRawMode = () => {};
Object.defineProperty(process, 'stdin', {
  configurable: true,
  enumerable: true,
  get: () => virtualStdin
});

const origResolveFilename = Module._resolveFilename;
Module._resolveFilename = function (request, parent, isMain, options) {
  if (request === 'ffmpeg-static' && fs.existsSync(FFMPEG_BIN)) {
    return 'hutao-virtual-ffmpeg-static';
  }
  return origResolveFilename.call(this, request, parent, isMain, options);
};

const origLoad = Module._load;
Module._load = function (request, parent, isMain) {
  if (request === 'hutao-virtual-ffmpeg-static' || (request === 'ffmpeg-static' && fs.existsSync(FFMPEG_BIN))) {
    return FFMPEG_BIN;
  }
  if (request === '@ffmpeg-installer/ffmpeg' && fs.existsSync(FFMPEG_BIN)) {
    return { path: FFMPEG_BIN, version: '6.1.1-arm64' };
  }
  return origLoad.call(this, request, parent, isMain);
};

function patchRuntimeFixes() {
  try {
    const rendererPath = path.join(BOT_DIR, 'src', 'services', 'menu-renderer.js');
    if (fs.existsSync(rendererPath)) {
      let src = fs.readFileSync(rendererPath, 'utf8');
      let changed = false;

      if (src.includes("AI: !isGroupChat")) {
        src = src.replaceAll("AI: !isGroupChat", "AI: false");
        changed = true;
      }
      if (src.includes("AI: !String(m?.chat || '').endsWith('@g.us')")) {
        src = src.replaceAll("AI: !String(m?.chat || '').endsWith('@g.us')", "AI: false");
        changed = true;
      }

      const oldInteractiveBlock = `    const isGroupChat = String(m?.chat || '').endsWith('@g.us');
    const protoContent = isGroupChat
        ? {
            messageContextInfo: { deviceListMetadata: {}, deviceListMetadataVersion: 2 },
            interactiveMessage: interactivePayload
        }
        : {
            viewOnceMessage: {
                message: {
                    messageContextInfo: { deviceListMetadata: {}, deviceListMetadataVersion: 2 },
                    interactiveMessage: interactivePayload
                }
            }
        };`;
      const newInteractiveBlock = `    const protoContent = {
        messageContextInfo: { deviceListMetadata: {}, deviceListMetadataVersion: 2 },
        interactiveMessage: interactivePayload
    };`;
      if (src.includes(oldInteractiveBlock)) {
        src = src.replace(oldInteractiveBlock, newInteractiveBlock);
        changed = true;
      }

      if (!src.includes('let overflowBody =')) {
        const bodyAnchor = 'body: proto.Message.InteractiveMessage.Body.create({ text }),';
        if (src.includes(bodyAnchor)) {
          src = src.replace(
            bodyAnchor,
            `body: proto.Message.InteractiveMessage.Body.create({ text: String(text || '').length > 980 ? String(text || '').slice(0, 920).trim() : String(text || '') }),`
          );
          const retAnchor = "if (!relayed) throw new Error('relayInteractive returned empty result');\n    return true;";
          if (src.includes(retAnchor)) {
            src = src.replace(
              retAnchor,
              `if (!relayed) throw new Error('relayInteractive returned empty result');\n    let overflowBody = String(text || '').length > 980 ? String(text || '').slice(920).trim() : '';\n    if (overflowBody) { await new Promise((r) => setTimeout(r, 250)); await safeSendMessage(Dinz, m.chat, { text: overflowBody }, { quoted: m }); }\n    return true;`
            );
          }
          changed = true;
        }
      }

      const oldNestedWrap = `            const nestedMsg = generateWAMessageFromContent(
                m.chat,
                {
                    viewOnceMessage: {
                        message: {
                            interactiveMessage: {`;
      if (src.includes(oldNestedWrap)) {
        src = src.replace(
          oldNestedWrap,
          `            const nestedMsg = generateWAMessageFromContent(
                m.chat,
                {
                    messageContextInfo: { deviceListMetadata: {}, deviceListMetadataVersion: 2 },
                    interactiveMessage: {`
        );
        src = src.replace(
          `                                ...(mentions.length ? { contextInfo: { mentionedJid: mentions } } : {})
                            }
                        }
                    }
                },
                { quoted: m, userJid: Dinz.user?.id }`,
          `                                ...(mentions.length ? { contextInfo: { mentionedJid: mentions } } : {})
                    }
                },
                { quoted: m, userJid: Dinz.user?.id }`
        );
        changed = true;
      }

      if (changed) {
        fs.writeFileSync(rendererPath, src, 'utf8');
        pushSystemLog('[Runner] Patch .menu stabil (panjang body & non-viewOnce) diterapkan.', false);
      }
    }
  } catch (err) {
    pushSystemLog(`[Runner] Skip patch menu-renderer: ${err && err.message ? err.message : String(err)}`, true);
  }

  try {
    const callEnginePath = path.join(BOT_DIR, 'src', 'services', 'call-engine.js');
    if (fs.existsSync(callEnginePath) && MEOWCALLER_BIN && fs.existsSync(MEOWCALLER_BIN)) {
      let src = fs.readFileSync(callEnginePath, 'utf8');
      let changed = false;
      const oldBin = "const BIN_PATH = path.join(ROOT_DIR, 'bin', BIN_NAME);";
      if (src.includes(oldBin)) {
        src = src.replace(
          oldBin,
          "const BIN_PATH = (process.env.MEOWCALLER_BIN && fs.existsSync(process.env.MEOWCALLER_BIN)) ? process.env.MEOWCALLER_BIN : path.join(ROOT_DIR, 'bin', BIN_NAME);"
        );
        changed = true;
      }
      const oldBuild = "async function buildBridge() {\n    if (buildInProgress) {";
      if (src.includes(oldBuild)) {
        src = src.replace(
          oldBuild,
          "async function buildBridge() {\n    if (process.env.MEOWCALLER_BIN && fs.existsSync(process.env.MEOWCALLER_BIN)) {\n        const health = await ensureRunning();\n        return { ok: true, prebuilt: true, health };\n    }\n    if (buildInProgress) {"
        );
        changed = true;
      }
      if (changed) {
        fs.writeFileSync(callEnginePath, src, 'utf8');
        pushSystemLog('[Runner] Binary MeowCaller Bridge ARM64 pre-built aktif.', false);
      }
    }
  } catch (err) {
    pushSystemLog(`[Runner] Skip patch call-engine: ${err && err.message ? err.message : String(err)}`, true);
  }

  try {
    const botJsPath = path.join(BOT_DIR, 'src', 'core', 'bot.js');
    if (fs.existsSync(botJsPath)) {
      let src = fs.readFileSync(botJsPath, 'utf8');
      const oldHeal = `                        if (fs.existsSync(sessFile)) {
                            fs.unlinkSync(sessFile);
                            console.log(chalk.cyan(\`[Auto-Heal] Sesi Signal korup (\${sessId}) direset otomatis agar pesan langsung terbaca!\`));
                        }`;
      if (src.includes(oldHeal)) {
        src = src.replace(
          oldHeal,
          `                        if (fs.existsSync(sessFile)) { fs.unlinkSync(sessFile); }
                        if (global.socket?.authState?.keys && typeof global.socket.authState.keys.set === 'function') {
                            Promise.resolve(global.socket.authState.keys.set({ session: { [sessId]: null } })).catch(() => {});
                        }
                        console.log(chalk.cyan(\`[Auto-Heal] Sesi Signal korup (\${sessId}) direset dari RAM & disk!\`));`
        );
        fs.writeFileSync(botJsPath, src, 'utf8');
        pushSystemLog('[Runner] Patch Auto-Heal Bad MAC RAM cache aktif.', false);
      }
    }
  } catch (_) {}
}

function getPluginCount() {
  try {
    const pluginsMod = require(path.join(BOT_DIR, 'src', 'core', 'plugins'));
    if (pluginsMod && typeof pluginsMod.getLoadedPlugins === 'function') {
      const list = pluginsMod.getLoadedPlugins();
      if (Array.isArray(list) && list.length > 0) return list.length;
    }
  } catch (_) {}
  return 0;
}

try {
  const pkgPath = path.join(BOT_DIR, 'package.json');
  if (fs.existsSync(pkgPath)) {
    const pkg = JSON.parse(fs.readFileSync(pkgPath, 'utf8'));
    botVersion = pkg.version ? `v${pkg.version}` : '';
  }
} catch (_) {}

function sendJson(res, status, payload) {
  const body = JSON.stringify(payload);
  res.writeHead(status, {
    'Content-Type': 'application/json; charset=utf-8',
    'Content-Length': Buffer.byteLength(body)
  });
  res.end(body);
}

function readBody(req) {
  return new Promise((resolve) => {
    let raw = '';
    req.on('data', (c) => {
      if (raw.length < 131072) raw += c.toString('utf8');
    });
    req.on('end', () => resolve(raw));
    req.on('error', () => resolve(''));
  });
}

const server = http.createServer(async (req, res) => {
  try {
    const urlObj = new URL(req.url || '/', `http://127.0.0.1:${CONTROL_PORT}`);
    if (req.method === 'GET' && urlObj.pathname === '/status') {
      const mem = process.memoryUsage();
      const liveNum = botNumber || (global.socket?.user?.id ? String(global.socket.user.id).split(':')[0].split('@')[0] : '');
      return sendJson(res, 200, {
        running: true,
        online: onlineState || Boolean(global.socket?.user?.id),
        bootError,
        botNumber: liveNum,
        version: botVersion || 'v2.0.2',
        nodeVersion: process.version,
        rssMb: Math.round(mem.rss / (1024 * 1024)),
        uptimeSec: Math.floor((Date.now() - startedAtMs) / 1000),
        startedAt: startedClock,
        pairingCode,
        pluginCount: getPluginCount(),
        menuStyle: Number(global.db?.settings?.menuStyle || 1),
        audioMenu: Boolean(global.audiomenu),
        telegramEnabled: Boolean(global.telegram?.enabled),
        mongoConnected: Boolean(global.mongoUri && String(global.mongoUri).trim().length > 0),
        ffmpegReady: fs.existsSync(FFMPEG_BIN),
        logCount: logs.length
      });
    }
    if (req.method === 'GET' && urlObj.pathname === '/logs') {
      const since = Number(urlObj.searchParams.get('since') || 0);
      const filtered = since > 0 ? logs.filter((item) => item.id > since) : logs;
      return sendJson(res, 200, { logs: filtered });
    }
    if (req.method === 'POST' && urlObj.pathname === '/clear-logs') {
      logs.length = 0;
      return sendJson(res, 200, { ok: true });
    }
    if (req.method === 'POST' && urlObj.pathname === '/command') {
      const bodyText = await readBody(req);
      let cmd = '';
      try {
        cmd = String(JSON.parse(bodyText).text || '').trim();
      } catch (_) {}
      if (!cmd) return sendJson(res, 400, { ok: false, error: 'Perintah kosong' });
      appendLogLine(`\x1B[38;2;251;113;133m>\x1B[0m ${cmd}`, false);
      const isPhoneDigits = /^\+?\d{8,16}$/.test(cmd.replace(/[\s-]/g, ''));
      if (awaitingMethodPrompt && isPhoneDigits) {
        awaitingMethodPrompt = false;
        virtualStdin.write('1\n');
        setTimeout(() => {
          virtualStdin.write(`${cmd.replace(/[^0-9]/g, '')}\n`);
        }, 280);
      } else {
        virtualStdin.write(`${cmd}\n`);
      }
      return sendJson(res, 200, { ok: true });
    }
    if (req.method === 'POST' && urlObj.pathname === '/reload-plugins') {
      const bodyText = await readBody(req);
      let filePath = '';
      try {
        filePath = String(JSON.parse(bodyText).filePath || '').trim();
      } catch (_) {}
      try {
        if (filePath && fs.existsSync(filePath)) {
          try {
            const resolved = require.resolve(filePath);
            delete require.cache[resolved];
          } catch (_) {}
        }
        const pluginsMod = require(path.join(BOT_DIR, 'src', 'core', 'plugins'));
        if (pluginsMod && typeof pluginsMod.reloadPlugins === 'function') {
          await pluginsMod.reloadPlugins();
        } else if (pluginsMod && typeof pluginsMod.loadPlugins === 'function') {
          await pluginsMod.loadPlugins();
        }
        pushSystemLog(`[Plugins] Reload selesai (${getPluginCount()} plugin aktif).`, false);
        return sendJson(res, 200, { ok: true, pluginCount: getPluginCount() });
      } catch (err) {
        pushSystemLog(`[Plugins] Gagal reload: ${err && err.message ? err.message : String(err)}`, true);
        return sendJson(res, 500, { ok: false, error: err && err.message ? err.message : 'Reload gagal' });
      }
    }
    if (req.method === 'POST' && urlObj.pathname === '/quick-setting') {
      const bodyText = await readBody(req);
      let payload = {};
      try {
        payload = JSON.parse(bodyText);
      } catch (_) {}
      if (typeof payload.menuStyle === 'number' && payload.menuStyle >= 1 && payload.menuStyle <= 9) {
        if (global.db && global.db.settings) {
          global.db.settings.menuStyle = payload.menuStyle;
        }
        pushSystemLog(`[Setting] Style menu diubah ke Style ${payload.menuStyle}.`, false);
      }
      if (typeof payload.audioMenu === 'boolean') {
        global.audiomenu = payload.audioMenu;
        pushSystemLog(`[Setting] Audio menu ${payload.audioMenu ? 'aktif' : 'nonaktif'}.`, false);
      }
      return sendJson(res, 200, { ok: true });
    }
    if (req.method === 'POST' && urlObj.pathname === '/shutdown') {
      sendJson(res, 200, { ok: true });
      setTimeout(() => process.exit(0), 150);
      return;
    }
    sendJson(res, 404, { ok: false });
  } catch (err) {
    sendJson(res, 500, { ok: false, error: err && err.message ? err.message : 'Internal error' });
  }
});

server.listen(CONTROL_PORT, '127.0.0.1', () => {
  pushSystemLog(`Runtime Node.js ${process.version} ARM64 aktif.`, false);
  if (fs.existsSync(FFMPEG_BIN)) {
    pushSystemLog('Binary FFmpeg ARM64 lokal siap.', false);
  }
  try {
    process.chdir(BOT_DIR);
    const entry = path.join(BOT_DIR, 'index.js');
    if (!fs.existsSync(entry)) {
      bootError = 'File index.js belum ditemukan.';
      pushSystemLog('File index.js belum ditemukan. Jalankan Persiapan untuk mengunduh SC.', true);
      return;
    }
    patchRuntimeFixes();
    if (!process.argv.includes('--pairing-code')) {
      process.argv.push('--pairing-code');
    }
    pushSystemLog('Memuat HuTao-MD dari penyimpanan lokal...', false);
    require(entry);
  } catch (err) {
    bootError = err && err.message ? err.message : String(err);
    appendLogLine(`\x1B[38;2;251;113;133mGagal memuat bot: ${err && err.stack ? err.stack : String(err)}\x1B[0m`, true);
  }
});

process.on('uncaughtException', (err) => {
  if (!onlineState && !bootError) {
    bootError = err && err.message ? err.message : String(err);
  }
  appendLogLine(`\x1B[38;2;251;113;133mUncaughtException: ${err && err.message ? err.message : String(err)}\x1B[0m`, true);
});

process.on('unhandledRejection', (reason) => {
  appendLogLine(`\x1B[38;2;251;113;133mUnhandledRejection: ${reason && reason.message ? reason.message : String(reason)}\x1B[0m`, true);
});
