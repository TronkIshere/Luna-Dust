// The browser build's host (#454), Node standard library only. It serves one release out of RELEASES/<build>, chosen
// by the text file RELEASES/current, so publishing and rollback only repoint that file (ADR-14 "Rollback"). /api is
// reverse-proxied to the Java service on the same origin; nothing under /api is ever cached.
//
//   LUNA_RELEASES=deploy/releases LUNA_API=http://127.0.0.1:18095 PORT=18096 node deploy/serve.mjs
//
// Logs are one JSON line per request: time, build, method, path (no query), status, ms and a request id that is also
// sent to Java as X-Request-Id and back to the browser. Headers, bodies, tokens and account ids are never logged.
import { createReadStream, existsSync, readFileSync, statSync } from 'node:fs';
import { createServer, request as httpRequest } from 'node:http';
import { randomUUID } from 'node:crypto';
import { extname, join, resolve, sep } from 'node:path';
import { fileURLToPath } from 'node:url';

const RELEASES = resolve(process.env.LUNA_RELEASES ?? 'deploy/releases');
const API = new URL(process.env.LUNA_API ?? 'http://127.0.0.1:18095');
const PORT = Number(process.env.PORT ?? 18096);

export const TYPES = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'text/javascript; charset=utf-8',
  '.mjs': 'text/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.json': 'application/json',
  '.map': 'application/json',
  '.png': 'image/png',
  '.webp': 'image/webp',
  '.svg': 'image/svg+xml',
  '.wav': 'audio/wav',
  '.flac': 'audio/flac',
  '.ogg': 'audio/ogg',
  '.wasm': 'application/wasm',
  '.woff2': 'font/woff2',
};
// Files whose name carries a content hash never change; everything else is revalidated on each load.
const HASHED = /(?:-[A-Za-z0-9_-]{8}|\.[0-9a-f]{12})\.[a-z0-9]+$/;
export const cacheFor = (path) => (HASHED.test(path) ? 'public, max-age=31536000, immutable' : 'no-cache');

/** The live build: RELEASES/current names a directory under RELEASES. */
export function current(releases = RELEASES) {
  const build = readFileSync(join(releases, 'current'), 'utf8').trim();
  const root = join(releases, build);
  if (!build || build.includes('/') || build.includes('\\') || !existsSync(join(root, 'index.html')))
    throw new Error(`release ${build} is missing`);
  return { build, root };
}

const log = (entry) => process.stdout.write(JSON.stringify({ time: new Date().toISOString(), ...entry }) + '\n');

function proxy(req, res, id, done) {
  const upstream = httpRequest(
    {
      host: API.hostname,
      port: API.port,
      method: req.method,
      path: req.url.replace(/^\/api/, ''),
      headers: { ...req.headers, host: API.host, 'x-request-id': id },
    },
    (reply) => {
      const headers = { ...reply.headers, 'x-request-id': id };
      headers['cache-control'] ??= 'no-store';
      res.writeHead(reply.statusCode ?? 502, headers);
      reply.pipe(res);
      reply.on('end', () => done(reply.statusCode ?? 502));
    },
  );
  upstream.on('error', () => {
    if (!res.headersSent)
      res.writeHead(502, { 'Content-Type': 'application/json', 'Cache-Control': 'no-store', 'x-request-id': id });
    res.end(JSON.stringify({ code: 'api_unreachable' }));
    done(502);
  });
  req.pipe(upstream);
}

const getJson = (path) =>
  new Promise((ok) => {
    const r = httpRequest({ host: API.hostname, port: API.port, path, timeout: 3000 }, (reply) => {
      let body = '';
      reply.on('data', (c) => (body += c));
      reply.on('end', () => {
        try {
          ok({ status: reply.statusCode, body: JSON.parse(body) });
        } catch {
          ok({ status: reply.statusCode, body: null });
        }
      });
    });
    r.on('timeout', () => r.destroy());
    r.on('error', () => ok({ status: 0, body: null }));
    r.end();
  });

/** /readyz: the three things monitoring must tell apart (frontend, API, chain). */
function frontendState() {
  try {
    return { status: 'up', build: current().build };
  } catch (error) {
    return { status: 'down', reason: String(error.message) };
  }
}

async function readiness() {
  const frontend = frontendState();
  const health = await getJson('/actuator/health');
  const api = health.status === 0 ? 'unreachable' : health.body?.status === 'UP' ? 'up' : 'down';
  // The chain component exists only where the service runs a chain adapter; elsewhere wallet routes are restricted.
  const chainStatus = health.body?.components?.chain?.status;
  const chain =
    chainStatus === undefined ? 'not_configured' : chainStatus === 'UP' ? 'up' : String(chainStatus).toLowerCase();
  return { frontend, api, chain };
}

/** The newest earlier release that has this hashed file. */
function earlierRelease(root, path) {
  const names = existsSync(join(RELEASES, 'history'))
    ? readFileSync(join(RELEASES, 'history'), 'utf8').split(/\r?\n/).filter(Boolean).reverse()
    : [];
  for (const name of new Set(names)) {
    const candidate = join(RELEASES, name, path);
    if (join(RELEASES, name) !== root && candidate.startsWith(join(RELEASES, name) + sep) && existsSync(candidate))
      return candidate;
  }
  return null;
}

function sendFile(req, res, root, path) {
  let file = join(root, path);
  // A tab still running an earlier build asks for its own lazy chunks after a deploy. Hashed names are
  // content-addressed, so the same file from an earlier release is the right answer (never index.html).
  if (HASHED.test(path) && !existsSync(file)) file = earlierRelease(root, path) ?? file;
  if (!file.startsWith(root + sep) && !file.startsWith(RELEASES + sep)) return 404;
  if (!existsSync(file) || statSync(file).isDirectory()) {
    // A navigation (no extension) gets the app; a missing file is a 404, never index.html in disguise.
    if (extname(path)) return 404;
    file = join(root, 'index.html');
  }
  const size = statSync(file).size;
  const headers = {
    'Content-Type': TYPES[extname(file)] ?? 'application/octet-stream',
    'Cache-Control': cacheFor(path),
    'X-Content-Type-Options': 'nosniff',
    'Accept-Ranges': 'bytes',
  };
  // Audio streams with range requests (the service worker never pins it).
  const range = /^bytes=(\d*)-(\d*)$/.exec(req.headers.range ?? '');
  if (range && (range[1] || range[2])) {
    const start = range[1] ? Number(range[1]) : Math.max(0, size - Number(range[2]));
    const end = range[1] && range[2] ? Math.min(size - 1, Number(range[2])) : size - 1;
    if (start > end || start >= size) {
      res.writeHead(416, { 'Content-Range': `bytes */${size}` }).end();
      return 416;
    }
    res.writeHead(206, {
      ...headers,
      'Content-Range': `bytes ${start}-${end}/${size}`,
      'Content-Length': end - start + 1,
    });
    if (req.method === 'HEAD') res.end();
    else createReadStream(file, { start, end }).pipe(res);
    return 206;
  }
  res.writeHead(200, { ...headers, 'Content-Length': size });
  if (req.method === 'HEAD') res.end();
  else createReadStream(file).pipe(res);
  return 200;
}

export function handler(req, res) {
  const started = performance.now();
  const id = randomUUID();
  const path = decodeURIComponent(new URL(req.url, 'http://host').pathname);
  let build = 'none';
  const done = (status, extra) =>
    log({ build, method: req.method, path, status, ms: Math.round(performance.now() - started), id, ...extra });
  if (path.startsWith('/api/')) return proxy(req, res, id, done);
  if (path === '/healthz' || path === '/readyz') {
    void (path === '/healthz' ? Promise.resolve({ frontend: frontendState() }) : readiness()).then((body) => {
      const ok = body.frontend.status === 'up' && (path === '/healthz' || body.api === 'up');
      res.writeHead(ok ? 200 : 503, { 'Content-Type': 'application/json', 'Cache-Control': 'no-store' });
      res.end(JSON.stringify(body));
      done(ok ? 200 : 503);
    });
    return;
  }
  if (path === '/client-log' && req.method === 'POST') {
    // The page's error beacon (src/app/main.ts): build, kind, route and a short message only.
    let body = '';
    req.on('data', (c) => {
      if (body.length < 2048) body += c;
    });
    req.on('end', () => {
      let entry;
      try {
        const parsed = JSON.parse(body);
        entry = {
          client_build: String(parsed.build ?? '').slice(0, 64),
          kind: String(parsed.kind ?? '').slice(0, 32),
          route: String(parsed.route ?? '').slice(0, 32),
          message: String(parsed.message ?? '').slice(0, 300),
        };
      } catch {
        entry = { kind: 'unreadable' };
      }
      res.writeHead(204).end();
      done(204, { type: 'client_error', ...entry });
    });
    return;
  }
  if (req.method !== 'GET' && req.method !== 'HEAD') {
    res.writeHead(405, { Allow: 'GET, HEAD' }).end();
    return done(405);
  }
  let release;
  try {
    release = current();
  } catch (error) {
    res.writeHead(503, { 'Content-Type': 'text/plain', 'Cache-Control': 'no-store' }).end('No release is live.');
    return done(503, { reason: String(error.message) });
  }
  build = release.build;
  const status = sendFile(req, res, release.root, path);
  if (status === 404)
    res.writeHead(404, { 'Content-Type': 'text/plain', 'Cache-Control': 'no-cache' }).end('Not found');
  done(status);
}

if (process.argv[1] && resolve(process.argv[1]) === fileURLToPath(import.meta.url)) {
  createServer(handler).listen(PORT, '127.0.0.1', () =>
    log({ event: 'listening', port: PORT, releases: RELEASES, api: API.origin }),
  );
}
