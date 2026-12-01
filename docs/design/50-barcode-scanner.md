# 50: Barcode scanner

The scan button opens Google's code scanner configured for the codes the app understands, with auto-zoom on and its module requested at install time.
The scanner's answer says whether a code was read, the owner cancelled, or the scanner failed, so a failure is shown with a reason instead of looking like a cancel.
The design is not built; the open item is OI-63.

## Decisions

- `BarcodeScanner.scan` returns one of three results: a code with its format, a cancel, or a failure with a reason.
  Today it returns a nullable string, and `GmsBarcodeScanner` maps both a cancel and a scanner failure to null, so a failure is invisible.
- The scanner accepts the retail formats EAN-13, EAN-8, UPC-A and UPC-E, and QR codes.
  Retail codes carry a product barcode, and QR carries the JSON that `BarcodeParser` reads.
  Other formats are not accepted, because the parser would only turn them into a search phrase.
- The scanner turns auto-zoom on.
  Google's code scanner leaves it off by default and offers it from version 16.1.0, which the app uses (read from Google's documentation and the version catalog).
- The manifest declares the scanner module (`com.google.mlkit.vision.DEPENDENCIES` with `barcode_ui`), so Google Play services downloads it when the app is installed from the Play Store.
  Without it the module downloads on first use, which fails when the phone is offline then (Google's documentation).
- A cancel is silent.
  A failure shows an error that says what failed and what to do next and links to Help, in the pattern of design 48.
- Whether a read code is valid is decided in the lookup (design 51), not here.

## Design

```text
 Add spool sheet            Scanner (Google Play services)          Result
 +----------------------+   +--------------------------------+
 | [Scan a barcode]     |=> | camera, auto-zoom on           |=> code + format   => lookup
 +----------------------+   |                                |=> cancelled       => back to the sheet, no message
                            |                                |=> failed (reason) => error with Help link

 Failure message
 +--------------------------------------------------+
 | The scanner could not start.                     |
 | It needs Google Play services, and the first     |
 | scan may need an internet connection.   [Help]   |
 +--------------------------------------------------+
```

```mermaid
flowchart TD
  screen[FilamentScreen] --> scan[BarcodeIntakeViewModel.scan]
  scan --> scanner["BarcodeScanner (GmsBarcodeScanner)"]
  scanner --> client["GmsBarcodeScanning client built with the format list and auto-zoom"]
  client --> start[startScan]
  start -- success --> scanned["Scanned(code, format)"]
  scanned --> resolve["BarcodeResolver.resolve (design 51)"]
  start -- canceled --> cancelled[Cancelled]
  cancelled --> idle[IntakeState.Idle]
  start -- failure --> failed["Failed(reason)"]
  failed --> outcome["BarcodeOutcome (scan failed)"]
  outcome --> err["error with Help link"]
```

## Behavior

- A scan that returns no raw value is a failure, not a code.
- The reason is short, user-readable text, never an exception message with internals.
- The scan button is always shown; it needs Google Play services.
- The scanner is not shown on a device without Play services, and the failure message says so.
- Nothing in this path touches the network except the scanner's own module download.

## Tests

- `BarcodeIntakeViewModel` tests with a fake scanner cover a code, a cancel (no outcome, state idle) and a failure (an outcome with the reason, state idle).
- Only a device shows auto-zoom, the format list, the module download and the failure message.
- Not verified: that the owner's missed scans came from the scanner.
  The Polymaker PLA Pro barcode read correctly as a valid EAN-13 and the product lookup found nothing, so the lookup (design 51) is the proven gap.
