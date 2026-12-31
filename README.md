# Aural

An independent Android companion for **Soundcore R50i NC** earbuds (A3959). Tune an eight-band EQ, switch noise control modes and try virtual surround with your own stereo tracks.

**[Download Aural v0.2 APK](downloads/Aural-0.2.apk?raw=true)** · Android 12 or newer · [Build from source](#build-and-tests)

> **Experimental build.** The Bluetooth channel opened during a Mac test, but the earbuds did not return their status. Live controls, battery readings, widgets and alerts still need verification on Android. The preview uses sample data.

![Aural dashboard, equalizer and Cinema mode with sample data](preview.png)

## Get started

1. Pair both earbuds in Android Bluetooth settings under their default name. Close the Soundcore app and leave the earbuds connected.
2. Install the signed test APK. Open Aural, tap **Connect** and allow **Nearby devices**.
3. Check the left and right battery readings. Try Normal, Transparency and ANC before applying a custom EQ. Aural requests the current settings again after each change.
4. If the connection fails, close Soundcore completely, reconnect both earbuds and retry. Aural checks the model against the serial prefix in the status packet. Renamed devices and some firmware versions may fail detection.

## Soundstage

Open **Soundstage**, turn off the earbuds’ built-in 3D effect and choose a local stereo file. Use **Compare with original** to hear the difference at the same master gain.

| Preset | Stereo width | Room depth |
| --- | ---: | ---: |
| Stereo | 100% | 0% |
| Studio | 108% | 30% |
| Cinema | 115% | 65% |

Cinema uses virtual rear and overhead reflections while keeping centred audio steady. The effect only applies to files played inside Aural. It does not process streaming apps, decode Dolby Atmos or track head movement.

## Earbud controls

- **Noise control** offers adaptive ANC, five manual levels and transport, outdoor and indoor scenes.
- **Equalizer** supports eight bands from 100 Hz to 12.8 kHz. Save your current curve before applying a preset. Saved curves cover ±6 dB and do not retain factory preset IDs.
- **Gestures** lets you assign tap and hold actions separately for each earbud.
- **Widget** shows the last reported left and right levels in 10% steps. Add it from the Android widget picker and tap the timestamp to refresh. Case charge is unavailable.
- **Connection alerts** can be enabled under Device. Android notification and background settings control delivery.

## Privacy and verification

Aural requires no account and requests no Internet or microphone permissions. Java handles Bluetooth and the widget. A bundled WebView supplies the interface and local audio processing.

The test suite covers Bluetooth packet encoding, invalid frames, command confirmation and audio presets. Sixteen offline audio renders passed in desktop Edge at 44.1 and 48 kHz.

SHA-256 for the downloadable APK

`122ae975070f91ad1f17f03f15b38073b87ec962bd045adf6b3c5a7e69ca8164`

## Build and tests

Requires JDK 21, Android platform 35, Build Tools 35, Bash, zip and Node.js. In this directory run

    TOOLS="$ANDROID_HOME/build-tools/35.0.0" ANDROID_JAR="$ANDROID_HOME/platforms/android-35/android.jar" bash build.sh
    javac -d build/check src/Wire.java tests/Check.java
    java -ea -cp build/check app.aural.buds.Check
    node tests/audio.js

Open tests/audio.html in a modern browser for the audio rendering test.

The build script generates a local test key on first use. Keep it private. A rebuild using a different key cannot update the supplied APK in place. Uninstalling clears saved profiles.

## Credits and license

[GPL-3.0](LICENSE). Protocol field layouts, command examples and dynamic range correction data informed by Oppzippy/OpenSCQ30 and PearPair / PairFree contributors. Wire.java implements the calibration matrix for this build in Java.

- https://github.com/Oppzippy/OpenSCQ30
- https://github.com/mlaify/PearPair/blob/main/docs/soundcore/PROTOCOL.md
- https://github.com/mlaify/PearPair/blob/main/data/soundcore/reports/A3959_01.65.txt
- https://github.com/mlaify/PearPair/blob/main/android/protocol/src/main/kotlin/io/github/omegadestroyer/pairfree/protocol/soundcore/SoundcoreEq.kt

Aural is unaffiliated with Soundcore, Anker, Nothing or Realme.
