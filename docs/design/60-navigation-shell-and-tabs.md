# 60: Navigation shell and tabs

The app's frame (bottom bar or rail, offline banner, insets) and the five tab screens move from `MainActivity` into `AppShell` and `AppNavHost`, with `NavDisplay` choosing the screen for the top key.
The look and the behavior of every tab stay as they are in designs 22, 28 and 30.
The design is built; the open item is OI-76.

## Decisions

- `MainActivity` keeps what only an activity can do: building the view models, reading the intent and the tapped tag, the theme and the loading spinner, and creating the back stack with `rememberNavBackStack`.
- `AppViewModels` is a plain holder for the activity-scoped view models, so `AppNavHost` takes one parameter and not twenty.
- `AppShell` draws the `Scaffold`, `AppBottomBar` or `AppNavigationRail` when `NavReducer.showsBars` is true, the `OfflineBanner` and the status-bar inset rule.
- `AppNavHost` holds one `entryProvider` with an entry per key and uses the library's default saveable-state decorator in `NavDisplay`.
  It does not use the view-model-store decorator, so every `viewModel()` call keeps its activity scope.
- The start key is chosen only after DataStore has emitted, so a placeholder address never picks the screen.
- The wide layout stays inside the Printers entry: `PrintersTab` draws the list and the page side by side, and `PrintersKey.selected` is the chosen printer (design 28).
  When the width changes while a `PrinterKey` is on top, `NavReducer.fitToWidth` turns it into that choice.
- The setup-complete step and the settings-saved step keep refreshing `PrintersViewModel` and `HistoryViewModel` when they run.
- A tag tapped outside the app switches to the Filament tab and calls `NfcTagViewModel.openFromTag`; only the tab switch goes through the reducer.

## Design

Facts shown: none; the screens show what they showed before.

```mermaid
flowchart TD
  activity[MainActivity] --> vms[AppViewModels]
  activity --> stack[NavBackStack]
  activity --> shell[AppShell]
  shell --> bars{NavReducer.showsBars}
  bars -- yes --> chrome[Bottom bar or rail]
  shell --> banner[OfflineBanner]
  shell --> host[AppNavHost]
  host --> display[NavDisplay]
  display --> tabs[PrintersTab, QueueScreen, FilamentScreen, HistoryScreen, SettingsScreen]
  display --> setup[SetupGate]
  vms --> tabs
```

| Key | Screen | Notes |
|---|---|---|
| `SetupKey` | `SetupGate` | on complete: the reducer's `afterSetup`, then refresh printers and history |
| `PrintersKey` | `PrintersTab` | `selected` is the wide-screen choice |
| `QueueKey` | `QueueScreen` | title "All printers" |
| `FilamentKey` | `FilamentScreen` | `openSpoolId` from a spool link, cleared when used |
| `HistoryKey` | `HistoryScreen` | |
| `SettingsKey` | `SettingsScreen` | Alerts row pushes `AlertsKey`; saving refreshes printers and history |

## Behavior

- The bottom bar shows on a phone and the rail on a wide screen, and only while the top key is a tab (design 28).
- The scaffold padding applies only to a tab, and a page draws its own top bar.
- While offline, the banner sits under the status bar and the screen below it does not add a second top gap.
- A tab switch replaces the key above the root, so the previous tab's screen state is dropped; the view models keep its data.
- Back is handled by `NavDisplay`: with a tab above the root it returns to Printers, and with only the root it lets the system close the app.

## Tests

- `NavReducerTest` covers `showsBars`, `openTab` and `afterSetup`.
- Existing tests of the tab screens and view models stay unchanged.
- Only a device shows the frame, the transitions and the insets.
- Live check: not applicable.
