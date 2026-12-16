# Native Android port

gm8runner on Android is a native application: the GameMaker runtime in `src/` is
cross-compiled with the Android NDK and renders through OpenGL ES 3.0. There is
no WebView, no browser and no JavaScript in the app.

## Architecture

| Path | Purpose |
| --- | --- |
| `android/app/build.gradle` | Gradle module that configures the repository CMake project for the NDK and packages the result. |
| `src/app/CMakeLists.txt` | Builds `libgm8runner.so` (a shared library containing `SDL_main`) on Android, a normal executable everywhere else. |
| `third_party/SDL` | SDL3 is built as a shared library (`libSDL3.so`) because SDL's Java glue loads it explicitly. |
| `MainActivity` | Native launcher: imports a ZIP/EXE through the system file picker, keeps games in app-private storage, shows per-game launch logs, deletes games. |
| `GameActivity` | `SDLActivity` subclass; starts the runtime with `--touch-overlay`, the per-game save directory, touch layout file and log file. Runs in the `:game` process so a game crash cannot take the launcher down and every launch starts from a clean SDL state. |
| `third_party/SDL/android-project/app/src/main/java/org/libsdl/app/*` | SDL3 Java glue, compiled directly from the SDL submodule (`sourceSets`), not copied. |

Android-specific engine changes:

* `gl_headers.h` selects `<GLES3/gl3.h>` for `__ANDROID__`, `src/graphics/CMakeLists.txt` links `GLESv3`.
* `PlatformWindow` uses an ES 3.0 context, skips desktop text input at startup, treats the device as a touch platform and lets the surface own the drawable size.
* `Platform::name()` reports `Android`, the system font index scans `/system/fonts` and `/product/fonts`.
* Temp files live in `SDL_GetPrefPath()` because `/tmp` is not writable for apps.
* Imported games stay read-only; saves always go to the directory passed with `--save-dir`.
* `gm82core` subprocess spawning is disabled: Android forbids `fork`/`exec` from an app process.
* `--log-file <path>` mirrors the runtime log into a file that the launcher can display.

## Building

Requirements: JDK 17, Android SDK (platform 35, build-tools 35.0.0), NDK
`27.2.12479018` and CMake `3.31.6`.

```sh
cd android
gradle assembleDebug          # arm64-v8a by default
gradle -Pgm8abis=arm64-v8a,armeabi-v7a,x86_64 assembleDebug
# android/app/build/outputs/apk/debug/app-debug.apk
```

The CI workflow `.github/workflows/android.yml` installs those SDK components,
runs `tests/check_touch_keys.py`, builds all three ABIs, verifies the APK (badging,
signature, per-ABI libraries, `DT_NEEDED` entries and the exported `SDL_main`),
uploads it as the `gm8runner-android-native-debug` artifact and refreshes the
`android-native-latest` prerelease. That release is the easiest way to install
the current build:

```
https://github.com/Player124413/gm8runner/releases/download/android-native-latest/app-debug.apk
```

The APK is debug-signed, so it installs directly but is not a Play Store build.

## Using it

1. Open gm8runner and press **Добавить ZIP / EXE**, then pick the game archive or
   its executable. The file is copied into app-private storage, so the original
   document can be moved or its permission revoked afterwards.
2. Tap a game to run it; every game gets its own save directory, touch layout and
   log file. Long-press a game to open its launch log or delete it.
3. If a game does not start, the launcher shows the end of the log automatically
   (the log viewer is also available from the long-press menu).
4. The Back key returns to the launcher.

A ZIP may contain the executable anywhere in its tree: the archive is mounted
read-only by the runtime and saves are written to app-private storage. Imported
files are never executed as native code, only parsed as GameMaker data.

## Touch controls

The on-screen controller is enabled automatically on Android:

* left thumb D-pad mapped to the arrow virtual keys, right action cluster
  (Shift/Z/X/Space by default) and utility buttons (R, Enter, Esc, F1…);
* a joystick control that can be added from the editor;
* **EDIT** opens the layout editor: drag, resize, recolour and reassign controls.
  Every button can be bound to any keyboard key from five tabs (actions,
  A–Z, digits + F1–F12, numpad/symbols, and EXTRA with F13–F24, NumLock,
  ScrollLock, Win/Apps keys and OEM102) – that is the full Windows virtual-key
  range the runtime understands;
* the layout is stored per game in the file passed with `--touch-layout` and is
  loaded again on the next launch.

## Known limitations

* Verified by CI (compilation, linkage and APK contents) but not run on a
  physical device in this environment, so per-device performance and individual
  games still need field testing. No FPS guarantee can be given.
* GameMaker games that rely on Windows-only behaviour (external DLLs, Windows
  paths, subprocesses, MIDI) behave as on the desktop port: built-in shims where
  available, otherwise a logged failure.
* The launcher accepts one file per game. Games that need many loose files
  should be zipped together with their executable.
