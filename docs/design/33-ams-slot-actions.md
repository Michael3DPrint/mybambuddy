# 33: AMS slot actions

Tapping an AMS slot, on the Filament tab or on a printer's page, opens one slot sheet with the actions for that slot.
The actions are: load or unload filament, scan an NFC tag, pick a spool from the inventory, update the inventory from the printer, and remove the slot's record.
The same `AmsSlotRow` tiles and the same `SlotPickerHost` serve both screens.
Load, unload, assignment and inventory update each ask first, send once with no retry, and refuse with a reason when not allowed.
Remove record clears a link in Bambuddy at once, without a confirmation, and sends nothing to the printer.
The design is built.

## Decisions

- One slot sheet in two labeled groups, "On the printer" and "In your inventory", so moving filament is not confused with changing records.
- The sheet stays open under every dialog it starts, so Cancel returns to it.
  It closes when a load, unload or inventory update is confirmed, when Remove record is tapped, when a load, unload or update message is shown (the message bar sits beneath the sheet), or when the user swipes it away.
- "Remove the record of this slot's spool" only clears the link in Bambuddy and says so; it moves no filament.
- Load and unload are real control commands: they feed or pull filament and may heat the nozzle.
  They are one tool, `FEED_FILAMENT`, in the tools rules, so they follow the rules of slot changes: Developer LAN mode on, printer reachable, an AMS, and no print running.
- Update from printer matches a spool only by the tray UUID the slot reports, never by guesswork.
- One shared `ConfirmDialog` draws every two-button confirmation in the app.

## Design

![An AMS unit with four slot tiles and the slot sheet with a Scan NFC button](../images/ams-slots.svg)

```text
AMS 1 · Slot 3          (swatch) PLA Basic · spool: ... · ~750 g left
 ON THE PRINTER
  [Load filament] [Unload filament]    off with a reason when not allowed; asks first
 IN YOUR INVENTORY
  [Scan NFC tag to load a spool]       only when the phone has NFC
  Search your spools ____
  (swatch) Bambu Lab PLA Basic   750 g left · Blue   [In AMS 1 slot 2]
  [Update inventory from printer]      only when the slot reports a tray UUID
  Remove the record of this slot's spool
```

Flow:

Tapping a slot opens the sheet, and Load and Unload go through a refusal check, a confirmation and a gated command:

```mermaid
flowchart TD
  tap["tap slot"] --> choose["AmsViewModel.chooseSlot"]
  choose --> sheet["slot sheet"]
  sheet -- "Load or Unload" --> request["AmsFilamentViewModel.request<br/>AmsTrayAddress, ToolAvailability"]
  request -- refused --> refusal["refusal message"]
  request -- allowed --> confirm["confirm dialog"]
  confirm -- confirm --> exec["PrintControlRepository.executeCommand<br/>gated, fresh status read"]
  exec --> msg["message"]
  msg --> changed["changed"]
  changed --> refresh["AmsViewModel.refresh"]
  sheet -- Update --> prepare["SlotWeightSyncViewModel.prepare<br/>WeightSyncRule"]
  prepare -- refused --> refusal2["refusal message"]
  prepare -- allowed --> confirm2["confirm dialog"]
  confirm2 -- confirm --> weight["SpoolRepository.updateWeight"]
  weight --> changed
  sheet -- "Remove record" --> unload["SlotAssignmentViewModel.unload"]
  unload --> unloadSpool["AmsRepository.unloadSpool"]
```

Scan NFC and a picked spool both reach the load through `SlotAssignmentViewModel.requestLoad`:

```mermaid
flowchart TD
  sheet["slot sheet"] -- "Scan NFC" --> scan["SlotNfcScanViewModel.scan"]
  scan --> tag["tag"]
  tag -- spool found --> found["ScanFoundDialog"]
  tag -- no spool --> nomsg["message"]
  found -- Load --> request["SlotAssignmentViewModel.requestLoad"]
  sheet -- "tap spool" --> request
  request --> checks["checks"]
  checks --> insert["InsertDialog"]
  insert --> loaded["Loaded (design 55)"]
  loaded -- warning only --> confirm["ConfirmLoadDialog"]
  loaded --> load["AmsRepository.loadSpool"]
  confirm --> load
  load --> changed["changed"]
  changed --> refresh["AmsViewModel.refresh"]
```

Data flow:

```mermaid
flowchart LR
  ams["AmsRepositoryImpl.getAms<br/>printers, AMS status, loaded spools"] --> vm["AmsViewModel<br/>units, spoolsById"]
  spools["SpoolRepository.getSpools"] --> vm
  feed["AmsFilamentViewModel"] --> control["PrintControlRepositoryImpl.amsLoad / amsUnload"]
  control --> api["PrinterControlApi<br/>POST printers/{id}/ams/load or unload ?tray_id="]
  sync["SlotWeightSyncViewModel"] --> update["SpoolRepositoryImpl.updateWeight"]
  update --> inv["InventoryApi<br/>PATCH spoolman/inventory/spools/{id}/weight"]
  feed -- changed event --> refresh["AmsViewModel.refresh"]
  sync -- changed event --> refresh
```

## Behavior

- **Tray address.** `AmsTrayAddress.forFeed` gives the printer's tray number: unit times four plus the slot for a regular AMS, the unit id (128 to 135) for an AMS HT.
  Any other unit gets no number, and its Load and Unload buttons are off.
- **Load and unload.** The dialog says, for example, "This feeds filament from X2D · AMS 1 · slot 3 into the printer."
  There is no read-back; the slots are read again after the command is accepted.
- **Update from printer** (`WeightSyncRule`).
  It refuses, with the reason, when:
  - the slot's tray UUID is not a 32-character non-zero id (a third-party tag);
  - the printer reports no percent or 0;
  - the inventory is not Spoolman (the built-in inventory syncs itself);
  - the printer is printing;
  - no inventory spool, or more than one, carries the tray UUID;
  - the slot's recorded spool is a different spool;
  - the spool's label or core weight is unknown;
  - the inventory already matches.
  Otherwise the dialog shows what the inventory says and what the printer says, and one weight update is sent per tap.
  The value sent is the new remaining grams (label weight times percent) plus the core weight, because the weight route takes a gross reading.
  The printer's percent is coarse, about 10 g steps on a 1 kg spool.
- **Scan NFC.** A tag that belongs to a spool opens "Spool found" with its filament and this slot, and Load continues to the insert pause (design 55).
  A tag no spool carries shows a message and does nothing.
- **Assignment confirmation** (`ConfirmLoadDialog`) appears when the slot raises a warning after the insert (design 55).
  It shows the spool (color, material, grams left of label weight, location) and the target slot with its current content.
  It also says what will happen (the inventory records the spool; Bambuddy may set the slot on the printer) and lists any warnings from the assignment policy.
  Both entry points, a picked spool and a scanned tag, reach it through the same check.
- **Confirm dialog.** Buttons are end-aligned with Cancel on the left, 16 dp apart, each at least 48 dp tall and 96 dp wide.
  Confirm is filled; Cancel is outlined.
  For a destructive confirm, Confirm is filled in the error color and Cancel is a plain text button.
  The body scrolls when tall, and the buttons wrap onto a second line at large font sizes.
  A dialog with a null confirm label shows only Cancel (the NFC scan wait).
  Dialogs with several different choices (the NFC tag result and the barcode lookup consent) do not use it.
  The filled and outlined emphasis, the red destructive confirm and the 16 dp gap are this app's choice.
  The 48 dp height and the 8 dp minimum gap between targets are Google's touch-target minimums (as the code's comments state; not verified against the Google page).
- **Bambu tray UUID.** The "Update inventory from printer" button shows only when `TagIds.isBambuTrayUuid` accepts the slot's tray UUID (32 characters, not all zeros), the same test `WeightSyncRule` and the grams hint use.
- **Load into a slot.** The slot chooser (`LoadIntoSlotSheet`) draws each unit with the shared `AmsSlotRow`, so it shows the amount, low stock, the mismatch marker, the "in use" mark and the reason when slot changes are off.
- **Load confirmation.** "Now:" shows the slot's label and its estimated grams (`SlotFillRule.estimate` with the recorded spool), not the printer's raw percent.
- **Material comparison.** `SlotReadBack.sameMaterial` is the one comparison: case and punctuation are ignored, and a blank side matches.
  The load warnings and the mismatch marker both use it.

## Tests

- Unit tests cover `AmsTrayAddress` (including AMS HT and unaddressable units), `WeightSyncRule`, `SlotFillRule`, and the gated feed commands.
- View model tests cover feed, scan, sync and assignment.
- The dialog spacing and cancel-style rule are tested against the 48 dp and 8 dp minimums.
- A real load or unload on a printer, and how the sheet and dialogs look, are not covered by tests.
