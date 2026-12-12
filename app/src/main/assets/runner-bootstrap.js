'use strict';

const fs = require('fs');
const path = require('path');
const http = require('http');
const Module = require('module');
const { PassThrough } = require('stream');

const BOT_DIR = process.env.HUTAO_BOT_DIR || process.cwd();
const NATIVE_LIB_DIR = process.env.HUTAO_NATIVE_LIB_DIR || '';
const CONTROL_PORT = Number(process.env.HUTAO_CONTROL_PORT || 47291);
const FFMPEG_BIN = NATIVE_LIB_DIR ? path.join(NATIVE_LIB_DIR, 'libffmpeg.so') : 'ffmpeg';

if (fs.existsSync(FFMPEG_BIN)) {
  process.env.FFMPEG_PATH = FFMPEG_BIN;
  process.env.FFMPEG_BIN = FFMPEG_BIN;
}

const startedAtMs = Date.now();
const startedClock = (() => {
  const d = new Date(startedAtMs);
  return `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`;
})();

const MAX_LOGS = 400;
const logs = [];
let nextLogId = 1;
let onlineState = false;
let botNumber = '';
let botVersion = '';
let pairingCode = '';

function stripAnsi(input) {
  return String(input || '').replace(/\x1B\[[0-9;?]*[ -/]*[@-~]/g, '').replace(/\r/g, '');
}

function nowHHMM() {
  const d = new Date();
  return `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`;
}

function classifyLog(line, isErr) {
  if (isErr || /error|gagal|exception|unhandled|fatal|crash/i.test(line)) return 'Error';
  if (/OWNER|PRIVATE|GROUP|Pesan|Pairing|ONLINE|CONNECTED|WA/i.test(line)) return 'WA';
  return 'Sistem';
}

function pushLog(rawText, isErr = false) {
  const cleaned = stripAnsi(rawText);
  const lines = cleaned.split('\n');
  for (const rawLine of lines) {
    const line = rawLine.trim();
    if (!line) continue;

    const codeMatch = line.match(/\b([A-Z0-9]{4}-[A-Z0-9]{4})\b/);
    if (codeMatch && /pair|kode|code/i.test(cleaned)) {
      pairingCode = codeMatch[1];
    } else if (/^[A-Z0-9]{4}-[A-Z0-9]{4}$/.test(line)) {
      pairingCode = line;
    }

    if (/ONLINE\s+HuTao|HuTao\s*-\s*MD\s+Ready/i.test(line)) {
      onlineState = true;
    }
    const numMatch = line.match(/Nomor\s*:\s*(\+?\d{8,16})/i);
    if (numMatch) {
      botNumber = numMatch[1];
    }

    logs.push({
      id: nextLogId++,
      time: nowHHMM(),
      tag: classifyLog(line, isErr),
      text: line.slice(0, 500)
    });
    if (logs.length > MAX_LOGS) {
      logs.splice(0, logs.length - MAX_LOGS);
    }
  }
}

const origStdoutWrite = process.stdout.write.bind(process.stdout);
const origStderrWrite = process.stderr.write.bind(process.stderr);

process.stdout.write = (chunk, encoding, cb) => {
  try {
    pushLog(Buffer.isBuffer(chunk) ? chunk.toString('utf8') : String(chunk), false);
  } catch (_) {}
  return origStdoutWrite(chunk, encoding, cb);
};

process.stderr.write = (chunk, encoding, cb) => {
  try {
    pushLog(Buffer.isBuffer(chunk) ? chunk.toString('utf8') : String(chunk), true);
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
      if (raw.length < 65536) raw += c.toString('utf8');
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
      return sendJson(res, 200, {
        running: true,
        online: onlineState,
        botNumber,
        version: botVersion || 'v2.0.2',
        rssMb: Math.round(mem.rss / (1024 * 1024)),
        uptimeSec: Math.floor((Date.now() - startedAtMs) / 1000),
        startedAt: startedClock,
        pairingCode,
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
      pushLog(`> ${cmd}`, false);
      virtualStdin.write(`${cmd}\n`);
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
  pushLog(`Runtime Node.js ${process.version} ARM64 aktif.`, false);
  if (fs.existsSync(FFMPEG_BIN)) {
    pushLog('Binary FFmpeg ARM64 lokal siap.', false);
  }
  try {
    process.chdir(BOT_DIR);
    const entry = path.join(BOT_DIR, 'index.js');
    if (!fs.existsSync(entry)) {
      pushLog('File index.js belum ditemukan. Jalankan Persiapan untuk mengunduh SC.', true);
      return;
    }
    if (!process.argv.includes('--pairing-code')) {
      process.argv.push('--pairing-code');
    }
    pushLog('Memuat HuTao-MD dari penyimpanan lokal...', false);
    require(entry);
  } catch (err) {
    pushLog(`Gagal memuat bot: ${err && err.stack ? err.stack : String(err)}`, true);
  }
});

process.on('uncaughtException', (err) => {
  pushLog(`UncaughtException: ${err && err.message ? err.message : String(err)}`, true);
});

process.on('unhandledRejection', (reason) => {
  pushLog(`UnhandledRejection: ${reason && reason.message ? reason.message : String(reason)}`, true);
});
