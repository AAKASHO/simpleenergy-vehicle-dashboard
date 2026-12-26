# Vehicle Dashboard

A two-screen Android app: a list of vehicles and a details screen for each one.
Data comes from a fake API that is slow and sometimes fails, so that loading,
error and retry behaviour can be seen.

## Build and run

Requirements: Android Studio with JDK 17 or newer and Android SDK platform 37.
The app runs on Android 8.0 (API 26) and above.

- **Android Studio:** open this folder, wait for Gradle sync, press Run.
- **Command line** (with a device or emulator connected):

```bash
./gradlew installDebug
```

Run the unit tests:

```bash
./gradlew testDebugUnitTest
```

### Seeing the different states

The fake server fails 20% of requests and returns an empty list 10% of the time.
To force a state, change the rates in `di/DataModule.kt`:

| To see | Use |
|---|---|
| Errors (timeout or no network) | `FakeApiConfig(failureRate = 1.0)` |
| Empty list | `FakeApiConfig(failureRate = 0.0, emptyListRate = 1.0)` |
| Longer loading | `FakeApiConfig(delayMillis = 5_000)` |
| Failed refresh | Keep the defaults and tap Refresh a few times |

## Architecture

One app module with three layers. `ui` and `data` both depend on `domain`;
`domain` depends on neither and has no Android imports.

```
ui      Compose screen -> ViewModel
                              |
domain                     UseCase -> VehicleRepository (interface)
                                              ^
data                              VehicleRepositoryImpl -> VehicleRemoteDataSource
```

Data flows one way: screens send events up to a ViewModel, and the ViewModel
publishes a single `StateFlow<UiState>` that the screen renders.

| Folder | Contents |
|---|---|
| `domain` | `Vehicle`, `DataResult`, repository interface, two use cases |
| `data` | DTO, mapper, fake data source, repository implementation |
| `ui` | One ViewModel, UiState and screen per destination, navigation |
| `di` | Hilt modules |

### Design decisions

- **Errors are values.** `VehicleRepositoryImpl` is the only place that catches
  exceptions. It returns `DataResult.Error` with a small `DataError` enum, and the
  UI turns that into text. `CancellationException` is re-thrown so that
  coroutine cancellation keeps working.
- **Bad data is not guessed.** Missing or impossible readings (negative speed,
  battery above 100%) become `null` and show as a dash. A record without an id is
  dropped because it could not be opened. A missing connectivity status shows as
  "Unknown". If two records share an id, only the first is kept.
- **A failed refresh keeps the old data.** The details state stays `Success` and
  carries a `refreshError`, shown as a short message above the button.
- **Rotation does not reload.** ViewModels load in `init` and survive the
  Activity being recreated. The vehicle id comes from `SavedStateHandle`.
- **No duplicate requests.** A second Refresh or Retry is ignored while one is
  running.
- **Memory leaks.** ViewModels hold no `Context` or views, coroutines run in
  `viewModelScope`, and state is collected with `collectAsStateWithLifecycle`.
  LeakCanary is included in debug builds only.
- **Use cases are thin on purpose.** They only forward to the repository today,
  and give business rules a place to go without changing the ViewModels.

## Tests

JVM unit tests, no device needed:

- ViewModels: success, empty, error, retry, refresh that succeeds or fails, and
  ignored duplicate requests, using a fake repository and `StandardTestDispatcher`.
- Mapper: valid data, missing fields, impossible values, unreadable timestamp.
- Repository: each exception type, unknown id, cancellation.
- Fake data source and value formatting.

## Assumptions

- "Online/offline" describes the vehicle's connection, as reported by the server,
  not the phone's.
- Speed, range and odometer are whole numbers in kilometres or km/h.
- The API sends timestamps as ISO-8601 UTC; they are shown in the phone's time zone.

## Limitations

- **The API is fake.** No HTTP or JSON parsing happens, and network errors are
  simulated, so turning on airplane mode has no effect. A Retrofit implementation
  of `VehicleRemoteDataSource` would replace the fake without touching other layers.
- **No local cache.** Old data is kept only in memory. After the app process is
  killed, it loads again. A Room cache in the repository would fix this.
- **The list does not refresh** once loaded, so it can be older than the details
  screen. Pull-to-refresh would be the next addition.
- No UI tests, dark theme or translations. Units are not localised.
