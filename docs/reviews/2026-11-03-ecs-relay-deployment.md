# ECS Second set Relay The deployment record (2026-11-03）

## Current Conclusion

**Independent Relay It is already `https://118.178.109.247` On line; public network HTTPS/WSS Synthesis link and certificate renewal walkthrough can start user real machine switching acceptance.** Original Cloudflare The service is undeployed, unmodified, and its device database is not copied or deleted.

- ECS: `i-bp1gixcvkyfkg57m95w1`, `cn-hangzhou`.
- System:Alibaba Cloud Linux 3 / x86_64, About 2 GiB Memory,40 GiB The System Dish.
- Entrance to the public network:`https://118.178.109.247`, Users choose to use directly IP; Original Plan Domain `airsim-ecs.remotepilot.site` It is not configured.
- Old service:`airsim-push.remotepilot.site`, Keep it as it is.
- Source code base line:VoBLE `1f35376`; Seven `push-relay-worker/src/*.mjs` One by one. SHA-256, Fully consistent with the existing business code of this machine.
- Added acclimatization layer:`push-relay-worker/self-hosted/`; Source code and document not yet submitted/Push.
- Run the directory:`/opt/airsim-relay/current -> releases/20261103-2`.
- Business Run Package SHA-256（No follow-up independent IP Entry Configuration):`9ed7a0d41c3dbcf768b30e849e6e191ceed942e8f5580bd59b42ac729427462e`.
- Fixed runtime:workerd `1.20261103.1`theNode `v22.23.4`; Check out the official package summary before installation.

## Achieved

Reuse existing Worker The registration ofAPNsIn a heartbeat,DashboardCommand route/Go heavy, call status,WebSocket PCMBy text messageLive Activity Business code with feedback. Run the adaptable layer to provide native persistence KVNative Durable Objects/SQLitetheAPNs HTTP/2 export, maintain endpoints and systemd Serves.API/None of the media links call the original Cloudflare Relay.Notion and Apple External dependencies for feedback and system push.

The following services and timers are all enabled and actually in active: 

- `airsim-relay.service`: Listen only `127.0.0.1:8787` With the maintenance port `127.0.0.1:8789`.
- `airsim-apns.service`: Listen only `127.0.0.1:8790`.
- `airsim-relay-prune.timer`: UTC 04:17 Execute the existing 30 Days device cleanup strategy.
- `airsim-relay-https.service`: Nginx Separate entrance;TCP 443 Provided HTTPS/WSS, TCP 80 Offered only ACME Validation, Other Paths 404.
- `airsim-relay-cert-renew.timer`: Each 6 Hour Check Short Term IP Certificate Renewal (Plus 0–15 minute random delay), smooth heavy load after success Nginx.

to the security group `sg-bp1gixcvkyfkg57plf5g` Increases TCP 80/443 Public inbound rules, system firewalls have been released; other rules remain as they are. Maintenance and APNs Internal ports are not open to public networks.Nginx Default access logs are closed, and all temporary file paths are limited to separate writable directories.

The certificate is given by Let’s Encrypt YE2 Issued,SAN For `IP Address:118.178.109.247`, Current Expiry Time **2026-11-10 08:15:04 Time in Beijing**The certificate is located `/etc/airsim-relay/letsencrypt/live/airsim-relay-ip/`; Certbot 5.9.0 Installed in Independence Python 3.11 The environment.staging Issued with `renew --dry-run --run-deploy-hooks` All successful, normal external network request not bypassed TLS Verify.

Use of Service `airsim-relay` Non-Login User. Configure and Runtime Generated Secret Files for 0600, The data directory is 0700The existing SSH And the pagoda panels are reserved.

APNs `.p8` Matched from native Key ID private key through the OpenSSL Parse check.Independent Dashboard token Generated, saved in ECS the `/etc/airsim-relay/config.json` and native `~/Library/Application Support/iTamas/relay-ecs/config.json`, No print, submit or put in source packages.

## Verifying the evidence

1. Existing Worker 77 The automated test was passed.
2. New 5 Automated testing (together with the original test) 82 Item):IP The entrance to HTTP/TLS Configuration vs. Illegal Address Denial; Real workerd Authorization of the process/Sign up/Heartbeat/Order to go heavy/Target routing/Both ways PCM/Restart persistence/Maintenance of isolation;KV TTL with the pagination;HTTP/2 Conversions, error transmissives and target limits; launched via version symlink APNs Serves.
3. ECS On-site execution `self-hosted/smoke.mjs`: HTTP Health andDashboard Unauthorized denial, synthetic device registration, heartbeat, error key denial, dialing intent to de-heavy and bidirectional binary PCM All through.Unconnected real Agent, No calls, real text messages or real device push was made; synthetic registration was cleared for this round.
4. ECS To Apple production With sandbox the TLS Certificate check and ALPN `h2` Success; not certified GET `/` Return as expected HTTP 405.
5. Through the run APNs bridge use of intentionally invalid provider token The request,Apple Back `403 InvalidProviderToken`, Prove that the conversion and error return paths are actually available.**This is not an acceptance of production push credential validity or real machine callers.**
6. Mac Outnet via Formal HTTPS IP entrance complete synthetic registration, authentication, heartbeat, command de-heavy,WSS Bidirectional Binary PCM, test equipment is subsequently cleaned;Dashboard Back 200, Not certified to manage API Back 401Real equipment and phones are not involved.
7. `git diff --check` By;new runtime production dependency `npm audit --omit=dev` No known vulnerabilities.

Site discovery and resolution: Some business source file permissions are 0600, Service account cannot be read at first install, install script now normalizes the pure code directory;APNs Entrance via `current` Symbolic link failed when path comparison failed, now compare realpath And join the regression test.HTTPS The entrance is also repaired under strict file system protection Nginx Default temporary directory is not writable. All three internal ports listen only to loops.

## To be completed and real machine acceptance

1. **Notion Feedback**: Not found after looking for native related configuration and deployment temp files `NOTION_TOKEN` With `NOTION_DATABASE_ID`, Both are currently empty; feedback is clearly returned 503Need to recover existing integration Credentials and database configurations can be called full-featured.
2. **User real machine acceptance**: Have not switched any yet iPhone, Samsung or U30Air; Need to verify new Relay Sign up/Heartbeat, lock screen PushKit/CallKit, two-way audio, text message,Live ActivityManual feedback, network switching, and cut back CloudflareSynthesis PCM The test does not mean that the actual call quality has been accepted.
3. **Availability/Backup**: Currently single instance, not available Cloudflare The Global Platform HA; workerd localDisk Upstream experimental interface, backup and recovery walkthrough is required before runtime upgrade./Disk alert or certificate renewal failure notice.

The next executor first verify the above status, do not `healthz=200` or synthetic links are interpreted as real machine acceptance. Configure all relevant ends to the same Relay After the real test, you can not mix two separate state libraries. See the detailed installation and switching methods [self-hosted README](../../push-relay-worker/self-hosted/README.md).
