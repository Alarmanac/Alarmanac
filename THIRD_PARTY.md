# Third-party material

Everything listed here is used under a license compatible with GPL-3.0.

## Images

| File | Origin | License |
|---|---|---|
| `app/src/main/res/drawable/ic_add.xml` | "add" icon, [Material Icons](https://github.com/google/material-design-icons) by Google | Apache-2.0 |
| `app/src/main/res/drawable/ic_alarm.xml` | "alarm" icon, Material Icons by Google | Apache-2.0 |
| `app/src/main/res/drawable/ic_arrow_back.xml` | "arrow_back" icon, Material Icons by Google | Apache-2.0 |
| `app/src/main/res/drawable/ic_more_vert.xml` | "more_vert" icon, Material Icons by Google | Apache-2.0 |
| `app/src/main/res/mipmap-*/ic_launcher*`, `drawable/ic_launcher_*` | Default launcher icon from the Android Studio project template (placeholder, to be replaced by an original logo) | Apache-2.0 |

## Sounds

None bundled. The alarm plays the device's own default alarm sound (with the default
ringtone or notification sound as fallbacks), chosen by the user in the system settings.

## Libraries shipped in the app

| Library | License |
|---|---|
| AndroidX Core, Activity, Lifecycle (incl. ViewModel Compose) | Apache-2.0 |
| Jetpack Compose (UI, Material 3, tooling preview) | Apache-2.0 |
| AndroidX Room | Apache-2.0 |
| AndroidX DataStore (Preferences), with Okio | Apache-2.0 |
| Protocol Buffers runtime, repackaged inside DataStore (`datastore-preferences-external-protobuf`) | BSD-3-Clause |
| Kotlin standard library, kotlinx.coroutines | Apache-2.0 |

## Build and test tools (not shipped in the app)

| Tool | License |
|---|---|
| Gradle and the Gradle wrapper | Apache-2.0 |
| Android Gradle Plugin, KSP, Room compiler | Apache-2.0 |
| JUnit 4 | EPL-1.0 |
| AndroidX Test (JUnit ext, Espresso), Compose UI Test | Apache-2.0 |
| kotlinx-coroutines-test | Apache-2.0 |
