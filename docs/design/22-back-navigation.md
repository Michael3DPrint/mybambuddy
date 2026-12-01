# 22: Back navigation

The system Back button goes to the previous page instead of closing the app.
The Navigation 3 back stack gives the rule, because Printers is always its root and every other tab or page is pushed on it (designs 58 and 59).
The design is built.

## Decisions

- Printers is the root of the stack after Setup, so Back from another tab returns to Printers and the next press leaves the app.
  Remembering the previous tab was rejected because Back would loop between tabs.
- Nested pages (a printer's page, Alerts, Setup help, the print flow and a queue job) sit above their tab, so Back returns to that tab.
- Setup is the only key on the first run, so Back leaves the app.
- Back with one key left changes nothing, and the library then lets the system close the app, so Back can never trap the user.
- Dialogs and sheets handle Back themselves before the stack does, and the print flow's dialog closes its slice page first.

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
  page --> tab: Back
  page --> root: Back from a page on Printers
```

`NavReducer.back` removes the top key and `NavDisplay` calls it for the system Back gesture, so no screen handles Back itself.
On a wide layout the printer's page is a pane of the Printers tab, so Back from it leaves the app like Back from the list.
A tapped notification opens the printer's page above the tab that was open, and Back from it returns to that tab.

## Tests

`NavReducerTest` covers Back from a tab, a page and Setup, and a walk from a notification to the exit.
Dialog and sheet Back handling is not covered by unit tests.

- Live check: not applicable.
