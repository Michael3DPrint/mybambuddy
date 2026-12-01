# 32: Printer filament and Tools tab

A printer's page shows the filament loaded in its AMS on the Overview tab and moves tools, diagnostics and upkeep to the Tools tab.
The slot tiles are shared with the Filament tab, and a slot tap opens the slot sheet described in design 33.
Reading is a plain GET; nothing is sent unless a confirmed action says so.
The design is built.

## Decisions

- The printer page has three tabs: Overview, Queue and Tools (`PrinterTab`).
  The sections of the Tools tab are described in design 37.
- Overview shows one `AmsSlotRow` per AMS unit of this printer: the unit name with a gear that opens the unit sheet (design 45), then the slot tiles, all in one outlined card.
- `PrinterFilter.ams` filters the whole AMS list to this printer.
  The whole list is read because slot-change warnings (for example a spool already in another slot) need every unit.
- The slot tile and the slot sheet are shared composables, so the printer page and the Filament tab behave the same.
- The external spool holder is not part of the AMS data the app reads, so it is not listed.
- Overview lists and explains the errors on `HmsAdviceCard`; Clear HMS errors is offered there and on the Tools tab, with the same confirmation.
- The slot bar keeps one length and fades out from where the amount ends.
  Rejected: a bar that changes length, or one opacity for the whole bar, because neither shows the level.

## Design

![A printer page on the Overview tab with the camera, progress and the printer notice card](../images/printer-detail.svg)

```text
Overview                                     Tools tab
 ... status, camera, controls ...             [Overview][Queue][Tools]
 AMS 1 +-------+ +-------+ +-------+ +-------+   Printer Status (errors, Clear HMS errors)
 (gear)|  PLA  | |  PETG | | Empty | |  PLA  |   AMS (status line, drying)
       |  (1)  | |  (2)  | |  (o)3 | |  (4)  |   Diagnostics (connection, remote control, slicing)
       | ===== | | ===== | |       | | ===== |   Maintenance
       | ~800 g| | ~630 g| |   -   | | !~120 |
       +-------+ +-------+ +-------+ +-------+
```

A slot tile shows, from top to bottom, the material, the color swatch with the slot number inside, the bar and the estimated grams.
A slot with a recorded spool shows a small inventory icon next to the grams, spoken as "in use".
An empty slot shows "Empty", an outlined circle and a dash.

Data flow:

```mermaid
flowchart TD
  section["PrinterFilamentSection (Overview) / ToolsPage (Tools tab)"] --> refresh["AmsViewModel.refresh()"]
  refresh --> ams["AmsRepository.getAms() (AmsRepositoryImpl: printers, then slot assignments, then each printer's AMS status)"]
  refresh --> spools["SpoolRepository.getSpools() (spoolsById, for linked spools)"]
  ams --> ok[AmsListState.Success]
  spools --> ok
  ok --> filter["PrinterFilter.ams(units, printerId)"]
  filter --> row[AmsSlotRow]
  row --> tile["SlotTile (SlotFillRule, barStops)"]
```

Slot taps, change events and the tool controls connect to that flow.

```mermaid
flowchart TD
  tap[slot tap] --> choose[AmsViewModel.chooseSlot]
  choose --> host["SlotPickerHost (design 33)"]
  assign[SlotAssignmentViewModel.changed] --> refresh["AmsViewModel.refresh()"]
  filament[AmsFilamentViewModel.changed] --> refresh
  weight[SlotWeightSyncViewModel.changed] --> refresh
  detail["PrinterDetailViewModel (capabilities)"] --> avail[ToolAvailability]
  avail --> controls[Tools tab controls and reasons]
```

Facts shown:

| Fact | Source | Formatter |
|---|---|---|
| Amount left in a slot | AmsTray.remainPercent, Spool.remainingGrams | SlotFillRule.estimate, formatGramsLeft |
| Low stock in a slot | Spool.lowStockPct, AmsTray.remainPercent | LowStockPolicy.slotIsLow |
| Slot and spool differ | AmsTray, Spool | SlotMismatchRule.check |

## Behavior

- Without an AMS the section says "No AMS reported for this printer." in one line.
  A failed read shows `ErrorNotice` with a retry; a refresh that fails keeps the last data.
  A printer whose status read fails is left out of the list, so it shows the same "No AMS" line.
- The estimate behind the bar and grams is `SlotFillRule.estimate`, in this order:
  1. A Bambu RFID slot with a printer percent: that percent of the linked spool's label weight, or of an assumed 1000 g.
     The printer measured it, so it beats an inventory record that may be stale.
  2. A linked inventory spool: its remaining grams over its label weight.
  3. A printer percent on an assumed 1000 g spool.
  4. Otherwise the tile shows a dash.
- Grams always show a leading "~" because they are estimates.
- The bar is solid up to the fraction, fades to a tint of 10 percent opacity over the next 8 percent of its length, then stays faint.
  With no estimate it is faint all along.
- Low stock follows the recorded spool's own rule (`LowStockPolicy.slotIsLow`): the spool's `lowStockPct`, as on the Spools tab and in the alerts.
  A slot with no recorded spool uses its fill percent with the default threshold.
  The bar and grams turn red and a warning icon appears, so low stock is not shown by color alone.
- The slot number is drawn in black or white, whichever reads on the swatch color.
- Clear HMS errors asks first, is off with the reason when the tools rule says clearing is unavailable, and sends one command through `PrintControlRepositoryImpl.clearHms`, which checks the same rule.

## Slot and spool mismatch

A slot tile marks a slot whose printer data disagrees with the spool recorded in it, and the slot sheet says what differs and what fixes it.
The printer and the inventory are separate sources, and both are shown as they are; the marker makes a disagreement visible instead of leaving the Spools tab and the slot tile to contradict each other silently.

### Mismatch decisions

- One pure rule, `SlotMismatchRule.check(tray, linkedSpool)`, sits next to `SlotFillRule` and returns the list of differences.
  `AmsSlotRow` calls it, so every screen that draws slot tiles shows the same marker.
  Those are the Filament tab, the printer page, and `AmsTilePicker` in the print flow (`PrintReviewStep`, `SlicePageContent`) and the queue job settings (`JobSettingsTab`).
- `AmsTilePicker` takes `spoolsById` as a parameter.
  `PrintFlowViewModel` and `QueueJobViewModel` take `SpoolRepository`, read the spools next to the AMS units, and put `spoolsById` in their state.
  `SlicePageContent` and `SlicePageDialog` take it as a parameter.
  A failed spool read leaves the map empty: tiles without the spool's grams and without a marker.
- Material and color reuse `SlotReadBack.compare`, the check that already confirms a slot after a load, so a slot reads as matching in exactly the cases a load is confirmed.
- Grams differ when the slot's estimate and the spool's remaining grams are more than 10 percent of the label weight apart.
  The printer's percent moves in steps of about 10 g on a 1 kg spool, so a smaller gap is noise.
- An empty slot, a slot with no recorded spool, or a slot with no estimate has no mismatch.
- A grams difference only occurs on an RFID slot, because without a tag the estimate is the linked spool's own grams.
  Its hint is "Update from printer" when `TagIds.isBambuTrayUuid` accepts the slot's tray UUID, the same test the button and `WeightSyncRule` use; otherwise it is "check the spool record".
  The hint does not read the inventory mode, because `WeightSyncRule` already refuses outside Spoolman mode with its reason.
- The rule never sends anything.
  Each fix is an action that already exists, with its own confirmation and gate (design 33).
- `SlotCandidates.of` passes the linked spool to `SlotFillRule.estimate`, so the print flow shows the same grams as the AMS tiles.
  Rejected: a second, print-only estimate.

### Mismatch design

```text
 Slot tile with a mismatch            Slot sheet, top
 +-------+                            +------------------------------------------+
 |  PLA ≠|                            | Slot 4 · Bambu Lab PLA Metal             |
 |  (4)  |                            | ≠ The printer differs from this spool:   |
 | ===== |                            |   Colour: printer FFFFFF, spool Iron Gray|
 | ~900 g|                            |   This spool has a tag the AMS did not   |
 +-------+                            |   read. Take it out and put it back ...  |
                                      | ... existing slot actions (design 33) ...|
                                      +------------------------------------------+
```

The marker is an icon.
The tile is one button for a screen reader, so its spoken description (`SlotSpeech`) ends with "printer and spool differ", and the marker does not rely on color.

Flow:

```mermaid
flowchart TD
  start[tray + linked spool] --> empty{"empty slot, or no spool?"}
  empty -- yes --> none1[no marker]
  empty -- no --> cmp[SlotReadBack.compare]
  cmp -- DIFFERENT --> mc[MATERIAL or COLOUR]
  cmp --> grams{"absolute difference of estimate grams and spool grams is over 10 % of label weight?"}
  grams -- yes --> g[GRAMS]
  grams -- no --> none2["no differences: no marker"]
```

For each difference, the sheet shows one hint.

```mermaid
flowchart LR
  g1["GRAMS, Bambu tray UUID"] --> h1["Update from printer (WeightSyncRule decides, design 33)"]
  g2["GRAMS, no Bambu tray UUID"] --> h2["the printer takes the tag's settings; check the spool record"]
  c1["COLOUR or MATERIAL, RFID slot"] --> h2
  c2["COLOUR or MATERIAL, spool has a tag, slot read none"] --> h3["take the spool out and put it back so the AMS reads the tag"]
  c3["COLOUR or MATERIAL otherwise"] --> h4["load the spool into the slot again to resend its settings (confirmed load)"]
```

Data flow:

On the AMS screens, the tile and the slot sheet both call the rule.

```mermaid
flowchart TD
  vm["AmsViewModel (units, spoolsById)"] --> row[AmsSlotRow]
  row --> tile[SlotTile]
  tile --> rule1["SlotMismatchRule.check(tray, linked spool)"]
  rule1 --> marker[marker and spoken text]
  vm --> tap[slot tap]
  tap --> choose[AmsViewModel.chooseSlot]
  choose --> host[SlotPickerHost]
  host --> sheet[ModalBottomSheet]
  sheet --> slot[SlotSheet]
  slot --> note[SlotMismatchNote]
  note --> rule2["SlotMismatchRule.check, SlotMismatchText.lines"]
  rule2 --> hints[differences and hints]
```

In the print flow and the queue job settings, the view models read the spools next to the AMS units.

```mermaid
flowchart TD
  vms["PrintFlowViewModel / QueueJobViewModel"] --> read["AmsRepository.getAms() and SpoolRepository.getSpools()"]
  read --> state["state.units, state.spoolsById"]
  state --> cand["SlotCandidates.of(units, printerId, spoolsById)"]
  cand --> est["SlotFillRule.estimate(tray, linked spool)"]
  state --> screens["PrintReviewStep / SlicePageContent / SlicePageDialog / JobSettingsTab"]
  screens --> picker["AmsTilePicker(units, spoolsById)"]
  picker --> row[AmsSlotRow]
```

### Mismatch behavior

- A refresh after any slot action runs the rule again, so the marker clears once the printer and the spool agree.
- The tray's text is sanitized when the AMS is read (`AmsRepositoryImpl`).
  The spool's material and color name are shown as the Spools tab shows them.

## Tests

- Unit tests cover `SlotFillRule`, `barStops`, `PrinterFilter`, the scoped view models, and the clear command with its gate.
- `SlotMismatchRule` is tested for a matching slot, a color or material difference, grams just under and just over the threshold, an empty slot, no spool, another spool and no estimate, and for each hint.
- `SlotMismatchText` is tested for the wording of each difference and for a hint that is not repeated.
- `SlotCandidates`, `PrintFlowViewModel` and `QueueJobViewModel` are tested with a recorded spool and with a failed spool read.
- How the tiles and the bar look on a device is not covered by tests.
- Live check: on <server>, `GET printers/{id}/status` and the Spoolman slot assignments showed slot 3 at 60 percent against a spool record of 750 g, and slot 4 white against a dark gray spool; both are the cases the marker covers.
