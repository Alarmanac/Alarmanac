# Contributing to Alarmanac

Thanks for your interest! Alarmanac is a small project; issues and pull requests
are welcome.

## Ground rules

- Code, comments, commit messages and documentation are in English.
- No `INTERNET` permission, no Google Play Services, Firebase, analytics or ads.
- New libraries need a license compatible with GPL-3.0 (Apache-2.0, MIT, BSD, LGPL)
  and an entry in [THIRD_PARTY.md](THIRD_PARTY.md). Images and sounds must be original
  or properly licensed, and listed there too.
- Keep changes small: one feature or fix per pull request, small commits with clear
  messages.

## Build and test

See [README.md](README.md#building). Before opening a pull request, these must pass:

```
./gradlew assembleDebug
./gradlew test
./gradlew lint
```

If you touch alarms, ringing or permissions, please also try the change on a real
device and describe what you checked.

## Code layout

Kotlin, Jetpack Compose and Material 3. Compose UI -> ViewModel -> Repository -> Room,
with no business logic in composables. Packages under `io.github.alarmanac.app`:
`data/`, `alarm/`, `calendar/`, `speech/`, `ui/`.

## Adding a translation

1. Copy `app/src/main/res/values/strings.xml` to `app/src/main/res/values-xx/strings.xml`
   (`xx` = language code) and translate the texts. Keep the names, placeholders such
   as `%1$s` and the `plurals` structure.
2. Add the language to `app/src/main/res/xml/locales_config.xml`.
3. Do not build sentences by joining translated pieces: add a full string with
   placeholders instead.
