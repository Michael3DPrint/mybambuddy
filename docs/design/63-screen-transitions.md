# 63: Screen transitions

Screen changes animate so the app feels like a native Android app: tabs crossfade and pages slide in from the right.
The design is built; the open item is OI-76, because only a device shows how the animation looks.

## Decisions

- Tabs are peers, so switching between them uses a short crossfade (180 ms) and no movement.
- A page (a printer's page, Alerts, a help index or a help topic) is opened from a screen, so it slides in from the right over the screen below (280 ms).
  The screen below shifts left by a quarter of the width and fades while it is covered.
- Going back reverses the push.
  The back gesture uses the same reversal; it does not follow the finger, because the predictive transition is the same fixed animation.
- The print flow and the queue job keep their own full-screen `Dialog`, which has the platform's dialog animation, so they get only the default crossfade underneath.
- The crossfade is the `NavDisplay` default in `AppNavHost`; the slide is entry metadata (`pageTransitions`) on the four page entries.
  One file holds the animations (`crossfade`, `pageEnter`, `pageExit`), so changing the look is a one-file edit.
- No setting turns the animation off.
  The system "Remove animations" option scales every Compose animation to zero, so the app follows it without code.

## Design

Facts shown: none; only the movement between screens changes.

```mermaid
flowchart LR
  tabA[Tab] -- switch tab --> tabB[Tab]
  tabA -- crossfade --- tabB
  tab[Tab or Printers] -- open a page --> page[Printer, Alerts or Help page]
  page -- Back or back gesture --> tab
  page -. slide in from right, slide out to right .- tab
```

```mermaid
flowchart TD
  push[Key pushed or popped] --> reducer[NavReducer]
  reducer --> stack[NavBackStack]
  stack --> display[NavDisplay]
  display --> meta{Top entry has pageTransitions?}
  meta -- yes --> slide[pageEnter or pageExit]
  meta -- no --> fade[crossfade]
```

## Behavior

- A tab switch fades the old tab out as the new one fades in; nothing moves.
- Opening a printer from the list on a phone slides the printer page in; on a wide screen the printer is part of the Printers entry, so only the detail content changes and nothing slides.
- If the system animation scale is zero, every change is instant.
- Which direction the pop animation takes when a page returns to a tab depends on the library's choice of entry; the device check says whether it looks right.

## Risks

- The pop from a page to a tab might use the tab's crossfade and not the page's slide.
  The fix is to move the metadata to the tab entries as well, which is a small change in `AppNavHost`.
- A long slide on a slow phone can feel laggy, so the lengths are short and kept as constants in that file.

## Tests

- No unit test: the animation is a visual effect and the stack rules are tested in `NavReducerTest`.
- Not verified: how the animations look and feel on the phone and tablet.
- Live check: not applicable.
