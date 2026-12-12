# 66: HMS errors come only from the live status

A printer's error list is taken from its live status read and from nothing else.
When the status read fails, the errors are unknown, which is shown as no error badge and raises no alert, and the last known errors are kept for the next check.
The open item is OI-79.

## Why

The owner sees an alert for a Z error that the printer and Bambuddy do not show, and Clear HMS does not remove it.
In `mapToPrinter` the live status wins only when its read succeeded.
When it fails, for example on a timeout, the mapper falls back to the error lists on the printer record: `hms_errors`, then `hms_status`, then the status object nested in the record.
`processPrinterDtos` logs a failed status read but returns the printer as if nothing failed, so the list and the background check see the record's list as if it were live.
The background check alerts on any code that was not in its last memory, so a list that flips between the record's older errors and the live empty list raises an alert each time the old one comes back.
The printer list is also saved with its errors and served for up to an hour while the server is unreachable (`CacheAges`).

Not verified: that the owner's server keeps an older error list on the printer record.
That needs a read of the printer record and its status with the owner's key, which only the phone holds.
If an alert still appears after this change, the live status itself lists the error and the cause is on the server.

## Decisions

- `mapToPrinter` no longer reads any of the record's three error lists.
  With no live status the printer gets no errors and `hmsKnown = false`.
- `Printer` gains `hmsKnown`, true by default so saved lists written before this change still read.
- A printer with `hmsKnown = false` shows no error badge and no "unknown" badge, because the status strip and the offline banner already say the data is not live.
- The print checks must not read "no errors" as "checked": `PrintValidation` gets `hmsKnown` in its input and adds the warning "The printer's errors could not be read" when it is false.
  Both the print flow and the queue job screen build that input from `hasHmsWarning` today, and both are changed.
- The background check skips the error comparison for a printer with `hmsKnown = false` and keeps that printer's remembered codes, so a failed read neither raises nor clears an alert.
- The saved list keeps only what was live when it was saved; a printer saved with `hmsKnown = false` is shown without errors.
- One log line per poll names which source gave the errors (live status or none), with no codes and no address, so a device run shows how often the status read fails.
- Rejected: keeping the record's list as a fallback, because it is how an older error comes back.
- Not covered: `mapToPrinter` also takes the printer's state, progress and temperatures from the record when the status read fails, so the print finished and print failed alerts can flap the same way.
  The owner decides whether the same rule applies to them; it is a separate change.
- Rejected: an "errors unknown" badge, because it would show on every failed read and add noise to the screen.
- Accepted cost: a real error disappears from that printer's card while its status read fails, and returns with the next good read.
  The status strip and the offline banner say the data is not live, and the alert is not raised or cleared by the gap.

## Design

Facts shown: none; this change removes a source of errors and adds no text.

```mermaid
flowchart TD
  poll["poll: read the printer list"] --> each["for each printer: read its status"]
  each -- "status read ok" --> live["errors = the status list, may be empty; hmsKnown = true"]
  each -- "status read failed" --> none["errors = empty; hmsKnown = false"]
  live --> screen["badge and detail card from the errors"]
  none --> screen
  live --> check["background check compares codes with its memory"]
  none --> skip["background check keeps the remembered codes for this printer"]
  check --> alert{"new code?"}
  alert -- yes --> notify["Printer error alert"]
  alert -- no --> quiet["nothing"]
```

```mermaid
flowchart LR
  api["PrinterApi: getPrinters, getPrinterStatus"] --> impl[PrinterRepositoryImpl]
  impl --> mapper["mapToPrinter"]
  mapper --> cache[CachingPrinterRepository]
  cache --> vm[PrintersViewModel]
  impl --> runner[AlertRunner]
  runner --> rules[AlertRules]
```

## Behavior

- A status read that succeeds with an empty list means no errors, as today.
- The detail screen reads the printer record and its status; with no status it shows no errors, the same rule.
- `hmsKnown` is part of the saved list file; a file without it reads as true, because the app's JSON reader fills a missing field from its default.
- `PrinterObservation` carries `hmsKnown` from the printer to `AlertRules`, which is where the remembered codes are kept.
- The detail screen and its pane show the error card only when `hasHmsWarning` is true, so an unknown list shows no card there either.
- Previews and tests that build a `Printer` keep compiling because `hmsKnown` has a default.

## Tests

- `PrinterMapperTest` gains cases: no status gives no errors and `hmsKnown = false` even when the record lists errors, and a status with an empty list gives no errors and `hmsKnown = true`.
- `PrintValidation` tests gain a case: an unknown error list gives the "could not be read" warning and a known empty one gives none.
- `AlertsTest` gains cases: a printer with `hmsKnown = false` keeps its remembered codes and raises nothing, and the old code returning after a failed read raises no alert.
- Not verified: the alert on a device.
  The owner's check is to leave the app running through a poor connection and see whether the Z alert returns.
- Live check: not run.
  Two reads of the owner's server would show whether the printer record keeps an older list than the status; the app sends nothing new.
