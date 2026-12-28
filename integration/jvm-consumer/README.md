# JVM consumer of DateParser Kotlin

A small Kotlin/JVM application that uses **`io.github.alox1d:dateparser-kotlin:1.2.0` from Maven Central**. It has its own Gradle settings and uses the Kotlin JVM and application plugins. It requires **JDK 17-21**, with no Android SDK, Xcode, or local library publication. The repository supplies Gradle 8.13 through its wrapper.

## Run the examples

From the repository root:

```sh
./gradlew -p integration/jvm-consumer run --console=plain
```

In Windows PowerShell, replace `./gradlew` with `.\gradlew.bat`.

The examples use the fixed reference instant **`2026-07-03T10:15:00Z`** and print the timezone and numeric date order for each call. They cover English and Russian, named dates, a reminder with both range boundaries, timezone conversion, and explicit MDY/DMY interpretation. Ambiguous and unsupported inputs are labeled with `Expected: NO MATCH`; the example suite fails if a result disagrees with its expectation.

Recurring input such as `every 2 days` is displayed as a calendar interval, with its parser output. The application does not calculate a schedule, save reminders, or send notifications. A date without a time inherits the reference clock in the selected timezone. An explicit past date remains in the past.

## Compare a deadline with a timed reminder

At 5pm on December 31 in Los Angeles, these two titles resolve to the same instant. Only one asks for a time.

```sh
./gradlew -p integration/jvm-consumer run --console=plain \
  '-PdemoText=Pay rent tomorrow' \
  -PdemoReference=2027-01-01T01:00:00Z -PdemoTimeZone=America/Los_Angeles

./gradlew -p integration/jvm-consumer run --console=plain \
  '-PdemoText=Pay rent tomorrow 5pm' \
  -PdemoReference=2027-01-01T01:00:00Z -PdemoTimeZone=America/Los_Angeles
```

| Title | `hasExplicitTime` | Matched text (inclusive UTF-16 indices) |
| --- | --- | --- |
| Pay rent tomorrow | `false` | `[9..16] tomorrow` |
| Pay rent tomorrow 5pm | `true` | `[9..20] tomorrow 5pm` |

Both give a local deadline of **January 1, 2027**. The second explicitly requests 17:00, which is already January 2 in UTC (`2027-01-02T01:00:00Z`). Keep the local date for the deadline. For a single, non-repeating task, check `hasExplicitTime` before suggesting an alarm.

The demo calls `parseDetailed()` and prints each matching range separately. In `📅 Call TOMORROW Ana at 08:15am`, the ranges cover `TOMORROW` and `at 08:15am`. An editor can highlight both while leaving `Ana` untouched. Reparse after edits so the offsets refer to the current text.

## Try your own text

In `Call May on the 2nd of March 2027 at 5pm`, May is a name. The demo keeps `Call May` as the title and prints `UTF-16 [9..39] on the 2nd of March 2027 at 5pm`.

```sh
./gradlew -p integration/jvm-consumer run --console=plain \
  '-PdemoText=Call May on the 2nd of March 2027 at 5pm' \
  -PdemoReference=2026-11-27T14:00:00Z -PdemoTimeZone=UTC
```

From February 28 in a leap year, `Log in tomorrow` keeps `Log in` as the title and resolves to February 29 at 10:15 UTC.

```sh
./gradlew -p integration/jvm-consumer run --console=plain \
  '-PdemoText=Log in tomorrow' -PdemoReference=2024-02-28T10:15:00Z
```

You can also set a timezone or choose how to read a numeric date.

```sh
./gradlew -p integration/jvm-consumer run --console=plain \
  '-PdemoText=Meet on 4th July 2026 at 5 pm' \
  -PdemoTimeZone=Europe/Berlin \
  -PdemoReference=2026-07-03T10:15:00Z

./gradlew -p integration/jvm-consumer run --console=plain \
  -PdemoText=03/04/2026 -PdemoDateOrder=DMY
```

| Gradle property | Application option | Default / accepted values |
| --- | --- | --- |
| `demoText` | `--text` | Text to parse; omit all options to run the example suite |
| `demoDateOrder` | `--date-order` | `NONE` (default), `MDY`, `DMY`, or `YMD` |
| `demoReference` | `--reference` | `2026-07-03T10:15:00Z`; an ISO instant with an offset |
| `demoTimeZone` | `--time-zone` | `UTC`; a timezone ID such as `Europe/Berlin` |

`NONE` calls the parser without a numeric date-order override. An ambiguous slash date such as `03/04/2026` then produces no match. Set the order explicitly when you know the user's convention. Custom options require `demoText` / `--text`; they do not change the fixed example suite.

The same options can be passed directly to the application. Use either Gradle properties or `--args` for a run:

```sh
./gradlew -p integration/jvm-consumer run --args='--help' --console=plain
./gradlew -p integration/jvm-consumer run \
  --args='--text "Buy milk tomorrow at 7pm" --time-zone UTC' --console=plain
```

The application returns **0** for parsed input or a completed example suite, **1** for no match or an unexpected example result, and **2** for invalid arguments. Invalid date order, reference, and timezone values produce an actionable error. Under `gradlew run`, a nonzero application result appears as a failed Gradle task. Recurrence is a successful parse of metadata; it does not mean a reminder was scheduled.

## Verify the consumer

```sh
./gradlew -p integration/jvm-consumer test --console=plain
```

The tests exercise the actual published parser through this application's entry point: fixed references, English/Russian input, date order, range boundaries, timezone conversion, recurrence, no-match behavior, help, and invalid options. Dependency resolution for the application and tests uses only Maven Central; no `centralOnly` flag is needed.

## Use the parser from Java

In a Java application, add the JVM artifact from Maven Central. A standalone `build.gradle.kts` can use Gradle's `application` plugin by itself:

```kotlin
plugins { application }

repositories { mavenCentral() }

dependencies {
    implementation("io.github.alox1d:dateparser-kotlin-jvm:1.2.0")
}

application { mainClass.set("ReminderExample") }
```

In Maven, declare the dependency under `<dependencies>` in `pom.xml`.

```xml
<dependency>
  <groupId>io.github.alox1d</groupId>
  <artifactId>dateparser-kotlin-jvm</artifactId>
  <version>1.2.0</version>
</dependency>
```

Save the same Java example as `src/main/java/ReminderExample.java` for either build tool.

```java
import io.github.alox1d.dateparser.DateMatch;
import io.github.alox1d.dateparser.DateParser;
import io.github.alox1d.dateparser.ParseOptions;
import java.util.List;
import kotlin.time.Instant;
import kotlinx.datetime.TimeZone;

public class ReminderExample {
    public static void main(String[] args) {
        DateParser parser = new DateParser();
        Instant reference = Instant.Companion.parse("2026-07-03T10:15:00Z");
        TimeZone zone = TimeZone.Companion.of("UTC");
        List<DateMatch> matches = parser.parse(
            "Buy milk tomorrow at 7pm", reference, zone, new ParseOptions());

        for (DateMatch match : matches) {
            System.out.println(match.getRemainingText());
            System.out.println(match.getInstant());
        }
    }
}
```

Run the Gradle `run` task or `mvn compile exec:java -Dexec.mainClass=ReminderExample`. The example prints `Buy milk` and `2026-07-04T19:00:00Z`. An unresolved input gives an empty list. The JVM artifact also runs on Java 8. Use a JDK supported by your build tool.

This example is covered by the repository's [MIT license and author attribution](../../LICENSE).
