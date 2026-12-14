# Third-party material

Everything listed here is used under a license compatible with GPL-3.0.

## Images

| File | Origin | License |
|---|---|---|
| `app/src/main/res/drawable/ic_add.xml` | "add" icon, [Material Icons](https://github.com/google/material-design-icons) by Google | Apache-2.0 |
| `app/src/main/res/drawable/ic_alarm.xml` | "alarm" icon, Material Icons by Google | Apache-2.0 |
| `app/src/main/res/drawable/ic_arrow_back.xml` | "arrow_back" icon, Material Icons by Google | Apache-2.0 |
| `app/src/main/res/drawable/ic_more_vert.xml` | "more_vert" icon, Material Icons by Google | Apache-2.0 |
| `app/src/main/res/drawable/ic_expand_more.xml` | "expand_more" icon, Material Icons by Google | Apache-2.0 |
| `app/src/main/res/drawable/ic_campaign.xml` | "campaign" icon, [Material Symbols](https://github.com/google/material-design-icons) (outlined) by Google | Apache-2.0 |
| `app/src/main/res/mipmap-*/ic_launcher*`, `values/ic_launcher_background.xml`, `docs/art/icon-source.jpg` | App icon: original artwork by the project author (Alberto) | GPL-3.0, same as the project |

## Sounds

None bundled. The alarm plays a sound from the device: the one chosen for it in the
system sound picker, or the default alarm sound set in the system settings (with the
default ringtone or notification sound as fallbacks).

## Libraries shipped in the app

| Library | License |
|---|---|
| AndroidX Core, Activity, Lifecycle (incl. ViewModel Compose), SavedState | Apache-2.0 |
| Jetpack Compose (Runtime, UI, Foundation, Animation, Material 3, tooling preview) | Apache-2.0 |
| AndroidX Room and SQLite (Room code generated at build time by KSP) | Apache-2.0 |
| AndroidX DataStore (Preferences) | Apache-2.0 |
| Protocol Buffers runtime, repackaged inside DataStore (`datastore-preferences-external-protobuf`) | BSD-3-Clause |
| Other AndroidX libraries pulled in by the above (annotation, arch-core, autofill, collection, concurrent, customview, emoji2, graphics, interpolator, navigationevent, profileinstaller, startup, tracing, versionedparcelable, window) | Apache-2.0 |
| Okio (used by DataStore) | Apache-2.0 |
| Kotlin standard library, kotlinx.coroutines, JetBrains annotations | Apache-2.0 |
| Guava `listenablefuture` (empty placeholder artifact), JSpecify annotations | Apache-2.0 |

Checked on 2026-12-13 against the `releaseRuntimeClasspath` dependency list and the
license entries in the libraries' Maven POM files.

## Build and test tools (not shipped in the app)

| Tool | License |
|---|---|
| Gradle and the Gradle wrapper | Apache-2.0 |
| Android Gradle Plugin, KSP, Room compiler | Apache-2.0 |
| JUnit 4 | EPL-1.0 |
| AndroidX Test (JUnit ext, Espresso), Compose UI Test, Room Testing (`androidx.room:room-testing`, checked 2026-12-14 in its Maven POM) | Apache-2.0 |
| kotlinx-coroutines-test | Apache-2.0 |
