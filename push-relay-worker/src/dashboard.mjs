import { dashboardPersian } from "./dashboard-localization.mjs";
const DASHBOARD_EVENT_PREFIX = "dashboard:event:";
const DEVICE_PREFIX = "device:";
import {
  claimRateLimit,
  clearRateLimit,
  deleteDeviceRecord,
  listDashboardEvents,
  listDeviceRecords,
  readAgentHeartbeat,
  writeDashboardEvent,
} from "./status-store.mjs";
const DASHBOARD_EVENT_TTL_SECONDS = 7 * 24 * 60 * 60;

export function dashboardHTMLResponse() {
  const nonce = crypto.randomUUID().replaceAll("-", "");
  return new Response(dashboardHTML(nonce), {
    status: 200,
    headers: {
      "content-type": "text/html; charset=utf-8",
      "cache-control": "no-store",
      "content-security-policy": `default-src 'none'; style-src 'nonce-${nonce}'; script-src 'nonce-${nonce}'; connect-src 'self'; img-src 'self' data:; base-uri 'none'; form-action 'none'; frame-ancestors 'none'`,
      "referrer-policy": "no-referrer",
      "x-content-type-options": "nosniff",
      "x-frame-options": "DENY",
    },
  });
}

export function dashboardAuthorized(request, env) {
  const expected = typeof env.DASHBOARD_TOKEN === "string" ? env.DASHBOARD_TOKEN.trim() : "";
  if (!expected) return { configured: false, authorized: false };
  const header = request.headers.get("authorization") || "";
  const supplied = header.toLowerCase().startsWith("bearer ") ? header.slice(7).trim() : "";
  return { configured: true, authorized: constantTimeEqual(expected, supplied) };
}

export async function dashboardSummary(env, now = Date.now()) {
  const devices = (await Promise.all((await listDeviceRecords(env)).map(async (device) => {
    if (!device?.device_id) return null;
    const controlID = await dashboardControlID(env, device.device_id);
    const heartbeat = await readAgentHeartbeat(env, device.device_id);
    const heartbeatAt = Number(heartbeat?.received_at_ms || 0);
    const ageSeconds = heartbeatAt > 0 ? Math.max(0, Math.floor((now - heartbeatAt) / 1000)) : null;
    return {
      id: maskDeviceID(device.device_id),
      control_id: controlID,
      environment: device.environment === "production" ? "production" : "sandbox",
      registered_at: safeISODate(device.registered_at),
      online: ageSeconds !== null && ageSeconds <= 150,
      heartbeat_age_seconds: ageSeconds,
      agent_version: stringValue(heartbeat?.agent_version),
      cellular_state: allowedCellularState(heartbeat?.cellular_state),
      at_ok: heartbeat?.at_ok === true,
      ecm_carrier: heartbeat?.ecm_carrier === "1",
      signal_dbm: Number.isFinite(heartbeat?.signal_dbm) ? heartbeat.signal_dbm : null,
      push: {
        iphone: Boolean(device.voip_token),
        alert: Boolean(device.alert_token),
        watch: Boolean(device.watch_voip_token),
        live_activity: Boolean(device.live_activity_push_to_start_token),
      },
    };
  }))).filter(Boolean);
  devices.sort((left, right) => Number(right.online) - Number(left.online) || left.id.localeCompare(right.id));

  const events = [];
  for (const event of await listDashboardEvents(env, 60)) {
    if (!event || !safeISODate(event.at)) continue;
    events.push({
      at: event.at,
      type: allowedEventType(event.type),
      device_id: maskDeviceID(event.device_id),
      status: event.status === "failed" ? "failed" : "delivered",
      channel: allowedChannel(event.channel),
      environment: event.environment === "production" ? "production" : event.environment === "sandbox" ? "sandbox" : "",
    });
  }

  const online = devices.filter((device) => device.online).length;
  return {
    generated_at: new Date(now).toISOString(),
    service: { ok: true, name: "iTamas Push Relay", version: "0.2.1" },
    metrics: {
      devices: devices.length,
      online,
      production: devices.filter((device) => device.environment === "production").length,
      push_ready: devices.filter((device) => device.push.iphone && device.push.alert).length,
    },
    devices,
    events,
  };
}

export async function dashboardVirtualCall(request, env, sendAPNs) {
  let value;
  try {
    const body = await request.text();
    if (new TextEncoder().encode(body).byteLength > 8 * 1024) {
      return jsonResponse(413, { error: "The request is too long" });
    }
    value = JSON.parse(body);
  } catch {
    return jsonResponse(400, { error: "Request format is invalid" });
  }
  const controlID = stringValue(value?.device_id).trim();
  const title = normalizedText(value?.title, 48);
  const content = normalizedText(value?.content, 280);
  if (!/^[0-9a-f]{32}$/.test(controlID) || !title || !content) {
    return jsonResponse(400, { error: "Please select your device and fill in 48 words or less with a title and 280 words or less" });
  }

  const device = await findDashboardDevice(env, controlID);
  if (!device) return jsonResponse(404, { error: "Device does not exist or has been re-registered" });
  if (!device.voip_token) return jsonResponse(409, { error: "The device does not have a VoIP Token available" });

  const now = Date.now();
  if (!await claimRateLimit(env, controlID, now, 10_000)) {
    return jsonResponse(429, { error: "Too often, wait 10 seconds to try again" });
  }

  const callUUID = crypto.randomUUID();
  const callID = `dashboard-virtual-${callUUID}`;
  const expiresAt = now + 90_000;
  const payload = {
    aps: { "content-available": 1 },
    event: "incoming_call",
    call_id: callID,
    call_uuid: callUUID,
    number: title,
    caller_name: title,
    virtual_call: true,
    tts_text: content,
    issued_at: new Date(now).toISOString(),
    expires_at: new Date(expiresAt).toISOString(),
  };
  try {
    await sendAPNs(env, device, device.voip_token, {
      topic: `${device.bundle_id}.voip`,
      pushType: "voip",
      priority: "10",
      expiration: Math.floor(expiresAt / 1000),
      collapseID: callUUID,
      payload,
    });
    await recordDashboardEvent(env, {
      type: "virtual_call", device_id: device.device_id, status: "delivered",
      channel: "iphone", environment: device.environment,
    });
    return jsonResponse(202, { sent: true, call_uuid: callUUID });
  } catch {
    await clearRateLimit(env, controlID);
    await recordDashboardEvent(env, {
      type: "virtual_call", device_id: device.device_id, status: "failed",
      channel: "iphone", environment: device.environment,
    });
    return jsonResponse(502, { error: "Apple Push Delivery Failed, Check Device Token and APNs Environment" });
  }
}

export async function recordDashboardEvent(env, event) {
  if (!env.DEVICES || !event?.device_id) return;
  const now = Date.now();
  const reverseTimestamp = String(9_999_999_999_999 - now).padStart(13, "0");
  const key = `${DASHBOARD_EVENT_PREFIX}${reverseTimestamp}:${crypto.randomUUID()}`;
  const value = {
    at: new Date(now).toISOString(),
    type: allowedEventType(event.type),
    device_id: stringValue(event.device_id).slice(0, 128),
    status: event.status === "failed" ? "failed" : "delivered",
    channel: allowedChannel(event.channel),
    environment: event.environment === "production" ? "production" : event.environment === "sandbox" ? "sandbox" : "",
  };
  try {
    await writeDashboardEvent(env, key, value, DASHBOARD_EVENT_TTL_SECONDS);
  } catch {
    // Dashboard telemetry must never delay or fail a call, SMS, or registration.
  }
}

function maskDeviceID(value) {
  const text = stringValue(value).trim();
  if (!text) return "Unknown device";
  if (text.length <= 12) return text.slice(0, 3) + "…" + text.slice(-2);
  return text.slice(0, 8) + "…" + text.slice(-4);
}

function safeISODate(value) {
  const timestamp = Date.parse(stringValue(value));
  return Number.isFinite(timestamp) ? new Date(timestamp).toISOString() : "";
}

function allowedCellularState(value) {
  return ["registered", "searching", "denied", "unregistered"].includes(value) ? value : "unknown";
}

function allowedEventType(value) {
  return ["registration", "call", "sms", "call_owner", "virtual_call"].includes(value) ? value : "system";
}

function allowedChannel(value) {
  return ["iphone", "watch", "alert", "live_activity", "relay"].includes(value) ? value : "relay";
}

function stringValue(value) {
  return typeof value === "string" ? value : "";
}

function constantTimeEqual(left, right) {
  if (!left || !right) return false;
  let difference = left.length ^ right.length;
  const maximum = Math.max(left.length, right.length);
  for (let index = 0; index < maximum; index += 1) {
    difference |= left.charCodeAt(index % left.length) ^ right.charCodeAt(index % right.length);
  }
  return difference === 0;
}

async function dashboardControlID(env, deviceID) {
  const key = await crypto.subtle.importKey(
    "raw",
    new TextEncoder().encode(env.DASHBOARD_TOKEN),
    { name: "HMAC", hash: "SHA-256" },
    false,
    ["sign"],
  );
  const signature = new Uint8Array(await crypto.subtle.sign(
    "HMAC", key, new TextEncoder().encode(deviceID),
  ));
  return [...signature.slice(0, 16)].map((byte) => byte.toString(16).padStart(2, "0")).join("");
}

export async function pruneDashboardDevices(env, {
  keepControlIDs = [], before = null, limit = 500, onlyOffline = false,
} = {}) {
  const keep = new Set(Array.isArray(keepControlIDs) ? keepControlIDs : []);
  const cutoff = before ? Date.parse(before) : NaN;
  const maximum = Math.max(1, Math.min(500, Number(limit) || 500));
  let deleted = 0;
  let kept = 0;
  for (const device of await listDeviceRecords(env)) {
    if (!device?.device_id) continue;
    const controlID = await dashboardControlID(env, device.device_id);
    const registered = Date.parse(device.registered_at || "");
    const heartbeat = onlyOffline ? await readAgentHeartbeat(env, device.device_id) : null;
    const online = heartbeat && Number.isFinite(heartbeat.received_at_ms)
      && Date.now() - heartbeat.received_at_ms <= 150_000;
    if (keep.has(controlID) || online
        || (Number.isFinite(cutoff) && Number.isFinite(registered) && registered >= cutoff)) {
      kept++;
      continue;
    }
    if (deleted >= maximum) { kept++; continue; }
    await deleteDeviceRecord(env, device.device_id);
    deleted++;
  }
  return { deleted, kept, remaining: keep.size };
}

export async function deleteDashboardDevice(env, controlID) {
  const device = await findDashboardDevice(env, controlID);
  if (!device) return null;
  await deleteDeviceRecord(env, device.device_id);
  await recordDashboardEvent(env, {
    type: "registration", device_id: device.device_id, status: "deleted",
    channel: "relay", environment: device.environment,
  });
  return device;
}

async function findDashboardDevice(env, controlID) {
  for (const device of await listDeviceRecords(env)) {
    if (device?.device_id && constantTimeEqual(await dashboardControlID(env, device.device_id), controlID)) {
      return device;
    }
  }
  return null;
}

function normalizedText(value, maximum) {
  const text = stringValue(value).trim().replace(/\s+/g, " ");
  const points = [...text];
  if (!points.length || points.length > maximum) return "";
  return text;
}

function jsonResponse(status, value) {
  return new Response(JSON.stringify(value) + "\n", {
    status,
    headers: {
      "content-type": "application/json; charset=utf-8",
      "cache-control": "no-store",
      "x-content-type-options": "nosniff",
    },
  });
}

function dashboardHTML(nonce) {
  return `<!doctype html>
<html lang="en-US">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover">
  <meta name="color-scheme" content="light">
  <title>iTamas Relay</title>
  <style nonce="${nonce}">
    :root{--canvas:#f4f7f4;--paper:#fff;--ink:#14221c;--muted:#6e7c75;--line:#dce5df;--blue:#1a67ff;--green:#18a66a;--amber:#e99a2c;--red:#d54e4e;--shadow:0 22px 60px rgba(28,62,45,.10);font-family:-apple-system,BlinkMacSystemFont,"SF Pro Text","PingFang SC",sans-serif;color:var(--ink);background:var(--canvas)}
    *{box-sizing:border-box}body{margin:0;min-height:100vh;background:linear-gradient(135deg,#f7faf7 0%,#edf4ef 100%);letter-spacing:-.01em}button,input,textarea{font:inherit}button{cursor:pointer}.shell{width:min(1180px,calc(100% - 40px));margin:0 auto;padding:42px 0 64px}.mast{display:flex;align-items:flex-start;justify-content:space-between;gap:32px;margin-bottom:34px}.eyebrow{display:flex;align-items:center;gap:10px;color:var(--green);font:700 12px/1 ui-monospace,"SFMono-Regular",monospace;letter-spacing:.12em;text-transform:uppercase}.pulse{width:9px;height:9px;border-radius:50%;background:var(--green);box-shadow:0 0 0 5px rgba(24,166,106,.12)}h1{margin:12px 0 8px;font-family:ui-rounded,"SF Pro Rounded","PingFang SC",sans-serif;font-size:clamp(34px,5vw,64px);line-height:.98;letter-spacing:-.06em}.subtitle{margin:0;color:var(--muted);font-size:15px}.toolbar{display:flex;align-items:center;gap:10px}.button{min-height:42px;border:1px solid var(--line);border-radius:999px;background:rgba(255,255,255,.76);padding:0 17px;color:var(--ink);box-shadow:0 8px 24px rgba(28,62,45,.06)}.button:focus-visible,.token:focus-visible,.field:focus-visible,.device:focus-visible,.close:focus-visible{outline:3px solid rgba(26,103,255,.25);outline-offset:2px}.button.primary{border-color:var(--blue);background:var(--blue);color:#fff}.button.danger{margin-top:24px;border-color:#efcaca;background:#fff4f4;color:var(--red)}.button:disabled{cursor:default;opacity:.55}.signal-rail{display:grid;grid-template-columns:1fr auto 1fr auto 1fr;align-items:center;gap:14px;padding:22px 24px;margin-bottom:18px;border:1px solid rgba(207,220,211,.9);border-radius:24px;background:rgba(255,255,255,.74);box-shadow:var(--shadow);backdrop-filter:blur(24px)}.node{display:flex;align-items:center;gap:12px;min-width:0}.node-icon{display:grid;place-items:center;width:42px;height:42px;border-radius:14px;background:#edf2ef;color:var(--ink);font-weight:800}.node.good .node-icon{background:#e2f5eb;color:var(--green)}.node-copy strong{display:block;font-size:14px}.node-copy span{display:block;margin-top:3px;color:var(--muted);font-size:12px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}.rail{width:48px;height:2px;background:linear-gradient(90deg,var(--green),rgba(24,166,106,.18));position:relative}.rail:after{content:"";position:absolute;right:0;top:-3px;width:8px;height:8px;border-radius:50%;background:var(--green)}.grid{display:grid;grid-template-columns:repeat(4,1fr);gap:14px}.metric,.panel{border:1px solid var(--line);background:rgba(255,255,255,.88);box-shadow:0 12px 34px rgba(28,62,45,.06)}.metric{min-height:136px;border-radius:22px;padding:21px}.metric-label{color:var(--muted);font-size:13px}.metric-value{margin-top:14px;font:750 38px/1 ui-rounded,"SF Pro Rounded",sans-serif;letter-spacing:-.05em}.metric-note{margin-top:10px;color:var(--muted);font-size:12px}.content{display:grid;grid-template-columns:minmax(0,1.45fr) minmax(300px,.75fr);gap:18px;margin-top:18px}.panel{border-radius:26px;overflow:hidden}.panel-head{display:flex;align-items:center;justify-content:space-between;gap:16px;padding:22px 24px;border-bottom:1px solid var(--line)}.panel-head h2{margin:0;font:700 18px/1.2 ui-rounded,"SF Pro Rounded",sans-serif}.panel-head span{color:var(--muted);font-size:12px}.device-list,.event-list{list-style:none;margin:0;padding:0}.device,.event{display:grid;align-items:center;gap:14px;padding:18px 24px;border-bottom:1px solid var(--line)}.device:last-child,.event:last-child{border-bottom:0}.device{grid-template-columns:minmax(130px,1fr) 110px minmax(210px,auto) 116px;transition:background .2s ease,transform .2s ease;cursor:pointer}.device:hover{background:#f7faf8}.device:active{transform:scale(.995)}.device-id{font:650 13px/1.3 ui-monospace,"SFMono-Regular",monospace}.small{display:block;margin-top:4px;color:var(--muted);font-size:11px}.badge{display:inline-flex;align-items:center;gap:7px;width:max-content;padding:7px 10px;border-radius:999px;background:#edf2ef;color:var(--muted);font-size:11px;font-weight:650}.badge:before{content:"";width:7px;height:7px;border-radius:50%;background:currentColor}.badge.good{background:#e2f5eb;color:var(--green)}.badge.warn{background:#fff1db;color:#b56d0b}.pushes{display:flex;flex-wrap:wrap;gap:5px}.push{height:25px;border-radius:8px;display:grid;place-items:center;padding:0 8px;background:#edf2ef;color:#94a098;font:650 10px/1 -apple-system,BlinkMacSystemFont,sans-serif}.push.on{background:#e7efff;color:var(--blue)}.signal{font:700 13px/1 ui-monospace,monospace}.event{grid-template-columns:12px minmax(0,1fr) auto}.event-mark{width:9px;height:9px;border-radius:50%;background:var(--blue)}.event.failed .event-mark{background:var(--red)}.event-title{font-size:13px;font-weight:650}.event-meta{margin-top:4px;color:var(--muted);font-size:11px}.event-time{color:var(--muted);font:600 11px/1 ui-monospace,monospace}.empty{padding:42px 24px;text-align:center;color:var(--muted);font-size:13px}.login{position:fixed;inset:0;display:grid;place-items:center;padding:24px;background:rgba(239,245,241,.84);backdrop-filter:blur(20px);z-index:5}.login[hidden]{display:none}.login-card{width:min(430px,100%);border:1px solid var(--line);border-radius:28px;background:var(--paper);padding:30px;box-shadow:var(--shadow)}.login-card h2{margin:16px 0 8px;font:750 28px/1 ui-rounded,"SF Pro Rounded",sans-serif;letter-spacing:-.04em}.login-card p{color:var(--muted);font-size:13px;line-height:1.55}.token{width:100%;height:50px;border:1px solid var(--line);border-radius:15px;padding:0 15px;background:#f8faf8;color:var(--ink)}.login-actions{display:flex;justify-content:flex-end;margin-top:14px}.error{min-height:18px;margin-top:10px;color:var(--red);font-size:12px}.scrim{position:fixed;inset:0;border:0;background:rgba(14,25,20,.28);backdrop-filter:blur(4px);z-index:9}.scrim[hidden],.drawer[hidden]{display:none}.drawer{position:fixed;z-index:10;top:14px;right:14px;bottom:14px;width:min(520px,calc(100% - 28px));overflow:auto;border:1px solid rgba(255,255,255,.9);border-radius:30px;background:rgba(249,252,250,.95);box-shadow:0 34px 100px rgba(13,35,24,.24);backdrop-filter:blur(30px);padding:26px;animation:drawer-in .34s cubic-bezier(.2,.8,.2,1)}@keyframes drawer-in{from{opacity:0;transform:translateX(28px) scale(.98)}}.drawer-head{display:flex;align-items:flex-start;justify-content:space-between;gap:18px}.drawer-kicker{color:var(--green);font:700 11px/1 ui-monospace,monospace;letter-spacing:.1em}.drawer h2{margin:8px 0 5px;font:750 28px/1 ui-rounded,"SF Pro Rounded",sans-serif}.close{width:42px;height:42px;border:0;border-radius:50%;background:#edf2ef;color:var(--ink);font-size:22px}.detail-grid{display:grid;grid-template-columns:1fr 1fr;gap:10px;margin:22px 0}.detail{min-height:72px;padding:14px;border:1px solid var(--line);border-radius:17px;background:rgba(255,255,255,.78)}.detail span{display:block;color:var(--muted);font-size:11px}.detail strong{display:block;margin-top:7px;font-size:14px;overflow-wrap:anywhere}.channel-title,.call-form h3{margin:24px 0 11px;font-size:13px}.channel-grid{display:grid;grid-template-columns:1fr 1fr;gap:8px}.channel{display:flex;align-items:center;justify-content:space-between;gap:10px;padding:13px;border-radius:15px;background:#edf2ef;color:var(--muted);font-size:12px;font-weight:650}.channel.on{background:#e7efff;color:var(--blue)}.channel i{width:8px;height:8px;border-radius:50%;background:currentColor}.call-form{margin-top:24px;padding:20px;border-radius:22px;background:#14221c;color:#fff}.call-form h3{margin-top:0;font-size:18px}.call-form p{margin:0 0 16px;color:#aebbb4;font-size:12px;line-height:1.55}.field-label{display:block;margin:12px 0 7px;color:#dce5df;font-size:12px}.field{display:block;width:100%;border:1px solid #3b4a43;border-radius:14px;background:#223129;color:#fff;padding:12px 13px}.field::placeholder{color:#78867f}.field.textarea{min-height:105px;resize:vertical;line-height:1.5}.form-foot{display:flex;align-items:center;justify-content:space-between;gap:14px;margin-top:14px}.form-status{min-height:17px;color:#b9c6bf;font-size:11px}.call-form .button.primary{flex:0 0 auto}.toast{position:fixed;z-index:20;left:50%;bottom:30px;transform:translateX(-50%);padding:12px 16px;border-radius:999px;background:#14221c;color:#fff;box-shadow:var(--shadow);font-size:12px}.toast[hidden]{display:none}.skeleton{animation:pulse 1.4s ease-in-out infinite alternate}@keyframes pulse{to{opacity:.42}}@media(prefers-reduced-motion:reduce){*{animation:none!important;scroll-behavior:auto!important}}@media(max-width:980px){.device{grid-template-columns:minmax(130px,1fr) 110px 1fr}.device>:nth-child(4){grid-column:3}}@media(max-width:820px){.shell{width:min(100% - 24px,680px);padding-top:26px}.mast{display:block}.toolbar{margin-top:20px}.grid{grid-template-columns:repeat(2,1fr)}.content{grid-template-columns:1fr}.signal-rail{grid-template-columns:1fr}.rail{width:2px;height:22px;margin-left:20px;background:linear-gradient(var(--green),rgba(24,166,106,.18))}.rail:after{right:-3px;top:auto;bottom:0}.device{grid-template-columns:1fr auto}.device>:nth-child(3),.device>:nth-child(4){grid-column:auto}.panel-head{padding:18px}.device,.event{padding:16px 18px}}@media(max-width:560px){.drawer{inset:0;width:100%;border-radius:0;padding:22px 18px}.detail-grid,.channel-grid{grid-template-columns:1fr 1fr}}@media(max-width:460px){.grid{grid-template-columns:1fr 1fr}.metric{min-height:116px;padding:17px}.metric-value{font-size:31px}.device{grid-template-columns:1fr}.pushes{margin-top:2px}.detail-grid{grid-template-columns:1fr 1fr}.form-foot{align-items:stretch;flex-direction:column}.call-form .button.primary{width:100%}}
  </style>
</head>
<body>
<label style="position:fixed;top:8px;right:12px;z-index:1000">Language / زبان <select id="presentation-language"><option value="en">English</option><option value="fa">فارسی</option></select></label>
  <main class="shell" aria-live="polite">
    <header class="mast"><div><div class="eyebrow"><span class="pulse"></span>EDGE RELAY / LIVE</div><h1>Communication Relay<br>Running table</h1><p class="subtitle" id="updated">Waiting for a secure connection</p></div><div class="toolbar"><button class="button" id="lock">Lockdown</button><button class="button primary" id="refresh">Refreshing</button></div></header>
    <section class="signal-rail" aria-label="Trunk Link"><div class="node good"><div class="node-icon">R</div><div class="node-copy"><strong>Relay</strong><span>Cloudflare Worker</span></div></div><div class="rail"></div><div class="node" id="agentNode"><div class="node-icon">A</div><div class="node-copy"><strong>Agent</strong><span id="agentLabel">In the read</span></div></div><div class="rail"></div><div class="node good"><div class="node-icon">P</div><div class="node-copy"><strong>APNs</strong><span>Secure push channel</span></div></div></section>
    <section class="grid" id="metrics"><article class="metric skeleton"><div class="metric-label">Registered Devices</div><div class="metric-value">—</div><div class="metric-note">In the read</div></article><article class="metric skeleton"><div class="metric-label">Cloud Online</div><div class="metric-value">—</div><div class="metric-note">90 Second Heartbeat Window</div></article><article class="metric skeleton"><div class="metric-label">Production</div><div class="metric-value">—</div><div class="metric-note">Formal  APNs Environment</div></article><article class="metric skeleton"><div class="metric-label">Push Ready to go</div><div class="metric-value">—</div><div class="metric-note">Calls and notifications are valid</div></article></section>
    <section class="content"><article class="panel"><div class="panel-head"><h2>Device Link</h2><span>Not showing credentials with full equipment  ID</span></div><ul class="device-list" id="devices"><li class="empty">Waiting for data</li></ul></article><aside class="panel"><div class="panel-head"><h2>Recent Dropshipping</h2><span>Retention  7 days</span></div><ul class="event-list" id="events"><li class="empty">No delivery record yet</li></ul></aside></section>
  </main>
  <section class="login" id="login"><div class="login-card"><div class="node-icon">R</div><h2>Connect the Run Desk</h2><p>Enter  Relay Dashboard Token. Credentials are only saved in the current browser tab, which is automatically cleared after closing tab.</p><input class="token" id="token" type="password" autocomplete="current-password" placeholder="Dashboard Token"><div class="error" id="error"></div><div class="login-actions"><button class="button primary" id="connect">View the running status</button></div></div></section>
  <button class="scrim" id="scrim" aria-label="Turn off device details" hidden></button>
  <aside class="drawer" id="drawer" role="dialog" aria-modal="true" aria-labelledby="drawerTitle" hidden>
    <div class="drawer-head"><div><div class="drawer-kicker">DEVICE CONTROL</div><h2 id="drawerTitle">Device Details</h2><span class="small" id="drawerSubtitle"></span></div><button class="close" id="closeDrawer" aria-label="Close">×</button></div>
    <div class="detail-grid" id="detailGrid"></div>
    <h3 class="channel-title">Push channel</h3><div class="channel-grid" id="channelGrid"></div>
    <button class="button danger" id="deleteDevice" type="button" hidden>Delete device records</button>
    <form class="call-form" id="virtualCallForm"><h3>Virtual Caller · Local  TTS</h3><p>By  VoIP Push Evoking goals  iPhone the  CallKit; Answered after by  iPhone Local voice broadcast, does not occupy module voice channels.</p><label class="field-label" for="callTitle">Caller Title</label><input class="field" id="callTitle" maxlength="48" autocomplete="off" placeholder="For example, Vibe Coding"><label class="field-label" for="callContent">Caller Content</label><textarea class="field textarea" id="callContent" maxlength="280" placeholder="Enter what needs to be broadcast after answer"></textarea><div class="form-foot"><span class="form-status" id="formStatus">Content will not be written  Relay Logs</span><button class="button primary" id="sendVirtualCall" type="submit">Analog incoming calls</button></div></form>
  </aside>
  <div class="toast" id="toast" role="status" hidden></div>
  <script nonce="${nonce}">
    const $=s=>document.querySelector(s), tokenKey='airsim-dashboard-token'; let timer,selectedDevice,toastTimer,lastFocus;
    const escapeText=v=>String(v??'');
    const relative=iso=>{const s=Math.max(0,Math.floor((Date.now()-Date.parse(iso))/1000));if(s<60)return s+' seconds ago';if(s<3600)return Math.floor(s/60)+' Minutes ago';return Math.floor(s/3600)+' Hours ago'};
    const stateLabel=s=>({registered:'Registered',searching:'Search the web',denied:'Registration Rejected',unregistered:'Unregistered',unknown:'Unknown'})[s]||'Unknown';
    const eventLabel=t=>({registration:'Device Registration',call:'Caller Push',sms:'SMS Push',call_owner:'Call Takeover',virtual_call:'Virtual Caller',system:'System Event'})[t]||'System Event';
    function el(tag,className,text){const node=document.createElement(tag);if(className)node.className=className;if(text!==undefined)node.textContent=escapeText(text);return node}
    function scheduleLoad(){clearTimeout(timer);if(!document.hidden)timer=setTimeout(load,60000)}
    async function load(){const token=sessionStorage.getItem(tokenKey);if(!token){$('#login').hidden=false;return}const response=await fetch('/dashboard/api/summary',{headers:{authorization:'Bearer '+token},cache:'no-store'});if(response.status===401){sessionStorage.removeItem(tokenKey);$('#error').textContent='Token Invalid, please re-enter.';$('#login').hidden=false;return}if(!response.ok)throw new Error(response.status===503?'The server is not configured  DASHBOARD_TOKEN':'Failed to read run state');const data=await response.json();render(data);$('#login').hidden=true;scheduleLoad()}
    document.addEventListener('visibilitychange',()=>{clearTimeout(timer);if(!document.hidden)load().catch(error=>{$('#error').textContent=error.message})});
    function render(data){$('#updated').textContent='Updated at '+new Date(data.generated_at).toLocaleTimeString('en-US',{hour:'2-digit',minute:'2-digit',second:'2-digit'});const m=data.metrics;$('#metrics').replaceChildren(...[['Registered Devices',m.devices,'KV Registered'],['Cloud Online',m.online,'90 Second Heartbeat Window'],['Production',m.production,'Formal  APNs Environment'],['Push Ready to go',m.push_ready,'Calls and notifications are valid']].map(([label,value,note])=>{const card=el('article','metric');card.append(el('div','metric-label',label),el('div','metric-value',value),el('div','metric-note',note));return card}));const online=m.online>0;$('#agentNode').classList.toggle('good',online);$('#agentLabel').textContent=online?m.online+' The Desk  Agent Online':'No fresh heartbeat';const devices=$('#devices');devices.replaceChildren();if(!data.devices.length)devices.append(el('li','empty','No registered device yet'));for(const d of data.devices){const row=el('li','device');row.tabIndex=0;row.setAttribute('role','button');row.setAttribute('aria-label','View Device '+d.id+' Details');const identity=el('div');identity.append(el('div','device-id',d.id),el('span','small',(d.agent_version||'Agent —')+' · '+d.environment));const status=el('div');status.append(el('span','badge '+(d.online?'good':'warn'),d.online?'Cloud Online':'Waiting for heartbeat'),el('span','small',d.heartbeat_age_seconds===null?'Never reported':d.heartbeat_age_seconds+' seconds ago'));const pushes=el('div','pushes');for(const [key,label] of [['iphone','CallKit'],['alert','Notifications'],['watch','Watch'],['live_activity','Live Activity']])pushes.append(el('span','push '+(d.push[key]?'on':''),label));const signal=el('div');signal.append(el('div','signal',d.signal_dbm===null?'—':d.signal_dbm+' dBm'),el('span','small',stateLabel(d.cellular_state)+' · '+(d.at_ok?'AT OK':'AT Error')));row.append(identity,status,pushes,signal);row.addEventListener('click',()=>openDevice(d,row));row.addEventListener('keydown',event=>{if(event.key==='Enter'||event.key===' '){event.preventDefault();openDevice(d,row)}});devices.append(row)}const events=$('#events');events.replaceChildren();if(!data.events.length)events.append(el('li','empty','Dropshipping events will be recorded after the new version is deployed'));for(const e of data.events){const row=el('li','event '+(e.status==='failed'?'failed':''));const copy=el('div');copy.append(el('div','event-title',eventLabel(e.type)),el('div','event-meta',e.device_id+' · '+e.channel+' · '+e.environment));row.append(el('span','event-mark'),copy,el('time','event-time',relative(e.at)));events.append(row)}if(selectedDevice){const replacement=data.devices.find(device=>device.control_id===selectedDevice.control_id);if(replacement){selectedDevice=replacement;renderDevice(replacement)}else closeDevice()}}
    function detail(label,value){const card=el('div','detail');card.append(el('span','',label),el('strong','',value));return card}
    function renderDevice(d){$('#drawerTitle').textContent=d.id;$('#drawerSubtitle').textContent=(d.online?'Cloud Online':'Waiting for heartbeat')+' · '+d.environment;$('#detailGrid').replaceChildren(detail('Agent Version',d.agent_version||'—'),detail('Last Heartbeat',d.heartbeat_age_seconds===null?'Never reported':d.heartbeat_age_seconds+' seconds ago'),detail('Cellular Registration',stateLabel(d.cellular_state)),detail('Signal',d.signal_dbm===null?'—':d.signal_dbm+' dBm'),detail('AT Channel',d.at_ok?'OK':'Error'),detail('USB ECM',d.ecm_carrier?'Carrier OK':'Carrier Disconnect'),detail('Registration Time',d.registered_at?new Date(d.registered_at).toLocaleString('en-US'):'—'),detail('APNs Environment',d.environment));const channels=$('#channelGrid');channels.replaceChildren();for(const [key,label] of [['iphone','iPhone CallKit'],['alert','Notifications  APNs'],['watch','Apple Watch'],['live_activity','Live Activity']]){const channel=el('div','channel '+(d.push[key]?'on':''));channel.append(el('span','',label),el('span','',d.push[key]?'Ready':'Not Configured'),el('i'));channels.append(channel)}$('#sendVirtualCall').disabled=!d.push.iphone;$('#formStatus').textContent=d.push.iphone?'Content will not be written  Relay Logs':'This device is not configured  VoIP Push, Unable to simulate incoming calls'}
    function openDevice(d,source){selectedDevice=d;lastFocus=source||document.activeElement;renderDevice(d);$('#deleteDevice').hidden=false;$('#scrim').hidden=false;$('#drawer').hidden=false;document.body.style.overflow='hidden';requestAnimationFrame(()=>$('#closeDrawer').focus())}
    function closeDevice(){selectedDevice=undefined;$('#deleteDevice').hidden=true;$('#scrim').hidden=true;$('#drawer').hidden=true;document.body.style.overflow='';if(lastFocus&&document.contains(lastFocus))lastFocus.focus()}
    function showToast(message){clearTimeout(toastTimer);$('#toast').textContent=message;$('#toast').hidden=false;toastTimer=setTimeout(()=>{$('#toast').hidden=true},3200)}
    async function sendVirtualCall(event){event.preventDefault();if(!selectedDevice)return;const title=$('#callTitle').value.trim(),content=$('#callContent').value.trim();if(!title||!content){$('#formStatus').textContent='Please fill in the title and broadcast content';return}const button=$('#sendVirtualCall');button.disabled=true;button.textContent='It is sending ...';$('#formStatus').textContent='It’s coming through  APNs Dropshipping';try{const response=await fetch('/dashboard/api/virtual-call',{method:'POST',headers:{authorization:'Bearer '+sessionStorage.getItem(tokenKey),'content-type':'application/json'},body:JSON.stringify({device_id:selectedDevice.control_id,title,content})});const type=response.headers.get('content-type')||'';const result=type.includes('application/json')?await response.json():{error:'Relay Temporarily unavailable (HTTP '+response.status+'), Please try again later'};if(!response.ok)throw new Error(result.error||'Failed to send');$('#formStatus').textContent='It was served  APNs, Waiting  iPhone Rattle';showToast('Virtual callers have been sent to '+selectedDevice.id)}catch(error){$('#formStatus').textContent=error.message}finally{button.disabled=!selectedDevice.push.iphone;button.textContent='Analog incoming calls'}}
    $('#connect').addEventListener('click',()=>{const value=$('#token').value.trim();if(!value){$('#error').textContent='Please enter  Dashboard Token. ';return}sessionStorage.setItem(tokenKey,value);$('#error').textContent='';load().catch(e=>{$('#error').textContent=e.message})});$('#token').addEventListener('keydown',e=>{if(e.key==='Enter')$('#connect').click()});$('#refresh').addEventListener('click',()=>load().catch(e=>{$('#updated').textContent=e.message}));$('#lock').addEventListener('click',()=>{closeDevice();sessionStorage.removeItem(tokenKey);clearTimeout(timer);$('#token').value='';$('#login').hidden=false});$('#deleteDevice').addEventListener('click',async()=>{if(!selectedDevice)return;const device=selectedDevice;if(!confirm('Remove the device '+device.id+' the  Relay Register with a heartbeat?This action is irrevocable.'))return;const button=$('#deleteDevice');button.disabled=true;button.textContent='It is being removed...';try{const response=await fetch('/dashboard/api/devices/'+encodeURIComponent(device.control_id),{method:'DELETE',headers:{authorization:'Bearer '+sessionStorage.getItem(tokenKey)}});const result=await response.json();if(!response.ok)throw new Error(result.error||'Removal failure');closeDevice();showToast('Deleted '+device.id);await load()}catch(error){showToast(error.message)}finally{button.disabled=false;button.textContent='Delete device records'}});$('#scrim').addEventListener('click',closeDevice);$('#closeDrawer').addEventListener('click',closeDevice);$('#virtualCallForm').addEventListener('submit',sendVirtualCall);document.addEventListener('keydown',event=>{if(event.key==='Escape'&&!$('#drawer').hidden)closeDevice()});load().catch(e=>{$('#error').textContent=e.message;$('#login').hidden=false});

    const translations=${JSON.stringify(dashboardPersian)};
    let presentationLanguage=localStorage.getItem('airsim-dashboard-language')==='fa'?'fa':'en';
    const originalText=new WeakMap();
    function translatePresentation(text) {
      if(presentationLanguage!=='fa')return text;
      const trimmed=text.trim();
      if(translations[trimmed])return text.replace(trimmed,translations[trimmed]);
      return text;
    }
    function applyPresentation() {
      observer.disconnect();
      document.documentElement.lang=presentationLanguage;
      document.documentElement.dir=presentationLanguage==='fa'?'rtl':'ltr';
      const walker=document.createTreeWalker(document.body,NodeFilter.SHOW_TEXT);
      let node;
      while(node=walker.nextNode()) {
        if(node.parentElement.closest('script,style,select,textarea'))continue;
        const previous=originalText.get(node);
        const source=previous&&node.nodeValue===previous.rendered?previous.source:node.nodeValue;
        const rendered=translatePresentation(source);
        originalText.set(node,{source,rendered});
        if(node.nodeValue!==rendered)node.nodeValue=rendered;
      }
      for(const element of document.querySelectorAll('[placeholder],[aria-label]')) {
        for(const attr of ['placeholder','aria-label']) {
          if(!element.hasAttribute(attr))continue;
          const key='data-original-'+attr;
          if(!element.hasAttribute(key))element.setAttribute(key,element.getAttribute(attr));
          element.setAttribute(attr,translatePresentation(element.getAttribute(key)));
        }
      }
      observer.observe(document.body,{subtree:true,childList:true,characterData:true});
    }
    const observer=new MutationObserver(applyPresentation);
    const languageSelect=document.querySelector('#presentation-language');
    languageSelect.value=presentationLanguage;
    languageSelect.addEventListener('change',()=>{presentationLanguage=languageSelect.value;localStorage.setItem('airsim-dashboard-language',presentationLanguage);applyPresentation()});
    applyPresentation();
  </script>
</body>
</html>`;
}
