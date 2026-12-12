# Open items

This file lists work that is still open or in progress, each with what is left and when it is done.
Finished work is in `docs/TASK_LEDGER.md`.
The rules and the environment are in `AGENTS.md` and `docs/ENGINEERING_STANDARDS.md`.

| ID | Item | Who | Priority |
|---|---|---|---|
| OI-63 | Barcode scanner | agent | high |
| OI-64 | Barcode product index and remembered barcodes | agent | high |
| OI-65 | Filament preset for barcode spools | agent | medium |
| OI-73 | Versioning | agent | medium |
| OI-77 | Cold-start resilience | agent | high |
| OI-78 | Printer card photos refresh on open | agent | medium |
| OI-79 | HMS errors only from the live status | agent | high |
| OI-76 | Navigation 3 | agent | high |
| OI-74 | Insert the spool, then load | owner | high |
| OI-75 | Live camera reconnects | owner | medium |
| OI-59 | Setup help: printer scan and remaining Help links | agent | medium |
| OI-53 | Print flow follow-ups | agent | low |
| OI-22 | UI findings and the user-facing text policy | agent and owner | medium |
| OI-23 | Look and feel: fades on two lists | agent | low |
| OI-26 | Remove the unused dependency groups | agent | medium |
| OI-06 | Restrict cleartext HTTP | agent and owner | medium |
| OI-62 | Drying on the printer page does not refresh or report | agent | medium |
| OI-61 | Remove the layering departures | agent | low |
| OI-02 | Test limited mode | owner | medium |
| OI-17 | Run the instrumented UI tests | owner | low |
| OI-20 | Live-data checks | owner | low |
| OI-21 | Instant alerts | owner | low |
| OI-43 | Spool QR labels (parked) | none | low |

## OI-63 Barcode scanner

Design 50 is written and not built.
Left: the three-way scan result, the format list, auto-zoom, the manifest declaration for the scanner module, the failure message with its Help page, and the tests in the design.
Not verified: that the owner's missed scans came from the scanner, and how the scanner behaves on a device.
Done when the design is built, `./gradlew :app:check` passes, and the owner has scanned a spool on a device.

## OI-64 Barcode product index and remembered barcodes

Design 51 is written and not built.
Build it after OI-63.
Left:

- the bundled copy and its parser;
- the daily refresh with its Settings switch and `docs/API_MAP.md` rows;
- the variant-file fetch;
- the remembered-barcode store and the resolver order;
- the barcode argument on `openAdd` and `createSpool`;
- the third-party notice for the dataset;
- the tests in the design.

Decision for the owner: whether the refresh is on by default or asks first.
Later, only on request: a way to forget a remembered barcode, and contributing missing barcodes to the dataset, which the owner does outside the app.
Not verified: whether Bambuddy matches the subtype the index produces, how long the first parse takes on a phone, and a real scan of the owner's spool.
Done when the design is built, `./gradlew :app:check` passes, and the owner has scanned a spool on a device.

## OI-65 Filament preset for barcode spools

Design 52 is written and not built.
Build it after OI-64.
Left: the preset rule, the three preset reads with `docs/API_MAP.md` rows, the preset pair on the spool create request, the form line, and the tests in the design.
Not verified: the shapes of the three preset reads on the owner's server, and a real slot load with a barcode spool.
Done when the design is built, `./gradlew :app:check` passes, and the owner has loaded a barcode spool into a slot.

## OI-73 Versioning

Design 54 sets the scheme, the one place the number lives, the release steps and the build check.
The scheme, `version.properties`, the build change, the version check and the first changelog section are built.
Left: the owner checks the version in the installed app.
Done when the design is built, `./gradlew :app:check` passes, and the owner has seen the version in the installed app.

## OI-77 Cold-start resilience

Design 64 is built: the shorter connect limit for reads, the repeat of reads that fail before they are sent, the saved printer list with its strip, the start-up grace wording on the offline banner, and the first-answer log line.
Its unit tests pass without a device.
A phone log showed the constant errors come from connections the server closes after 5 s idle, not from the cold path (design 67 closes idle connections after 3 s and repeats a dropped read twice).
Not verified: how the strip, the banner wording and the grace look on a phone, and that the errors are gone over a longer run.
Done when the owner has used the app for a while and reported whether the errors and timeouts are gone.

## OI-78 Printer card photos refresh on open

Design 65 is built: each card fetches one new photo when the Printers tab opens or returns, and repeats a failed fetch once.
The freshness rule is unit-tested; the card itself is not.
Not verified: the behavior on a phone, the retry on a real failed fetch, and how the owner's server answers while the camera is busy.
Done when the owner has opened the tab and seen new photos without pulling to refresh.

## OI-79 Z error alert keeps returning

Design 66 is built: a saved copy of one printer carries no errors and counts as unknown, the print checks warn when errors could not be read, and a log line names where each printer's errors came from.
Its unit tests pass without a device.
The likely cause: the printer detail polls only that printer, so the saved list freezes, and each dropped connection (design 67) showed that frozen copy with its old error.
The live status read in the phone log lists no errors.
Not verified: that this is where the owner's Z alert came from, since no alert showed during the log run.
Left: the owner uses the app for a while and reports whether the alert returns; the log line names its source if it does.
Done when the cause is known and the Z alert no longer returns after the owner has run the app through a poor connection.

## OI-76 Navigation 3

Designs 58 to 61 and 63 move every screen change onto one Navigation 3 back stack.
The keys, the reducer, the shell, the tabs, the pages, the screen transitions (design 63) and the standards are built and tested without a device.
Not verified: every screen's look and Back on a phone, the print flow and queue job dialogs over a tab, the look of the transitions, the wide layout on a tablet, and a notification or tag opening the right page, which only a device shows.
Done when the owner has walked every screen on a phone and a tablet and reported the result.

## OI-74 Insert the spool, then load

Design 55 adds a pause after the slot is picked: the owner puts the spool in and taps Loaded, which sends the assignment unless the slot raises a warning.
A tag scan from the slot sheet first shows the spool and waits for Load.
It is built and unit-tested against fakes.
Not verified: how a real AMS reports a slot right after a manual insert, and how the two dialogs feel on the phone.
Done when the owner has loaded a spool this way on a real printer and reported the result.

## OI-75 Live camera reconnects

Design 56 makes the live view clear a stale frame and reopen a dropped stream, with a limit of five failures.
It is built and its rule is unit-tested.
Not verified: the behavior on a phone after the app returns from the background, which only the owner can try.
Done when the owner has watched the live view survive a background trip and reported the result.

## OI-59 Setup help

Setup help, the welcome screen, Find Bambuddy and the Help buttons are built (design 47).
Left:

- The printer scan through Bambuddy's discovery routes, behind a confirmation.
  It is a server action.
- Help links on the Spoolman "not connected" message and the filament catalog error.
- Android's local-network permission outside the welcome and Find Bambuddy screens.
  On Android 17 a home-network address can be blocked until it is granted.

Done when these are built and tested.

## OI-53 Print flow follow-ups

Re-slice, the slice page, options, scale and slice memory are built (designs 35 and 38 to 40).
Left: the plate-type check once a sourced filament and plate table exists, a thumbnail on the review, an SD-card warning, an options screen, receiving a file from the Share sheet, and carrying a designer's own process settings into a slice.
Not verified: whether the slicer reports progress in the keys the app reads, so the dialog may show a moving bar without a percent.
Done when each is built with tests or dropped.

## OI-22 UI findings and the user-facing text policy

Left:

- Texts built from values (for example "$count printers") still live in code and need rewriting as formatted resources.
- Window insets, which need a check on a device.
- The text policy needs a decision.
  Older screens keep plain texts in string resources, and the print flow, queue job and Setup help screens use literals.
  Either convert them, or record that literals are accepted while the app is English only.

Done when each item is fixed or recorded as accepted in the design that owns it, and the text policy is decided.

## OI-23 Look and feel

The type and shape scales, spacing tokens, skeleton loaders and list animations are built (design 15).
Left: the same fade between loading, error and content on the Printers and Filament lists.
Their branches read the state directly and need a rewrite.
Done when those two lists fade like the others.

## OI-26 Remove the unused dependency groups

No app code imports Room (runtime, ktx and its compiler), CameraX, Compose adaptive, `adaptive-navigation3`, `lifecycle-viewmodel-navigation3` or accompanist-permissions.
Navigation 3 and kotlinx-serialization are used by the back stack (design 58).
Removing them cuts build time, size and one service entry in the merged manifest.
They add no permissions.
Remove one group per commit while online, then run `:app:check` and regenerate `gradle/verification-metadata.xml`.
Removing them with Gradle offline downgrades transitive androidx libraries.
Done when every unused group is gone or has a one-line reason to stay.

## OI-06 Restrict cleartext HTTP

The manifest and `network_security_config.xml` allow cleartext to any host, because the server is a home-network or Tailscale address that cannot be listed in advance.
Options: a code-level check in `ServerUrlPolicy` plus a Settings switch that needs explicit consent for a public host (design 18).
Done when plain HTTP to a public host is refused or needs consent, and a tailnet or home-network setup still works.

## OI-62 Drying on the printer page does not refresh or report

Only `FilamentScreen` collects `DryingViewModel.changed` and `DryingViewModel.messages`.
Starting or stopping drying from the AMS popup or the Tools tab of a printer sends the command, but the unit list is not refreshed and no result message is shown there (design 45).
Collect both flows where `AmsDryingControls` is shown, then refresh the AMS list and show the message.
Done when drying started on the printer page updates the unit and reports the result, with a test.

## OI-61 Remove the layering departures

`docs/ENGINEERING_STANDARDS.md` section 2 names the departures from the layering.
Left:

- The Setup and Settings view models build the connection-test client themselves (`ApiClient`, `ServerProbeApis`).
- The Setup screens create `AndroidNetworkInfo` and `OkHttpHealthProbe` in composable code instead of receiving them from `AppContainer`.

Move the construction into `AppContainer` and give the view models interfaces.
Done when no view model or composable builds a data-layer class, and the standards sentence about it is removed.

## OI-02 Test limited mode

Turn Developer LAN mode off on the printer; the access code can change when it is toggled.
Confirm that:

- The Printers card shows the limited banner.
- Tools shows the controls off with the fix text.
- Pause, cancel, light, speed, clear errors, drying and queue Start are disabled.
- A slot change is refused with the Developer LAN reason.
- Monitoring, camera, history, inventory and NFC still work.

Turn it back on afterwards.
Done when the result is confirmed or differences are reported.

## OI-17 Run the instrumented UI tests

Gating tests in `app/src/androidTest` compile but need a device.
Run `./gradlew :app:connectedDebugAndroidTest` with the phone idle, because the tests open screens over the app.
Not covered yet: the load confirmation dialog, the detail-screen control buttons and the queue Start button.
Done when the tests have been run once.

## OI-20 Live-data checks

The print queue, usage history and the online barcode lookup were tested only against mocks and documented schemas.
`docs/guides/LIVE_DATA_CHECKS.md` lists the checks.
Done when the checks are run and mismatches are filed.

## OI-21 Instant alerts

Android runs the background alert check about every 15 minutes at best, so alerts can arrive late.
For instant alerts, set up ntfy or Pushover inside Bambuddy; `docs/guides/INSTANT_ALERTS.md` has the steps.
Nothing needs building in the app.
Done when the owner decides.

## OI-43 Spool QR labels

The item is parked: it needs one small QR library (design 23), and it is revisited only on request.
