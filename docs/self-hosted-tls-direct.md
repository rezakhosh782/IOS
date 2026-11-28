# Experimental: NAS / Soft Routing Self-built Domain Name TLS Direct Connection

> This feature is experimental, including the first pairing of public domains and TLS direct connection. Automated testing has been passed, real public pairing and bidirectional audio are still pending.

iPhone can make the first encrypted pairing with HTTPS domains, or add a built-in domain name entry for Android that has been paired on a private network. This entry requires user-provision; this is still another transfer path to existing VoWLAN control and PCM protocols.

## Network structure

```text
iPhone(Wi-Fi / Cellular)
    │ DDNS Domain Name, System Validation
    ├── HTTPS Pair port ─┐(Temporarily open)
    ├── HTTPS Control port ─┤
    └── TLS Audio port ──┤
                       ▼
              Soft Route Port Mapping / IPv6 Letting go
                       ▼
              NAS On the  TLS TCP Gateway
                ├── TCP → Android this random pairing port (temporary)
                ├── TCP → Android LAN control port
                └── TCP → Android LAN  PCM Ports
```

The NAS terminates TLS and connects Android with its own private source address within the trusted LAN. Android continues to perform existing source address checks, HMAC, timestamp, nonce, route whitelist, and PCM single session limit. Do not turn on transparent source address retention or PROXY protocol: Original Android does not resolve PROXY headers, public sources will be rejected by the source policy. `8575/8576` the Shell PCM `7580`. First public pairings are forwarded to the pairing window only via a temporary, valid certificate-protected HTTPS entry. Close this entry after pairing.

Users must have access to public  IPv4(Daily Mapping Two  TCP port, the first pairing temporarily increases one), or  NAS Accessible  IPv6(Let go accordingly  TCP port).DDNS the  A/AAAA Should point to actual reach addresses; if both are published, both should be configured correctly.CGNAT Down only configuration  DDNS Can’t get public inbound capability. None available  IPv6 Clients cannot connect only  AAAA The entrance.

## Example of gateway: stunnel

Pin Android to DHCP reserved address, e.g. `192.168.1.50`.NAS by way of ACME/DNS authentication etc. `phone.example.com` Apply for and automatically renew your Trusted Certificate. **Stunnel Server Configuration Segment**The address, port and certificate paths in the example need to be replaced:

```ini
foreground = yes
client = no
sslVersionMin = TLSv1.2
cert = /certs/phone.example.com/fullchain.pem
key = /certs/phone.example.com/privkey.pem

; Enabled only during the first pairing;45945 Must replace port with Android current window display
[airsim-pairing]
accept = 0.0.0.0:9443
connect = 192.168.1.50:45945
TIMEOUTidle = 15

[airsim-control]
accept = 0.0.0.0:8443
connect = 192.168.1.50:7592
TIMEOUTidle = 120

[airsim-pcm]
accept = 0.0.0.0:17593
connect = 192.168.1.50:7593
TIMEOUTidle = 120
```

All three services use TCP TLS forwarding. Temporary matchmaking service transmissive `/pair/v1/info` and `/pair/v1/claim`Keep the original six-digit code, encrypted registration, window validity and failure limit. Control HTTP methods, path, body and `X-iTamas-VoWLAN-*` Head as it is on Android; audio connection `AIRSIMVWL1` Authentication handshakes and subsequent PCM bytes are forwarded as is. No need to save or configure iTamas pairing keys on the NAS. NAS is a trusted TLS termination point that contacts decrypted controls and audio streams.

The example uses IPv4 listening; IPv6 deployments should configure the IPv6 listening address as per the NAS stunnel version and verify the corresponding firewall rules. Reload the stunnel as per the NAS service management mode after certificate renewal. The equivalent two-way TCP TLS forwarding can be provided using nginx stream / HAProxy, etc.; only common HTTP web reverse proxy cannot host PCM audio.

Android is currently using control `7592`, PCM `7593`;Other ports will be selected when port conflicts, so you have to check the actual gateway port of Android. You can check in VoWLAN discovery event on iOS Verbose `control_port` With `pcm_port`. These are not one-time pairing ports. If the port changes after Android reboot, update the NAS backend port. Router can put public network `443` Map to NAS `8443`, the public `17593` Map to NAS `17593`It is filled with public network ports.

If the control and PCM are placed on different ports, you must ensure that both routes are forwarded to the same Android. iOS saves the control entry and device identity; audio ports only do format checks, and actual TLS/PCM authentication is performed when the call is established. Do not assume that the control validation is accepted as a two-way sound.

## Tutorials for use within the app

Click ”Use Tutorial” to open the native help panel. The panel supports half-screen/full-screen reading, which explains how to pair and paired devices for the first time, including port correspondence, replicable stunnel examples and FAQs. Click ”Back to Configuration” at the bottom; viewing tutorials or switching tutorial scenarios will not rewrite the match parameters.

## First time on public domains

1. Configure control and audio entry as above, and check public DNS, port release, and valid certificates. TLS gateways must be able to access Android from trusted private networks; this feature does not automatically establish NAT penetration.
2. Android iTamas Click ”Start One-Time Pairing”. Change the backend port of the gateway temporary pairing service to the random port displayed by Android, reload the gateway. New window port may change and need to be updated synchronously; do not write captcha into configuration.
3. iPhone Open Settings → Android Connection → Pair Android Phone → Public Domain Name. Fill in `phone.example.com`The HTTPS connection port `9443`The HTTPS control port `8443`The TLS audio port `17593` And Android this six-digit code. If the router will public `443` Map to NAS `8443`The control port should be filled `443`. 
4. Domain name without `https://`,path, username or port; the internationalized domain name is converted to ASCII / Punycode first. The three fields fill in the gateway external port, not the Android private port.
5. Click ”Connect and Encrypt Pair”. iOS completes HTTPS certificate verification and existing encryption registration before verifying Android’s device identity and internal port signature; external port mapping does not bypass signature. Then verify HTTPS with the device’s independent key `/v1/health` The nonce binds signature, which saves the domain route by post.
6. If it says “Encryption pairing successfully, but public network control entry has not passed device authentication”, the pairing key is retained and the domain route is not saved. After correcting gateway control forwarding, select the device to re-authenticate. Do not use this prompt as callable.
7. Select the device and use VoWLAN, Auto or VoWLAN+VoBLE mode. After testing SMS and two-way voice, close the gateway’s temporary pairing entry. Control verification does not mean that the audio port has been accepted.

Local credentials are only written when ”This pairing is not written to the cloud” is turned on; Local mode continues to prohibit Relay. Public domain names are just user-configured direct TLS channels, and do not automatically open cloud mode or background push.

## Paired devices to add or modify domain names

1. Devices that have completed VoWLAN pairing via private or public access can be selected in Settings → Android Connection → Self-built Domain Direct (Experimental). Only Bluetooth pairing and no VoWLAN key for this device need to complete VoWLAN pairing.
2. Turn on the Enable switch, fill in the Domain Name, HTTPS Control Port and TLS Audio Port, click Verify and Save. Only certificates, destination `agent_id` Binding identity signatures with nonce are saved successfully; failure retains original configuration.
3. Local area network priority, try the remote access saved by the same device when not available. VoWLAN will not be enabled in pure cloud or pure Bluetooth mode.
4. Turn off Wi-Fi to verify SMS and two-way calls on cellular networks. When NAT backflow is not supported on LANs, you can verify public access via cellular networks.

Switching off and saving deletes the device’s remote route, preserving the LAN route and pairing key; deleting the device clears both categories of routes together. Changing the remote configuration of a device does not change the default selected device.

## Compatibility and Behavioral Boundaries

- Legacy manual routing and pairing history is still interpreted as private TCP when TLS fields are missing. Private IP pairing still does not accept public IPs, domains or URLs; Public Domains portals only accept DNS domain names with trusted TLS; public addresses are not whitelisted.
HTTPS vs PCM TLS uses Network.framework default certificate chain and domain validation, does not provide a switch to ignore certificate errors or downgrade to public network plaintext after TLS errors.
- Remote entry uses the device’s independent Keychain credentials, does not borrow other devices or global old keys. Self-built configuration is not written to Android or Relay, and does not upload domain names, certificates or pairing keys.
- Each failed probe is attempted at most once for each candidate address, and only select addresses within the same device. Established calls maintain original control and media path, no configuration changes are allowed in the call; network disconnects silently hand calls to another portal or device.
- Re-use has found and authentication recovery mechanism when Wi-Fi is restored. Address saved is not equal to online, re-connecting still checks identity; DNS / DDNS updates take effect through the system resolution of new connection, no fixed public IP cache.
- Watch Media Parameters Added Optional `pcm_tls`. The new Watch client uses TLS to connect the domain name; the old unmarked private network parameter continues to work as it is. The old Watch client rejects the domain name parameter and needs to be updated with iPhone, not connecting it as a plaintext domain name.
- This feature does not add APNs/PushKit push, does not bypass iOS pending restrictions. Background call wake-up and SMS notifications are still working according to existing cloud/Bluetooth mechanism; can not be considered as lock screen to continuously listen to incoming calls.

## Validation

2026-11-01: The current VoBLE work tree has completed the iPhone/Watch build in iOS 26.5 emulator, 195 targeted XCTest have passed; 13 of them cover domain routing and public network first pairing, the rest cover original pairing, Tailscale recovery, pure local and Relay exit, etc.`git diff --check` Pass. These results do not represent public gateways or on-device audio acceptance.

Automated regression overwrites old route decoding, TLS address and port boundaries, LAN/remote record coexistence and deletion, limited fallback with devices, control authentication, TLS failure to save, device binding when modified, call protection, late validation cancellation, and TLS media parameters for iPhone/Watch.

Build with XCTest Press `iOS/README.md` Execute. Validation with actual NAS, Soft Routing, Android, iPhone and Watch is also required prior to release: First private network pairing and first HTTPS domain pairing; Public IPv4/IPv6; Certificate expiration/mismatch; Two-way audio and SMS; Back to LAN; DDNS address update; Android restart port change; Gateway disconnection; Network cut in call; Restart after shutdown configuration and removal of device; Background and lock screen behavior. Simulator and protocol testing cannot replace these live results.

TLS Client Retention System Trust Assessment, see [Apple Network.framework TLS Configuration Instructions](https://developer.apple.com/documentation/network/creating-an-identity-for-local-network-tls). 

This implementation is based on [PR #11](https://github.com/kai-wu-cortex/iTamas/pull/11) A TLS direct connection solution that adapts to current VoBLE branch cancellation, concurrent detection and pure local mechanisms, and increases HTTPS first pairing. Real NAS/public call acceptance has not yet been deployed, installed or completed.
