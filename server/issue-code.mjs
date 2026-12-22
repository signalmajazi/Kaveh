#!/usr/bin/env node
import { signCode } from './codec.mjs';
import { findPlan } from './plans.mjs';

function usage() {
  console.log(`Usage:
  KAVEH_SIGNING_SECRET=... node issue-code.mjs --plan PLUS --days 365
  KAVEH_SIGNING_SECRET=... node issue-code.mjs --plan FAMILY --days 30 --issuer cafe-bazaar

Options:
  --plan <PLUS|PRO|FAMILY>   required
  --days <n>                 subscription length in days (default: 30)
  --issuer <name>            free-form issuer label stored in the payload
  --secret <secret>          overrides KAVEH_SIGNING_SECRET (avoid in shared shells)
  --help
`);
}

function parseArgs(argv) {
  const args = {};
  for (let i = 0; i < argv.length; i += 1) {
    const key = argv[i];
    if (!key.startsWith('--')) continue;
    const name = key.slice(2);
    if (name === 'help') {
      args.help = true;
      continue;
    }
    const value = argv[i + 1];
    if (value === undefined || value.startsWith('--')) {
      throw new Error(`Missing value for --${name}`);
    }
    args[name] = value;
    i += 1;
  }
  return args;
}

try {
  const args = parseArgs(process.argv.slice(2));
  if (args.help) {
    usage();
    process.exit(0);
  }
  const plan = String(args.plan || '').toUpperCase();
  if (!findPlan(plan) || plan === 'FREE') {
    throw new Error('--plan must be one of PLUS, PRO, FAMILY');
  }
  const days = Number(args.days || 30);
  if (!Number.isFinite(days) || days <= 0 || days > 3650) {
    throw new Error('--days must be a number between 1 and 3650');
  }
  const secret = args.secret || process.env.KAVEH_SIGNING_SECRET;
  if (!secret || secret.length < 16) {
    throw new Error('Set KAVEH_SIGNING_SECRET (at least 16 characters) or pass --secret.');
  }
  const expiresAt = Math.floor(Date.now() / 1000) + Math.round(days * 86400);
  const code = signCode(
    { plan, expiresAt, issuer: args.issuer || 'kaveh' },
    secret,
  );
  console.log(`plan: ${plan}`);
  console.log(`expiresAt: ${new Date(expiresAt * 1000).toISOString()}`);
  console.log(`code: ${code}`);
} catch (err) {
  console.error(`Error: ${err.message}`);
  usage();
  process.exit(1);
}
