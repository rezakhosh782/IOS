# iTamas Samsung Call Audio Bridge

No candidate released `0.9.8.1(94)`:Escrow release immediately after endpoint creation, play initial failure and no leakage acquisition; original startup exception phased encoding and reserved by control app to TXT, no more `Connection reset`.Not modify the acquisition source, PCM gain or system routing bottom; Huawei equipment still has to be verified.[Diagnosis and Safety Border](../../docs/android-pcm-startup-failures.md). 

Recommended [Android Standalone APK](../../android-standalone/README.md) Do not rely on AVF. Press only when using the old AVF compatibility mode[AVF Installation and Lossless Drainage Guide](../../docs/AVF_INSTALL_GUIDE.md)Verify separately `8575`, `8576` and control token; PCM bridge pending startup is not equal to Debian package corruption, nor should it be processed by clearing AVF data.

This component runs on Android Shizuku `UserService` In, access system call audio with shell UID and provide a two-way PCM to the iTamas Control App’s built-in Agent or older AVF Agent.

The current application release baseline is [`v0.9.2`](https://github.com/kai-wu-cortex/iTamas/releases/tag/v0.9.2)the AVF Agent [`v0.4.5`](https://github.com/kai-wu-cortex/iTamas/releases/tag/v0.4.5). Cloud media only connects Relays that match the current iTamas signature identity; maintainer address is `https://airsim-push.remotepilot.site`It is not DJOneHub. `https://push.remotepilot.site`. 

## Audio Directions

- On the downside:`AudioRecord.VOICE_DOWNLINK` → Agent / Relay → iPhone or Apple Watch
- On the upside: iPhone or Apple Watch microphone → Agent / Relay → `USAGE_VOICE_COMMUNICATION` With Samsung `VOICE_TX`
- Format: 8 kHz, mono, PCM16LE, 320 bytes per frame
- Handshake:`AIRSIMPCM1\n` / `AIRSIMREADY`

The audio bridge does not hold PCM. JSONL logs contain only life cycle, route, frame count, byte count, peak and error information.

## Build and Test

```sh
./android/phone-audio-bridge/build.sh
```

The build runs the JVM unit test at the same time and outputs:

```text
android/phone-audio-bridge/build/airsim-phone-audio-bridge.jar
```

## Samsung device running

The audio bridge must be bound to the Android AVF private network interface. Parses the current address after each AVF startup:

```sh
adb -s DEVICE shell 'ip -o -4 addr show avf_tap_fixed'
ssh -p 2222 droid@127.0.0.1 'ip route'
```

Launch and Check:

```sh
ADB=/path/to/adb ADB_SERIAL=DEVICE LISTEN_HOST=AVF_ANDROID_IP \
  ./android/phone-audio-bridge/run-device-bridge.sh start
ADB=/path/to/adb ADB_SERIAL=DEVICE \
  ./android/phone-audio-bridge/run-device-bridge.sh status
ADB=/path/to/adb ADB_SERIAL=DEVICE \
  ./android/phone-audio-bridge/run-device-bridge.sh logs
```

Runner rejects wildcard addresses, external Wi-Fi, hotspots, cellular and other non-AVF private network interfaces.

## The Agent Configuration

Example of a systemd environment:

```ini
[Service]
Environment=AIRSIM_VOICE_BACKEND=samsung_android
Environment=AIRSIM_SAMSUNG_PCM_ADDRESS=AVF_ANDROID_IP:7580
```

Executable Handshake Probe Before Launch:

```sh
AIRSIM_RUNTIME_PROFILE=android-avf \
AIRSIM_VOICE_BACKEND=samsung_android \
AIRSIM_SAMSUNG_PCM_ADDRESS=AVF_ANDROID_IP:7580 \
/usr/local/bin/airsim-agent --startup-probe voice-backend
```

## Run the Boundaries

- Allow only one certified client to occupy the PCM session of the current call.
- Turn off two-way streaming immediately when the call ends, hotspot changes or disconnects in either direction.
Android may recycle shell processes; Shizuku Manager, which controls the app, detects and restarts the service.
- True two-way voice must be verified in conjunction with the Android Telecom control surface, AVF Agent and iOS/watchOS client.
