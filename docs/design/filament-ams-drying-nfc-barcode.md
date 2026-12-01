# Filament tab: spools, AMS, drying, NFC tags and barcode

The Filament tab has two sections: Spools (list, add, detail) and AMS & Drying.
Spools can be added by hand, from the product catalog, or by scanning a barcode or QR code.
A spool can get an OpenTag3D NFC tag, and a scanned tag opens its spool or loads it into an AMS slot.
The design is built.
Slot loading rules are in design 9 and design 33, spool locations in design 49.

## Decisions

- Spools are read and created through Bambuddy's inventory routes, which hide whether Spoolman or Bambuddy's own inventory is behind them.
  `InventoryModeProvider` reads `spoolman/status` once and picks the `spoolman/inventory/...` or `inventory/...` routes.
- The catalog (SpoolmanDB) is read directly from Spoolman, because the Bambuddy routes do not expose it.
  Its address comes from Bambuddy; `CatalogRepositoryImpl` swaps in the Bambuddy host when Spoolman reports an address the phone cannot reach.
- Tags use OpenTag3D on NTAG215, the format Bambuddy's own tag encoder writes (`backend/app/services/opentag3d.py` in Bambuddy), so tags work with both.
  `OpenTag3d` writes a 102-byte payload: material 5 characters, modifiers 5, brand 16, color name 32; longer text is cut.
  A tag with no OpenTag3D record, such as a Bambu spool's own tag, gives the app only its UID.
- The NFC reader (NFC-A and NFC-V) is on only while a read or write dialog is open (`NfcGateway.setListening`).
  A tag tapped outside a dialog arrives through the manifest's `NDEF_DISCOVERED` filter for `application/opentag3d`; the app only reads it and shows the scan dialog.
- Barcode scanning uses Google's code scanner (`play-services-code-scanner`), which needs Google Play services; the app declares no camera permission.
- Drying and slot assignment are control calls: one attempt, never retried.
  Drying shows the server's refusal message as is and starts only after a confirmation dialog.

## Design

![The Filament tab with a list of spools, their remaining grams and where each is kept](../images/spools.svg)

Filament tab:

```text
 Filament                                   (read tag)
 [ Spools ] [ AMS & Drying ]                 (AppTabRow)
 Spools: one card per spool, remaining grams, where it is loaded (SpoolLocations)   [ + ] opens Add spool
 AMS & Drying: one card per AMS unit: humidity, temperature, slots, drying panel
```

The Add spool sheet has a scan button, a catalog search box (results fill the form), then brand, material, type, color name, color hex and net weight.
The spool detail sheet shows the remaining grams, the usage list, Weigh (only when the Spoolman inventory is in use), Load into AMS, and Write NFC tag with the linked tag or "No NFC tag linked yet" (without NFC, a note says so).

Add by barcode (`BarcodeResolver`):

```mermaid
flowchart TD
  scan[Scan] --> gms[GmsBarcodeScanner]
  gms -- "cancel or scanner failure" --> back["back to the sheet"]
  gms -- text --> parse[BarcodeParser.parse]
  parse -- "JSON with a material field" --> draft["Draft: form filled, user reviews and saves"]
  parse -- "8 to 14 digits: EAN or UPC" --> consent{consent}
  consent -- ASK --> ask["ask the user, then look up the digits online"]
  consent -- ALWAYS --> online["look up online"]
  consent -- NEVER --> never["not known locally, search by name"]
  ask --> hit{"online result"}
  online --> hit
  hit -- hit --> filled["catalog search box filled with the cleaned title"]
  hit -- "miss or error" --> msg[message]
  parse -- "other text" --> box["catalog search box filled; empty text gives a message"]
```

Write and read an NFC tag (`NfcTagViewModel`):

```mermaid
flowchart TD
  detail["Spool detail: Write NFC tag"] --> dialog["dialog, reader on"]
  dialog --> held["tag held"]
  held --> encode["OpenTag3d.encode"]
  encode --> write["writeMimeRecord: application/opentag3d"]
  write -- "TooSmall, ReadOnly or Failed" --> msg1["message, no link made"]
  write -- Success --> link["SpoolRepository.linkTag: uid"]
  link -- ok --> done["Tag written and linked, spool list reloads"]
  link -- error --> err["Tag written, but linking failed: the server message, for example the tag belongs to another spool"]
  scan["Scan NFC tag"] --> read["read, match the UID against the spool list"]
  read -- "known spool" --> known["Open spool, or Load into AMS: see below"]
  read -- "unknown tag" --> unknown["shows the OpenTag3D data it carries, which can fill the add form; a tag without such data shows only its ID"]
```

Load a scanned spool into a slot:

1. `NfcTagViewModel.requestLoad` emits a request, and `FilamentScreen` passes it to `SlotAssignmentViewModel.beginLoad`.
2. The user picks a slot, and `SlotAssignmentViewModel.requestLoad` runs the preflight and shows the insert pause (design 55); Loaded runs the warnings and sends when none is raised.
3. One assignment is sent: by `confirmInserted` when no warning is raised, or by `confirmLoad` after the user confirms the warnings.

The assignment can reconfigure the slot's type, color and temperatures on the printer (design 9); it does not feed filament.
A slot can also be filled by scanning a tag from its slot sheet (`SlotNfcScanViewModel`), which shows the spool first (design 55).

Drying (`AmsDryingControls`, design 45) offers a material preset, a temperature in steps of 5 within 45 to 85 °C and a duration of 1 to 24 h, then asks for confirmation and starts.
While drying, the panel shows the state and a Stop button.
Presets in `DryingPresets`: PLA 55 °C, PETG 65, TPU 70, ABS/ASA 80 and PC 80 for 8 h; PA/Nylon 85 °C for 12 h.

Data flow:

Spools and the catalog:

```mermaid
flowchart TD
  screen[FilamentScreen] --> vm[FilamentViewModel]
  vm --> repo[SpoolRepository]
  repo --> caching[CachingSpoolRepository]
  caching --> impl[SpoolRepositoryImpl]
  repo --> inv["InventoryApi: GET/POST (spoolman/)inventory/spools, PATCH tag link and weight"]
  repo --> mode["InventoryModeProvider: GET spoolman/status, cached"]
  repo --> cache["JsonCacheStore: saved spool list, served when the server is unreachable"]
  screen --> catalog[CatalogRepository]
  catalog --> catimpl[CatalogRepositoryImpl]
  catimpl --> db["SpoolmanDbApi on Spoolman, address from InventoryModeProvider"]
```

Barcode and NFC:

```mermaid
flowchart TD
  screen[FilamentScreen] --> intake[BarcodeIntakeViewModel]
  intake --> scanner["BarcodeScanner: GmsBarcodeScanner"]
  intake --> resolver[BarcodeResolver]
  resolver --> lookup["EanLookup: UpcItemDbLookup, https to upcitemdb.com"]
  intake --> outcome[BarcodeOutcome]
  outcome --> add["FilamentViewModel.openAdd and onQueryChanged"]
  screen --> nfc[NfcTagViewModel]
  nfc --> gateway["NfcGateway: AndroidNfcGateway"]
  nfc --> link["SpoolRepository.linkTag"]
  nfc --> linked["linked event"]
  linked --> refresh[FilamentViewModel.refresh]
```

AMS and drying:

```mermaid
flowchart TD
  screen[FilamentScreen] --> ams[AmsViewModel]
  ams --> repo[AmsRepository]
  repo --> caching[CachingAmsRepository]
  caching --> impl[AmsRepositoryImpl]
  repo --> apis["PrinterApi: printers; AmsApi: printer status, slot assignments; JsonCacheStore for the AMS list"]
  screen --> vms["SlotAssignmentViewModel and DryingViewModel"]
  vms --> actions["AmsRepository.loadSpool, unloadSpool, startDrying, stopDrying"]
  actions --> post["AmsApi: POST/DELETE slot assignments, POST printers/{id}/drying/start and stop"]
  vms --> changed["changed event"]
  changed --> refresh[AmsViewModel.refresh]
```

## Behavior

- The AMS list refreshes every 10 s while the AMS & Drying section is visible and the screen is started; the Spools section reads it once to show spool locations.
- Writing to a tag replaces its contents.
  `AndroidNfcGateway` refuses a tag that is read-only or smaller than the encoded message, and formats a blank tag that supports NDEF formatting.
- Tag, scan and lookup text is untrusted: `TagText.sanitize` strips control characters, `OpenTag3d.decode` rejects payloads outside 102 to 1024 bytes, and the barcode text is cut at 256 characters.
- The online lookup sends only the scanned digits, over https to one fixed host, and only with the user's consent (ask, always or never, remembered through `BarcodePrefs`).
- The NFC buttons are shown only when the phone has NFC; the barcode scan button is always shown.
- Not verified: what a real spool's barcode contains, since the text depends on the manufacturer; the lookup chain falls back to manual search.

## Tests

- Unit tests cover the OpenTag3D encoder and decoder, barcode parsing and the resolver chain, the AMS repository, and the view models for barcode intake, NFC, AMS, slot assignment and drying, using fakes.
- No test sends a control call to a real server.
- Only a device shows the scanner, NFC write and read, and drying.
