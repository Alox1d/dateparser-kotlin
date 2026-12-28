---
title: DateParser Kotlin - Natural-language date and time parsing for KMP
description: Offline natural-language date and time parsing for Kotlin Multiplatform. English and Russian. Android, JVM and iOS.
---

# DateParser Kotlin

*Offline natural-language date and time parsing for Kotlin Multiplatform.*

English and Russian · Android, JVM and iOS.

[![Maven Central](https://img.shields.io/maven-central/v/io.github.alox1d/dateparser-kotlin?strategy=releaseProperty&style=for-the-badge&label=Maven%20Central&color=7928CA)](https://central.sonatype.com/artifact/io.github.alox1d/dateparser-kotlin)
[![CI main](https://img.shields.io/github/actions/workflow/status/Alox1d/dateparser-kotlin/ci.yml?branch=main&event=push&style=for-the-badge&label=CI%20main&color=7928CA)](https://github.com/Alox1d/dateparser-kotlin/actions/workflows/ci.yml?query=branch%3Amain%20event%3Apush)
[![MIT license](https://img.shields.io/github/license/Alox1d/dateparser-kotlin?style=for-the-badge&label=License&color=7928CA)](https://github.com/Alox1d/dateparser-kotlin/blob/main/LICENSE)
[![Featured on DevShelf](https://img.shields.io/badge/Featured%20on-DevShelf-7928CA?style=for-the-badge&logo=googlechrome&logoColor=white)](https://devshelf.ritualdev.in/tools/dateparser-kotlin.html)

[English](../en/index.md) | [Russian](../ru/index.md) | [Documentation](https://alox1d.github.io/dateparser-kotlin/en/)

Extract dates, times, ranges and recurrence periods from reminder text, without an account, API key or network service.

[Latest release](https://github.com/Alox1d/dateparser-kotlin/releases/latest) · [Release notes](https://github.com/Alox1d/dateparser-kotlin/blob/main/CHANGELOG.md) · [Kotlin Multiplatform libraries catalog](https://klibs.io/project/Alox1d/dateparser-kotlin)

Featured in [Kotlin Weekly #535](https://mailchi.mp/kotlinweekly/kotlin-weekly-535) (November 1, 2026): [offline KMP reminder walkthrough](https://alox1d.github.io/dateparser-kotlin/en/kmp-reminder-demo/).

**`Buy milk tomorrow at 7pm` → `Buy milk` + tomorrow, 19:00 in your chosen timezone.**

## See it in action

Type a phrase, review the extracted title and time, then add the reminder. A short recording of the Android Compose demo:

![Typing Buy milk tomorrow at 7pm, reviewing Buy milk for tomorrow at 19:00, and confirming it in the reminder list](../assets/reminder-demo-framed.gif)

The demo keeps reminders for the current session; it does not send notifications.

## Installation

Add `mavenCentral()` and the dependency to your shared module:

```kotlin
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation("io.github.alox1d:dateparser-kotlin:1.2.0")
        }
    }
}
```

The same coordinates work in a Kotlin/JVM or Android project. Gradle selects the platform artifact automatically.

The examples use Kotlin **2.3.20** and kotlinx-datetime **0.8.0**. The [1.2.0 example](https://github.com/Alox1d/dateparser-kotlin/releases/tag/v1.2.0) also ran on the JVM with Kotlin 2.4.20 and 2.2.0. For 2.2.0, add `@file:OptIn(kotlin.time.ExperimentalTime::class)` before the imports. Kotlin 2.0.21 could not read the library's Kotlin metadata.

## Usage

```kotlin
import io.github.alox1d.dateparser.DateParser
import kotlin.time.Instant
import kotlinx.datetime.TimeZone

val parser = DateParser()
val reference = Instant.parse("2024-02-28T10:15:00Z")
val matches = parser.parse(
    text = "buy in 5 hours",
    reference = reference,
    timeZone = TimeZone.UTC
)
val instant = matches.single().instant // 2024-02-28T15:15:00Z
```

The Russian phrase `купить через 5 часов` produces the same instant. No Android `Context` or initialization is required. Passing reference time and timezone makes parsing reproducible. If omitted, the injected `Clock` (system clock by default) is read once and the system timezone is used. Results have second precision except elapsed offsets, which preserve reference subsecond precision.

## Runnable KMP demo

[Try the shared reminder demo](https://github.com/Alox1d/dateparser-kotlin/blob/main/integration/consumer/README.md) or follow the [English KMP walkthrough](https://alox1d.github.io/dateparser-kotlin/en/kmp-reminder-demo/). The example resolves the library from Maven Central, keeps the preview in `commonMain`, and checks JVM, Android and iOS consumers.

```sh
./gradlew -p integration/consumer runDemo -PcentralOnly=true --console=plain
```

It shows US/European date order, timezones and a reminder range with a fixed reference. You can also provide your own phrase. Building this checked-in example requires JDK 17-21 and Android SDK 35; see the demo README for native checks.

For a **JVM-only project without Android SDK**, use the independent [JVM consumer](https://github.com/Alox1d/dateparser-kotlin/blob/main/integration/jvm-consumer/README.md):

```sh
./gradlew -p integration/jvm-consumer run --console=plain
./gradlew -p integration/jvm-consumer run --args='--help' --console=plain
```

It needs only JDK 17-21 and resolves the library from Maven Central. The demo prints each matched phrase with its UTF-16 range. [Compare two reminders](https://github.com/Alox1d/dateparser-kotlin/blob/main/integration/jvm-consumer/README.md#compare-a-deadline-with-a-timed-reminder) that resolve to the same instant and see how `hasExplicitTime` tells you which one includes a time. A custom no-match returns a nonzero application status. Invalid options produce an actionable error.

The [SwiftUI iOS host](https://github.com/Alox1d/dateparser-kotlin/blob/main/integration/ios-app/README.md) adds input, editable title/start/end, explicit confirmation and a session list on top of the same shared Kotlin preview. Open `integration/ios-app/DateParserDemo.xcodeproj` on an Apple Silicon Mac with full Xcode. This source example builds its own local framework from the published Kotlin dependency; it does not add a separately distributed Swift package.

## English dates for the US and Europe

Named dates work in either order, with full or abbreviated months and optional ordinals. These examples use the reference time above and UTC:

| Input | Result |
| --- | --- |
| `December 31, 2026 at 5PM` / `31st Dec 2026 at 5 pm` | 2026-12-31 17:00:00 |
| `Call May on the 2nd of March 2027 at 5pm` | 2027-03-02 17:00:00, title `Call May` |
| `2026-12-31` | 2026-12-31 10:15:00 |
| `13/04/2026` / `04/13/2026` | 2026-04-13 10:15:00 |
| `today` / `yesterday` | 2024-02-28 / 2024-02-27, same reference clock |
| `Friday` / `on Friday` | 2024-03-01, same reference clock |
| `next week` / `next month` | 2024-03-06 / 2024-03-28 |
| `in 1 month and 2 days` | 2024-03-30 10:15:00 |
| `every 1 month and 2 days` | Calendar interval: 1 month and 2 days |
| `tomorrow from 5PM to 8PM` | 2024-02-29 17:00:00 to 20:00:00 |
| `Buy milk, at 17:30!` | 2024-02-28 17:30:00; remainder `Buy milk` |

Both `2nd of March` and `the 2nd of March` work. If you omit the year, the parser uses the local year of the reference instant, even for a past date. In `Call May 2nd March 2027`, the complete date begins at `2nd`, so the name `May` stays in the title. Invalid forms such as `2th of March` and `31st of April at 5pm` return no match. Write `5pm` or `17:00` to specify the time.

For an ambiguous numeric date, choose the field order explicitly:

```kotlin
import io.github.alox1d.dateparser.DateOrder

val us = parser.parse("03/04/2026", DateOrder.MDY, reference, TimeZone.UTC)
// March 4, 2026
val eu = parser.parse("03/04/2026", DateOrder.DMY, reference, TimeZone.UTC)
// April 3, 2026
```

Without `DateOrder`, distinct ambiguous slash dates return no matches. Unambiguous slash dates and ISO dates are accepted automatically. `DateOrder.YMD` supports year/month/day slash dates. Dot dates retain the existing day/month/year convention, regardless of the selected slash order.

Russian examples include `завтра`, `через 5 часов`, `29.02.2024`, `завтра с 17:30 до 20:00`, `каждый месяц` and `каждые 2 дня`. English `in 5 hours` and Russian `через 5 часов` resolve to the same instant.

### Weekdays and the first weekday of next month

`next Friday` means the nearest Friday, skipping today when the reference is Friday.

The parser also recognizes `the first Monday of next month` and the corresponding form for any full weekday name (optional `the`; `first` or `1st`; case-insensitive).

The rule starts at day 1 of the next calendar month in the supplied timezone and selects the first requested weekday. For `2024-02-28T10:15:00Z` in UTC, `Pay rent on the first Monday of next month` resolves to `2024-03-04T10:15:00Z` with title `Pay rent`. An explicit `at 5PM` uses `17:00:00`; otherwise the reference clock is retained.

This rule selects a single date. Only `first` and `1st` are supported for weekday positions. Phrases such as `the second Monday of next month`, `the last Friday of next month` and `every first Monday of next month` return no match. In `2nd of March`, the number gives the day of the month, so the parser accepts it.

## Result and options

`DateMatch` is immutable:

- `targetDate`: resolved local `LocalDateTime`.
- `instant`, `timeZone`: resolved `kotlin.time.Instant` and the timezone used.
- `endDate`, `endInstant`: optional upper boundary; `null` when absent.
- `recurrence`: optional `kotlinx.datetime.DateTimePeriod`; months/years remain calendar units.
- `remainingText`: the rule engine's remaining reminder text, not a character-offset span.
- `confidence`: accumulated rule score, not a probability or a value limited to 100.

`ParseOptions(errorLimit = 1.0, minimumPrevalence = 50.0)` controls fuzzy matching and rule thresholds. `errorLimit` accepts 0..1; `minimumPrevalence` accepts 0..100. Blank text returns an empty list. Working state is independent per call.

### Highlight a date in an editor

Since [1.1.0](https://github.com/Alox1d/dateparser-kotlin/releases/tag/v1.1.0), `parseDetailed()` returns the original text ranges for highlighting a date or time in a task title.

At 08:15 in Buenos Aires, `Call Ana tomorrow` and `Call Ana tomorrow at 08:15am` resolve to the same local time. Only the second sets `hasExplicitTime`. Both `parseDetailed` overloads accept the same arguments as `parse`, including the optional choice of `DateOrder`. Each `DetailedDateMatch.match` holds the corresponding `DateMatch`.

```kotlin
val input = "Call Ana tomorrow at 08:15am"
val reference = Instant.parse("2026-12-16T11:15:00Z")
val zone = TimeZone.of("America/Argentina/Buenos_Aires")
val preview = DateParser().parseDetailed(input, reference, zone).singleOrNull()
if (preview != null && preview.match.endDate == null && preview.match.recurrence == null) {
    val highlights = preview.matchedRanges.map { input.substring(it) } // [tomorrow at 08:15am]
    val allDay = preview.hasExplicitDate && !preview.hasExplicitTime   // false
    val title = preview.matchedRanges.asReversed()
        .fold(input) { text, range -> text.removeRange(range) }.trim() // Call Ana
}
```

- `matchedRanges` contains ordered, non-overlapping, inclusive UTF-16 indices within each result. Use the exact input. In `Call Ana tomorrow tomorrow`, one result points to `9..16` and the other to `18..25`.
- Different results may overlap or cover partial expressions. The example skips ambiguous input with `singleOrNull()`. Check the resolved date too. In [1.1.1](https://github.com/Alox1d/dateparser-kotlin/releases/tag/v1.1.1), `Log in tomorrow` resolves to the next calendar day. The title stays `Log in` and only `tomorrow` is highlighted.
- Preview first and remove only the accepted ranges, right to left, after checking the input is unchanged. Title words can separate spans. In `Turn on tomorrow` the highlight preserves `on` even though the legacy `remainingText` is `Turn`.
- The flags count components supplied at either endpoint. Calendar offsets such as `in 2 days` supply a date, while `in 2 hours` supplies a time. A repeat interval alone sets neither flag. A bare `9am` sets only `hasExplicitTime`. The app decides whether a past clock time should roll forward.

## Compatibility in 1.x

- The 1.0 public Kotlin contract includes `DateParser` and both `parse` overloads, `DateMatch`, `ParseOptions`, and the three `DateOrder` entries. We preserve parameter names, types and defaults. The two original data classes keep their constructor fields and order, including their generated `copy` and destructuring functions.
- `parse` returns a read-only list of zero or more matches. Use an explicit reference instant and timezone for reproducible parsing with the same timezone rules. The reference must be convertible to a local date and time in that zone. Each match gives the resolved instant and optional range or recurrence data for the caller to review and use.
- Documented date and clock rules are covered by regression tests. Fixes may correct invalid or partial matches. The relative order of multiple matches, exact scores, and the formatting of the remaining text may change as rules improve.
- The deprecated Android facade keeps its documented entry points, model and zero sentinels in 1.x. Dependency compatibility follows the tested Kotlin and kotlinx-datetime versions below. iOS delivers Kotlin/Native variants for Kotlin Multiplatform consumers.

Run `./gradlew :dateparser:checkKotlinAbi` on macOS with Xcode and the Android SDK before releasing. It compares JVM, Android and both iOS ABI snapshots. Review a proposed API change before regenerating the snapshots with `:dateparser:updateKotlinAbi` in a separate Gradle invocation.

## Platforms and build

Targets: Android API 26+, JVM (Java 8+), iOS arm64 device and Apple Silicon simulator. Kotlin 2.3.20, kotlinx-datetime 0.8.0, AGP 8.13.2 and Gradle 8.13 are pinned. Building requires JDK 17-21 and Android SDK 35. iOS compilation/tests additionally require full Xcode on macOS; CI uses an arm64 macOS runner. Runtime smoke tests on the published 1.0.0 artifacts passed on Java 8 and Android 8 (API 26).

Run the relevant checks from the repository root:

- JVM behavior tests: `./gradlew :dateparser:jvmTest`.
- Android host tests: `./gradlew :dateparser:testAndroidHostTest`.
- Android demo build: `./gradlew :app:assembleDebug`.
- iOS simulator tests: `./gradlew :dateparser:iosSimulatorArm64Test`.
- iOS device compilation: `./gradlew :dateparser:compileKotlinIosArm64`.
- Generated rules: `python3 scripts/generate_rules.py --check`.

The same common behavior suite runs on JVM, Android host tests and iOS simulator. This is not Android device instrumentation coverage. Using the library in shared Kotlin iOS code is supported; a standalone Swift/XCFramework distribution is not part of this release.

**Android API 24.** The published AAR declares `minSdk 26`. An experimental local build from the 1.0.0 source with `minSdk 24` passed 101 instrumented public API tests and eight checks in a minified release app on an ARM64 Android 7.0 emulator. The separate test app used `coreLibraryDesugaring` with `desugar_jdk_libs:2.1.5`. Its control build without desugaring failed at runtime when loading `java.time.ZoneOffset`. [Android desugaring setup](https://developer.android.com/studio/write/java8-support)

## Local development and publication checks

Run these commands from the repository root:

- Root metadata: `./gradlew :dateparser:publishKotlinMultiplatformPublicationToTestRepository -PlocalPublication=true`.
- JVM artifact: `./gradlew :dateparser:publishJvmPublicationToTestRepository -PlocalPublication=true`.
- Android artifact: `./gradlew :dateparser:publishAndroidPublicationToTestRepository -PlocalPublication=true`.
- Consumer verification: `./gradlew -p integration/consumer jvmTest testAndroidHostTest`.

This writes an unsigned test Maven repository to `build/test-repository`. A separate KMP consumer resolves the real root metadata and platform artifacts. For a local iOS consumer, also run `:dateparser:publishAllPublicationsToTestRepository -PlocalPublication=true` on a Mac with Xcode. Do not use the local-publication flag for Central releases. See [publishing instructions](https://github.com/Alox1d/dateparser-kotlin/blob/main/docs/PUBLISHING.md).

## Integrating with older kotlinx-datetime code

DateParser uses `kotlin.time.Instant` and depends on `kotlinx-datetime` 0.8.0. If an existing dependency was compiled against the older `kotlinx.datetime.Instant` class, update that dependency to a release using `kotlin.time.Instant`. Forcing `0.7.1-0.6.x-compat` can cause a runtime `NoSuchMethodError` when DateParser resolves a relative calendar date such as `in 1 month at 7pm`.

In a Kotlin/JVM app, `./gradlew dependencyInsight --dependency kotlinx-datetime --configuration runtimeClasspath` shows the selected version. See the [kotlinx-datetime migration guide](https://github.com/Kotlin/kotlinx-datetime/blob/v0.8.0/README.md#deprecation-of-instant).

## Migration from the Android-only port

Use `io.github.alox1d.dateparser.DateParser` from shared code. The deprecated Android-only `com.huawei.wordnote.domain.services.dateparser.ParsedDate` facade retains `prepareParse`, `parseDate` and `valueOf`; `prepareParse` is now optional and retains no Context. It retains `Calendar`, the old UTC-epoch month/year duration convention and a **zero sentinel for an absent end date**. Prefer the common API for nullable boundaries and calendar recurrence. This is entry-point compatibility, not binary compatibility with old AARs or compatibility with every historical internal helper/type. Android minimum SDK rises from 16 to 26.

## Limits

Bare or invalid hours such as `tomorrow at 7`, `tomorrow 7, please` and `tomorrow at 25` return no matches. Use `7pm` or `19:00`, or ask the user to choose a time. A date-only phrase such as `tomorrow` still inherits the reference clock.

The parser recognizes specific English and Russian forms. Missing fields normally inherit the reference. For example, `09:17` keeps the reference seconds. AM/PM clocks fill missing minutes and seconds with zero, so `5PM` means `17:00:00` and `5:30PM` means `17:30:00`.

In 1.1.0, a Russian phrase such as `9 утра` also sets minutes and seconds to zero. At 10:47, `завтра в 9 утра` gives 09:00 tomorrow and `завтра` gives 10:47 tomorrow.

A bare clock is not automatically moved into the future. The hour-24 rule normalizes `24:30` to next-day `00:30`. Weekdays mean the nearest occurrence, including today. `next Friday` skips a current Friday.

Relative hours/minutes/seconds are elapsed time; relative days/months/years use calendar arithmetic in the selected timezone, including month-end clamping. `next week/month/year` means a one-unit calendar offset from the reference. Recurrence must be positive and describes an interval, rather than a complete schedule. The parser rejects explicit fractional amounts such as `in 1.5 hours` or `every 1.5 hours`. Use a whole amount such as `in 90 minutes` or `every 90 minutes`.

Use `every 2 days` for alternate days. `every second day` returns no match.

A range end with no date inherits the start's calendar date. A named weekday at either end uses the original reference date, and an end weekday earlier than the start gives no match. An earlier end clock rolls to the next day; inverted explicit dates return no match. Relative offsets used as range ends are currently rejected. Explicit DST gaps/overlaps follow kotlinx-datetime resolution rules, and both local boundaries reflect the resolved instants. Recognized ambiguous slash dates without a date order and recognized malformed clock tokens can reject the entire input. Other invalid or unsupported text can remain alongside a valid match. With a fixed reference, `31.04` alone yields no match, while `tomorrow and 31.04` can resolve tomorrow and leave `31.04` in the remaining text. `remainingText` preserves reminder words and case, but is not a byte-for-byte reconstruction or a source span.

IANA time-zone conversions use the rules available to `kotlinx-datetime` on the platform. Runtimes with different time-zone data can return different `instant` values for the same local date and zone. Record the runtime and time-zone data version when comparing results across devices.


## Android Compose reminder demo

The checked-in `app` module contains an interactive Compose reminder prototype. Run `./gradlew :app:installDebug` with an Android device or emulator, then open **DateParser**. Enter `Buy milk tomorrow at 7pm`, preview the extracted title and date, correct either field using the title editor/date/time pickers, and explicitly add the reminder to a session-only list. Tap an English or Russian example to try it immediately. Editing the input clears the previous preview, so it must be reviewed again. No notifications, account, or database are involved.

Real screenshots on Android API 35:

| Parsed reminder | Edited and saved | Ambiguous time: manual review |
| --- | --- | --- |
| ![Natural-language reminder parsed as Buy milk at 19:00](../assets/reminder-preview-framed.png) | ![Confirmed reminder in the session-only list](../assets/reminder-saved-framed.png) | ![Ambiguous time requires clarification before saving](../assets/reminder-needs-review-framed.png) |

For ambiguous wording such as `Remind me tomorow at 7`, `Buy milk tomorrow 7, please`, or an invalid bare hour such as `tomorrow at 25`, the library rejects the unresolved time instead of quietly scheduling at the reference hour. Supply `7am`, `7pm`, or `19:00`, or select a date and time manually in the demo. A date-only expression such as `tomorrow` still inherits the reference time by design. The preview is always for review; a rule score is not a probability.

The Android screen compiles the **same** `integration/consumer/src/commonMain/kotlin/ReminderDraft.kt` source as the standalone KMP consumer. Parsed ranges keep both editable endpoints in the preview and session list. Manually chosen local times are validated for DST gaps and overlaps independently at each endpoint; an unchanged parsed instant retains its exact value.

**Open in calendar** passes the reviewed title, start, end and timezone to an Android calendar editor with `ACTION_INSERT`. For a single instant, explicitly choose 30 minutes or 1 hour, then adjust the displayed end if needed. End must be after start. The calendar app owns the final Save/Cancel action; the demo requests no calendar permission and schedules no notifications. If there is no calendar handler, the reviewed details remain on screen with an explanatory message.

UI regression flows: [editing invalidates the preview](https://github.com/Alox1d/dateparser-kotlin/blob/main/.maestro/reminder-review.yaml) and [review, confirmation and ambiguous input](https://github.com/Alox1d/dateparser-kotlin/blob/main/.maestro/reminder-safety.yaml). Run them with Maestro on a test device after installing the demo.

The [calendar flow](https://github.com/Alox1d/dateparser-kotlin/blob/main/.maestro/calendar-flow.yaml) covers explicit duration, ranges and the missing-handler state on a test device without a calendar app. [Android instrumentation tests](https://github.com/Alox1d/dateparser-kotlin/blob/main/app/src/androidTest/java/com/example/dateparser/CalendarIntentTest.kt) check the actual Intent action, URI and extras; run `./gradlew :app:connectedDebugAndroidTest` with `ANDROID_SERIAL` set to your test device. These checks do not save an event in another app.

### How a phrase becomes an instant

The caller fixes a reference instant and timezone. With `2026-10-15T10:15:00Z` and `TimeZone.UTC`, `tomorrow at 5 pm` means the following calendar date at 17:00 UTC: `2026-10-16T17:00:00Z`. In a different timezone the same local phrase may represent a different instant; daylight-saving gaps and overlaps use kotlinx-datetime's resolution policy. The parser does not guess the user's geographic timezone.

```kotlin
val reference = Instant.parse("2026-10-15T10:15:00Z")
val match = DateParser().parse("tomorrow at 5 pm", reference, TimeZone.UTC).single()
check(match.instant == Instant.parse("2026-10-16T17:00:00Z"))
val us = DateParser().parse("03/04/2026", DateOrder.MDY, reference, TimeZone.UTC)
val europe = DateParser().parse("03/04/2026", DateOrder.DMY, reference, TimeZone.UTC)
```

The slash date denotes March 4 with `MDY` and April 3 with `DMY`. Without a selected order, ambiguous slash dates return no match. Never store a reminder without reviewing a partial or ambiguous parse.

## License

MIT. See [LICENSE](https://github.com/Alox1d/dateparser-kotlin/blob/main/LICENSE) for the copyright and permission text and [THIRD_PARTY_NOTICES.md](https://github.com/Alox1d/dateparser-kotlin/blob/main/THIRD_PARTY_NOTICES.md) for upstream attribution. Historical Android sources and tests in `legacy/android` are retained for comparison and are not built or published.
