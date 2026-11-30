# Screens

This page shows the app's main screens as mocks.
The mocks are drawings with placeholder data, so they match the layout and the wording of the app but not an exact pixel.
Each section links to the design that describes the screen.

## Printers

![Printers tab with one printing printer that has a notice, one idle printer and one offline printer](images/printers.svg)

The Printers tab lists each printer with its state, progress and any notice.
The design is in [design 30](design/30-printer-centric-navigation.md).

## Printer page

![A printer page on the Overview tab with the camera, progress and the printer notice card](images/printer-detail.svg)

A printer page has Overview, Queue and Tools tabs.
The notice card explains each printer error and offers Clear errors after a confirmation.
The design is in [design 32](design/32-printer-filament-and-tools-tab.md), and the error text is in [design 3](design/03-hms-explainer.md).

## Filament tab

![The Filament tab with a list of spools, their remaining grams, where each is kept and a low-stock mark](images/spools.svg)

The Filament tab lists spools with their color, remaining grams and location.
The design is in [the Filament tab design](design/filament-ams-drying-nfc-barcode.md).

## AMS slot sheet

![An AMS unit with four slot tiles and the slot sheet with a Scan NFC button](images/ams-slots.svg)

Tapping a slot opens its sheet with Scan NFC, Pick a spool and the feed actions.
The design is in [design 33](design/33-ams-slot-actions.md).

## Load a spool

![Three screens: Spool found, Put the spool in the slot with a Loaded button, and the printer confirming the slot](images/load-flow.svg)

A tag scan shows the spool and waits for Load.
The next dialog asks you to put the spool in the slot and tap Loaded, which sends the spool's settings to Bambuddy.
The app then reads the slot back and reports what the printer shows.
The design is in [design 55](design/55-insert-then-load.md).
