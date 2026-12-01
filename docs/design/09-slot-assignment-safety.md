# 09: Safe AMS slot assignment

Every assignment of a spool to an AMS slot goes through one validation step and one confirmation by the owner, because Bambuddy's assign call can reconfigure the physical slot (type, color, temperatures, calibration).
`SlotLoadPolicy` is a pure object that owns the rules; screens render its result.
The design is built; blocking rules for print state and RFID spools are in design 10.

## Decisions

- One entry point is `SlotAssignmentViewModel.requestLoad`, then the insert pause and `confirmInserted` (design 55), then `confirmLoad`; slot tap, spool detail ("Load into AMS…") and NFC scan all reach it.
- Always confirm, because the action can reconfigure hardware, and offer no "don't ask again".
  The owner's tap on Loaded in the insert dialog is the confirmation, because that dialog states what will be sent (design 55).
  `ConfirmLoadDialog` is shown as well when the re-read slot raises a warning other than "slot looks empty".
- Validate twice: `SlotAssignmentViewModel` for fast feedback and `AmsRepositoryImpl.loadSpool` so a bad request is never sent (spool and printer ids above zero, AMS id zero or more, tray 0 to 3).
- A material mismatch compares names by their letters and digits only, ignoring case, and only when both sides are non-blank.
- A slot that reports a filament with no spool recorded raises `SlotWarning.OverwritesDetected`.
- The confirmation text says Bambuddy "may" set the slot, because the printer can still refuse.
- "Remove the record of this slot's spool" is one tap and sends only the unassign call; it clears the record and does not touch the printer.
- `SlotLoadPolicy.validate` rejects tray ids outside 0 to 3.
- Rejected: warn only when risky, because that hides the hardware effect; and block outright, because the user may want the change.

## Design

```mermaid
flowchart TD
  tap["tap slot, pick spool"] --> req
  detail["spool detail: Load into AMS..., pick slot"] --> req
  scan["NFC scan: ScanFoundDialog, Load"] --> req
  req["SlotAssignmentViewModel.requestLoad(spool, unit, trayId, units)"] --> validate{"SlotLoadPolicy.validate"}
  validate -- invalid --> stop1["message, stop"]
  validate -- valid --> pre{"SlotLoadPolicy.preflight"}
  pre -- "first blocker" --> stop2["message, stop"]
  pre -- ok --> assess["SlotLoadPolicy.assess gives PendingInsert"]
```

After the checks the owner inserts the spool and the app sends one request.

```mermaid
flowchart TD
  insert["InsertDialog: the owner puts the spool in"] -- Cancel --> c1["nothing sent"]
  insert -- Loaded --> conf["confirmInserted: one fresh slot read, then assess again"]
  conf --> warn{"a warning other than slot looks empty?"}
  warn -- yes --> dlg[ConfirmLoadDialog]
  dlg -- Cancel --> c2["nothing sent"]
  dlg -- Load --> load
  warn -- "no such warning" --> load["AmsRepository.loadSpool<br/>one attempt, never retried"]
  load --> impl["AmsRepositoryImpl: validate, fresh AmsApi status read, preflight, then assign"]
  impl -- success --> ok["changed event, AmsViewModel.refresh<br/>slot is read back and the result shown"]
  impl -- error --> err["server message shown"]
```

```text
Load into the printer?
  SPOOL           title, color, material, grams left
  INTO THIS SLOT  printer · unit · slot n; what the slot holds now
  WHAT WILL HAPPEN  inventory records the spool;
                    Bambuddy may set the slot to <material, color>;
                    calibration note
  ! one line per warning
                    [Cancel] [Load]
```

Warnings (`SlotWarning`): `ReplacesSpool`, `OverwritesDetected`, `MaterialMismatch`, `MovesFromOtherSlot`, `UnitDrying`, `SlotLooksEmpty` (shown as information), `MayBeRefused`.
Blockers (`SlotBlocker`) are checked before the dialog.
`SlotLoadAssessment` holds the push summary (what the slot may be set to) and the warnings.

## Tests

- `SlotLoadPolicyTest` covers each warning, combinations, blank materials and the id and tray boundaries.
- `SlotAssignmentViewModelTest` covers invalid slots and refused printers being stopped before any dialog or request, and the read-back outcomes.
- `ConfirmLoadTextTest` covers the dialog text.
- Not checked by the build: the real printer's reaction to an assignment, which only the owner can try.
