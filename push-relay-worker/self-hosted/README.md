# iTamas ECS Independent Relay

This is existing Cloudflare Relay The second form of deployment.`../src/` Original business code remains unchanged; separate entrances are provided Workers KV required interface, disk persistence,APNs HTTP/2 outlet and daily cleanup. it will not put API Or audio forwarding back Cloudflare.

## Competencies and Boundaries

| Capability | ECS Achieve |
| --- | --- |
| `/v1`the`/v2` Registration, Authorization, Heartbeat, Command and Call Status | Direct multiplex original Worker |
| DashboardSMS, call and Live Activity Push | Reuse original Worker; APNs By the native HTTP/2 Adapter Direct Apple |
| WebSocket PCM Two-way audio, call ownership, routing and command deduplication | Original Durable Object Classes run in native workerd |
| Equipment registration,KV Mirror, Command, Status | This machine SQLite; With Cloudflare The data is completely separate |
| Manual Notion Feedback | Multiplexed original implementation, need to configure original Notion integration and the database |
| Timed cleanup | systemd timer, UTC 04:17, Call maintenance entrances that are only natively accessible |
| WebRTC / TURN | This one is not added, keep the original WebSocket PCM |

Use native `workerd`, No. `wrangler dev` Or Miniflare Development server. Fixed version is `1.20261103.1`, Node For `22.23.4`.workerd the `localDisk` The storage format is still experimental upstream, so backup and restore validation must be done before the upgrade runtime. Cloudflare Global scheduling, redundancy and automatic failover; can't hang multiple processes to the same SQLite Table of Contents.

## Installation and Configuration

1. Get it with the official release source Linux x64 Node and workerd, Check out the release summary.
2. will warehouse the `push-relay-worker/src`the`push-relay-worker/self-hosted`The root directory LICENSE/NOTICE/THIRD_PARTY_NOTICES.md Packed as `source.tar.gz`, No node_modules And secrets.
3. In the root Exclusive staging Directory Placement `source.tar.gz`the`node.tar.xz`the`workerd.tgz`the`config.json` and these documents of `SHA256SUMS`.
4. According to the `config.example.json` Create the configuration:`APNS_P8` It's complete. PEM, It must be with Key ID and Team ID Match.`DASHBOARD_TOKEN` Use independent random values; may not be reused Cloudflare API token.`NOTION_TOKEN` With `NOTION_DATABASE_ID` Feedback return when missing 503, Will not pretend to have been submitted.
5. Review and implement `bash install-ecs.sh /root/PRIVATE_STAGE_DIRECTORY`.First time installation script refuses to overwrite existing installation;SSH Or a security group.

Server Directory:

- `/opt/airsim-relay/current`: Symbolic links for the current code version.
- `/etc/airsim-relay/config.json`: Service account readable 0600 Configuration; contains secrets, prohibits uploading Git.
- `/var/lib/airsim-relay`: Persistent data,0700.
- `/run/airsim-relay/config.capnp`: configuration generated at startup with secrets,0600, The restart will regenerate.
- `127.0.0.1:8787`: Relay; `127.0.0.1:8789`: Maintenance;`127.0.0.1:8790`: APNs Adapter. None of the latter three can be exposed directly to the public network.

## Public IP HTTPS/WSS Entrance

Current instance is enabled **`https://118.178.109.247`**, No need to configure domain names. Trusted installed Let’s Encrypt IP certificate; the client should use HTTPS, No need to close certificate verification. `airsim-ecs.remotepilot.site` Not enabled.

Entrance by separate `airsim-relay-https.service` Manage, use Nginx 1.24.0（System vendor maintenance version).`configure-ip.mjs IPv4 OUTPUT [--tls]` Generate configuration: Mr. Cheng HTTP Verify the entrance, plus after issuing the certificate `--tls` Generate a formal entry.TCP 80 Response only ACME Validate path, other path back 404; TCP 443 Provided APItheDashboard and WSS.Security group and system firewall only add to this service 80/443, Internal three ports still bound back to ring. Default access log is off to avoid media URL Credentials fall out.

IP Needed for Entry Installation NginxthePython 3.11, And `/opt/airsim-relay/certbot` In the Certbot 5.9.0 independent environment; will `configure-ip.mjs`the`reload-https.sh` Put in `/opt/airsim-relay/ip-entry/`, The latter is set to execute. `/var/lib/airsim-acme-webroot` and Nginx Writeable `/var/cache/airsim-relay-https`, Installation Correspondence systemd Module. Certificate issuance orders are as follows (do not issue them repeatedly):

```sh
/opt/airsim-relay/certbot/bin/certbot certonly \
  --non-interactive --agree-tos --register-unsafely-without-email \
  --preferred-profile shortlived --webroot \
  --webroot-path /var/lib/airsim-acme-webroot \
  --ip-address 118.178.109.247 --cert-name airsim-relay-ip \
  --config-dir /etc/airsim-relay/letsencrypt \
  --work-dir /var/lib/airsim-acme-state \
  --logs-dir /var/log/airsim-acme \
  --deploy-hook /opt/airsim-relay/ip-entry/reload-https.sh
```

Generate the band after first issuance TLS the `/etc/airsim-relay/nginx.conf`, Verify the configuration and overload the inlet; enable `airsim-relay-cert-renew.timer`The timer is 6 Hourly check renewals with another maximum 15 Minute random delay. short term IP Certificate must remain auto-renewal; renewal successfully passes hook Verify Nginx Configure and smooth overload. Current deployment passed staging Registration and renewal of production certificate. IP changes that need for new IP Issue a certificate and update the client address.

```sh
systemctl status airsim-relay-https airsim-relay-cert-renew.timer
/opt/airsim-relay/certbot/bin/certbot renew \
  --cert-name airsim-relay-ip \
  --config-dir /etc/airsim-relay/letsencrypt \
  --work-dir /var/lib/airsim-acme-state \
  --logs-dir /var/log/airsim-acme --dry-run --run-deploy-hooks
```

`nginx.example.conf` Domain deployment templates are also available.IP Technology deployment does not constitute a judgment of suitability for filing at the location of the service.

## Switch to use

The second Relay The address is **`https://118.178.109.247`**; Original address `https://airsim-push.remotepilot.site` Retain. The public network synthesis link has been passed and the real device must be accepted.

In the iPhone The set up“Cloud Relay”Fill in New URL, Click“Save Relay Address Address”. This setting requires cloud running policy allow; pure local mode does not register cloud. Let iPhone With Android/Gateways establish available local connections for existing synchronous registration processes Relay Configure sync to give Agentand then confirm Agent Also used is new URL, Run the cloud self-test and check for new Dashboard Appear corresponding devices and fresh heartbeats.

Two Relay Registration, command and call status are isolated and cannot be used at one end CloudflareUse on the other end ECS, No need to copy the old one. Relay Full device database. All relevant end syncs back to original at idle URL, Run a self test;ECS Downtime does not automatically complete this fallback for the user.

## O&M and Acceptance

```sh
systemctl status airsim-relay airsim-apns airsim-relay-prune.timer
curl --fail http://127.0.0.1:8787/healthz
journalctl -u airsim-relay -u airsim-apns --since '10 minutes ago'
```

`/healthz` To illustrate only HTTP Service runs and does not represent APNstheNotion, The device heartbeat or call has been accepted. Do not include secret configuration or media URL Paste into the log/The ticket.

Backup must include configuration, code/Runtime version and full `/var/lib/airsim-relay`. The easiest and most reliable backup is to stop the maintenance window. RelayCopy the entire data directory (including SQLite/WAL File), restart; interrupts ongoing voice and command connections, and should be approved by the operator before execution. Do not copy only in the run `.sqlite` And leave out WAL.Restore to isolated port to authenticate registration, command re-order and switch. No independent backup storage, capacity alert or certificate renewal failure notification is configured.

Local Verification:

```sh
cd push-relay-worker
npm test
cd self-hosted
npm ci
npm test
```

New Test with Real workerd Process and Synthesis Device Verification: Registration/authentication, heartbeat, command to go weight and route,HTTPS→WSS Address generation, binary bidirectional PCMtheAPNs The exit route,HTTP/2 transmission and error transmission, restart persistence,TTL Isolated from pagination, maintenance entry. No calls or pushes to real devices.

Current APNs The key is configured,Notion integration Credentials and databases ID It has not been restored, manual feedback returns 503.Still need real machine acceptance: front background/Lock screen CallKitThe Samsung and U30Air Call and call with two-way audio, SMS and horn,Live ActivityManual feedback andVPN/Network Switch, Cut Back Cloudflare.Automation results do not equal these real machine projects passed.

Reference:[workerd Self Managed Runtime](https://github.com/cloudflare/workerd)the[workerd Configuration and localDisk Instructions](https://github.com/cloudflare/workerd/blob/main/src/workerd/server/workerd.capnp)the[Application of Alibaba Cloud](https://help.aliyun.com/zh/icp-filing/what-scenarios-need-to-be-filed-in-aliyun).
