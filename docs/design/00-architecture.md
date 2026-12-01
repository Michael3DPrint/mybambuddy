# 00: Architecture and shared building blocks

The app has four layers: Compose screens, one ViewModel per screen, repository interfaces with pure domain rules, and data implementations behind small Retrofit interfaces.
`AppContainer` is the only place that builds concrete classes; everything else receives interfaces.
The design is built; the feature designs only describe what is specific to them.

## Decisions

- Each piece has one reason to change and can be replaced by a fake in tests.
  `MainActivity` does not build repositories.
- Decisions live in small pure functions (`domain/policy`, `domain/alerts`), so unit tests need no device.
- The Retrofit surface is split by area (design 08): `PrinterApi`, `PrinterControlApi`, `CameraApi`, `HistoryApi`, `InventoryApi`, `AmsApi`, `SystemApi`, `QueueApi`, `MaintenanceApi`, `SpoolUsageApi`, `SpoolmanDbApi` and others.
  A new endpoint goes into the interface of its area.
- Offline mode is a decorator per repository (for example `CachingPrinterRepository`), so the live repositories do not change (design 04, design 16).
- Control commands never use the cache and are never retried; see the rule in `ENGINEERING_STANDARDS.md`.
- Dependencies beyond the base set: `androidx.work:work-runtime-ktx` for the periodic alert check, and `play-services-code-scanner` for barcode scanning without a camera permission.
  Versions are pinned in `libs.versions.toml`.
- Permissions: `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_LOCAL_NETWORK`, `NFC` and `POST_NOTIFICATIONS` (requested when the user turns alerts on).

## Design

```mermaid
flowchart TD
  screen["Screen (Compose)<br/>events up, UiState down"] --> vm["ViewModel<br/>one per screen, takes repository interfaces"]
  vm --> repo["domain/repo interfaces:<br/>PrinterRepository, AmsRepository, SpoolRepository,<br/>QueueRepository, MaintenanceRepository, HistoryRepository, ..."]
  repo --> policy["domain/policy, alerts: pure Kotlin rules:<br/>LowStockPolicy, HmsExplainer, AlertRules,<br/>ReadinessEvaluator, QueueOrdering, MaintenanceBadge"]
  policy --> impl["data/repo: implementations and caching decorators<br/>for example QueueRepositoryImpl and CachingQueueRepository"]
  impl --> api["data/api (+ dto): Retrofit interfaces and DTOs<br/>mappers turn DTOs into domain models"]
  api --> store["data/store, data/prefs: JsonCacheStore files,<br/>SettingsRepositoryImpl (DataStore plus encrypted key), AlertPrefs"]
  store --> platform["platform/: Android adapters: AlertWorker, AndroidAlertNotifier,<br/>GmsBarcodeScanner, AndroidNfcGateway, widget provider"]
  platform --> di["di/AppContainer: composition root"]
```

Read path with offline mode:

```mermaid
flowchart TD
  screen[Screen] --> vm[ViewModel]
  vm --> iface["Repository interface"]
  iface --> caching["Caching repository<br/>for example CachingQueueRepository"]
  caching --> impl["Repository implementation<br/>for example QueueRepositoryImpl"]
  impl --> api["Retrofit API interface<br/>for example QueueApi"]
  api --> server[Bambuddy]
  caching -- success --> save["CachedSource saves to JsonCacheStore<br/>ConnectivityStatus.markOnline"]
  caching -- unreachable --> saved["serve saved copy<br/>ConnectivityStatus.markOffline"]
  save --> result["ApiResult.Success(data)"]
  saved --> result
```

The offline state reaches the screens and the banner.

```mermaid
flowchart LR
  state["ConnectivityStatus.state"] --> main[MainActivity]
  main --> shell[AppShell]
  shell --> banner[OfflineBanner]
  state --> vms["ViewModels read it to refuse actions"]
```

The alert worker reads the live repositories.

```mermaid
flowchart LR
  worker[AlertWorker] --> runner[AlertRunner]
  runner --> live["live (undecorated) repositories"]
  live --> rules[AlertRules]
  rules --> notifier[AndroidAlertNotifier]
  runner --- memory["AlertMemoryFileStore keeps the last observation"]
```

## Behavior

- `ApiResult` and `ApiErrorType` carry every outcome.
  A cache hit is `ApiResult.Success` plus an offline `ConnectivityStatus`, so ViewModels stay simple.
- `AppContainer` exposes the decorated repositories to the UI and keeps the live ones private for the alert check and the widget refresh.
- `ReadinessCheckImpl` reads printer status (GET only), and `ReadinessEvaluator` decides the tooling mode and which tools are available.
- `DeveloperModeGuard` implements `PrinterToolGate`, which the repositories that send commands call first (designs 10 and 11).
- Every screen is a Navigation 3 key, `NavReducer` changes the back stack, and `AppTab` names the tabs (designs 22, 30 and 58).
- A notification tap reaches the app through `DeepLinks`, which accepts only numeric ids.

## Tests

Pure rules, mappers, repositories (MockWebServer) and ViewModels with fakes run in `./gradlew :app:check`.
StandardsEnforcementTest enforces the structural rules.
How screens look and the real printer, notification and NFC behavior are only visible on a device.
