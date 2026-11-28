# iTamas AVF Linux Agent Installation with Lossless Derailment

Unpublished source code is adapted [Relay v2 Device Orientation Protocol](relay-agent-routing.md),not a new Debian Release. The old configuration without AndroidAgentID needs to be fully paired and does not generate an identity from the number. Update Relay first and then upgrade Agent; no installerd or network is touched in this round.

Candidate for Build 85[Same Network VoWLAN Recovery](vowlan-network-return.md)Modify Android apps and iOS clients without requiring upgrading the Linux Agent or deploying Relay for this guide. Maintain existing authentication, fixed mode and call links, and cannot be built to pass alternative lock screen/home acceptance. Candidates have not yet been released.

Candidate build 84 SMS deletion and audio Watchdog does not require upgrading the Linux Agent of this guide; the old AVF cloud cannot confirm APK media attribution is not speculated to do automatic repair when calling, see[Diagnosis notes](sms-deletion-audio-watchdog.md)The candidate is not yet released.

This guide is for Samsung phones that support Android AVF Linux Terminal. iTamas Android App, AVF in `airsim-agent`Independent `airsim-installerd` It’s three different components; the app can open Terminal, not the agent is installed.`8575` Agent health endpoint can reach, nor equal to `8576` Installation service and control tokens are ready.

The current application release is [`v0.9.8.10`](https://github.com/kai-wu-cortex/iTamas/releases/tag/v0.9.8.10)The AVF Agent installed in this guide is a standalone version [`v0.4.7`](https://github.com/kai-wu-cortex/iTamas/releases/tag/v0.4.7)the Debian package `0.4.7-1`The two versions are different and should not be replaced.

Android 10–13 Recommended Install Standalone Repair `0.9.7.1 (81)`The Linux installation process for this guide is not required. The old AVF Bridge share fix below API 34 only prompts the user to open Terminal restore connection via a clickable notification; no ActivityOptions method is called or bypasses background startup restrictions that do not exist in the system.

If DJOneHub is already available in AVF, retain its services and `7575` Port. iTamas uses a standalone `8575` / `8576`Health response should include `"product":"airsim"`; `7575` Return success cannot be as iTamas installed. First install fixed to v0.4.7. Already `0.4.4-1` The device must first execute a one-time signature key migration to v0.4.5, then upgrade through the installer, and cannot skip the migration directly with the first installation command or the app’s old installer.

## Secure borders

- Don’t immediately close Linux Terminal in Developer Options, clear Terminal application data, or delete AVF images because of a Terminal error. These actions may remove the guest system, agent configuration, and pairing status.
- Do not delete `/var/lib/airsim-installerd/packages/current.deb`It is a rollback basis for subsequent updates.
- Control tokens only fill in the iTamas App private configuration, not in chats, screenshots, logs, or repositories. Check if sensitive information is included before checking the logs.
- The IP and version in this article are examples only. AVF segments change with device and startup; the current device address must be verified.

## 1. Confirm  Linux Terminal Available

Check the AVF status in Settings → AVF Linux First Installation in iTamas. If Terminal is started, click Open Linux Terminal and confirm that it appears `droid@localhost` A type of Debian prompt. Do not repeatedly start multiple VM runners;`cannot create runner / VM is not in stopped state` A startup status conflict belonging to Android Terminal occurs before the Agent is installed. Go back to an existing Terminal session or reopen an existing Terminal after closing the wrong interface; keep AVF data. System-level resets are considered only after confirming the impact of backup and data loss.

No ordinary third-party app can install system components instead of OEM without Terminal or system AVF. Supported system versions or vendor images are required.

## 2. First Signature Installation

Execute the following line in the Debian prompt;`pipefail` Let the download error pass as a non-zero exit code instead of empty input `sudo sh` Pretend to be successful:

```sh
bash -o pipefail -c 'curl -fsSL --connect-timeout 10 --max-time 90 --retry 2 --proto =https --proto-redir =https --tlsv1.2 https://github.com/kai-wu-cortex/iTamas/releases/download/v0.4.7/install-avf.sh | sudo sh'
```

Button of the App**Copy only command**,You cannot execute Linux commands directly from your Android host; paste them in the Debian Terminal prompt and press Enter. Install script prioritises Ed25519 signature, Debian package name, and `arm64` architecture, re-install and retain `current.deb`.Fixed script requirements `airsim-agent`, `airsim-installerd` and Agent health endpoints are ready; no failure can count as a success. `current.deb`It will restore existing services by priority; reload service files with reserved packages if necessary, do not delete rollback packages, and do not redownload or upgrade Agents.

If the command is not output for a long time, execute it separately first `curl -I --connect-timeout 10 --max-time 20 https://github.com/kai-wu-cortex/iTamas/releases/download/v0.4.7/install-avf.sh`, Check that AVF Debian itself can connect to GitHub. The Android host network does not represent a Linux guest network.`curl` Timeouts,`sudo` Missing, Debian prompt not appearing and existing installation refuse to rerun are four different types of failure, need to record terminal original and exit code, can not be called ”installation failed”.

The installation script belongs to the GitHub Release asset. Modify the repository in `install-avf.sh.in` Release is not automatically changed; a new signature package and release are required to allow other users to get the fix. If the current online version still says, ”First install completed; use iTamas Android App for subsequent updates”, indicating that the old installation script is used; press Section 4 to restore service,**Do not delete `current.deb` To get around it**. 

### Installed 0.4.4-1: One-Time Migration Issue Signature Key

v0.4.4 The issue private key is not retained; old `airsim-installerd` Unable to verify new signatures for v0.4.5. Cannot reuse old ones by repeatedly clicking ”Update to Latest” on App `.sig` Or skip check-in. Run it in the same AVF Linux Terminal where you already have an iTamas Agent:

```sh
curl -fsSL --connect-timeout 10 --max-time 90 --retry 2 --proto =https --proto-redir =https --tlsv1.2 -o /tmp/airsim-rotate-v0.4.5.sh https://github.com/kai-wu-cortex/iTamas/releases/download/v0.4.5/rotate-avf-key.sh
printf '%s  %s\n' '9ae6b8c69d5d9877638a50240282a67d06b73d807dba444c816c5efb9c5ec04d' /tmp/airsim-rotate-v0.4.5.sh | sha256sum -c - && sudo sh /tmp/airsim-rotate-v0.4.5.sh
```

This command only accepts installed `airsim-avf-agent 0.4.4-1`, Retain the guest whose SHA-256 is exactly the same as the published v0.4.4; it stops when other rollback packages are already available. Scripts download v0.4.5 package and signature from fixed GitHub Release to built-in new Ed25519 public key validation, then keep the old package, install, restart iTamas two services and check health; try to rollback with old package if failed. It does not clear AVF data, iTamas control token or DJOneHub. v0.4.5 public key DER SHA-256 is `4c39d5afdca2dddd8d22c0a5e02da18e7f07db789baac04bce4cfcd57491b3f4`; script SHA-256 See also [0.4.5 Release Notes](releases/0.4.5.md). Download script using GitHub HTTPS; old key is lost, can’t cross-sign the old key to the migration script, be sure to check the domain name with the above fingerprint.

After successful migration,`0.4.4-1` Save in `previous.deb` Rollback is available for installerd; the new version can be updated again with in-app signatures. If download, version, package summary or Debian dependency precheck fails, the script will not start to install. Do not delete `current.deb` Or change to `dpkg --force` Come around the inspection.

## 3. Pair with Android App

In the Debian Terminal:

```sh
sudo airsim-avf-pair
```

Fill the output control token into iTamas Settings → Linux Agent → Control Token and save it. The agent address should use the current AVF guest address plus port `8575`The app is currently based on `avf_tap_fixed` Inferred guests in private network segment `.25` Address; should be the address reached by the current device, do not copy `10.185.5.25`. The following read-only checks are available on Mac to confirm the host interface and connectivity (replace device serial number and actual guest address):

```sh
adb -s DEVICE shell ip -o -4 addr show dev avf_tap_fixed
adb -s DEVICE shell ping -c 1 -W 1 AVF_GUEST_IP
adb -s DEVICE shell 'printf "GET /api/health HTTP/1.1\r\nHost: localhost\r\nConnection: close\r\n\r\n" | toybox nc -w 3 AVF_GUEST_IP 8575'
adb -s DEVICE shell toybox nc -z -w 2 AVF_GUEST_IP 8576
```

`/api/health` Back `ok: true` Only the Agent process is reachable. When App displays ”Available · Not Paired Control Token yet”, complete this section pairing first, do not update directly.`8576` Connectable, apps can read installerd status before they can update, fix or rollback through the app.

## 4. Agent up to but  installerd Not available

For example, `8575` Return to the Agent version, while `8576` Tips `Connection refused`: This is not an AVF outage, and it can’t be solved by clicking on the App Update repeatedly. Perform a read-only check in Debian Terminal first:

```sh
sudo systemctl status airsim-agent airsim-installerd --no-pager
sudo journalctl -u airsim-installerd -n 80 --no-pager
dpkg-query -W airsim-avf-agent
```

If `airsim-installerd.service` The unit is present but not running, performs:

```sh
sudo systemctl enable --now airsim-installerd.service
sudo systemctl is-active airsim-installerd.service
sudo airsim-avf-pair
```

If the unit does not exist, the current Agent installation is incomplete or from an old layout: confirm first `current.deb` Whether it exists. The fix booter verifies the Debian identity of the reserved package and reloads the service file with it when the start-up service fails; if the fix has not been released or the reinstall fails,**Retaining Current Packages and Data**, the record `systemctl`/`journalctl` Error and have maintainers prepare signed repair packages; don’t go through removal `current.deb` Bypass rollback protection. If the service exits immediately after startup, logs are more indicative of missing tokens, permissions, or binaries than port detection.

### `udev` / `libudev1` Versions are inconsistent

If you install Times `udev depends libudev1 (= 252.39-1~deb12u2) but 252.38-1~deb12u1 is installed`,The problem is in AVF Debian system package status, not iTamas Agent itself is missing `libudev1`: `udev` Yeah. `libudev1` Request the exact same version. Run read-only checks on the guest system first:

```sh
apt-cache policy udev libudev1
sudo apt-get -s -f install
```

Check the simulation operation in `Inst`, `Conf`, `Remv`If it appears `Remv`,system package downgrade, cross-distro package or other unexpected operation,**Stop**Do not perform real. `apt --fix-broken install`.If the repository does provide `udev` Same version `libudev1`,can simulate exact version installation first (replace the example version with `apt-cache policy` In the real test version):

```sh
sudo apt-get -s --no-remove install 'libudev1=252.39-1~deb12u2'
```

Execute the same command only if you do not remove or downgrade other packages. `-s`and then run `sudo apt-get check` And retry the iTamas installation.`--no-remove` Allows APT to abort when the package needs to be removed; do not use it for forced completion `--allow-remove-essential`, `--allow-downgrades` Or `dpkg --force`. Fixed iTamas boot script will be used before signing package installation `apt-get check` Intercepts existing dependency failures and prompts the above read-only checks.

## 5. Acceptance and failure record

### iPhone has been ’discovered’ with Tailscale

Workspace candidate build 83 of[Pair by Address](manual-ip-pairing.md)It can be bypassed by Bonjour. **Android App Address/Port of Time Pairing Page**This is not Linux in this guide. `8575/8576`, Shell `7580` Or wireless ADB ports. Both Android and iOS need to be updated; no Linux ports are exposed to LAN or Tailscale, and no Linux Agent upgrades are required. Manual input cannot bypass these restrictions when routing, permissions, or ACLs are not available; actual calls and SMS still require real-time acceptance on both ends.

1. Terminal has an interactive Debian prompt;`avf_tap_fixed` Existence.
2. `airsim-agent` With `airsim-installerd` All are `active`; `8575` the `/api/health` Back `ok: true`, `8576` Connectable.
3. `sudo airsim-avf-pair` Display address descriptions and control tokens; App stores the Agent and installerd online.
4. Then verify the default phone role, Shizuku authorization, VoWLAN/Relay, real call and two-way PCM. Agent health is not equal to the phone link has been experienced.

Record when submitting a fault report: phone model, Android/Terminal version, Agent package version, two `systemctl status`Redacted `journalctl`,Two port connectivity and installation script exit code. Do not attach control tokens, real numbers, SMS or PCM.
> 2026-10-16: Application version updated to [Apps v0.9.7.2(Android build 91)](releases/0.9.7.2.md), Recommended  Android 10–13 Upgrade  Standalone; Old  AVF Deployment can be updated  Android AVF Bridge APK. Linux Debian Agent Binary is still  v0.4.6, No need to reload this time  Linux Or modify its signature public key.
