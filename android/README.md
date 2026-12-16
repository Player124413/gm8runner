# Native Android port

This is a native Android application: the GameMaker runtime (`src/`) is compiled
with the Android NDK for `arm64-v8a` and renders through OpenGL ES 3.0. There is
no WebView and no JavaScript involved.

## Layout

| Path | Purpose |
| --- | --- |
| `android/app/build.gradle` | Gradle module that builds `libSDL3.so` and `libgm8runner.so` from the repository CMake project. |
| `android/app/src/main/java/dev/gm8runner/MainActivity.java` | Native launcher: imports a game ZIP/EXE through the system file picker, keeps games in app-private storage, lists and deletes them. |
| `android/app/src/main/java/dev/gm8runner/GameActivity.java` | `SDLActivity` subclass that starts the runtime with `--touch-overlay`, the per-game save directory and the per-game touch layout path. |
| `third_party/SDL/android-project/app/src/main/java/org/libsdl/app/*` | SDL3 Java glue, compiled straight from the SDL submodule. |

`GameActivity` runs in the `:game` process, so the launcher survives a game crash
and a new game starts from a clean SDL state.

## Building

Requirements: JDK 17, Android SDK with platform 35, NDK 27.2.12479018 and
CMake 3.31.6.

```sh
cd android
gradle assembleDebug
# android/app/build/outputs/apk/debug/app-debug.apk
```

The same build runs in CI: `.github/workflows/android.yml` installs the SDK
components, runs `tests/check_touch_keys.py`, builds the APK and uploads it as
the `gm8runner-android-native-debug` artifact. The checked-in configuration
currently targets `arm64-v8a`; add `armeabi-v7a`/`x86_64` to `abiFilters` for
older devices or emulators.

## Using it

1. Launch gm8runner, press **Добавить ZIP / EXE** and pick the game archive or
   the game executable. The file is copied into app-private storage, so the
   original document can be moved or the permission revoked afterwards.
2. Every imported game gets its own save directory and its own touch layout,
   both of which survive re-imports and game deletion.
3. Long-press a game in the launcher to delete it.

A ZIP archive may contain the game executable anywhere in its tree; the runtime
mounts the archive read-only and writes saves to the app-private directory given
by `--save-dir`. A standalone EXE is loaded from its copied file.

## Touch controls

The on-screen controller is enabled automatically on Android:

* left thumb pad plus four direction keys mapped to real virtual key codes;
* configurable buttons with a joystick and keyboard keys;
* **EDIT** opens the layout editor: drag controls, resize, and assign any
  keyboard key (including F1–F24, numpad, modifiers and navigation keys) to a
  button;
* the layout is saved to the per-game file passed with `--touch-layout`.
