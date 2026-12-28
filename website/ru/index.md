---
title: DateParser Kotlin - Распознавание дат и времени из текста для KMP
description: Парсер дат и времени из текста для Kotlin Multiplatform. Работает локально. Русский и английский. Android, JVM и iOS.
---

# DateParser Kotlin

*Локальное распознавание дат и времени из текста для Kotlin Multiplatform.*

Русский и английский · Android, JVM и iOS.

[![Maven Central](https://img.shields.io/maven-central/v/io.github.alox1d/dateparser-kotlin?strategy=releaseProperty&style=for-the-badge&label=Maven%20Central&color=7928CA)](https://central.sonatype.com/artifact/io.github.alox1d/dateparser-kotlin)
[![CI main](https://img.shields.io/github/actions/workflow/status/Alox1d/dateparser-kotlin/ci.yml?branch=main&event=push&style=for-the-badge&label=CI%20main&color=7928CA)](https://github.com/Alox1d/dateparser-kotlin/actions/workflows/ci.yml?query=branch%3Amain%20event%3Apush)
[![MIT license](https://img.shields.io/github/license/Alox1d/dateparser-kotlin?style=for-the-badge&label=License&color=7928CA)](https://github.com/Alox1d/dateparser-kotlin/blob/main/LICENSE)
[![Featured on DevShelf](https://img.shields.io/badge/Featured%20on-DevShelf-7928CA?style=for-the-badge&logo=googlechrome&logoColor=white)](https://devshelf.ritualdev.in/tools/dateparser-kotlin.html)

[English](../en/index.md) | [Русский](../ru/index.md) | [Документация](https://alox1d.github.io/dateparser-kotlin/ru/)

Извлекает даты, время, диапазоны и интервалы повторения из напоминаний. Работает без аккаунта, API-ключа и сетевого сервиса.

[Последний релиз](https://github.com/Alox1d/dateparser-kotlin/releases/latest) · [Изменения](https://github.com/Alox1d/dateparser-kotlin/blob/main/CHANGELOG.md) · [Каталог Kotlin Multiplatform](https://klibs.io/project/Alox1d/dateparser-kotlin)

Статья о библиотеке вошла в [Kotlin Weekly #535](https://mailchi.mp/kotlinweekly/kotlin-weekly-535) от 1 ноября 2026: [практический пример напоминаний на KMP](https://alox1d.github.io/dateparser-kotlin/en/kmp-reminder-demo/) (EN).

**`Купить молоко завтра в 19:00` → `Купить молоко` + завтра, 19:00 в выбранном часовом поясе.**

## Как это выглядит

Введи фразу, проверь извлечённое название и время, затем добавь напоминание. Короткая запись работы Android Compose demo:

![Ввод Buy milk tomorrow at 7pm, проверка Buy milk на завтра в 19:00 и подтверждение в списке напоминаний](../assets/reminder-demo-framed.gif)

Демо хранит напоминания на время работы приложения и не отправляет уведомления.

## Подключение

Добавь `mavenCentral()` и зависимость в общий модуль:

```kotlin
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation("io.github.alox1d:dateparser-kotlin:1.2.0")
        }
    }
}
```

Те же координаты подходят для Kotlin/JVM и Android. Gradle автоматически выбирает артефакт нужной платформы.

В примерах используются Kotlin **2.3.20** и kotlinx-datetime **0.8.0**. [Пример из релиза 1.2.0](https://github.com/Alox1d/dateparser-kotlin/releases/tag/v1.2.0) также прошёл проверку на JVM с Kotlin 2.4.20 и 2.2.0. Для 2.2.0 добавь `@file:OptIn(kotlin.time.ExperimentalTime::class)` перед импортами. Компилятор Kotlin 2.0.21 не смог прочитать метаданные библиотеки.

## Использование

```kotlin
import io.github.alox1d.dateparser.DateParser
import kotlin.time.Instant
import kotlinx.datetime.TimeZone

val parser = DateParser()
val reference = Instant.parse("2024-02-28T10:15:00Z")
val matches = parser.parse(
    text = "купить через 5 часов",
    reference = reference,
    timeZone = TimeZone.UTC
)
val instant = matches.single().instant // 2024-02-28T15:15:00Z
```

`buy in 5 hours` даёт тот же результат. Android `Context` и предварительная инициализация не нужны. Явные время отсчёта и часовой пояс обеспечивают воспроизводимость. Если их не указать, внедрённый `Clock` (по умолчанию системный) читается один раз, используется системный часовой пояс. Точность результата - секунды; смещения в часах, минутах и секундах сохраняют долю секунды исходного времени.

## Запускаемый пример KMP

[Демо общего кода](https://github.com/Alox1d/dateparser-kotlin/blob/main/integration/consumer/README.md) и [практическая статья на английском](https://alox1d.github.io/dateparser-kotlin/en/kmp-reminder-demo/) используют библиотеку из Maven Central. Код предпросмотра напоминания находится в `commonMain`; он проверяется на JVM, Android и iOS.

```sh
./gradlew -p integration/consumer runDemo -PcentralOnly=true --console=plain
```

Показаны MDY/DMY, часовые пояса и границы диапазона. Для этого проекта нужны JDK 17-21 и Android SDK 35; запуск и нативные проверки описаны в README демо.

Для **JVM-проекта без Android SDK** есть независимый [JVM consumer](https://github.com/Alox1d/dateparser-kotlin/blob/main/integration/jvm-consumer/README.md):

```sh
./gradlew -p integration/jvm-consumer run --console=plain
./gradlew -p integration/jvm-consumer run --args='--help' --console=plain
```

Достаточно JDK 17-21. Демо получает библиотеку из Maven Central и показывает каждый распознанный фрагмент с его границами в UTF-16. [Сравни два напоминания](https://github.com/Alox1d/dateparser-kotlin/blob/main/integration/jvm-consumer/README.md#compare-a-deadline-with-a-timed-reminder), которые попадают на один и тот же момент. Флаг `hasExplicitTime` покажет, где пользователь сам указал время. Если совпадений нет, приложение возвращает ненулевой код. При ошибке в параметрах оно подскажет, что исправить.

[iOS-приложение на SwiftUI](https://github.com/Alox1d/dateparser-kotlin/blob/main/integration/ios-app/README.md) использует тот же Kotlin-код предпросмотра: ввод, редактирование названия и обеих границ, явное подтверждение, список на время работы приложения. На Mac с Apple Silicon и полным Xcode открой `integration/ios-app/DateParserDemo.xcodeproj`. Это пример с исходным кодом, который собирает локальный framework из опубликованной Kotlin-зависимости; отдельного распространяемого Swift-пакета он не добавляет.

## Английские даты для США и Европы

Поддерживаются оба порядка названия месяца и дня, сокращения месяцев и порядковые числительные. Примеры используют указанное выше время отсчёта и UTC:

| Вход | Результат |
| --- | --- |
| `December 31, 2026 at 5PM` / `31st Dec 2026 at 5 pm` | 2026-12-31 17:00:00 |
| `Call May on the 2nd of March 2027 at 5pm` | 2027-03-02 17:00:00, заголовок `Call May` |
| `2026-12-31` | 2026-12-31 10:15:00 |
| `13/04/2026` / `04/13/2026` | 2026-04-13 10:15:00 |
| `today` / `yesterday` | 2024-02-28 / 2024-02-27, часы из времени отсчёта |
| `Friday` / `on Friday` | 2024-03-01, часы из времени отсчёта |
| `next week` / `next month` | 2024-03-06 / 2024-03-28 |
| `in 1 month and 2 days` | 2024-03-30 10:15:00 |
| `every 1 month and 2 days` | Календарный интервал: 1 месяц и 2 дня |
| `tomorrow from 5PM to 8PM` | 2024-02-29 17:00:00 - 20:00:00 |

Парсер понимает и `2nd of March`, и `the 2nd of March`. Если год не указан, он берёт год исходного момента в выбранном часовом поясе, даже когда дата уже прошла. В `Call May 2nd March 2027` дата начинается с `2nd`, поэтому имя `May` остаётся в заголовке. Для `2th of March` и `31st of April at 5pm` парсер вернёт пустой список. Время можно задать как `5pm` или `17:00`.

Для неоднозначной числовой даты явно выбери порядок полей:

```kotlin
import io.github.alox1d.dateparser.DateOrder

val us = parser.parse("03/04/2026", DateOrder.MDY, reference, TimeZone.UTC)
// 4 марта 2026
val eu = parser.parse("03/04/2026", DateOrder.DMY, reference, TimeZone.UTC)
// 3 апреля 2026
```

Без `DateOrder` неоднозначные даты со слешами дают пустой результат. Однозначные даты со слешами и ISO распознаются автоматически. `DateOrder.YMD` задаёт год/месяц/день. Формат с точками сохраняет порядок день/месяц/год независимо от выбранного порядка слешей.

Русские примеры: `завтра`, `через 5 часов`, `29.02.2024`, `завтра с 17:30 до 20:00`, `каждый месяц`, `каждые 2 дня`. `in 5 hours` и `через 5 часов` дают один момент времени.

### Дни недели и первый день недели следующего месяца

`next Friday` означает ближайшую пятницу, причём текущая пятница пропускается.

Парсер также распознаёт `the first Monday of next month` для любого полного английского названия дня недели. `the` необязательно, допускаются `first` и `1st`, регистр не важен.

Расчёт начинается с первого числа следующего календарного месяца в заданном часовом поясе. При reference `2024-02-28T10:15:00Z` и UTC фраза `Pay rent on the first Monday of next month` даёт `2024-03-04T10:15:00Z` и оставляет название `Pay rent`. Явное `at 5PM` задаёт `17:00:00`; без времени сохраняются часы reference.

Это правило выбирает одну дату. Для дня недели можно указать только `first` или `1st`. Фразы `the second Monday of next month`, `the last Friday of next month` и `every first Monday of next month` дают пустой результат. В `2nd of March` число обозначает день месяца, поэтому парсер распознаёт такую дату.

## Результат и параметры

`DateMatch` неизменяемый:

- `targetDate`: вычисленные локальные дата и время, `LocalDateTime`.
- `instant`, `timeZone`: момент `kotlin.time.Instant` и использованный часовой пояс.
- `endDate`, `endInstant`: необязательная верхняя граница; `null`, если не задана.
- `recurrence`: необязательный `kotlinx.datetime.DateTimePeriod`; месяцы и годы остаются календарными единицами.
- `remainingText`: оставшийся текст напоминания по правилам алгоритма; это не диапазон позиций в исходной строке.
- `confidence`: сумма весов правил, не вероятность и не величина, ограниченная 100.

`ParseOptions(errorLimit = 1.0, minimumPrevalence = 50.0)` управляет нечётким сопоставлением и порогом правил. Допустимы `errorLimit` от 0 до 1 и `minimumPrevalence` от 0 до 100. Пустая строка или пробелы дают пустой список. Рабочее состояние каждого вызова независимо.

### Как подсветить дату в редакторе

С версии [1.1.0](https://github.com/Alox1d/dateparser-kotlin/releases/tag/v1.1.0) `parseDetailed()` возвращает границы фрагментов исходной строки, чтобы можно было подсветить дату и время в названии задачи.

Если в Буэнос-Айресе сейчас 08:15, фразы `Позвонить Ане завтра` и `Позвонить Ане завтра в 08:15` дают одинаковое местное время. Только во втором случае `hasExplicitTime` равен `true`. Обе перегрузки `parseDetailed` принимают те же аргументы, что и `parse`, включая вариант с `DateOrder`. Поле `DetailedDateMatch.match` содержит соответствующий `DateMatch`.

```kotlin
val input = "Позвонить Ане завтра в 08:15"
val reference = Instant.parse("2026-12-16T11:15:00Z")
val zone = TimeZone.of("America/Argentina/Buenos_Aires")
val preview = DateParser().parseDetailed(input, reference, zone).singleOrNull()
if (preview != null && preview.match.endDate == null && preview.match.recurrence == null) {
    val highlights = preview.matchedRanges.map { input.substring(it) } // [завтра в 08:15]
    val allDay = preview.hasExplicitDate && !preview.hasExplicitTime   // false
    val title = preview.matchedRanges.asReversed()
        .fold(input) { text, range -> text.removeRange(range) }.trim() // Позвонить Ане
}
```

- `matchedRanges` хранит упорядоченные непересекающиеся диапазоны внутри одного результата. Обе границы включены. Индексы отсчитываются в единицах UTF-16 в исходной строке. В `Call Ana tomorrow tomorrow` одно совпадение указывает на `9..16`, другое на `18..25`.
- Диапазоны разных результатов могут пересекаться или захватывать часть выражения. Пример пропускает строки с несколькими результатами через `singleOrNull()`. Проверяй и саму дату. В [1.1.1](https://github.com/Alox1d/dateparser-kotlin/releases/tag/v1.1.1) фраза `Log in tomorrow` задаёт следующий календарный день. Заголовок `Log in` сохраняется, а подсветка охватывает только `tomorrow`.
- Сначала покажи подсветку. После подтверждения проверь, что строка не изменилась, и удали выбранные фрагменты справа налево. Между ними могут оставаться слова заголовка. В `Turn on tomorrow` подсветка сохраняет `on`, хотя прежний `remainingText` равен `Turn`.
- Флаги учитывают обе границы интервала. В `через 2 дня` задана дата, в `через 2 часа` задано время. Сам период повторения не устанавливает ни один флаг. У `9am` только `hasExplicitTime` равен `true`. Приложение само решает, переносить ли прошедшее время на следующий день.

## Совместимость в 1.x

- Публичный контракт Kotlin версии 1.0 включает `DateParser` с двумя перегрузками `parse`, `DateMatch`, `ParseOptions` и три значения `DateOrder`. Сохраняются имена, типы и значения параметров по умолчанию. У двух исходных data class сохраняются поля конструктора и их порядок, в том числе в сгенерированных `copy` и деструктуризации.
- `parse` возвращает список из нуля или нескольких совпадений, доступный для чтения. Для воспроизводимого разбора при одинаковых правилах часового пояса передавай исходный момент и зону явно. Исходный момент должен преобразовываться в локальную дату и время в выбранной зоне. Совпадение содержит вычисленный момент и необязательные данные диапазона или повторения, которые приложение может показать и использовать.
- Документированные правила дат и времени покрыты регрессионными тестами. Исправления могут уточнять обработку ошибочного или частично распознанного текста. Порядок нескольких совпадений, точные оценки и формат остатка текста могут меняться вместе с правилами.
- Устаревший Android-фасад сохраняет документированные методы, модель и соглашения о нулевых значениях в серии 1.x. Совместимость зависимостей опирается на проверенные версии Kotlin и kotlinx-datetime ниже. Варианты iOS предназначены для потребителей Kotlin Multiplatform.

Перед выпуском на macOS с Xcode и Android SDK запускай `./gradlew :dateparser:checkKotlinAbi`. Команда сравнивает снимки ABI для JVM, Android и двух целей iOS. Перед обновлением снимков сначала проверь предлагаемое изменение API. Обновляй снимки отдельным запуском задачи `:dateparser:updateKotlinAbi`.

## Платформы и сборка

Целевые платформы: Android API 26+, JVM (Java 8+), iOS arm64 и симулятор на Apple Silicon. Зафиксированы Kotlin 2.3.20, kotlinx-datetime 0.8.0, AGP 8.13.2 и Gradle 8.13. Для сборки нужны JDK 17-21 и Android SDK 35. Для компиляции и тестов iOS дополнительно нужен полный Xcode на macOS; CI использует macOS arm64. Проверки опубликованных артефактов 1.0.0 прошли на Java 8 и Android 8 (API 26).

```sh
./gradlew :dateparser:jvmTest :dateparser:testAndroidHostTest :app:assembleDebug
./gradlew :dateparser:iosSimulatorArm64Test :dateparser:compileKotlinIosArm64
python3 scripts/generate_rules.py --check
```

Один общий набор поведенческих тестов выполняется на JVM, Android host и симуляторе iOS. Android host-тесты выполняются на JVM; передача события в календарь отдельно проверяется инструментальными тестами Android-примера. Подключение в общий Kotlin-код приложения iOS предусмотрено; отдельный выпуск Swift/XCFramework в эту версию не входит.

**Android API 24.** У опубликованного AAR задан `minSdk 26`. Экспериментальная сборка из исходников 1.0.0 с `minSdk 24` прошла 101 инструментационный тест публичного API и восемь проверок в минифицированном release-приложении на эмуляторе Android 7.0 (ARM64). В отдельном тестовом приложении использовался `coreLibraryDesugaring` с `desugar_jdk_libs:2.1.5`. Контрольная сборка без desugaring завершилась ошибкой при загрузке `java.time.ZoneOffset`. [Настройка desugaring](https://developer.android.com/studio/write/java8-support)

## Локальная разработка и проверка публикации

```sh
./gradlew :dateparser:publishKotlinMultiplatformPublicationToTestRepository :dateparser:publishJvmPublicationToTestRepository :dateparser:publishAndroidPublicationToTestRepository -PlocalPublication=true
./gradlew -p integration/consumer jvmTest testAndroidHostTest
```

Команда создаёт неподписанный тестовый Maven-репозиторий в `build/test-repository`. Отдельный KMP-потребитель разрешает настоящие metadata и платформенные артефакты. Для локального iOS-потребителя дополнительно выполни `:dateparser:publishAllPublicationsToTestRepository -PlocalPublication=true` на Mac с Xcode. Флаг локальной публикации нельзя использовать для выпуска в Central. См. [инструкцию публикации](https://github.com/Alox1d/dateparser-kotlin/blob/main/docs/PUBLISHING.ru.md).

## Подключение в проекте со старым kotlinx-datetime

DateParser использует `kotlin.time.Instant` и зависит от `kotlinx-datetime` 0.8.0. Если одна из зависимостей проекта собрана со старым классом `kotlinx.datetime.Instant`, обнови её до версии с `kotlin.time.Instant`. При принудительном выборе `0.7.1-0.6.x-compat` разбор относительной календарной даты вроде `in 1 month at 7pm` может завершиться ошибкой `NoSuchMethodError`.

В Kotlin/JVM-приложении команда `./gradlew dependencyInsight --dependency kotlinx-datetime --configuration runtimeClasspath` покажет выбранную версию. См. [руководство по миграции kotlinx-datetime](https://github.com/Kotlin/kotlinx-datetime/blob/v0.8.0/README.md#deprecation-of-instant).

## Переход со старой Android-версии

В общем коде используй `io.github.alox1d.dateparser.DateParser`. Устаревший Android-фасад `com.huawei.wordnote.domain.services.dateparser.ParsedDate` сохраняет `prepareParse`, `parseDate` и `valueOf`; вызов `prepareParse` теперь необязателен и не сохраняет Context. Фасад сохраняет `Calendar`, старое преобразование месяцев/лет в длительность от UTC epoch и **ноль как признак отсутствия даты окончания**. Для необязательных границ и календарных повторов используй общий API. Это совместимость точек входа по исходному коду, а не бинарная совместимость со старым AAR или поддержка всех прежних внутренних типов. Минимальный Android SDK повышен с 16 до 26.

## Ограничения

Неоднозначные или некорректные часы (`tomorrow at 7`, `tomorrow 7, please`, `tomorrow at 25`) дают пустой результат. Укажи `7pm` или `19:00`, либо предложи выбрать время вручную. Одна дата `tomorrow` по-прежнему наследует часы времени отсчёта.

Парсер распознаёт конкретные формы на русском и английском языках. Пропущенные поля обычно берутся из времени отсчёта. Например, `09:17` сохраняет исходные секунды. В записи с AM/PM пропущенные минуты и секунды равны нулю, поэтому `5PM` означает `17:00:00`, а `5:30PM` - `17:30:00`.

В версии 1.1.0 целый час с указанием части суток задаёт точное время. Если сейчас 10:47, то `завтра в 9 утра` даёт 09:00 следующего дня, а `завтра` - 10:47.

Время без даты автоматически не переносится в будущее. Правило часа 24 преобразует `24:30` в `00:30` следующего дня. День недели означает ближайшее наступление, включая сегодня. `next Friday` пропускает текущую пятницу.

Относительные часы, минуты и секунды означают прошедшее время; дни, месяцы и годы используют календарную арифметику часового пояса с ограничением последним днём месяца. `next week/month/year` означает сдвиг на одну календарную единицу. Интервал повторения должен быть положительным; он не заменяет планировщик. Явные дробные длительности вроде `через 1,5 часа` и `каждые 1,5 часа` отклоняются. Используй целые значения, например `через 90 минут` или `каждые 90 минут`.

Для повтора через день используй `every 2 days`. Фраза `every second day` возвращает пустой результат.

Окончание диапазона без даты наследует календарную дату начала. Дни недели в обеих границах вычисляются от исходной даты отсчёта. Если день недели окончания оказывается раньше начала, совпадение отклоняется. Более ранние часы окончания переносятся на следующий день; явно заданная дата окончания раньше начала отклоняется. Относительные смещения в качестве окончания диапазона пока отклоняются. DST разрешается по правилам kotlinx-datetime; обе локальные границы соответствуют итоговым моментам времени. Распознанная неоднозначная дата со слешами без выбора порядка или повреждённое время могут привести к отклонению всей строки. Другой некорректный или неподдерживаемый фрагмент может остаться рядом с верным совпадением. При фиксированной исходной дате `31.04` само по себе даёт пустой результат, а `tomorrow and 31.04` может распознаться как завтра с остатком `31.04`. `remainingText` сохраняет слова и регистр напоминания, но не воспроизводит исходник побайтово и не содержит позиций символов.

Для зон IANA конвертация использует базу часовых поясов, доступную `kotlinx-datetime` на платформе. При разных версиях базы одна и та же локальная дата и зона могут дать разные значения `instant`. При сравнении результатов на разных устройствах указывайте версию среды и базы часовых поясов.


## Android Compose demo напоминаний

В модуле `app` есть рабочий Compose-пример: поле для фразы, предварительный результат, редактирование названия и даты/времени, подтверждение и список напоминаний на время работы приложения. Для запуска: `./gradlew :app:installDebug` и открыть **DateParser** на устройстве или эмуляторе. Можно сразу нажать на английский или русский пример. Изменение исходной фразы закрывает предыдущий предпросмотр: новый результат нужно проверить заново. Уведомлений, БД и авторизации нет.

Реальные скриншоты на Android API 35:

| Распознанное напоминание | Исправлено и сохранено | Неоднозначное время |
| --- | --- | --- |
| ![Фраза распознана как Buy milk, 19:00](../assets/reminder-preview-framed.png) | ![Подтверждённое напоминание в списке на время работы приложения](../assets/reminder-saved-framed.png) | ![Неоднозначное время нужно уточнить перед сохранением](../assets/reminder-needs-review-framed.png) |

Для `Buy milk tomorrow at 7pm` показываются название `Buy milk` и дата со временем. Фразы `Remind me tomorow at 7`, `Buy milk tomorrow 7, please` и некорректный час `tomorrow at 25` теперь отклоняются: одиночные числа без точного формата времени не должны приводить к тихому наследованию часов reference. Уточните `7am`, `7pm` или `19:00`, либо выберите дату и время вручную. Одна дата `tomorrow` по-прежнему наследует время reference. Не сохраняйте результат без подтверждения пользователем.

Android-экран использует **тот же** `integration/consumer/src/commonMain/kotlin/ReminderDraft.kt`, что и независимый KMP consumer. Обе границы диапазона сохраняются в предпросмотре и списке, каждую можно изменить. Ручное локальное время проверяется на пропуски и повторения при переходах DST отдельно для начала и конца. Неизменённый результат парсера сохраняет точный исходный момент.

**Open in calendar** передаёт проверенные название, начало, конец и часовой пояс в редактор Android-календаря через `ACTION_INSERT`. Для одиночной даты пользователь явно выбирает 30 минут или час, затем при необходимости редактирует показанный конец. Конец должен быть позже начала. Окончательное сохранение или отмена происходят в приложении календаря; демо не запрашивает разрешения календаря и не планирует уведомления. Если подходящего приложения нет, проверенные данные остаются на экране с пояснением.

UI-проверки: [изменение фразы закрывает старый предпросмотр](https://github.com/Alox1d/dateparser-kotlin/blob/main/.maestro/reminder-review.yaml) и [подтверждение, русские и английские примеры, неоднозначный ввод](https://github.com/Alox1d/dateparser-kotlin/blob/main/.maestro/reminder-safety.yaml). Запускаются через Maestro на тестовом устройстве после установки демо.

[Сценарий календаря](https://github.com/Alox1d/dateparser-kotlin/blob/main/.maestro/calendar-flow.yaml) проверяет явный выбор длительности, диапазон и состояние без обработчика на тестовом устройстве без приложения календаря. [Инструментальные Android-тесты](https://github.com/Alox1d/dateparser-kotlin/blob/main/app/src/androidTest/java/com/example/dateparser/CalendarIntentTest.kt) проверяют action, URI и extras настоящего Intent. Запуск: `./gradlew :app:connectedDebugAndroidTest` с `ANDROID_SERIAL`, указывающим тестовое устройство. Эти проверки не сохраняют событие в другом приложении.

### Как фраза превращается в момент времени

При reference `2026-10-15T10:15:00Z` и `TimeZone.UTC` выражение `tomorrow at 5 pm` означает `2026-10-16T17:00:00Z`. Парсер вычисляет завтрашнюю календарную дату в заданном часовом поясе и устанавливает 17:00 по местному времени. В другом поясе UTC-момент будет иным; переходы летнего времени разрешаются правилами kotlinx-datetime. По языку текста часовой пояс не угадывается.

```kotlin
val reference = Instant.parse("2026-10-15T10:15:00Z")
val match = DateParser().parse("tomorrow at 5 pm", reference, TimeZone.UTC).single()
check(match.instant == Instant.parse("2026-10-16T17:00:00Z"))
val us = DateParser().parse("03/04/2026", DateOrder.MDY, reference, TimeZone.UTC)
val eu = DateParser().parse("03/04/2026", DateOrder.DMY, reference, TimeZone.UTC)
```

При `MDY` это 4 марта, при `DMY` 3 апреля. Без `DateOrder` неоднозначная дата не распознаётся. `confidence` является оценкой правил, а не вероятностью правильности.

## Лицензия

MIT. Copyright и текст разрешения сохранены в [LICENSE](https://github.com/Alox1d/dateparser-kotlin/blob/main/LICENSE), сведения об исходном проекте - в [THIRD_PARTY_NOTICES.md](https://github.com/Alox1d/dateparser-kotlin/blob/main/THIRD_PARTY_NOTICES.md). Исторические Android-исходники и тесты в `legacy/android` сохранены для сравнения и не собираются и не публикуются.
