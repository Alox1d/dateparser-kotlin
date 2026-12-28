# Changelog

## 1.2.0 - 2026-12-28

- Recognize English dates such as `2nd of March` and `the 21st of Jan`. In `Call May on the 2nd of March 2027 at 5pm`, the title is `Call May` and the reminder is on March 2 at 17:00. With no year, the parser uses the local reference year, even when the date has passed.
- Keep a name such as `May` in the title when a day-first date follows it, including `Call May 2nd March 2027`. Reject invalid ordinals and impossible dates such as `31st of April at 5pm` without creating a reminder from the clock alone.

## 1.1.1 - 2026-12-21

- Keep `in` in the title of `Log in tomorrow`. Both `parse()` and `parseDetailed()` now return the next calendar day. The editor highlights only `tomorrow`. The same fix applies to `Check in today` and `Signed in yesterday`. Delays such as `in 2 days` and `after tomorrow` keep their meaning.

## 1.1.0 - 2026-12-18

- Add [`parseDetailed()`](https://github.com/Alox1d/dateparser-kotlin/issues/51) for editors that highlight dates or distinguish an all-day task from a supplied clock time. `DetailedDateMatch` pairs each existing `DateMatch` with inclusive ranges in the original text and explicit date and time flags. Both `parse()` signatures are unchanged.
- Fix [Russian whole hours](https://github.com/Alox1d/dateparser-kotlin/issues/54) such as `завтра в 9 утра`. At 10:47:36 this phrase now resolves to 09:00:00 the next day. A date alone still inherits the reference clock. In `каждые 2 дня в 9 часов 20 минут утра`, the 20 minutes set the clock time and the interval stays at two days.

## 1.0.1 - 2026-12-15

- Combine repeated units within a single relative expression. `in 1 week and 2 days` now returns one match, and `через 1 месяц 2 месяца` adds three months without throwing. Separate reminders still produce separate matches.
- Reject malformed colon clocks after recognized calendar days and in ranges with a dated endpoint. Inputs such as `завтра −19:00` and `from Friday at 19:00 to −03:00` now return no matches instead of a partial reminder. Signed AM/PM times with a Unicode minus are rejected too.
- Add regression tests for 30-minute daylight saving transitions on Lord Howe Island. Public API signatures and platform requirements are unchanged.

## 1.0.0 - 2026-12-08

- Define the 1.x compatibility contract and add binary API snapshots for JVM, Android and iOS.
- Resolve English and Russian weekday ranges across month and year boundaries. Preserve the start clock for a weekday end without its own clock and reject invalid or inverted boundaries.
- Reject abbreviated dotted years, signed or abbreviated comma-delimited years in English named dates, and invalid explicit colon clocks in ranges or next to calendar dates. Preserve separate ISO/YMD dates after English dates, validate yearless leap-day range boundaries, and recognize Unicode spaces and minus signs.
- Support four-digit duration counts. Reject fractional and ambiguous ordinal recurrences and relative periods that exceed the supported numeric range.
- Reduce work and temporary allocations in fuzzy rule matching and reuse compiled context separators.
- Preserve the Android demo's draft and session reminders across Activity recreation. Add an on-device regression test.
- Expand JVM/Java examples and document Kotlin dependency compatibility, date-order limits and platform timezone data.

## 0.1.4 - 2026-11-14

- Reject abbreviated slash-date years such as `13/04/26` instead of interpreting them as AD 26. Four-digit years and supported dates without a year remain available; no century is guessed.
- Reject out-of-range explicit English colon clocks such as `tomorrow at 25:00` and `tomorrow at 19:61` instead of falling back to a partial date match.
- Validate complete cue-attached colon-clock tokens, including overlong fields, trailing colons and extra sections. Valid clocks and the existing `24:30` rollover remain supported.
- Add shared regressions for these cases. Public API signatures and platform requirements are unchanged; unsupported temporal qualifiers still require caller review.
- Expand the runnable examples with a standalone JVM consumer, a SwiftUI host and a reviewed Android calendar handoff, plus updated demo media and CI coverage.

## 0.1.3

- Reject unresolved bare hours in expressions such as `tomorrow at 7`, `Buy milk tomorrow 7`, `2026-10-18 at 7`, `tomorrow at 25`, and `tomorrow 7, please` instead of silently inheriting the reference clock; explicit `7pm` and `19:00` still work.
- Keep emoji-adjacent unsupported hours consistent between JVM and Kotlin/Native.
- Add a runnable Compose reminder editor and confirmation list, using the same shared KMP reminder draft as the independent consumer.
- Add verified Android emulator screenshots, document partial matches and DST behavior in English/Russian, and clarify Android API 24 support requirements. The public API and Android API 26 minimum remain unchanged.

## 0.1.2

- Add `the first Monday of next month` for every full English weekday name, with optional `the` and `first`/`1st`. Resolve from the first day of the next calendar month in the reference timezone.
- Preserve the reference clock and reminder title, with explicit AM/PM support; prevent month names such as May in titles from capturing the generated date.
- Reject recognized unsupported ordinal and recurring variants of this form instead of returning partial weekday/month matches.
- Add eight shared regression tests for weekday coverage, month/year boundaries, timezone-local month selection, clocks, titles and existing `next Friday` behavior. Add a published-artifact consumer regression.
- Update English/Russian documentation, the KMP walkthrough and runnable consumer to 0.1.2. Public API and platform requirements remain unchanged.

## 0.1.1

- Add English named dates in US and European order, month abbreviations, ordinals and four-digit years; ISO and slash dates with explicit `DateOrder` for ambiguous inputs.
- Recognize attached/spaced AM/PM, `today`, `yesterday`, bare weekdays and `next week/month/year`. Explicit AM/PM clocks now zero omitted minutes and seconds.
- Keep compound duration and recurrence expressions together while preserving independent expressions and reminder words.
- Fix range end calendar inheritance, overnight clocks and DST boundary consistency. Reject inverted explicit ranges and unsupported relative range ends.
- Fix reminder text around separators and punctuation on numeric tokens; scope relative offsets to their owning dates.
- Reject non-positive recurrence and add shared regression tests plus separate JVM, Android and iOS published-artifact consumer checks.
- Preserve existing `DateParser.parse`, `ParseOptions` and `DateMatch` signatures. Android API26+, JVM Java8+ and KMP iOS targets remain supported.

## 0.1.0

- Initial Maven Central release with offline English/Russian parsing, Kotlin Multiplatform targets, immutable results, calendar recurrence and bilingual documentation.
