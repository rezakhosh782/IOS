# Claude: iTamas Relay Security Deployment Guide

Read in turn before assisting with deployment `README.md`, `wrangler.example.toml`, `package.json`, `src/index.mjs`, `src/status-store.mjs` and `src/dashboard.mjs`. Source code is the source of interface facts; no check can be replaced with old DJOneHub configurations, other iTamas environment resources, or memory Wrangler behavior.

The current compatibility baseline (2026-10-12) is Apps `v0.9.6`, AVF Agent `v0.4.6`(Debian `0.4.6-1`Agreement with Relay `0.2.1`The address is `https://airsim-push.remotepilot.site`; `https://push.remotepilot.site` It is owned by DJOneHub only.

iTamas must use DJOneHub-independent Worker, KV, Durable Objects, Dashboard token and hostname. This project maintainers use `https://airsim-push.remotepilot.site`iTamas must not take over DJOneHub. `https://push.remotepilot.site`. 

Maintainer Deployment as of 2026-10-08 Verified `/healthz`The Dashboard Anonymous `401` and correct Bearer token `200`;Check fashion without iTamas device registration. You cannot claim that real APNs, Agent heartbeats, commands or cloud PCMs have been accepted.

## Must comply

1. Confirm first Cloudflare account/zoneThe goal hostnametheApple Team ID/Key IDThe operator's own boss Bundle ID, And sandbox Or production The environment.
2. `com.example.airsim` Source repository placeholder only. Deployers must use their own Apple Developer Team Resign the Lord ApptheWatchtheLive Activity With Notification Service Extension, And sync Relay `ALLOWED_BUNDLE_ID`.
3. App Signing Certificate/profile With Relay the APNs `.p8` are two different sets of credentials;CallKit No independent server certificate.
4. `APNS_P8` With `DASHBOARD_TOKEN` It is required Worker Secret.`[secrets].required` Name only, never write the real value TOML Or `[vars]`.
5. `DASHBOARD_TOKEN` It was iTamas Dashboard Bearer token, No. Cloudflare API token.
6. No Request, No Show `.p8`theDashboard tokentheCloudflare API token, equipment Secret Or APNs token. have the operator prompt locally or CI Secret Store Enter.
7. Each environment creates independent `DEVICES` KV; Retention `MEDIA`the`STATUS`the`COMMANDS` binding And all migration tag.
8. It's online hostname Must read only check first DNStheCustom Domain and route, It cannot be directly covered.
9. Wrangler No single device registered. signed App By `/v1/devices/register` Self-registration; prohibited static equipment tables and hand-written KV.
10. `wrangler secret put` Will create and deploy new immediately version, Must be treated as production changes.

## Referral Process

```sh
cd push-relay-worker
npm ci
npm test
npm run check
npx wrangler whoami
cp wrangler.example.toml wrangler.toml
```

After obtaining authorization to create a resource:

```sh
npx wrangler kv namespace create DEVICES
npx wrangler deploy --dry-run --config wrangler.toml
```

Must confirm `wrangler.toml` No longer included `REPLACE_WITH_`, `com.example.airsim` or wrong domain name. interactively add Secret:

```sh
npx wrangler secret put APNS_P8 --config wrangler.toml
npx wrangler secret put DASHBOARD_TOKEN --config wrangler.toml
npx wrangler secret list --config wrangler.toml
```

First deployment or CI puts two values into protected temps ignored by Git `.env.production`And then the atom uploads:

```sh
npx wrangler deploy \
  --config wrangler.toml \
  --secrets-file .env.production
```

Use `--secrets-file` When files must be dynamically created by Secret Store, destroyed after the task and not entered the cache. Progressive deployment uses `wrangler versions secret put` and versions deploy.

The actual deployment is performed only after the operator has checked dry-run and explicitly asked for it to go live. Then check `/healthz`, Dashboard Bearer authentication, App auto-registration, and real sandbox/production PushKit → CallKit calls. The report must list unverified entries, and “Worker deployment success” cannot be equated with “real push success”.

Priority rollback of Worker version and keep KV/DO when it fails. You must not remove migration, rebuild device libraries, switch APNs environments, or override domain names to mask errors.
