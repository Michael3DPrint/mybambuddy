# 55: Insert the spool, then load

Loading a spool into an AMS slot pauses after the slot is picked, so the owner can put the spool into the slot by hand.
The owner's tap on Loaded is the confirmation: it sends the assignment to Bambuddy, which pushes the spool's settings to the slot.
When the slot, read again after the insert, raises a real warning, the confirmation of design 09 and design 33 is shown first.
A tag scan from the slot sheet starts with a "Spool found" step that shows the filament and waits for Load.
Built with its tests; the open item is OI-74.

## Decisions

- The pause is a new step between "pick the slot" and the existing confirmation.
  All three entry points (slot tap, spool detail "Load into AMS…", NFC scan) reach it, because they all go through `SlotAssignmentViewModel.requestLoad`.
- Nothing is sent to Bambuddy or the printer during the pause.
  The pause reads nothing either; the owner decides when the spool is in.
- Loaded is always enabled.
  The app cannot know that a spool is physically seated, and a slot that does not report the filament yet is a normal case (design 09, `SlotLooksEmpty`).
- Tapping Loaded reads the one slot again (a GET of the printer status, `AmsRepository.getTray`) so the confirmation shows what the slot holds after the insert.
  When that read fails or finds no slot, the confirmation uses the data already on screen and the repository's own fresh read before sending still applies.
- The tap on Loaded is the confirmation, because the dialog states what will be sent: the spool, the slot, and the settings Bambuddy may push.
  This amends the rule of design 09 "always confirm": the confirmation is the Loaded dialog, and the separate dialog of design 33 appears only when there is a warning.
- After Loaded, the slot is read again and the load is assessed on that fresh data.
  Any warning except "slot looks empty" shows `ConfirmLoadDialog` first; a slot that still looks empty is the normal state right after a non-RFID spool is inserted, so it does not stop the load.
- The pause dialog says "Loaded sends this spool to Bambuddy, which may set the slot to <material and color>, with the spool's temperatures."
  The word "may" stays, because the printer can still refuse (design 09).
- A tag scan from the slot sheet first shows "Spool found": the spool's colour, material and details, the target slot, and Cancel and Load.
  Load opens the pause.
  The other entry points (pick from the list, spool detail) go straight to the pause.
- Cancel in either step sends nothing.
- Rejected: one dialog with both an instruction and the send button, because the slot data it shows would be from before the insert, and the warnings (empty slot, material mismatch) would be wrong.
- Rejected: enabling Loaded only when the slot reports a filament, because the printer may take several seconds to report, and some slots never report a third-party spool.

## Design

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

```text
 pick slot (tap, spool detail, NFC scan)
   -> SlotAssignmentViewModel.requestLoad
        invalid slot or blocked printer   -> message, stop
        ok                                -> PendingInsert (spool, unit, slot, units)
   (tag scan from the slot sheet: ScanFoundDialog first; Cancel -> nothing sent, Load -> on)
   -> InsertDialog
        Cancel                            -> nothing sent
        Loaded -> SlotAssignmentViewModel.confirmInserted
                    getTray (GET)          ok     -> slot data replaced
                                           failed -> data on screen kept
                    SlotLoadPolicy.preflight   blocker -> message, stop
                    SlotLoadPolicy.assess      -> PendingAssignment
                    any warning except "slot looks empty"?
                        no  -> send (below)
                        yes -> ConfirmLoadDialog: Cancel -> nothing sent, Load -> send
   send = AmsRepository.loadSpool (one attempt, never retried), read-back as in design 09
```

Data flow:

```text
 AmsScreen / FilamentScreen / PrinterFilamentSection
   -> SlotAssignmentViewModel.requestLoad -> insertStep (StateFlow)
   -> InsertDialog -> confirmInserted -> AmsRepository.getTray -> AmsApi.getPrinterAmsStatus (GET printers/{id}/status)
   -> SlotAssignmentViewModel.confirmation (StateFlow) -> ConfirmLoadDialog -> confirmLoad -> AmsRepository.loadSpool
```

Empty paths: an empty AMS list is handled before the slot is picked (design 33).

## Behavior

- `SlotAssignmentViewModel` gains two public functions, `confirmInserted` and `cancelInsert`, which brings it to the limit of eight.
- The step holds no timer; it stays until the owner taps.
  A screen rotation keeps it, because it lives in the ViewModel.
- The only request added is the GET of one printer's status.
  The assignment sent on Loaded is the existing one; only the dialog before it changes.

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
