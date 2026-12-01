# 49: Spool locations

The Spools list and the AMS slot sheet show which printer slot each spool is loaded in, for example "AMS 1, slot 3".
`SpoolLocations` builds the text for the Spools list; the slot sheet builds its per-slot wording with `whereLoaded` from the same AMS units.
The design is built; it reads only and sends nothing to the printer.

## Decisions

- The link from spool to slot is Bambuddy's slot assignments, which `AmsRepositoryImpl` reads into each tray as `loadedSpoolId`: `GET spoolman/inventory/slot-assignments/all` in Spoolman mode, `GET inventory/assignments` in inventory mode.
- `SpoolLocations.of` returns spool id to text.
  The printer name comes first only when more than one printer has units, and a spool in two slots lists both.
- The AMS list is read once when the Spools section opens, with no polling there; a failed read shows no location line and the spool list still works.
- Nothing is written to the server.

## Design

```text
 Spools tab                                    Slot sheet (tap a slot)
 +------------------------------------+        AMS 1 · Slot 1
 | (o) Bambu PLA Basic Blue           |        Current filament
 |     [printer] Loaded: AMS 1, slot 3|        In your inventory
 |     ===----  620 g left of 1000 g  |        (o) Bambu PLA Basic Blue    [printer] In AMS 1 slot 3
 +------------------------------------+        (o) Spare PLA Grey
```

```mermaid
flowchart TD
  screen["FilamentScreen (Spools section opens)"] --> refresh[AmsViewModel.refresh]
  refresh --> get[AmsRepository.getAms]
  get --> impl[AmsRepositoryImpl]
  impl --> api["AmsApi.getSpoolmanSlotAssignments or AmsApi.getInventoryAssignments<br/>by Spoolman mode"]
  api --> dto["SlotAssignmentDto: loadedSpoolId per AmsTray"]
  dto --> ok["AmsListState.Success(units)"]
  ok --> loc["SpoolLocations.of(units): spool id to text"]
  loc --> card["Loaded: ... on each spool card"]
```

The slot sheet reuses the units that are already loaded.

```mermaid
flowchart TD
  sheet["slot sheet (tap a slot)"] --> units[the units already loaded]
  units --> where["whereLoaded(units, slot)"]
  where --> text["In this slot or In AMS n slot m per spool row"]
```

## Behavior

- A spool card that is not loaded shows nothing extra.
- In the slot sheet, `whereLoaded` says "In this slot" for the tapped slot and "In AMS 1 slot 4" for others.
- The slot sheet's current-filament line also names the inventory spool when one is linked.
- A loaded spool whose slot differs from it (`SlotMismatchRule.mismatchesBySpool`) shows one short line under its location, such as "Weight mismatch · Check details".
  `SlotMismatchText.cardNote` builds it from what differs: material, color, weight, or a comma list of them.
  The slot sheet has the full wording (design 32).

## Tests

Pure-rule tests cover one printer, two printers (printer name included), a spool in two slots, and no assignments.
Only a device shows how both screens look.
