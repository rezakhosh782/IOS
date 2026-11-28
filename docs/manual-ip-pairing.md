# Manual IP+ port pairing (candidate build 83)

2026-10-29 Unreleased Recovery Fix: Keep other VPN private address as unverified candidate after network switch, no longer just Tailscale 100.64/10; single revalidation under cellular, LAN/VPN fallback bounded round. Signature ID checks are still required, save addresses cannot be equated with online, cannot resolve VPNs themselves or port changes. Log evidence, limitations and review see [Tunnel feedback review](handoff/2026-10-29-tunnel-recovery-review.md). The following build 83 illustrates the historical implementation.

For scenarios where AutoDiscover has been parked in Discovery, but both IPs are inter-accessible. Manual addresses are only a discovery alternative to existing VoWLAN direct connections. No fourth call mode is added, no iTamas cloud is required, and no Bluetooth mode or automatic selection order is required. Android APK and iOS App need to be updated; build 81 does not support this entry.

Domain name pairing and matching device add domain name is experimental function, see [NAS/Soft Routing Self Domain Name TLS Direct Connection](self-hosted-tls-direct.md). It uses a separate ”public domain name” entry and trusted HTTPS, without easing the address restrictions of ”private IP” on this page.

## Use

1. Android confirms that the iTamas default phone role and Shizuku PCM bridge are ready, then opens the One Time Pairing window.
2. iPhone “Settings → Android Connection → Pair Android Phone” Switch “Private IP”.
3. Enter IPv4 for Android LAN, or IPv4 for Android in Tailscale App; fill in the random pairing port and six-digit code displayed on the Android iTamas Matching Page. The port may change for two minutes per opening window.
4. Local mode pairing does not read or write Relay/Push parameters when turned off; it still requires cloud configuration ready when turned off. It only controls this pairing and does not change global mode.
5. Click ”Connect and Encrypt Pair”. App automatically gets actual control with PCM port, saves direct address after authentication; dial and SMS continue to reuse existing VoWLAN controls, media links.

**Do not fill in wireless ADB ports, 7592/7593 call ports, or Linux 8575/8576.** The first version only supports IPv4 and does not support hostnames, MagicDNS, IPv6, URLs or paths.

When using Tailscale, both ends need to be connected to a tailnet that allows mutual access, and access rules allow pairing and actual control/PCM ports. Android may not enumerate the virtual IP of userspace Tailscale, so the pairing page prompts to copy native IPv4 from the Tailscale App. You can’t just see `100.x` Verify that the network is connected. Tailscale uses the [`100.64.0.0/10`](https://tailscale.com/docs/concepts/tailscale-ip-addresses)Not all of them. `100.x` Address. iTamas does not embed Tailscale and does not change its login, VPN, exit node or ACL; Tailscale itself may still use its forwarding node.

## Reconnect and clean up

This feature only accepts iPhone→Android path; when Apple Watch itself does not route to the VPN address, it does not guarantee that Watch directly establishes PCM, and cannot pair the phone successfully as Watch Voice is available.

This session only saves device ID, address and control/PCM port certified by this session. The HMAC health check is still performed each time, reading the current device identity and SIM information; saving addresses cannot directly mark dial status as online.

If the port changes due to conflict after gateway restart, LAN Bonjour can discover a new port. Pure VPN and no broadcast requires re-opening Android Pair window and pairing with a new port.

## Protocol and Security

- Unreleased Regression Fix: Autodiscovered Encrypted Pair Connections Can Be Used Wi-Fi／on the hotspot interface IPv6 link local address; only if Socket Both ends are link local IPv6, And Android confirms the inbound interface as `wlan*`／`swlan*`／`ap*` When allowed. Added manual IPv4 Source Checker had rejected this old path. `403 private_network_required`.Manual address input with subsequent control/PCM The gateway is still IPv4, not expanded to IPv6 The public network,ULA, cellular or VPN Interfaces.iOS will 403 Display as network source rejected, no longer prompt verification code. Six-digit encryption, time limit and replay protection are unchanged. Samsung logs confirm network source rejection, but history logs do not record address type,IPv6 Reason for successful pairing with both ends still has to cover the real machine confirmation after installation.
- Increments `GET /pair/v1/info` Only open in the original two minute window, return `product=airsim-pair`the`version=1`the`session_id`the`server_public_key` And milliseconds `expires_at`, Equivalent Raw Bonjour TXT Public session material; no six-digit code, device key, or cloud parameters are returned.Standalone Return to `capabilities: {"e2e_sms": 1}`（Corresponding TXT `e2e=1`, See you issue #24 With `docs/samsung-hotspot-pairing-protocol.md`）, AVF Pattern does not return.
- Multiplex `POST /pair/v1/claim` the X25519theHKDF-SHA256theAES-GCM Encryption. manual client band `want_direct_route=true`; New Android back to the same inbound interface `control_port`the`pcm_port` and `route_proof`, No default port. Older autodiscover clients can continue to ignore new fields.
- Port proof use in this registration package VoWLAN secret Do HMAC-SHA256, base64url No padding; the canonical string is `AIRSIM-DIRECT1\nsession_id\nclient_public_key\nagent_id\ncontrol_port\npcm_port`.iOS Only accept the route after verification.
- Direct connection gateway only binds allowed Wi-Fi／Hot spot, specified VPN IPv4 and loopback address, without public wildcard listening.Tailscale userspace Inbound TCP will be returned to the ring ([Upstream Realization](https://github.com/tailscale/tailscale/blob/main/wgengine/netstack/netstack.go)）; Return ring entrance still required HMACThe time stamp,nonce and PCM Certification, cannot replace certification with a loopback source.
- All interfaces share the replay cache and PCM Single Session Door Latch.Interior READY handshake has timeout, closing gateway will close hold's Socket, No permanent possession of the voice latch. Agent break chain only ends tied to the lease Telecom Calls; late dialing/answer results cannot leave one uncontrolled cellular phone call, nor operate the next or other incoming calls.
- Linux AVF 8575/8576 and Shell PCM 7580 Private internal network/reloop, not open to the public. IPArbitrary HTTP Address is not accepted.

## Verifying the Boundaries

Local candidate build 83 has passed iOS 122 regression tests, Android Standalone full test (including 47 PCM bridge checks) and real TCP PCM integration tests; Release archive, two APK signature checksum and full/sideload unsigned IPA structure checksum. Installation package is in `iOS/build/candidate83/`Not installed or published; IPA needs to be re-signed and cannot be installed directly.

Regression override address/port boundaries, public network rejection, cross-end HMAC vectors, full encrypted claim and tamper port rejection, save/delete/binding, invalid manual address merge with new Bonjour, real TCP timeouts and cancellations, as well as JVM real TCP PCM card handshake cleaning, in-process voice latch recovery, and call ID disconnection. These are not equivalent to iPhone+Android+Tailscale on-device validation; actual pairing, cold boot reconnection, bidirectional audio, SMS, VPN disconnection, LAN switching, and other calls are unaffected.
