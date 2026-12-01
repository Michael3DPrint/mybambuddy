# 58: Navigation 3

The app moves between screens through the Navigation 3 library: one back stack of typed keys, one `NavDisplay`, and pure rules that decide every change to the stack.
Because one reducer owns every change, Back has one rule and a new screen needs a key and an entry, not a route string or a flag.
The design is built, and the open item is OI-76, which names what only a device can show; the detail of each part is in designs 59 to 61, and design 63 adds the transitions.

## Decisions

- Use `androidx.navigation3` (`navigation3-runtime` and `navigation3-ui`).
  The build includes it.
  `adaptive-navigation3` and `lifecycle-viewmodel-navigation3` stay unused in this change (see the rejected list).
- Every destination is a `NavKey` that is `@Serializable`, so the back stack survives rotation and process death without extra code.
- The back stack is changed only by `NavReducer`, a pure object over a list of keys, so every navigation rule is a unit test and no screen edits the stack directly.
- Screens keep their current signatures.
  The screens that open Setup help, the print flow, a queue job or a run-again keep calling `LocalOpenHelp`, `LocalOpenPrintFlow`, `LocalOpenQueueJob` and `LocalRunAgain`, and those now push keys.
- View models stay scoped to the activity, so no screen's data or polling changes.
  The view-model entry decorator is not used, because it would re-scope the view models that `PrinterDetailPane` and the Queue tab create with `viewModel()` and change how long they keep their data.
- The wizard steps inside the print flow stay internal state of that flow, because they are one task and not places a user returns to.
- On a wide screen the Printers entry keeps drawing the list and the printer's page side by side (design 28), and the chosen printer is held in `PrintersKey`.
- The print flow and the queue job page keep their own full-screen `Dialog`, because the print flow's dialog decides what Back does while the slice page is open (design 40).
- Diagrams in these designs are Mermaid (design 62).
- Rejected: Navigation 2 or a third-party library, because Navigation 3 is already declared and gives a back stack the app owns.
- Rejected: `ListDetailSceneStrategy` for the wide Printers screen in this change, because it would change the Back order and needs the Printers tab split in two.
  It can be adopted later without changing the keys.
- Rejected: one back stack per tab, because the app's Back rule has one stack with a single exit through Printers.
  Printers is always the root of the stack and the other tabs are pushed on it, so the library's own Back gives that rule with no custom handler.

## Design

Facts shown: none; this design changes how screens are reached, not what any screen says.

The destinations and how a user reaches them:

```mermaid
flowchart TD
  start([App starts]) --> saved{Server address saved?}
  saved -- no --> setup[SetupKey]
  saved -- yes --> printers[PrintersKey]
  setup -- setup complete --> printers
  printers --- queue[QueueKey]
  queue --- filament[FilamentKey]
  filament --- history[HistoryKey]
  history --- settings[SettingsKey]
  printers -- card or Remote control line --> printer[PrinterKey]
  settings -- Alerts row --> alerts[AlertsKey]
  any[Any screen] -- Help button --> helpIndex[HelpIndexKey]
  helpIndex -- topic --> helpTopic[HelpTopicKey]
  printers -- Print --> printFlow[PrintFlowKey]
  queue -- Print a file --> printFlow
  queue -- job card --> queueJob[QueueJobKey]
```

How a change reaches the screen:

```mermaid
flowchart LR
  screen[Screen] -- tap --> actions[Local open functions]
  actions --> reducer[NavReducer]
  intent[Notification or NFC tag] --> link[DeepLinks] --> reducer
  reducer -- new list of keys --> stack[NavBackStack]
  stack --> display[NavDisplay]
  display -- entry for the top key --> screen
  back[System Back] --> display --> reducer
```

## Plan

| Step | What | Done when |
|---|---|---|
| 1 | Keys and `NavReducer` with tests (design 59) | the reducer tests pass and nothing else changed |
| 2 | Shell, tabs and Setup on `NavDisplay` (design 60) | the tab screens and Setup look and behave as designs 22, 28 and 30 describe |
| 3 | Printer page, Alerts, Help, print flow, queue job (design 61) | each opens and closes as its design describes |
| 4 | Wide layout through `PrintersKey` (design 60) | the tablet layout and its Back step match design 28 |
| 5 | Deep links and NFC open through the reducer (design 59) | a notification tap opens the printer or spool |
| 6 | Remove the old hosts, route constants, back policy, Tools request and boolean flags | the build check is green and no route string remains |
| 7 | Update the standards and the older designs 22, 28, 30 and 00 | the documents describe the new flow |

## Behavior

- Back matches design 22: another tab goes back to Printers, Printers leaves, nested pages return to the tab they came from, and Back never traps the user.
- A notification tap on a wide screen opens the Printers tab with that printer chosen.

## Tests

- `NavReducerTest` covers each rule in design 59 without Android.
- The tests of `DeepLinks` stay; `NavReducerTest` holds the back and Tools-request cases.
- Only a device shows the transitions, the predictive back gesture and the wide layout.
- Live check: not applicable; navigation reads nothing from the server.

## Open work

OI-76 in [OPEN_ITEMS.md](../OPEN_ITEMS.md) tracks the build.
