# Kahraba ⚡

An Android home screen widget that guesses when the power will come and go, learned from your own log of your own line. It is made for places with rolling blackouts and no fixed schedule. The app's own language is Levantine Arabic (*kahraba* means electricity).

[العربية](README.md) · [How the algorithm works](docs/ALGORITHM.md#english) · [Changelog](CHANGELOG.md)

<p align="center"><img src="docs/on.png" width="32%" alt="The widget while the power is on"> <img src="docs/off.png" width="32%" alt="The widget while the power is off"> <img src="docs/ask.png" width="32%" alt="The widget asking whether its guess is right"></p>

## How it works

1. Tap **إجت** (it came) or **انقطعت** (it went) when the power changes.
2. After one full cycle (on, off, on) it starts to guess.
3. The more you log, the better it gets. It shows its real margin of error, such as ±15 min.

## Features

- The next change, the time left, and how long the current state has lasted
- A 24-hour timeline with the expected hours of supply
- Tells nights from days
- When a guess is wrong, answer it on the widget and it corrects itself
- Night watch: a phone on its charger logs cuts and returns while you sleep
- Always-on watch, for a spare phone that stays on its charger
- Share a log with neighbors on the same line, as text or as a file
- Transparency, font, text size and colors
- **Offline:** the app does not even ask for the internet permission. The log stays on the phone.

## Download

**[Download kahraba-widget.apk](https://github.com/Jiroun/kahraba-widget/raw/main/apk/kahraba-widget.apk)** (version 1.11). Android 8 or later. As it is not from a store, Android asks you to allow the install.

## Limits

- It is **a guess, not a promise**. Nobody can foresee faults or a changed rationing plan. Do not rely on it for medical devices or anything safety-critical.
- This is an independent project with no ties to any electricity company.
- The night watch works only if the charger hangs on the public grid, not on a battery or a generator.

## Build

Plain Java, no Gradle and no libraries.

```bash
sudo apt install aapt apksigner zipalign dalvik-exchange libandroid-23-java default-jdk-headless
./test.sh    # runs the tests and paints the pictures in docs/
./build.sh   # makes kahraba-widget.apk
```

The release key is not in this repository. Without a `signing.properties`, `build.sh` makes a new key, and an APK signed with another key does not install over the official one.

## License

The code is under the [MIT License](LICENSE). The fonts in `assets/fonts` are under the SIL Open Font License, with its text beside each font.
