# 61: Printer page, Alerts, Help, print flow and queue job

The pages that open over a tab become entries on the back stack: a printer's page, Alerts, Setup help, the print flow and a queue job.
The functions screens already use to open them keep their names and now push keys through `NavReducer`.
The design is built; the open item is OI-76.

## Decisions

- `PrinterKey` opens `PrinterDetailPane` on a phone.
  Its `tools` field is the one-shot Tools request: the page switches to Tools once and then reports it, and `NavReducer.consumeTools` clears the field.
- `AlertsKey` opens `AlertSettingsScreen`, and Back returns to the Settings tab.
- `HelpIndexKey` and `HelpTopicKey` hold Setup help.
  Back from a topic goes to the index and Back from the index closes Help.
  The index keeps its tab in the key and its install method in saved state.
- `LocalOpenHelp` and `LocalOpenHelpTab` stay.
  Opening a topic with the index closed pushes the index for that topic's tab and then the topic, so Back lands where design 48 says.
- `PrintFlowKey` opens `PrintFlowScreen`, and `LocalOpenPrintFlow` and `LocalRunAgain` keep calling `PrintFlowViewModel.begin` before they push it.
  The screen closes by popping the key, and its own `Dialog` still handles Back while the slice page is open.
- `QueueJobKey` opens `QueueJobScreen`, which keeps its own full-screen `Dialog`.
  `LocalOpenQueueJob` keeps its second argument, the function that runs when the page closes, and the host runs it when the key is popped.
- No screen hosts these pages itself: `ProvideNavigationActions` supplies every `LocalOpen…` function from the back stack, and `AppNavHost` has an entry for each key.

## Design

Facts shown: none; the pages show what they showed before.

```mermaid
flowchart LR
  card[Printer card] -- onPrinterClick --> reducer[NavReducer.openPrinter]
  line[Remote control line] -- onOpenTools --> reducer
  settings[Settings Alerts row] -- onOpenAlerts --> alertsKey[AlertsKey]
  help[HelpButton] -- LocalOpenHelp --> reducer
  printbtn[Print button] -- LocalOpenPrintFlow --> begin[PrintFlowViewModel.begin] --> flowKey[PrintFlowKey]
  jobcard[Queue card] -- LocalOpenQueueJob --> jobKey[QueueJobKey]
  reducer --> stack[NavBackStack]
  alertsKey --> stack
  flowKey --> stack
  jobKey --> stack
```

```mermaid
stateDiagram-v2
  [*] --> index: open Help
  index --> topic: choose a topic
  topic --> index: Back
  index --> [*]: Back or Use this address
  [*] --> topic: Help button on an error
```

## Behavior

- The functions in `LocalOpenHelp` and the others are the only way a screen opens these pages, so no screen touches the back stack.
- Popping a page runs no work except the queue job's close function.
- A page opened while another page is on top stacks above it, and Back returns through them in order.
- `PrinterDetailPane` is shown through `PrinterKey` on a phone and inside `PrintersTab` on a wide screen.

## Tests

- `NavReducerTest` covers the help stacks, the printer stacks and `consumeTools`.
- The existing view model tests stay unchanged, because no view model changes.
- Only a device shows Back through nested pages, the dialog's Back with the slice page open, and the transitions.
- Live check: not applicable.
