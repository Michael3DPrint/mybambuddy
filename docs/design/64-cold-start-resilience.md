# 64: Cold-start resilience

The app copes with a slow first connection after launch or a pause by trying again sooner, showing saved printers while it waits, and not calling the app offline during the first seconds.
Reads that fail before they are sent are repeated with short pauses, and writes are never repeated.
The open item is OI-77.

## Why

At launch, and when the app returns after a pause, several requests start together: the printer list, one status read per printer and the upkeep overview, plus a photo for each printer that has no saved photo.
Over a Tailscale address the first packets after a pause can take several seconds while the tunnel wakes.
Each request has one 10 s connect limit and none is repeated after a timeout (`ReadRetryInterceptor`), so each fails on its own.
Two failures in a row mark the whole app offline (`DefaultConnectivityStatus`, two failures), which shows the offline banner and switches the controls off.
The Printers tab shows a skeleton until the first answer, even though a saved copy of the list exists.

Not verified: that the tunnel wake is the cause on the owner's phone.
This design therefore logs how long the first answer takes, so a device run shows it.
Public sources agree on the retry rules below (capped backoff, reads only, a limit on the whole call).
No source describes this exact cold path, and the shorter connect limit is reasoning, not a finding: a connection attempt started after the tunnel is up connects at once, while one started during the wake keeps retransmitting slowly.

## Decisions

- The connect limit changes from 10 s to 5 s for `GET` and `HEAD` only, set for each call in the retry interceptor.
  Every other request keeps 10 s, because a write is never repeated and must not lose half its connect window (uploads and the diagnostics call are built from the same client).
  Read and write limits stay 10 s, and the whole-call limit stays 30 s.
- A read (`GET`, `HEAD`) that fails before its request was sent is repeated up to twice, after 1 s and then 2 s.
  The worst case is three tries of 5 s plus the two pauses, 18 s, inside the 30 s call limit.
- "Before it was sent" is known without guessing from error text: a network interceptor marks the request when a connection exists (`SentMarkerInterceptor` and `SentMarker`), and a failure with no mark is a connect failure.
  A read timeout after sending is not repeated, because the server may be slow and a repeat doubles the wait.
  A dropped keep-alive connection is still repeated at once; design 67 raises that from once to twice.
- A write is never repeated, whatever failed (rule: a single attempt for anything that can hurt).
- The camera client is built from the shared client and is taken out of this retry.
  Its stream already reconnects (design 56), its photos get their own single retry (design 65), and a retry here would stack on those with no whole-call limit on the camera client, which turns that limit off.
- The pause is taken on a network thread, so the interceptor checks that the call was not cancelled after each pause, and an OkHttp thread held for up to 3 s counts against the five calls per host.
- The Printers tab shows the saved list at once when it opens, with a strip "Saved list from HH:MM, updating", and the first live answer replaces it.
  Only the Printers list shows a saved copy at once; the printer detail screen keeps its current rule of a live read first, with the saved copy only after the read fails.
- For 15 s after launch and after each return to the foreground, the offline banner reads "Connecting to the server" in a neutral style instead of the offline wording.
  The failure count and `isOffline` do not change, so the controls stay switched off whenever the app shows a saved copy: the command checks read `isOffline`, and a saved "idle" must not let a command through (design 16).
  The banner is not hidden, because `AppShell` removes the status-bar gap only while `isOffline` is true and a hidden banner would leave a gap, and because saved data must never look live.
  A success ends the 15 s early.
  After the 15 s the banner reads as today.
- When the first success after launch or return arrives, one log line says how many milliseconds it took.
  It names no address.
- Rejected: a warm-up probe gate before all requests.
  No source supports it, it adds a second code path to every request, and the retry and saved list already cover the same failure.
  Reconsider it only if the logged first-answer time shows several slow seconds after these changes.
- Rejected: longer connect limits, because six requests would still each wait out the cold path and a dead server would hold every screen longer.
- Rejected: repeating every failure, because a timed-out write could be sent twice.

## Design

Facts shown:

| Fact | Source | Formatter |
|---|---|---|
| Time the saved list was saved | `OfflineState.dataFrom` | `OfflineBanner` |

The strip writes the time the way `OfflineBanner` does, from the same kind of value.
The offline banner appears later, only after the 15 s grace, so it is not shown for a path that is merely waking.

```text
 first seconds, saved list            after the first live answer
 +--------------------------+         +--------------------------+
 | Saved list from 09:41,   |         | Printers                 |
 | updating                 |         |                          |
 +--------------------------+         +--------------------------+
 | printer card (saved)     |         | printer card (live)      |
 | printer card (saved)     |         | printer card (live)      |
 +--------------------------+         +--------------------------+
```

```mermaid
flowchart TD
  open["Printers tab opens"] --> saved{"saved list younger than 1 h?"}
  saved -- yes --> showSaved["show saved list with the updating strip"]
  saved -- no --> skeleton["show skeleton"]
  showSaved --> read["read the printer list"]
  skeleton --> read
  read -- "answer" --> live["show live list, remove strip, log first-answer time"]
  read -- "failed before it was sent" --> again{"fewer than 2 repeats?"}
  again -- yes --> pause["wait 1 s, then 2 s"]
  pause --> read
  again -- no --> grace{"inside the 15 s grace?"}
  grace -- yes --> keep["counted as today; the banner reads Connecting; the next poll tries again"]
  grace -- no --> count["counted as today; the banner shows when offline"]
  read -- "read timeout after sending" --> grace
```

```mermaid
flowchart LR
  screen[PrintersScreen] --> vm[PrintersViewModel]
  vm --> repo[CachingPrinterRepository]
  repo --> savedList["SavedPrinters from the saved copy"]
  repo --> live[PrinterRepositoryImpl]
  live --> api[Retrofit API]
  api --> client["shared client: ReadRetryInterceptor and SentMarkerInterceptor"]
  client --> server[server]
  activity[MainActivity onStart] --> grace["DefaultConnectivityStatus grace"]
  repo --> grace
```

## Behavior

- The pauses and the repeat count are pure code (`ReadRetryPolicy`) and are tested without a network.
- `PrinterRepository` gains a read of the saved list that returns `SavedPrinters` (the list and its save time) or nothing, with a default that returns nothing.
  `CachingPrinterRepository` overrides it and applies the one-hour age of `CacheAges`.
  `WidgetFeedingPrinterRepository` passes it on because it delegates the rest of the interface.
- The grace is a method on the connectivity object, started by `MainActivity` when it comes to the foreground (it has no `onStart` today, so one is added), so the rule stays in `DefaultConnectivityStatus` and takes a clock for tests.
- `OfflineState` gains `graceUntil` (the end of the grace, with `inGrace(now)` to ask it) and `answered` (true after the first live answer since launch or return).
  `OfflineBanner` changes only its wording while the grace runs and ends the wording itself when the clock passes `graceUntil`; every other reader of `isOffline` is unchanged.
- The saved-list strip shows while `answered` is false, so a saved copy served after a failed read keeps its strip instead of passing as live.
- The saved list is shown only while the screen has no live answer; a failed live read keeps it, as the screen keeps its last data today.
- The saved list is read from a file, so the read runs off the main thread.
- A saved printer that no longer exists on the server can be tapped; its detail read then fails with the usual error.
- The saved list's HMS errors are shown with the saved strip.
  What the printer record's error list means when the live status is missing is a separate fix.

## Tests

- `ReadRetryPolicyTest` checks the pauses of 1 s and 2 s and the stop after two repeats.
- `ReadRetryInterceptorTest` already checks a dropped read repeated once, a write never repeated, a timeout not repeated and an error status not repeated.
  It gains a case for a `GET` that fails before sending being repeated twice with the pauses.
  The dropped-read case is adjusted to the sent marker.
- `DefaultConnectivityStatusTest` gains cases: inside the grace `inGrace(now)` is true while `isOffline` still follows the failure count, a success ends the grace and sets `answered`, and `inGrace(now)` is false after 15 s.
- A test builds the camera client and checks it holds no retry interceptor, and that a `POST` keeps the 10 s connect limit.
- `PrintersViewModelTest` gains cases: a saved list shows at once with its save time, the live answer replaces it, a failed live read keeps it, and no saved list shows the skeleton.
- Only a device shows the cold tunnel.
  The owner's check is to open the app after a pause and read the logged first-answer time.
- Not verified: that the tunnel wake is the slow part, and how long the first answer takes on the owner's phone.
- Live check: not run.
  Nothing new is sent to the server; the only live comparison is the first-answer time the log line reports on the owner's phone.
