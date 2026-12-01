# 52: Filament preset for barcode spools

A spool created from a barcode carries a Bambuddy filament preset: one of the owner's own presets when exactly one fits, else Bambuddy's built-in "Generic" preset for the material.
The preset decides the filament type and settings the printer shows when the spool is loaded into a slot.
The design is not built; the open item is OI-65.

## Decisions

- A spool's preset is the `slicer_filament` (preset ID) and `slicer_filament_name` pair on the Bambuddy spool.
  Both of Bambuddy's inventory modes accept the pair on create (read from its source), and `SpoolCreateRequest` does not send it yet.
- Loading a spool into a slot is what pushes the filament to the printer.
  Bambuddy's assign route publishes the slot's filament setting from the spool's preset.
  It falls back to a generic ID by material when the spool has none (read from its source).
  Creating a spool changes nothing on the printer, and loading stays the confirmed control action of design 33.
- The candidates are the three lists Bambuddy's own spool form merges:
  - local profiles (`GET local-presets/`);
  - cloud presets (`GET cloud/settings`, only when the owner is signed in to a cloud);
  - built-in filaments (`GET cloud/builtin-filaments`).
  Each read is optional: one that fails or is empty is skipped, and the spool is still created.
- The match between a barcode and a preset is strict.
  A preset of the owner's own is used only when exactly one candidate names the same material, mentions the brand in its name or vendor field, contains the product words, and has no `@` printer suffix.
  A preset bound to a printer model would configure a slot with a profile another printer lacks, and Bambuddy's spool form leaves that choice to the owner.
- With no such match, the preset is the built-in "Generic" filament for the material (for example "Generic PLA"), looked up by name in the built-in list, so no preset ID is written into the app.
  When that list cannot be read or has no such entry, the app sends no preset, and the server applies its own generic fallback when the spool is loaded.
- Presets are chosen for barcode drafts only; a spool added by hand or from the catalog is sent without a preset.
- The preset rule is a pure function in its own class and the reads are a separate repository, so `BarcodeResolver` does not change.

## Design

```text
 Add spool form (filled from a barcode, design 51)
 +-----------------------------------------+
 | Brand     Polymaker                     |
 | Material  PLA                           |
 | Subtype   Pro                           |
 | Preset    Generic PLA   (change in Bambuddy)
 |                         [Save]          |
 +-----------------------------------------+
```

```mermaid
flowchart TD
  draft["barcode Draft"] --> reads["read local profiles, cloud presets, built-in filaments: each optional"]
  reads --> one{"exactly one of the owner's presets fits?"}
  one -- yes --> own["that preset"]
  one -- no --> generic{"Generic filament for the material in the built-in list?"}
  generic -- yes --> gen["that preset"]
  generic -- no --> none["no preset sent"]
  own --> form["the form shows the preset as a read-only line"]
  gen --> form
  none --> form
  form -- Save --> save[FilamentViewModel.save]
  save --> create[SpoolRepository.createSpool]
  create --> post["POST spoolman/inventory/spools or POST inventory/spools, with slicer_filament and slicer_filament_name"]
```

## Behavior

- A remembered barcode (design 51) stores the preset it was saved with.
- Preset names and vendor text are untrusted: they are cut at a fixed length and stripped of control characters before they are shown or sent back.
- The three reads are GET requests; the only write is the existing spool create, which carries the preset pair.
  Nothing in this path sends a command to the printer.
- The three reads are not compared with the owner's server.
  Their field names come from Bambuddy's source (`filament_id`, `name`, `filament_vendor`, `filament_type`, `setting_id`).
- The three reads need rows in `docs/API_MAP.md` when they are built.

## Tests

- The rule is tested with fakes: one fitting preset of the owner's, two fitting presets (generic), a preset with an `@` suffix (generic), a vendor-field match, no built-in generic (no preset), and an empty or failed list.
- The spool create request is tested with and without the preset pair.
- Only a device shows the form line.
  A real load into a slot is the owner's own test.
- Not verified: whether the three reads have the shapes in Bambuddy's source on the owner's server.
