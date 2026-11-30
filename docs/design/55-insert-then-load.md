# 55: Insert the spool, then load

Loading a spool into an AMS slot pauses after the slot is picked, so the owner can put the spool into the slot by hand.
Only the owner's tap on Loaded moves on, and the confirmation of design 09 and design 33 then sends the assignment to Bambuddy.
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
- The confirmation of design 33 stays as the last step.
  The rule of design 09 holds: always confirm, because the assignment can reconfigure hardware.
- The button in the confirmation keeps its label "Load".
  The pause carries the label "Loaded", so the two taps read as "I put it in" then "send it".
- Cancel in either step sends nothing.
- Rejected: one dialog with both an instruction and the send button, because the slot data it shows would be from before the insert, and the warnings (empty slot, material mismatch) would be wrong.
- Rejected: enabling Loaded only when the slot reports a filament, because the printer may take several seconds to report, and some slots never report a third-party spool.

## Design

Facts shown:

| Fact | Source | Formatter |
|---|---|---|
| Spool details | `Spool.colorName` | `spoolDetails` |
| Slot now | `AmsRepository.getTray` | `slotNow` |

Wireframe of the new step:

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
 |  Nothing has been sent yet.             |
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
   -> InsertDialog
        Cancel                            -> nothing sent
        Loaded -> SlotAssignmentViewModel.confirmInserted
                    getTray (GET)          ok     -> slot data replaced
                                           failed -> data on screen kept
                    SlotLoadPolicy.preflight   blocker -> message, stop
                    SlotLoadPolicy.assess      -> PendingAssignment
   -> ConfirmLoadDialog (unchanged)
        Cancel                            -> nothing sent
        Load -> confirmLoad -> AmsRepository.loadSpool (one attempt, never retried), read-back as in design 09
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
- The only network call added is the GET of one printer's status; no write is added.

## Tests

- `SlotAssignmentViewModelTest`: a pick shows the step and sends nothing.
  Cancel clears it.
  Loaded produces the confirmation and still sends nothing.
  Load sends exactly one assignment.
  A refreshed slot replaces the shown one, and a failed refresh keeps the shown one.
- `InsertTextTest`: the step's text for an empty slot and a slot that holds a filament.
- Not verified: how the real AMS reports a slot right after a manual insert; only the owner can try that.
- Live check: not run.
  The new read is the printer status GET already documented in `docs/API_MAP.md`, and no field is added.
