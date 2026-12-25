# Refresh the README banner

Use a **dedicated, unlocked Android emulator** in English, portrait, light
mode (1080 × 2400 recommended). The script clears Plantaludum's data on the
selected emulator, including any local games and sign-in state. Never use
an emulator with data you want to keep.

Install Python 3.10+, ImageMagick 7 (`magick`), `curl` and Android platform tools. Run from the mobile
repository root. Replace `emulator-5554` with the serial from `adb devices`.

```sh
adb devices
./gradlew :androidApp:assembleDebug -Pplantaludum.api.baseUrl=http://10.0.2.2:18761
adb -s emulator-5554 install -r androidApp/build/outputs/apk/debug/androidApp-debug.apk
python3 -B scripts/screenshots.py emulator-5554 --reset-demo-app
```

The script downloads the [four credited photos](../README.md#photo-credits)
and serves a sample quiz on `127.0.0.1:18761` for the duration of the run.
It uses Android's accessibility labels to play as a guest with usage
statistics disabled. Keep the emulator in the foreground and leave it
untouched. Photo order, answers and timing can vary from run to run.

The script reads Android's window bounds and removes the status and navigation
bars from each PNG. It stops if it cannot determine the usable screen area.
Review the PNGs in `build/readme/` for missing images, notifications and
legible credits. In the [Figma banner](https://www.figma.com/design/FQtkgdQTegzfnnft00c7rN/Plantaludum-Communication?node-id=10-2),
replace the four image fills inside the Phone frames with the matching captures.
Use **Fill** with no additional crop. Keep the 20 px vertical padding. Export the entire
frame as a 1× PNG to `docs/images/plantaludum.png`. Keep the raw screenshots
local. Update the credits whenever the source photos change.

Rebuild without the `plantaludum.api.baseUrl` override to reconnect to the
development API. The demo server is local and does not require Keycloak.
