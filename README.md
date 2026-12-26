# Vehicle Dashboard

A two-screen Android app: a list of vehicles and a details screen for each one.
Data comes through Retrofit from a mock REST API that is slow and sometimes fails. Vehicles are
cached in a Room database, so saved data shows at once and stays on screen when
the network does not.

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

The mock server fails 20% of requests. It can also return an empty list, which is
off by default because it clears the saved vehicles. To force a state, change the rates in `di/DataModule.kt`:

| To see | Use |
|---|---|
| Errors (timeout or no network) | `MockApiConfig(failureRate = 1.0)` |
| Empty list | `MockApiConfig(failureRate = 0.0, emptyListRate = 1.0)` |
| Longer loading | `MockApiConfig(delayMillis = 5_000)` |
| Failed refresh | Keep the defaults and tap Refresh a few times |

Saved vehicles are shown even when requests fail, so clear the app's storage
first to see the full-screen error.

To see offline behaviour, load the list once, turn on airplane mode and reopen
the app: the saved vehicles appear with a "No network connection" message.

## Architecture

One app module with three layers. `ui` and `data` both depend on `domain`;
`domain` depends on neither and has no Android imports.

```
ui      Compose screen -> ViewModel
                              |
domain                     UseCase -> VehicleRepository (interface)
                                              ^
data                              VehicleRepositoryImpl -> VehicleRemoteDataSource -> VehicleApi (Retrofit)
                                              |
                                        Room (source of truth)
```

The screens only read what is in the database. A refresh writes the server's
answer into the database, and the screen updates from the `Flow`. Each ViewModel
combines that data with the state of the latest request into one
`StateFlow<UiState>`.

| Folder | Contents |
|---|---|
| `domain` | `Vehicle`, `DataResult`, repository interface, use cases |
| `data` | DTO and mapper, Retrofit API, mock server, Room database, repository implementation |
| `ui` | One ViewModel, UiState and screen per destination, navigation, theme |
| `di` | Hilt modules |

### Design decisions

- **The mock is at the network boundary.** Requests go through Retrofit and OkHttp
  as `GET /vehicles` and `GET /vehicles/{id}`. An OkHttp interceptor answers them
  inside the app, so the project needs no server, key or internet permission. A
  404 means the vehicle no longer exists; other error statuses are failures.
- **Errors are values.** `VehicleRepositoryImpl` is the only place that catches
  exceptions. It returns `DataResult.Error` with a small `DataError` enum, and the
  UI turns that into text. `CancellationException` is re-thrown so that
  coroutine cancellation keeps working.
- **Bad data is not guessed.** Missing or impossible readings (negative speed,
  battery above 100%) become `null` and show as a dash. A record without an id is
  dropped because it could not be opened. A missing connectivity status shows as
  "Unknown". If two records share an id, only the first is kept. If no record in a list is
  usable, the refresh fails and the saved vehicles are kept.
- **Offline first.** The database is the single source of truth. A failed
  refresh leaves it untouched; the state stays `Success` and carries a
  `refreshError`, shown as a short message.
- **The server decides what exists.** A successful list refresh replaces the
  cache in one transaction, so removed vehicles disappear.
- **No WorkManager.** The app never changes data, so there is nothing to sync in
  the background.
- **Rotation does not reload.** ViewModels refresh in `init` and survive the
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

- ViewModels: saved data shown before fresh data, success, empty, error, retry,
  failed refresh, and ignored duplicate requests, using a fake repository and
  `StandardTestDispatcher`.
- Repository: the real Room database (through Robolectric), including what is
  kept or removed on refresh, each exception type and cancellation.
- Mapper: valid data, missing fields, impossible values, unreadable timestamp.
- REST data source against the mock server (endpoints, delay, failures, offline,
  404 and 500, JSON parsing) and value formatting.

## Assumptions

- "Online/offline" describes the vehicle's connection, as reported by the server,
  not the phone's.
- Speed, range and odometer are whole numbers in kilometres or km/h.
- The API sends timestamps as ISO-8601 UTC; they are shown in the phone's time zone.

## Limitations

- **The API is a mock.** Nothing leaves the phone. To use a real server, remove
  the interceptor and change the base URL (`di/DataModule.kt`, `VehicleApi.kt`)
  and add the `INTERNET` permission.
- **No automatic refresh on reconnect.** After coming back online, tap Refresh.
- **One database version.** A schema change would need a Room migration.
- No UI tests or translations. Units are not localised.
