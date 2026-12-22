import test from 'node:test';
import assert from 'node:assert/strict';
import { signCode, verifyCode, planFromCode } from './codec.mjs';
import { createServer } from './index.mjs';
import { PLANS, findPlan } from './plans.mjs';

const SECRET = 'kaveh-test-secret-0123456789';
const NOW = Date.UTC(2026, 0, 1, 12, 0, 0);

test('plans stay aligned with free-first pricing', () => {
  const ids = PLANS.map((p) => p.id);
  assert.deepEqual(ids, ['FREE', 'PLUS', 'PRO', 'FAMILY']);
  assert.equal(findPlan('free').free, true);
  assert.equal(findPlan('PLUS').free, false);
  assert.ok(findPlan('PLUS').features.some((f) => f.includes('هوش مصنوعی')));
  assert.ok(findPlan('FAMILY').features.some((f) => f.includes('کنترل والدین')));
});

test('signs and verifies a paid code', () => {
  const expiresAt = Math.floor(NOW / 1000) + 3600;
  const code = signCode({ plan: 'PLUS', expiresAt, issuer: 'test' }, SECRET);
  assert.ok(code.startsWith('KV-'));
  const result = verifyCode(code, SECRET, NOW);
  assert.equal(result.ok, true);
  assert.equal(result.plan, 'PLUS');
  assert.equal(result.expiresAt, expiresAt * 1000);
});

test('rejects tampered payload and wrong secret', () => {
  const expiresAt = Math.floor(NOW / 1000) + 3600;
  const code = signCode({ plan: 'PLUS', expiresAt }, SECRET);
  const [body, sig] = code.slice(3).split('.');
  const tampered = `KV-${body}.${sig.slice(0, -2)}xx`;
  assert.equal(verifyCode(tampered, SECRET, NOW).reason, 'signature');
  assert.equal(verifyCode(code, 'another-secret-0123456789', NOW).reason, 'signature');
  assert.equal(verifyCode('not-a-code', SECRET, NOW).reason, 'format');
});

test('rejects expired codes and free plan codes', () => {
  const past = Math.floor(NOW / 1000) - 10;
  const expired = signCode({ plan: 'PRO', expiresAt: past }, SECRET);
  const result = verifyCode(expired, SECRET, NOW);
  assert.equal(result.ok, false);
  assert.equal(result.reason, 'expired');
  assert.throws(() => signCode({ plan: 'FREE', expiresAt: past + 1000 }, SECRET));
});

test('picks best active plan from multiple codes', () => {
  const future = Math.floor(NOW / 1000) + 3600;
  const plus = signCode({ plan: 'PLUS', expiresAt: future }, SECRET);
  const family = signCode({ plan: 'FAMILY', expiresAt: future }, SECRET);
  assert.equal(planFromCode([plus, family], SECRET, NOW), 'FAMILY');
  assert.equal(planFromCode([plus], SECRET, NOW), 'PLUS');
  assert.equal(planFromCode(['bad'], SECRET, NOW), 'FREE');
});

test('HTTP redeem endpoint returns entitlement', async () => {
  const server = createServer({ secret: SECRET, now: () => NOW });
  await new Promise((resolve) => server.listen(0, '127.0.0.1', resolve));
  const { port } = server.address();
  const base = `http://127.0.0.1:${port}`;
  try {
    const health = await fetch(`${base}/health`);
    assert.equal(health.status, 200);

    const expiresAt = Math.floor(NOW / 1000) + 86400;
    const code = signCode({ plan: 'PRO', expiresAt }, SECRET);
    const response = await fetch(`${base}/v1/entitlement/redeem`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ code }),
    });
    assert.equal(response.status, 200);
    const body = await response.json();
    assert.equal(body.plan, 'PRO');
    assert.equal(body.expiresAt, expiresAt * 1000);
    assert.equal(body.status, 'active');

    const invalid = await fetch(`${base}/v1/entitlement/redeem`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ code: 'KV-bad.signature' }),
    });
    assert.equal(invalid.status, 400);
    const invalidBody = await invalid.json();
    assert.match(invalidBody.error, /معتبر نیست/);

    const badJson = await fetch(`${base}/v1/entitlement/redeem`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: '{',
    });
    assert.equal(badJson.status, 400);
  } finally {
    await new Promise((resolve) => server.close(resolve));
  }
});
