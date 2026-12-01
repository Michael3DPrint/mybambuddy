# 55: Insert the spool, then load

Loading a spool into an AMS slot pauses after the slot is picked, so the owner can put the spool into the slot by hand.
The owner's tap on Loaded is the confirmation: it sends the assignment to Bambuddy, which pushes the spool's settings to the slot.
When the slot, read again after the insert, raises a real warning, the confirmation of design 09 and design 33 is shown first.
A tag scan from the slot sheet starts with a "Spool found" step that shows the filament and waits for Load.
The design is built with its tests; the open item is OI-74.

## Decisions

- The pause is a step between picking the slot and sending.
  All three entry points (slot tap, spool detail "Load into AMS…", NFC scan) reach it, because they all go through `SlotAssignmentViewModel.requestLoad`.
- Nothing is read or sent during the pause, because the owner decides when the spool is in.
- Loaded is always enabled.
  The app cannot know that a spool is physically seated, and a slot that does not report the filament yet is a normal case (design 09, `SlotLooksEmpty`).
- The tap on Loaded is the confirmation, because the pause dialog states what will be sent: the spool, the slot, and the settings Bambuddy may push.
  The rule "always confirm" of design 09 holds, with the Loaded dialog as the confirmation.
- The word "may" stays in that sentence, because the printer can still refuse (design 09).
- After Loaded, the app reads the one slot again (a GET of the printer status, `AmsRepository.getTray`) and assesses the load on that fresh data.
  When the read fails or finds no slot, the assessment uses the data already on screen, and the repository's own fresh read before sending still applies.
- Any warning except "slot looks empty" shows `ConfirmLoadDialog` before anything is sent.
  A slot that still looks empty is the normal state right after a non-RFID spool is inserted, so it does not stop the load.
- A tag scan from the slot sheet first shows "Spool found": the spool's color, material and details, the target slot, and Cancel and Load.
  Load opens the pause.
  The other entry points (pick from the list, spool detail) go straight to the pause.
- Cancel in any step sends nothing.
- Rejected: one dialog with both an instruction and the send button, because the slot data it shows would be from before the insert, and the warnings (empty slot, material mismatch) would be wrong.
- Rejected: enabling Loaded only when the slot reports a filament, because the printer may take several seconds to report, and some slots never report a third-party spool.

## Design

![Spool found, Put the spool in the slot with a Loaded button, and the printer confirming the slot](../images/load-flow.svg)

Facts shown:

| Fact | Source | Formatter |
|---|---|---|
| Spool details | `Spool.colorName` | `spoolDetails` |
| Filament type | `Spool.material` | `spoolDetails` |
| Slot now | `AmsRepository.getTray` | `slotNow` |

Wireframe of the "Spool found" step, shown only after a tag scan from the slot sheet:

```text
 +-----------------------------------------+
 | Spool found                             |
 |  [swatch] Polymaker PLA Pro Teal        |
 |           Teal · PLA · 850 of 1000 g    |
 |  Into <printer> · AMS A · Slot 3        |
 |                [Cancel]  [Load]         |
 +-----------------------------------------+
```

Wireframe of the pause step:

```text
 +-----------------------------------------+
 | Put the spool in the slot               |
 |                                         |
 |  [swatch] Polymaker PLA Pro Teal        |
 |           Teal · PLA · 850 of 1000 g    |
 |                                         |
 |  1. Put the spool into                  |
 |     <printer> · AMS A · Slot 3          |
 |     Now: empty                          |
 |  2. Feed the filament until the AMS     |
 |     takes it.                           |
 |  3. Tap Loaded.                         |
 |                                         |
 |  Nothing has been sent yet. Loaded      |
 |  sends this spool to Bambuddy, which    |
 |  may set the slot to Teal PLA.          |
 |                                         |
 |              [Cancel]  [Loaded]         |
 +-----------------------------------------+
```

Flow:

```mermaid
flowchart TD
  pick["pick slot: tap, spool detail, NFC scan"] --> req[SlotAssignmentViewModel.requestLoad]
  tag["tag scan from the slot sheet"] --> found[ScanFoundDialog]
  found -- Cancel --> none1[nothing sent]
  found -- Load --> req
  req -- "invalid slot or blocked printer" --> msg1["message, stop"]
  req -- ok --> pending["PendingInsert: spool, unit, slot, units"]
  pending --> insert[InsertDialog]
  insert -- Cancel --> none2[nothing sent]
  insert -- Loaded --> confirm[SlotAssignmentViewModel.confirmInserted]
  confirm --> get["getTray: GET"]
  get -- ok --> replaced[slot data replaced]
  get -- failed --> kept[data on screen kept]
  replaced --> pre[SlotLoadPolicy.preflight]
  kept --> pre
  pre -- blocker --> msg2["message, stop"]
  pre --> assess["SlotLoadPolicy.assess gives PendingAssignment"]
  assess --> warn{"any warning except slot looks empty?"}
  warn -- no --> send["send = AmsRepository.loadSpool: one attempt, never retried, read-back as in design 09"]
  warn -- yes --> dlg[ConfirmLoadDialog]
  dlg -- Cancel --> none3[nothing sent]
  dlg -- Load --> send
```

Data flow:

```mermaid
flowchart TD
  screens["AmsScreen, FilamentScreen, PrinterFilamentSection"] --> req[SlotAssignmentViewModel.requestLoad]
  req --> step["insertStep: StateFlow"]
  step --> dialog[InsertDialog]
  dialog --> confirm[confirmInserted]
  confirm --> tray[AmsRepository.getTray]
  tray --> api["AmsApi.getPrinterAmsStatus: GET printers/{id}/status"]
  api --> confirmation["SlotAssignmentViewModel.confirmation: StateFlow"]
  confirmation --> cl[ConfirmLoadDialog]
  cl --> load[confirmLoad]
  load --> loadspool[AmsRepository.loadSpool]
```

Empty paths: an empty AMS list is handled before the slot is picked (design 33).

## Behavior

- `SlotAssignmentViewModel` has eight public functions, the limit, and two of them are `confirmInserted` and `cancelInsert`.
- The step holds no timer; it stays until the owner taps.
  A screen rotation keeps it, because it lives in the ViewModel.
- The only read in this flow is the GET of one printer's status.
  The assignment sent on Loaded is the same one that `confirmLoad` sends.

## Tests

- `SlotAssignmentViewModelTest`:
  - A pick shows the step and sends nothing, and Cancel clears it.
  - Loaded on a slot with no real warning sends exactly one assignment and shows no second dialog.
  - Loaded on a slot that looks empty still sends.
  - Loaded with a material mismatch or an overwrite shows the confirmation and sends nothing until Load.
  - A refreshed slot replaces the shown one, and a failed refresh keeps the shown one.
- `InsertTextTest`: the step's text for an empty slot and a slot that holds a filament, and the sentence about what Loaded sends.
- Not verified: how the real AMS reports a slot right after a manual insert; only the owner can try that.
- Live check: not run.
  The new read is the printer status GET already documented in `docs/API_MAP.md`, and no field is added.
