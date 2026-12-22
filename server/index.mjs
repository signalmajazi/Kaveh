import http from 'node:http';
import { randomUUID } from 'node:crypto';
import { verifyCode } from './codec.mjs';
import { PLANS } from './plans.mjs';

const ERROR_TEXT = {
  format: 'کد فعال‌سازی معتبر نیست.',
  signature: 'کد فعال‌سازی معتبر نیست.',
  plan: 'کد فعال‌سازی معتبر نیست.',
  expired: 'این کد فعال‌سازی منقضی شده است.',
};

function json(res, status, body) {
  const data = JSON.stringify(body);
  res.writeHead(status, {
    'Content-Type': 'application/json; charset=utf-8',
    'Content-Length': Buffer.byteLength(data),
    'Cache-Control': 'no-store',
    'X-Content-Type-Options': 'nosniff',
  });
  res.end(data);
}

function readJson(req, limitBytes = 16 * 1024) {
  return new Promise((resolve, reject) => {
    let size = 0;
    const chunks = [];
    req.on('data', (chunk) => {
      size += chunk.length;
      if (size > limitBytes) {
        reject(new Error('payload_too_large'));
        req.destroy();
        return;
      }
      chunks.push(chunk);
    });
    req.on('end', () => {
      try {
        const raw = Buffer.concat(chunks).toString('utf8');
        resolve(raw ? JSON.parse(raw) : {});
      } catch {
        reject(new Error('invalid_json'));
      }
    });
    req.on('error', reject);
  });
}

/**
 * Creates the HTTP server. `secret` is the HMAC signing secret shared with issue-code.mjs.
 * Routes:
 *   GET  /health
 *   GET  /v1/plans
 *   POST /v1/entitlement/redeem  { "code": "KV-..." }
 */
export function createServer({ secret, now = () => Date.now() } = {}) {
  if (!secret) {
    throw new Error('createServer requires a signing secret.');
  }
  return http.createServer(async (req, res) => {
    const url = new URL(req.url || '/', 'http://localhost');
    const requestId = randomUUID();

    if (req.method === 'GET' && url.pathname === '/health') {
      return json(res, 200, { ok: true, service: 'kaveh-entitlement', requestId });
    }

    if (req.method === 'GET' && url.pathname === '/v1/plans') {
      return json(res, 200, { plans: PLANS });
    }

    if (req.method === 'POST' && url.pathname === '/v1/entitlement/redeem') {
      let body;
      try {
        body = await readJson(req);
      } catch (err) {
        const message = err.message === 'payload_too_large' ? 'درخواست بیش از حد بزرگ است.' : 'درخواست نامعتبر است.';
        return json(res, 400, { error: message, requestId });
      }
      const code = typeof body.code === 'string' ? body.code.trim() : '';
      if (!code || code.length > 4096) {
        return json(res, 400, { error: 'کد فعال‌سازی را وارد کنید.', requestId });
      }
      const result = verifyCode(code, secret, now());
      if (!result.ok) {
        return json(res, 400, { error: ERROR_TEXT[result.reason] || ERROR_TEXT.format, requestId });
      }
      return json(res, 200, {
        plan: result.plan,
        expiresAt: result.expiresAt,
        status: 'active',
        requestId,
      });
    }

    return json(res, 404, { error: 'not_found', requestId });
  });
}

const isMain = process.argv[1] && new URL(import.meta.url).pathname === process.argv[1];
if (isMain) {
  const secret = process.env.KAVEH_SIGNING_SECRET;
  if (!secret || secret.length < 16) {
    console.error('KAVEH_SIGNING_SECRET must be set (at least 16 characters).');
    process.exit(1);
  }
  const port = Number(process.env.PORT || 8787);
  const host = process.env.HOST || '127.0.0.1';
  const server = createServer({ secret });
  server.listen(port, host, () => {
    console.log(`Kaveh entitlement service listening on http://${host}:${port}`);
  });
}
