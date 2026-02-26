# Obsidian Widget (Android)

Android home screen widget to view and edit task checkboxes in a single Obsidian markdown note.

## Features

- Reads one selected markdown note file through Android Storage Access Framework.
- Renders note checklist items (`- [ ]` / `- [x]`) in the widget.
- Tap row/checkbox icon to toggle complete/incomplete.
- Tap delete icon to remove a task line.
- Add new tasks directly from the widget.
- Open the note in Obsidian through `obsidian://open`.
- Manual refresh button plus periodic widget refresh.

## Project layout

- `app/`: Android app source, resources, manifest.
- `gradlew`, `gradle/`: Gradle wrapper for reproducible builds.
- `app/build/outputs/apk/`: Generated APK files after builds.

## Prerequisites

- Linux/macOS/Windows shell environment.
- Java 17 installed (`java -version`).
- Android SDK installed and accepted licenses.
- `adb` available in `PATH`.
- A USB cable (or wireless adb) to install on phone.

Optional for release signing:

- `apksigner` and `zipalign` (usually bundled with Android SDK Build Tools).

## Environment setup

### 1) Verify Java

```bash
java -version
```

Expected: Java 17.x.

### 2) Configure Android SDK path

The project uses `local.properties` for SDK location:

```properties
sdk.dir=/absolute/path/to/Android/Sdk
```

On Linux this often looks like:

```properties
sdk.dir=/home/<user>/Android/Sdk
```

### 3) Verify adb and device visibility

```bash
adb devices
```

Authorize USB debugging prompt on the phone if asked.

## Build APK

From project root:

```bash
./gradlew assembleDebug
```

Output debug APK:

`app/build/outputs/apk/debug/app-debug.apk`

## Install APK on Android phone

### Standard install (single device)

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

- `-r` replaces existing app while keeping app data.

### Multiple connected devices

```bash
adb devices
adb -s <device_id> install -r app/build/outputs/apk/debug/app-debug.apk
```

### Wireless adb (optional)

```bash
adb pair <ip:pairing_port>
adb connect <ip:adb_port>
adb -s <ip:adb_port> install -r app/build/outputs/apk/debug/app-debug.apk
```

## Package a release APK (local/private distribution)

If you want a non-debug APK for your own device, build release and sign it.

### 1) Build unsigned release APK

```bash
./gradlew assembleRelease
```

Unsigned APK output:

`app/build/outputs/apk/release/app-release-unsigned.apk`

### 2) Create a keystore (one-time)

```bash
keytool -genkeypair \
  -v \
  -keystore obsidian-widget.keystore \
  -alias obsidian-widget \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000
```

Save this keystore safely. You need the same key for future updates.

### 3) Align and sign

```bash
zipalign -f -p 4 \
  app/build/outputs/apk/release/app-release-unsigned.apk \
  app/build/outputs/apk/release/app-release-aligned.apk

apksigner sign \
  --ks obsidian-widget.keystore \
  --ks-key-alias obsidian-widget \
  --out app/build/outputs/apk/release/app-release-signed.apk \
  app/build/outputs/apk/release/app-release-aligned.apk
```

### 4) Verify signature

```bash
apksigner verify --verbose --print-certs app/build/outputs/apk/release/app-release-signed.apk
```

### 5) Install signed release APK

```bash
adb install -r app/build/outputs/apk/release/app-release-signed.apk
```

## First-time app setup on phone

1. Open `Obsidian Widget` app.
2. Tap **Pick note file** and choose your note file.
3. Enter **Vault name** and **Note path** (used by the Open button).
4. Tap **Save**.
5. Add the widget to the home screen.

## Widget usage

- Tap a task row to toggle completion.
- Tap trash icon to delete the task line.
- Tap **Add** to create a new task.
- Tap **Refresh** to re-read current local file contents.
- Tap **Open** to open the note in Obsidian.

## Troubleshooting

- Widget shows loading forever:
  - Remove and re-add widget, then open app and tap **Save**.
- Taps do not toggle:
  - Reinstall latest APK and re-add widget.
- No tasks visible:
  - Ensure note contains checklist format like `- [ ] Task`.
- Install failed with `INSTALL_FAILED_UPDATE_INCOMPATIBLE`:
  - Uninstall old app variant or sign with same keystore as previous install.
- `adb` cannot find device:
  - Re-enable USB debugging, approve fingerprint, run `adb kill-server && adb start-server`.

## Development notes

- This project is intended for personal/self-hosted use.
- Obsidian remote sync cannot be force-triggered by this widget app.
- Widget refresh reads current local file content only.

## Automated signed APK release (GitHub Actions)

This repo includes a workflow at `.github/workflows/release-signed-apk.yml`.

What it does on every push to `master` or `main`:

1. Builds `assembleRelease`.
2. Aligns and signs the APK using your keystore secrets.
3. Creates a GitHub Release.
4. Uploads the signed APK as a downloadable release asset.

### Required repository secrets

Set these in GitHub repository settings (`Settings -> Secrets and variables -> Actions`):

- `SIGNING_KEYSTORE_BASE64`: Base64-encoded keystore file contents.
- `SIGNING_KEY_ALIAS`: Key alias in the keystore.
- `SIGNING_KEYSTORE_PASSWORD`: Keystore password.
- `SIGNING_KEY_PASSWORD`: Key password.

### How to create `SIGNING_KEYSTORE_BASE64`

From your local machine:

```bash
base64 -w 0 obsidian-widget.keystore
```

Copy the output and paste it as the `SIGNING_KEYSTORE_BASE64` secret.

If your system does not support `-w 0` (for example macOS), use:

```bash
base64 obsidian-widget.keystore | tr -d '\n'
```

### After secrets are configured

- Push a commit to `master` or `main`.
- Wait for workflow completion in GitHub Actions.
- Open the newly created Release and download the signed APK.
