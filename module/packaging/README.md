# iTamas AVF Agent Debian Released

iTamas to Android AVF Linux Guests Released Only One `arm64` The Debian package:

The current agent is published as [`v0.4.7`](https://github.com/kai-wu-cortex/iTamas/releases/tag/v0.4.7)(Pack version) `0.4.7-1`The separate release of the Android/iOS app is [`v0.9.8.10`](https://github.com/kai-wu-cortex/iTamas/releases/tag/v0.9.8.10)Do not overwrite Debian package versions with application version numbers.

```text
airsim-avf-agent_<version>-<release>_arm64.deb
```

Samsung, Qualcomm, and MediaTek devices do not use different Agent packages. Android App detects AVF Private Network, Terminal, Shizuku, Audio Bridge, and system permissions at runtime; Debian packages only contain Linux services unrelated to SoC vendors.

## Inside the package layout

```text
/usr/bin/airsim-agent
/usr/bin/airsim-avf-pair
/usr/lib/airsim/airsim-installerd
/usr/lib/airsim/agent.env.default
/usr/lib/systemd/system/airsim-agent.service
/usr/lib/systemd/system/airsim-installerd.service
```

The persistent state is located separately `/var/lib/airsim` and `/var/lib/airsim-installerd`.User configuration is located in `/etc/airsim/agent.env`,The upgrade is not overwritten. The service log defaults to journald.

## Build and Sign

Test package structure:

```sh
./module/packaging/test.sh
```

When building a formal package, save the Ed25519 private key outside the repository and inject the corresponding 32-byte raw public key into the installer as Base64:

```sh
AIRSIM_PACKAGE_VERSION=0.4.7 \
AIRSIM_PACKAGE_RELEASE=1 \
AIRSIM_RELEASE_PUBLIC_KEY_BASE64='<base64-raw-public-key>' \
AIRSIM_RELEASE_PRIVATE_KEY='/secure/path/release-ed25519.pem' \
./module/packaging/build-avf-deb.sh
```

The output directory defaults to `dist/`, contains `.deb`, `.sha256` and the Base64 encoding `.sig`. Only development packages and summaries are generated when private keys are not provided, and cannot be verified by installerd’s release signature.

v0.4.5 Use of it  Ed25519 The public key is:

```text
Base64 raw key: QQPJXjO2mcx13qhv74lXen8ytjJZ2hMCz+ERlz6w5qg=
DER SHA-256:    4c39d5afdca2dddd8d22c0a5e02da18e7f07db789baac04bce4cfcd57491b3f4
```

The private key is saved in a native restricted directory outside the repository and backed up as a GitHub Actions repository Secret `AIRSIM_RELEASE_PRIVATE_KEY_PEM`; may not be submitted, printed or added to Release. The old v0.4.4 public key is `7fGe7k6ZJ5xhU5Uljm97EPKRzfSJUULVnaHpUBT8Gho=`The old installerd cannot accept new signatures, installed `0.4.4-1` Equipment to pass[One Time Key Migration](../../docs/AVF_INSTALL_GUIDE.md)Rebuild trust and can’t just upload new signature packages.

You must upload all the release files in your build directory when publishing to GitHub Release. Versioning is used for ”One-Click Update/Repair” for Android App `.deb` With the same name `.sig`;First install command use stable name `airsim-avf-agent_arm64.deb`, `airsim-avf-agent_arm64.deb.sig` and `install-avf.sh`. The first-time installer writes the same issue public key from the build script, not downloading or trusting alternative public keys from the network.

## First boot

After entering the AVF Linux Terminal for the first time, confirm that the Debian prompt is available and execute it. This command is only used to install or restore services of existing packages for the first time.

```sh
bash -o pipefail -c 'curl -fsSL --connect-timeout 10 --max-time 90 --retry 2 --proto =https --proto-redir =https --tlsv1.2 https://github.com/kai-wu-cortex/iTamas/releases/download/v0.4.7/install-avf.sh | sudo sh'
```

`pipefail` Make sure that GitHub downloads fail. `sudo sh` Empty input mask. Script checks arm64, downloads stable name packages, checks and checks Debian package identity with built-in Ed25519 public key. Keeps the first rollback package after installation and waits `airsim-agent`, `airsim-installerd` Ready with Agent health endpoint; exit non-zero status and prints lossless debarrier commands, no longer reporting “install done.” Runs after success `sudo airsim-avf-pair` View the pairing information and save the current dynamic AVF guest address and token to the Android App. See full steps[AVF Installation and Lossless Drainage Guide](../../docs/AVF_INSTALL_GUIDE.md). 

The entrance can also be restored: retained `current.deb` Reload, enable and start services; health checks still fail before using local reservation `apt-get install --reinstall` Fix the service file, no new package downloads, no rollback package is overwritten. If it still cannot be restored, print systemd block commands are not zero exits. Scripts in old GitHub Release may still refuse to repeat; new ones must be republished `install-avf.sh` To get the phone to get this fix, it can’t be deleted `current.deb` Or clear the entire AVF data to bypass protection. AVF images need to be preinstalled `bash`, `curl`, `openssl`, `base64`, `dpkg-deb`, `apt-get`, `systemctl` and `install`If the image lacks installation dependencies, the script stops and reports missing items before changing the system.

Use Before Installing `apt-get check` Check the existing dependency status of AVF Debian; for example `udev` With `libudev1` Failing to run automatically may remove system components `apt --fix-broken install`Keepers should look first. `apt-cache policy udev libudev1` With `sudo apt-get -s -f install` and decide whether to upgrade only the `libudev1`See the steps[Installation Guide](../../docs/AVF_INSTALL_GUIDE.md). 

iTamas Agent is exclusive when co-existing with DJOneHub `8575`installerd is exclusive `8576`Not taking over the service. `7575`The first-time installer checks whether these ports are occupied by other processes before writing to the Debian package; Agent `/api/health` Must also return `product=airsim`. **Old GitHub Release does not include this migration**Do not run online installation commands inside AVFs with DJOneHub before re-building, signing and publishing them.

If you need to install it offline, you can still use the `airsim-avf-bootstrap.sh`Versioning `.deb`, `.sig` and `.public.pem` Three parameter modes.Published public key fingerprints should be checked via independent trusted channels.

`rotate-avf-key.sh` It’s old-only. `0.4.4-1` One-time online migration asset, fixed check old reserved package summary, new package signature and version, and try to restore old package when installation fails. It is not a normal updater; lost old private key means that the migration script cannot be cross-signed with old key. Migration details and fixed  SHA-256 See you [v0.4.5 Release Notes](../../docs/releases/0.4.5.md). 

## Android Management Protocol

- `GET http://<AVF>:8576/v1/status`
- `POST http://<AVF>:8576/v1/packages/install`
- `POST http://<AVF>:8576/v1/packages/rollback`

All requests must come from AVF private network or loopback and carry a shared bearer token. Installation requests must be used `application/vnd.debian.binary-package`In the `X-iTamas-Signature` Mid carry `.deb` The Ed25519 signed and passed `X-iTamas-Install-Mode` Select `normal` Or `repair`. `normal` Only higher versions are accepted,`repair` Only accepts the current version; downgrades can only use the server-reserved package’s rollback interface. installerd only accepts package names `airsim-avf-agent`, architecture `arm64` The package does not provide an arbitrary shell execution interface.

Installer retains the current package and previous package. When missing the first rollback package, upgrade will be refused and boot restarted. `dpkg` Install, Agent restart, and version health check only submitted; the previous package is automatically restored and verified again when health check fails. The old self-updated entry for main agent returns `410 Gone`Avoid two updates at the same time.

## Uninstall semantics

Ordinary `apt remove` Stop service but keep configuration, device identity and rollback data. `apt purge airsim-avf-agent` Only to clear `/etc/airsim`, `/var/lib/airsim` and `/var/lib/airsim-installerd`. 
