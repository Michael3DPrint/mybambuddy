# 59: Navigation keys and the reducer

Each destination is a small serializable key, and one pure object, `NavReducer`, turns a list of keys and an event into the next list.
The rules in design 22 (Back) and design 43 (open a printer on Tools) become reducer functions with tests, so the screens only call them.
The design is built; the open item is OI-76.

## Decisions

- Keys are `data class` or `data object` types in one file, each `@Serializable` and a `NavKey`.
  The tab keys share a `TabKey` interface that carries its `AppTab`.
- A key holds only what a screen needs to open again after process death: a printer id, a spool id to open, a help topic name.
  Objects such as an archive reference stay in the view model that already holds them, and the key only says "this screen is open".
- `PrintersKey` is the root of the stack on every run after Setup, and another tab is pushed on it: `[PrintersKey, QueueKey]`.
  The library's own Back then gives the rule of design 22, with no custom handler: another tab returns to Printers, and Printers leaves the app.
- Nested pages sit above their tab: `[PrintersKey, PrinterKey]`, `[PrintersKey, SettingsKey, AlertsKey]`, `[PrintersKey, FilamentKey, HelpIndexKey, HelpTopicKey]`.
  Setup is the whole stack on the first run: `[SetupKey]`.
- Choosing a tab keeps the root and replaces everything above it, and choosing Printers leaves just the root, whose chosen printer is kept.
- `PrintersKey` carries `selected` and `tools`, the printer chosen on a wide screen and whether to open it on Tools, so the choice survives rotation with the stack.
- `PrinterKey` carries the same `tools` flag for a phone.
  The page reports that it acted on it, and the reducer sets the flag to false, so a rotation does not switch the tab again.
- `FilamentKey` carries `openSpoolId`, which the reducer clears once the screen opened that spool.
- Deep links keep the tab under the opened page, so Back returns to the tab the owner was on.
- `DeepLinks.parse` stays the only place that reads intent numbers, and it returns the same `DeepLink` values.

## Design

Facts shown: none; this design has no screen.

```mermaid
stateDiagram-v2
  [*] --> root
  root --> tab: choose another tab
  tab --> root: Back
  root --> [*]: Back leaves the app
  tab --> page: open a page
  root --> page: open a page
  page --> page: open a deeper page
  page --> tab: Back
  setup --> [*]: Back leaves the app
```

The reducer functions, all pure, each taking the current list of keys:

| Function | Result |
|---|---|
| `NavReducer.start` | `[SetupKey]` when no address is saved, else `[PrintersKey]` |
| `NavReducer.afterSetup` | `[PrintersKey]` |
| `NavReducer.openTab` | the root plus the new tab key, or the root alone for Printers |
| `NavReducer.openPrinter` | on a phone the tab keys plus `PrinterKey`; on a wide screen `[PrintersKey]` with `selected` set |
| `NavReducer.consumeTools` | the same stack with `tools` false on the top key |
| `NavReducer.openAlerts` | the stack plus `AlertsKey` |
| `NavReducer.openHelpTopic` | the stack plus the index key and the topic key, or only the topic key when the index is on top |
| `NavReducer.openHelpTab` | the stack without any Help keys, plus `HelpIndexKey` for that tab |
| `NavReducer.openOnTop` | the stack plus a key, unless that key is already on top |
| `NavReducer.back` | the stack without its top key, or no change when one key is left |
| `NavReducer.applyLink` | the tab keys plus `PrinterKey` for a printer link on a phone, `[PrintersKey]` with it chosen on a wide screen, `[PrintersKey, FilamentKey]` with the spool for a spool link |
| `NavReducer.fitToWidth` | on a wide screen a top `PrinterKey` becomes the chosen printer of `PrintersKey` |
| `NavReducer.currentTab` | the tab whose key is last in the stack, which the bar highlights |
| `NavReducer.showsBars` | true when the top key is a tab key |

```mermaid
flowchart LR
  link[DeepLinks.parse] --> apply[NavReducer.applyLink]
  tap[Screen tap] --> reducer[NavReducer]
  apply --> stack[NavBackStack]
  reducer --> stack
```

## Behavior

- Back with one key left changes nothing, and the library then lets the system close the app.
- A notification tap while Setup is on screen is ignored, because there is no tab to return to.
- A printer opened from a phone page while the tab is not Printers still keeps that tab under it.
- The reducer never reads the server, the clock or the view models.

## Tests

- `NavReducerTest` has a test for each row of the table, for Back from a tab, a page and Setup, for the one-shot Tools request, and for the deep-link stacks.
- `DeepLinksTest` stays as it is.
- Only a device shows the Back gesture itself.
- Live check: not applicable; the reducer reads nothing outside the stack.
