# Aural 0.8 for Soundcore R50i NC and wired earphones

Independent Android 12+ test build for model A3959. No account, Internet permission, microphone access or telemetry. Java handles Bluetooth and the home screen widgets. A bundled WebView displays the interface and provides Web Audio processing. No external web content is required.

**[Download Aural v0.8 APK](downloads/Aural-0.8.apk?raw=true)** · Android 12+ · Experimental build

This version adds EQ, balance and surround controls for compatible Android players, plus two wired audio widgets. Local audio and widget logic passed automated tests. Support in Spotify and YouTube still needs verification on a physical phone.

![Soundcore dashboard and sound controls from an earlier build with sample data](preview.png)

## Wired audio in other players

Plug in your headset, open Wired and choose Sessions under Other apps. Reopen your player and start audio. If the status stays on Waiting, try Phone EQ. This experimental option requests Android effects on the entire output mix, which can include other output devices. Unplugging, tapping Off or using Stop on the EQ notification ends processing. Start it again after reconnecting. No overlay permission is needed for these effects.

Android can decline effects individually. Enabled means the Android effect accepted the settings. Some players bypass effects. Compare Flat with More bass, then move the balance and try Cinema. The native surround effect uses Room depth where supported. Some phones provide a fixed strength. Stereo width and simulated reflections are specific to the Aural player. Phone EQ pauses during local playback.

## Home screen

Long-press an empty area and select Widgets → Aural. The small Preset dial cycles EQ presets when you tap the yellow button. Sound desk adds Flat, Bass +, Vocals, left and right steps, centre reset and room toggle. Tap AURAL to open Wired. These widgets edit the saved mix and update running effects. They do not start the background EQ. The original Bluetooth widget remains available.

## Wired connection pop-up

Open **Wired · 3.5 mm → Wired pop-up** and allow display over other apps. Return to Aural and try **Preview pop-up**. With the phone unlocked, switch to another app and plug in your earphones. The black and yellow card shows the saved Aural preset for four seconds. Tap the connection card to open the wired player. The preview only dismisses.

The switch starts an optional foreground service for analog jack events. To stop it, turn off the switch or use Stop in the notification if notifications are allowed. Force-stopping Aural, restarting the phone or battery restrictions can interrupt monitoring. Reopen Aural to resume. The service does not record audio.

## Realme Buds 3 wired profile

Open Aural with a 3.5 mm headset plugged in or tap **Wired · 3.5 mm**. Android reports the wired connection and whether it includes a mic. The Buds 3 name and illustration describe the selected profile. Any analog headset can trigger it. Choose your media output in Android if multiple devices are connected.

Tap **Choose audio** to open a local file. Adjust the eight bands, select a preset, tap the balance readout to centre it, or try Studio and Cinema under Immersive audio. Compare with original bypasses the EQ, balance and spatial processing. Aural remembers wired tuning separately and pauses its player on unplug.

Other apps default to Off. The animated profile switch runs inside Aural. The Bluetooth overlay, widget and ANC controls remain specific to the R50i NC.

Run `bash tests/wired.sh` with BROWSER set to a Chromium executable to check the UI and offline audio processing. Test plug detection and audio routing separately on a phone.

## Overlay artwork in v0.5

With Show over other apps enabled, Device → Connection pop-up → Preview Android overlay opens the same native window as a Bluetooth connection. The card works without a battery reply and shows dashes until the readings arrive. The two earbud images use the packaged dashboard artwork and remain visible independently of the entrance animation. Android overlay behavior still needs device testing.

## Noise control in v0.4

Tap ANC, Normal or Transparency. The status line shows the pending request and the selected button follows the reported mode. Aural listens for mode changes from the earbuds and polls for confirmation when no matching event arrives. The refresh button checks the status without repeating the setting change. Both buds and Single bud reflect the earbuds’ reported pair status. This is a shared mode, with no independent confirmation of the acoustic effect in each ear.

The previous version ignored live noise updates and read the full state just 350 ms after a write. A recorded mode event took 715 ms. The new tests replay that delay, stale Normal responses, external changes, incomplete messages and acknowledgement-only replies. A separate replay checked 29 recorded A3959 event payloads, including 27 noise updates. These tests use simulated transport. Realme hardware verification is pending.

## First connection

1. Pair both earbuds in Android Bluetooth settings under their default name. Close Soundcore so its control connection is free. Leave the earbuds connected to the phone.
2. Install Aural-0.8.apk on the phone. This is a locally signed test APK. If prompted, permit installation from the file manager for this installation only.
3. Tap Connect and allow Nearby devices. Check L and R against Soundcore. If the handshake fails, close Soundcore completely, reconnect both buds and try again. Aural requires a 3959 serial prefix in a valid state packet. Renamed devices and different firmware layouts may fail detection.
4. Test Normal, Transparency and ANC before applying custom EQ. Each control write requests the state again. Check the resulting mode on the dashboard. Save the current EQ as a preset first if you want to restore it later. The saved copy covers the eight visible bands within +/-6 dB. It cannot preserve a factory preset ID. Your curve is an approximation from the supplied screenshot.
5. In Device, choose Connection alerts to enable Android notifications. The in-app animated card appears when status is first read. Outside Aural, Android decides whether to show the short heads-up notification. Realme background restrictions and Do Not Disturb may suppress it.
6. Long-press a blank home screen area, select Widgets and add Aural. This version has one resizable widget. Tap the bottom line to refresh or the rest to open Aural. Battery values are snapshots in 10% steps. The timestamp shows the last successful widget reading. The model's known status block contains no confirmed case level, so Case stays blank.
7. In Soundstage, switch off earbud 3D, choose Cinema, pick a familiar local stereo file, and press play. Cinema uses 115% width and 65% room depth. Studio uses 108% and 30%. Stereo disables room processing. Use Compare with original to bypass processing at the same master gain. If unsupported, the player may use stereo panning instead of binaural cues. No effect is applied to streaming apps. Aural has no Dolby Atmos decoder or head tracking. Leaving Soundstage pauses playback.

## Connection card when Aural is closed

Open Aural once, grant Nearby devices and choose Device → Connection pop-up → Show over other apps. In Android settings, select Aural and allow Display over other apps. Return to Aural and confirm the switch is on. To test, leave Aural, keep the screen unlocked and reconnect the earbuds. The card responds to a Bluetooth connection, not just opening the case. Tap to dismiss or wait about five seconds. A dash means no battery report. The overlay is optional and disabled by default. The ordinary notification is the fallback if enabled and status arrives. Force-stopping Aural or restricting background activity can prevent delivery.

## Clear Stereo and motion

For muddy sound in Spotify or YouTube, go to Soundstage → Apply Clear Stereo. This disables the earbuds’ 3D effect, checks the reply, then applies an eight-band EQ in tenths of a decibel. The target gains in dB are −1.5, −3, −2, −1, 0, 0, −0.5 and −0.5 from 100 Hz to 12.8 kHz. Aural remembers the first readable curve and 3D state locally for restoration. It cannot restore an unreadable curve or a factory preset ID. Use this with one pair. The local player separately limits bass widening and uses shorter reflections. The dashboard, EQ and audio visualizer respect reduced motion where supported.

## Manual ANC and connection recovery

On the dashboard, tap any number from 1 (minimum) through 5 (maximum) to engage manual noise cancellation directly. The minus and plus buttons step from the last reported level. The highlight follows the earbuds' reported mode and level. Let the change finish before sending another.

The app polls every 15 seconds while open. It repeats a missed status request before reopening the control channel. If a settings write is interrupted, it checks the actual state without replaying that write. On switching apps the control channel gets a 90-second grace period, subject to Android process management. After that Aural reconnects when reopened. This controls the companion link, not Android media pairing.

## Test findings

The app passed five-level command checks, UI confirmation checks, 200 simulated status refreshes, missed and fragmented replies, bad checksum, retry timeout and socket failure tests. A separate mock Android harness verified quick app switching and recovery during a read or a write. The Mac could not obtain live status. Android Bluetooth stability, ANC behavior, alerts and widget still require on-device testing.

## Build and tests

Requires JDK 21, Android platform 35, Build Tools 35, bash and zip. In this directory run

    TOOLS="$ANDROID_HOME/build-tools/35.0.0" ANDROID_JAR="$ANDROID_HOME/platforms/android-35/android.jar" bash build.sh
    javac -d build/check src/Wire.java src/Session.java src/JackState.java src/WidgetMix.java src/EqCurve.java tests/CurveCheck.java tests/JackCheck.java tests/Check.java tests/SessionCheck.java tests/ModeCheck.java
    java -ea -cp build/check app.aural.buds.Check
    java -ea -cp build/check app.aural.buds.SessionCheck
    java -ea -cp build/check app.aural.buds.JackCheck
    java -ea -cp build/check app.aural.buds.CurveCheck
    java -ea -cp build/check app.aural.buds.ModeCheck
    node tests/audio.js

Open tests/audio.html in a modern browser for the audio rendering test.

The build script generates a local test key on first use. Keep it private. A rebuild using a different key cannot update the supplied APK in place. Uninstalling clears saved profiles.

## Credits and license

GPL-3.0, see LICENSE. Protocol field layouts, command examples and dynamic range correction data informed by Oppzippy/OpenSCQ30 and PearPair / PairFree contributors. Wire.java implements the calibration matrix for this build in Java.

- https://github.com/Oppzippy/OpenSCQ30
- https://github.com/mlaify/PearPair/blob/main/docs/soundcore/PROTOCOL.md
- https://github.com/mlaify/PearPair/blob/main/data/soundcore/reports/A3959_01.65.txt
- https://github.com/mlaify/PearPair/blob/main/android/protocol/src/main/kotlin/io/github/omegadestroyer/pairfree/protocol/soundcore/SoundcoreEq.kt

Aural is unaffiliated with Soundcore, Anker, Nothing or Realme.
