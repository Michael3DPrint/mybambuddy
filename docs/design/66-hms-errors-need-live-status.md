# 66: A saved printer copy carries no errors, and the error source is logged

When the printer detail screen has to fall back to the saved copy of a printer, the copy's error list is dropped and the errors count as unknown.
The print checks warn when the errors are unknown, and one log line per change says where a printer's errors came from.
The open item is OI-79.

## Why

The owner sees an alert for a Z axis error that the printer and Bambuddy do not show, and Clear HMS does not remove it.
The words "Z axis" appear nowhere in the app, so the text is the description the server sends with the error.

What the code shows:

- `CachingPrinterRepository.fetchPrinter` returns the saved printer, errors included, as a successful read whenever the live read is unreachable.
  The detail screen cannot tell it from a live answer.
- The saved list is refreshed only by the Printers list poll, and the saved copy may be an hour old (`CacheAges`).
- Timeouts are frequent on the owner's phone (design 64), so the fallback is reached often.

Not verified:

- That the owner's phone reaches this fallback when the alert returns.
- Whether the detail screen's poll stops the list poll, which would let the saved copy age.
- What the server lists.
  The recorded printers-list reply has no error list, so the printer record is probably not the source.
  Whether Bambuddy's own screen hides entries its API still returns is unknown.

The log line is there so one run on the phone names the code, the severity and the source.

## Decisions

- A saved copy served for one printer has its error list emptied, `hasHmsWarning` false, and `hmsKnown = false`.
  `Printer` gains `hmsKnown`, true by default so older saved files still read.
- The saved list on the Printers tab keeps its errors, because it is labeled as saved (design 64) and the banner says so.
- The print checks must not read "no errors" as "checked": `PrintCheckInput` gets `hmsKnown` and adds the warning "The printer's errors could not be read" when it is false.
  The print flow and the queue job screen both build that input and both pass it.
- A log line says where a printer's errors came from, with the code and severity of each, and never the description text.
  It is written when the source or the codes change for a printer, not on every poll.
  The sources are the live status, no status (the read failed), and a saved copy.
- Rejected: dropping the record's error fallback in `mapToPrinter`.
  The recorded printers-list reply has no error list, so it probably supplies nothing; it is reconsidered if the log line shows the source "no status" with errors.
- Rejected: an "errors unknown" badge, because it would show on every failed read.
- Not covered: `mapToPrinter` also takes the printer's state, progress and temperatures from the record when the status read fails.
  Whether the same rule applies to them is the owner's decision and a separate change.

## Design

Facts shown: none; this change removes errors from a saved copy and adds no text on a screen.

```mermaid
flowchart TD
  read["detail screen reads the printer"] --> live{"live read answered?"}
  live -- yes --> mapped["errors from the live status; source logged"]
  live -- "no: unreachable" --> saved{"saved copy within its age limit?"}
  saved -- yes --> strip["saved copy with errors emptied and hmsKnown = false; source logged as saved"]
  saved -- no --> err["the usual error"]
  mapped --> screen["error card when there are errors"]
  strip --> screen2["no error card; the banner says the data is saved"]
  strip --> check["print checks: warning that errors could not be read"]
```

```mermaid
flowchart LR
  vm[PrinterDetailViewModel] --> cache[CachingPrinterRepository]
  cache --> live[PrinterRepositoryImpl]
  live --> log["HmsSourceLog"]
  cache --> log
  flow[PrintFlowViewModel] --> checks[PrintValidation]
  queue[QueueJobViewModel] --> checks
```

## Behavior

- A live answer is unchanged.
- The Printers list still serves its saved list with errors while the strip or the offline banner is up.
- Previews and tests that build a `Printer` keep compiling because `hmsKnown` has a default.
- The saved list file is read as before; a file without `hmsKnown` reads as true.

## Tests

- `CachedSourceTest` gains cases: a saved single-printer copy has no errors and `hmsKnown = false`, and the list copy keeps its errors.
- `PrintRulesTest` gains cases: unknown errors give the "could not be read" warning, and a known empty list gives none.
- `HmsSourceLogTest` checks that the line names the source, the code and the severity, never the description, and that an unchanged printer gives no second line.
- Only a device shows the alert.
  The owner's check is to run the app through a poor connection and read the log line when the Z alert returns.
- Live check: not run.
  The app sends nothing new; the log line is what names the source on the owner's phone.
