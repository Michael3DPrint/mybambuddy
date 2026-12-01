# 51: Barcode product index and remembered barcodes

A scanned product barcode is resolved on the phone first, from an index of the Open Filament Database that the app keeps current, and from barcodes the owner saved.
Only a barcode that neither knows goes to the online lookup, and only with the owner's consent.
The design is not built; the open item is OI-64.

## Decisions

- The index is the database's published barcode index, `api/v1/gtin-index.json` on `api.openfilamentdatabase.org`.
  It is JSON with a version, a generation time and a map from 14-digit zero-padded barcode to entries holding the brand, material, filament name, color name, weight, diameter and a link to the variant file.
  The data is MIT licensed.
  Roughly a quarter of the database's sizes carry a barcode, so the index covers common brands and misses others.
- SpoolmanDB is not a source: its schema and published data have no barcode, SKU or article-number field.
- The app bundles a copy of the file in its assets as the offline starting point, and a refresh stores a newer copy in app-private storage.
  One parser reads both.
- The refresh asks `api/v1/index.json` (a few hundred bytes) for the dataset version, and downloads the barcode index only when that version is newer.
  The download sends the stored `ETag`, so an unchanged file answers 304.
  The index is a few hundred kilobytes on the wire (gzip).
- The refresh runs in the background when the owner starts a scan, at most once a day, and never delays the scan.
  It sends no barcode, no account data and a generic client name; it does reveal the phone's address to the host.
  Settings has a switch for it, on by default.
  Whether the default should be on or ask first is the owner's decision.
- The refresh follows the lookup safety rules: https only, one fixed host, a single attempt with short timeouts, no retry and a hard size cap.
  A failed or invalid download keeps the copy in use.
- A downloaded file is accepted only when it parses, its count matches its entries, every key is 14 digits and its version is newer.
  This checks the file is well-formed, not that it is authentic; the https connection to the fixed host is the trust boundary.
- The index keeps only 1.75 mm entries with a valid barcode check digit.
  Bambu Lab printers take 1.75 mm filament, and a few entries in the database fail the check digit.
- A match fetches the entry's variant file from the same host once, for the color and the empty-spool weight, which fill the form.
  When that fetch fails the form opens without them.
- Lookup order is: remembered barcodes, then the index, then the existing consent-gated online lookup, then "not found".
  The owner's own saved choice wins over the shared dataset, and most scans never reach the network.
- Barcodes are compared as 14-digit numbers padded with leading zeros, so a 12-digit UPC-A and its 13-digit EAN form match.
  An 8-digit code is matched as an EAN-8; UPC-E is not expanded.
- One match fills the Add spool form through the existing draft outcome.
  A barcode that maps to several different products opens the catalog search with the words they share, and the owner picks.
- After a scan that found nothing, or only a search phrase, saving the spool remembers the barcode with the saved draft, and the next scan fills the form.
  The remembered store holds a bounded number of entries, oldest dropped first, in app-private storage; it is not on the server.
  Whether Android's backup restores it depends on the app's backup settings, which are not checked here.
- `BarcodeResolver` only orders the sources.
  The index and the remembered store sit behind one lookup interface, so the resolver asks each in turn.
  The refresh is a separate class, and the preset choice is design 52.
- The remember step lives in the spool repository, so `FilamentViewModel`, which is at its limit of public functions, gains none.
  `openAdd` takes an optional scanned barcode, the add state carries it, and `save` passes it to `createSpool`, which remembers it after a successful create.

## Design

```text
 Scan (design 50)                        Add spool form, filled from the barcode
 +--------------------------------+      +-----------------------------------------+
 | [camera view of the barcode]   |  to  | Found in the barcode list               |
 +--------------------------------+      | Brand     Polymaker                     |
                                         | Material  PLA                           |
 Unknown barcode                         | Subtype   Pro                           |
 +--------------------------------+      | Color     Blue        [swatch]          |
 | No product known for 6938...   |      | Weight    1000 g                        |
 | Fill in the form; the app will |      | Core      (from the database)           |
 | remember this barcode.         |      |                         [Save]          |
 +--------------------------------+      +-----------------------------------------+
```

The lookup order for a scanned code:

```mermaid
flowchart TD
  scan[scanned code] --> parse["BarcodeParser.parse"]
  parse -- "JSON or plain text" --> unchanged[unchanged]
  parse -- "8 to 14 digits" --> norm["normalize to 14 digits; a failed check digit asks the owner to scan again"]
  norm --> remembered{"remembered barcodes has it?"}
  remembered -- yes --> draft1["Draft: filled form"]
  remembered -- no --> index{"index has it?"}
  index -- "one product" --> variant["variant file: color, core weight"]
  variant --> draft2["Draft: found in the barcode list"]
  index -- "several different products" --> search["Search: words they share, owner picks"]
  index -- no --> consent{consent}
  consent -- ASK --> ask["ask, then online lookup: existing"]
  consent -- ALWAYS --> online["online lookup: existing"]
  consent -- NEVER --> notfound1["NotFound message"]
  ask --> miss{"online miss or error?"}
  online --> miss
  miss -- yes --> notfound2["NotFound message, form opens with the barcode attached"]
```

Saving after a scan that was not a Draft:

```mermaid
flowchart TD
  save["Save after a scan that was not a Draft"] --> create["createSpool: draft, barcode"]
  create -- success --> remember["remember: barcode, draft"]
  create -- failed --> nothing["a failed create remembers nothing"]
```

The data flow of a scan and of the save:

```mermaid
flowchart TD
  screen[FilamentScreen] --> intake["BarcodeIntakeViewModel.scan"]
  intake --> refresher["BarcodeIndexRefresher: background, at most daily"]
  refresher --> version["GET api/v1/index.json: version"]
  refresher --> download["GET api/v1/gtin-index.json with If-None-Match"]
  download --> copy["validate, then app-private copy"]
  intake --> scanner["BarcodeScanner: design 50"]
  intake --> resolver[BarcodeResolver]
  resolver --> remembered["remembered-barcode store: app-private"]
  resolver --> index["barcode index: app-private copy, else assets; parsed once into memory"]
  resolver --> variant["variant file GET: color, core weight"]
  resolver --> lookup["EanLookup: UpcItemDbLookup, existing"]
  intake --> outcome[BarcodeOutcome]
  outcome --> open["FilamentViewModel.openAdd: draft, barcode"]
  open --> state[AddSpoolState]
  sheet[AddSpoolSheet] -- save --> save[FilamentViewModel.save]
  save --> create["SpoolRepository.createSpool: draft, barcode"]
  create -- success --> remember["remembered-barcode store: remember, barcode, draft"]
```

## Behavior

- An index entry gives the barcode, brand, material, filament name, color name, weight and the variant link.
  The draft's subtype is the filament name with the brand and material words and punctuation removed, so "Polymaker™ PLA Pro" becomes "Pro" and "Polylite PETG" becomes "Polylite".
  Not verified: whether Bambuddy matches a subtype typed this way to its own filament names.
- The color is the database's value, a product-page color that can differ from the real spool.
  The owner reviews the form before saving, as with any scan.
- A remembered barcode stores brand, material, subtype, color name, color hex, weight and preset; it holds no spool id, server address or key.
- The index is held in memory after the first parse and never written by a scan.
  Parsing time on a phone is not measured; if it is slow, the refresh converts the file to a compact form once.
- A missing or malformed copy behaves as an empty index: the chain continues to the online lookup.
- Text from the index and the variant file is untrusted: it is cut at a fixed length and stripped of control characters before use.
- The only writes in this path are the existing spool create; nothing is sent to the printer.

## Tests

- Pure rules: barcode normalization and check digit, the subtype rule, index parsing and validation (bad check digit, wrong diameter, count mismatch, older version), and index lookup for one match, several matches and a miss.
- The refresher is tested against a local mock server: a newer version downloads, an unchanged version and a 304 do not, a failed or invalid download keeps the old copy, and an oversize body is refused.
- The resolver order is tested with fakes: a remembered hit never calls the index or the online lookup, and an index hit never calls the online lookup.
- The repository is tested for remembering on a successful create and not on a failed one, and the remembered store for a round trip, replacement and the entry limit.
- The bundled copy is checked by a unit test: it parses and passes the same validation as a download.
- Only a device shows the real refresh over the network and the form.
  The owner's older PolyLite PLA Pro spool is not in the database, so scanning it exercises the remember path.
