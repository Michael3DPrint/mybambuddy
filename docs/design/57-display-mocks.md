# 57: Display mocks and document link checks

The README and the main designs show the app's screens as small SVG mocks kept in `docs/images`.
A build check makes sure every link and image in the documents resolves, that each image has alt text and stays small, and that no image sits unused.
The mocks are drawings with placeholder data, not screenshots, so they never carry a real printer name, address or serial number.
The design is built.

## Decisions

- Mocks are SVG, because the files are small text that GitHub renders, a diff shows what changed, and they scale on a phone and on a desktop.
- The mocks are drawn with placeholder data ("Printer 1", "X2D") and the app's colors, and they say nothing the code does not do.
  A screenshot is rejected because it would show the owner's printer names, spool locations and server details.
- Five mocks cover the screens a reader asks about first: the Printers tab, a printer page with its notice card, the AMS slot sheet, the Filament tab, and the load flow from a tag scan to the printer's confirmation.
- The README shows three mocks in a row and links to `docs/SCREENS.md` for the rest.
  `docs/SCREENS.md` holds one mock per section, each with one sentence and a link to the design that owns the screen.
- A design embeds the one mock that belongs to it, next to its wireframe, so the picture is not repeated in prose.
- `DocumentLinksTest` is the check: relative links and image paths must resolve, every image needs alt text, an image is at most 40 KB and is SVG or PNG, and every file in `docs/images` is used.
  A check is preferred to a sentence of advice, because the paths break when a file moves.
- Rejected: one large image of every screen, because it is slow to load and cannot be read on a phone.

## Design

Facts shown: none; the mocks are illustrations with placeholder values and no screen reads from them.

Where the mocks are used:

```mermaid
flowchart LR
  readme["README.md: three mocks in a row"] --> screens["docs/SCREENS.md: all five, one sentence each"]
  screens --> designs["designs 32, 33, 55 and the Filament design: one mock each"]
```

What the check reads:

```mermaid
flowchart TD
  test[DocumentLinksTest] --> links["every .md file: relative links and image paths, a file must exist"]
  test --> images["every image: alt text, at most 40 KB, svg or png"]
  test --> used["docs/images: each file used by at least one document"]
```

## Behavior

- A mock changes in the same change as the screen it shows.
  The build cannot compare a drawing with a screen, so this is checked in review.
- An image path is relative to the document that holds it, so a moved document fails the check until the path is fixed.
- Links to a web address are not checked, because the build never calls the network.

## Tests

- `DocumentLinksTest` runs on every `check` and re-runs when a document or an image changes.
- Only a reader's eyes can say whether a mock matches the screen; the owner checks that on the phone.
- Live check: not applicable; the check reads only repository files.
