import { createHmac, timingSafeEqual } from 'node:crypto';

export const PLAN_NAMES = ['FREE', 'PLUS', 'PRO', 'FAMILY'];
const PAID_PLANS = new Set(['PLUS', 'PRO', 'FAMILY']);
const PREFIX = 'KV-';

function b64urlEncode(input) {
  return Buffer.from(input).toString('base64url');
}

function b64urlDecode(input) {
  return Buffer.from(input, 'base64url');
}

function sign(data, secret) {
  return createHmac('sha256', secret).update(data).digest('base64url');
}

/**
 * Issues a stateless, signed activation code.
 * Format: KV-<base64url(payload)>.<base64url(hmacSha256)>
 * payload = { p: plan, e: expiry epoch seconds, i: issuer, n: nonce, d?: duration days }
 */
export function signCode({ plan, expiresAt, issuer = 'kaveh', nonce = '' }, secret) {
  if (!PAID_PLANS.has(plan)) {
    throw new Error(`Unsupported paid plan: ${plan}`);
  }
  if (!secret || String(secret).length < 16) {
    throw new Error('Signing secret must be at least 16 characters.');
  }
  const payload = {
    p: plan,
    e: Math.floor(Number(expiresAt)),
    i: issuer,
    n: nonce || Math.random().toString(36).slice(2, 10),
  };
  if (!Number.isFinite(payload.e) || payload.e <= 0) {
    throw new Error('expiresAt must be a positive epoch timestamp (seconds).');
  }
  const body = b64urlEncode(JSON.stringify(payload));
  const signature = sign(body, String(secret));
  return `${PREFIX}${body}.${signature}`;
}

/**
 * Verifies an activation code.
 * Returns { ok: true, plan, expiresAt } where expiresAt is in milliseconds,
 * or { ok: false, reason: 'format' | 'signature' | 'plan' | 'expired' }.
 */
export function verifyCode(code, secret, nowMs = Date.now()) {
  if (typeof code !== 'string' || !secret) return { ok: false, reason: 'format' };
  const trimmed = code.trim();
  if (!trimmed.startsWith(PREFIX)) return { ok: false, reason: 'format' };
  const rest = trimmed.slice(PREFIX.length);
  const dot = rest.lastIndexOf('.');
  if (dot <= 0 || dot === rest.length - 1) return { ok: false, reason: 'format' };
  const body = rest.slice(0, dot);
  const signature = rest.slice(dot + 1);
  const expected = sign(body, String(secret));
  const a = Buffer.from(signature);
  const b = Buffer.from(expected);
  if (a.length !== b.length || !timingSafeEqual(a, b)) {
    return { ok: false, reason: 'signature' };
  }
  let payload;
  try {
    payload = JSON.parse(b64urlDecode(body).toString('utf8'));
  } catch {
    return { ok: false, reason: 'format' };
  }
  if (!payload || !PAID_PLANS.has(payload.p)) {
    return { ok: false, reason: 'plan' };
  }
  const expiresMs = Math.floor(Number(payload.e)) * 1000;
  if (!Number.isFinite(expiresMs) || expiresMs <= nowMs) {
    return { ok: false, reason: 'expired', plan: payload.p, expiresAt: expiresMs };
  }
  return { ok: true, plan: payload.p, expiresAt: expiresMs };
}

export function planFromCode(codes, secret, nowMs = Date.now()) {
  // Reserved for batch/offline checks; returns the best active plan or FREE.
  const order = { FREE: 0, PLUS: 1, PRO: 2, FAMILY: 2 };
  let best = 'FREE';
  for (const code of codes || []) {
    const result = verifyCode(code, secret, nowMs);
    if (result.ok && order[result.plan] > order[best]) best = result.plan;
  }
  return best;
}
