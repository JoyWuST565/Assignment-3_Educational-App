# Strata

Strata is an Android field lab for first-year university students learning to read earthquake catalogues. Each exercise presents two records and asks the learner to identify the **larger magnitude**, **deeper origin** or **earlier UTC origin time**. Checking an answer reveals the correct record, the two measurements that decide the question and the scientific idea behind the comparison.

CP3406 Mobile Computing · Assignment 3 · Shuntong WU · 14772395

## Try a round

1. From **Field lab**, open a topic in **Reading guide** or select **Start practice**. The default three-question round draws from eight fictional teaching records and works offline.
2. Compare **Record A** and **Record B**. Select a card and tap **Check answer**. You can change your selection up to the point of checking it.
3. Read the feedback and continue. **Save and exit** allows an unfinished round to be resumed from Field lab. **Review last round** reopens the most recent completed round from the same screen.
4. Open **Progress** to see the number of completed rounds and how many answers were correct in each topic. Checked answers count immediately, including those in unfinished rounds.
5. In **Settings**, choose a three- or six-question round. To practise with measured earthquakes, enable the USGS source and tap **Refresh catalogue**. The next new round uses the downloaded catalogue. An active round keeps its original records and length.

Each block of three questions covers all three skills. Magnitude and depth are compared to one decimal place. Origin times are compared to the minute in UTC. Records tied at the visible precision cannot form a question for that topic.

## Data and learner privacy

The optional download requests the public USGS **M2.5+ past-day** GeoJSON feed. Strata reads the event ID, place, magnitude, UTC origin time and depth. It filters invalid or duplicate rows and accepts a replacement catalogue only if it can form questions in all three topics. The previous successful download remains usable after a failed refresh. The catalogue timestamp indicates when the device saved the data. The illustrative trace on Home is drawn by the app.

No account, location permission or API key is required. Refresh sends a normal HTTPS request to USGS, which can see network information such as an IP address. The request contains no answers or learner identifiers. Preferences, cached observations, round snapshots and answers live in the app's private Room database. **Clear learning history** deletes rounds and answers after confirmation. Android's **Clear storage** removes preferences and the catalogue as well.

[USGS GeoJSON field definitions](https://earthquake.usgs.gov/earthquakes/feed/v1.0/geojson.php) · [USGS earthquake magnitude and intensity](https://www.usgs.gov/programs/earthquake-hazards/earthquake-magnitude-energy-release-and-shaking-intensity) · [Feed used by Strata](https://earthquake.usgs.gov/earthquakes/feed/v1.0/summary/2.5_day.geojson)

## Build and run

Open the directory containing `settings.gradle.kts` in Android Studio. Use a Gradle JDK of 17 or 21, Android SDK Platform 36 and a device or emulator running Android 8.0 (API 26) or later. Let Gradle sync, select **app** and press **Run**. The first build requires access to Maven repositories. The Gradle wrapper pins Gradle 8.13.

From the project root on Windows PowerShell:

```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest
.\gradlew.bat connectedDebugAndroidTest
```

On macOS or Linux, use `./gradlew` for the same tasks. The connected tests need a running device visible to ADB. The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

The project passed 11 local JVM tests and 6 instrumented tests on an Android 17 (API 37) Pixel 8 emulator. The device tests cover the Compose learning flow and a file-backed Room database. A separate manual run completed a three-question round and fetched the public USGS feed.

## Implementation

| Area | Main files | Responsibility |
| --- | --- | --- |
| Application | `StrataApplication.kt`, `MainActivity.kt` | Construct the app-scoped Room database and repository, inject it into the ViewModel and host Compose. |
| Domain | `domain/Lab.kt`, `LessonPlanner.kt`, `PracticeCatalog.kt` | Define learning records, the repository contract and fictional observations. Generate a balanced, seeded set with an explanation for each answer. |
| Persistence | `data/StrataDatabase.kt`, `LabTables.kt`, `LabDao.kt`, `RoomLabRepository.kt` | Snapshot both cards at round creation. Accept only the first checked response in order. Group stored answers by topic to calculate statistics. |
| Network | `data/UsgsFeed.kt` | Request an HTTPS feed on the I/O dispatcher, enforce timeouts, decode GeoJSON and pass valid observations to the repository. |
| Presentation | `presentation/` | Collect repository flows in a lifecycle-aware UI. Navigate by round ID so an exercise can be restored from Room. |
| Screens | `ui/` | Material 3 home, activity, result, progress and settings screens, with a reading guide and responsive record layout. |
| Tests | `app/src/test/`, `app/src/androidTest/` | Exercise grading, data filtering, navigation, Room transactions, cache replacement and resume behaviour. |

Application Kotlin files are under `app/src/main/java/edu/jcu/strata/`. Room's generated schema is versioned under `app/schemas/`.
