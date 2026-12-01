# 53: Consistency checks for code and documents

The build catches a fact shown two ways, a rule written twice, and a document that names code that does not exist, before a review has to find them.
It adds four checks to the unit tests, makes the document checks run again whenever a document changes, and adds two required parts to the design template.
Existing departures are listed in an allowlist with a reason, and each fix in OI-66 to OI-71 removes its entries.

## Decisions

- Every check is a unit test in `app/src/test/.../standards`, so `./gradlew :app:check` stays the one command (rule 4 of the owner's standards).
  The new checks go in a new class, `ConsistencyTest`, because `StandardsEnforcementTest` is near the 400-line limit.
- The decisions of each check are pure functions in a test helper, `ConsistencyRules`, so each check is itself tested on small text samples.
- The test task declares the documents and the source text as inputs.
  Today a change to a document alone reuses the last test results, so a broken document can pass.
- A document name counts as real only when the Kotlin code declares or imports it, or a build or resource file contains it.
  A word in a comment does not count.
  A Kotlin file is written with its `.kt` extension, in prose and in diagrams, and that file must exist.
- Names inside `text` and `mermaid` diagram fences are checked as well as names in backticks, and `docs/OPEN_ITEMS.md` is scanned as well as the designs and the engineering standards.
- Rules that must have one home (tag ID cleaning, color hex reading, temperature and time-left text, and the others in the list below) are one mechanism: a list of patterns, each with the one file allowed to contain it.
  Rejected: a general copy detector over function bodies, because it finds many harmless matches and its threshold would need tuning.
- A design numbered 53 or higher has a "Facts shown" table and a "Live check" line.
  Older designs gain them when they are next changed; making that automatic needs history the test cannot see, so it is checked in review.
- Existing departures go in `docs/standards-allowlist.txt` with a reason, under the existing rule that an entry no longer needed fails the build.
  A departure that is a fix still to do names its open item; a use that is right where it is (the speech rewriter reading "°C", sample text in previews) says why.
- A design that shows no facts says "Facts shown: none" with a reason, instead of an empty table.

## Design

Facts shown: none; this design changes build checks, not screens.

What a failure looks like:

```text
ConsistencyTest > one home per rule FAILED
  A rule is written outside its one home (design 53). Move it to the home, or add
  `home:<rule>:<path> | reason` to docs/standards-allowlist.txt:
    time-left:ui/filament/AmsUnitControls.kt (time left text, home domain/util/TimeFormatter.kt)

DocumentationIdentifiersTest > every documented name exists FAILED
  Documented names with no declaration and no allowlist entry: <name> in [<design file>]
  (a Kotlin file is written with its extension, <name>.kt, in prose and in diagrams)

ConsistencyTest > facts are shown one way FAILED
  "Temperature" is formatted by formattedNozzle in 32 and by TemperatureMetricItem in 45
```

Flow of each check, starting with the identifier check:

```mermaid
flowchart TD
  check["./gradlew :app:check"] --> inputs["Test task inputs: docs/, README.md, AGENTS.md, app/src; any change re-runs the tests"]
  inputs --> ident["DocumentationIdentifiersTest, extended"]
  ident --> names["names in backticks and in text and mermaid fences, in docs/design, ENGINEERING_STANDARDS.md and OPEN_ITEMS.md"]
  names --> declared{"declared, imported, or a file name?"}
  declared -- yes --> pass1[pass]
  declared -- no --> allow{"on doc-identifier-allowlist.txt?"}
  allow -- yes --> pass2[pass]
  allow -- no --> fail1["fail with the document"]
  names --> kt{"a written file name with .kt that does not exist?"}
  kt -- yes --> fail2[fail]
```

The consistency check and the empty paths:

```mermaid
flowchart TD
  cons["ConsistencyTest, with ConsistencyRulesTest testing the rules on samples"] --> home["one home per rule: pattern found outside its home and not allowlisted"]
  home --> fail1["fail with the files"]
  cons --> facts["facts shown: design 53 or higher without the table, or a cell naming no declaration"]
  facts --> fail2[fail]
  cons --> same["the same fact with different formatters in two designs"]
  same --> fail3["fail with both designs"]
  cons --> live["design 53 or higher without a Live check line"]
  live --> fail4[fail]
  cons --> stale["any allowlist entry that no longer matches: existing rule"]
  stale --> fail5[fail]
  empty["empty paths: no design 53 or higher, or no pattern match"] --> pass["the checks pass"]
```

Data flow:

```mermaid
flowchart TD
  docs["docs/*.md, docs/design/*.md, docs/*-allowlist.txt, app/src/**: read as text"] --> rules["ConsistencyRules: pure, extract names, match patterns, parse tables"]
  rules --> asserts["ConsistencyTest and DocumentationIdentifiersTest assertions"]
  asserts --> report["Gradle test report and the failure message above"]
  gradle["build.gradle.kts: Test task inputs"] -- "Gradle re-runs the tests when any of these files change" --> asserts
```

## Behavior

The patterns that must have one home, each with its home file decided when built:

| Rule | Pattern found in | Home |
|---|---|---|
| Tag and tray ID cleaning | `filter { it.isLetterOrDigit() }.uppercase()` | one function in the domain layer |
| Color hex reading | `removePrefix("#")` on a color | one function in the domain layer |
| Temperature text | `°C` in a string | one formatting function |
| Time left text | `m left` in a string | `formatRemainingTime` |
| Amount left text | ` g left` in a string | one formatting function |
| Material comparison | `lowercase().filter { it.isLetterOrDigit() }` | the shared material function (OI-67) |
| Bambu tray UUID test | a length check against 32 on a tray UUID | the shared function (OI-66) |

The "Facts shown" table in a design, placed in `## Design`:

```text
| Fact | Source | Formatter |
|---|---|---|
| Amount left in a slot | AmsTray.remainPercent, Spool.remainingGrams | SlotFillRule.estimate, formatGramsLeft |
```

- Fact names are compared ignoring case, so two designs that show "Amount left in a slot" must name the same formatter.
- Each Source and Formatter cell names something the code declares.
- A design that shows no facts states "Facts shown: none" and why.

The "Live check" line, placed in `## Tests`:

- It states which read-only requests were compared with the owner's server and what matched, or why none applies.
- It never contains an address, a key or a printer serial (owner's rule 6); `<server>` stands for the server.

Template changes in `docs/WRITING_STANDARDS.md`:

- Step 3 (`## Design`) adds: the Facts shown table, and for each fact the other screens that show it and whether they use the same formatter.
- Step 5 (`## Tests`) adds: the Live check line.
- The closing paragraph lists the new build checks, and keeps "summary paragraph" and "diagram flow" as review items.

Baseline:

- Each departure found on the first run is on the allowlist with a reason: the open item that removes it (OI-66 to OI-71), or why it stays.
- Product, library and pattern names that documents use (printer models, OkHttp, MakerWorld) are on `docs/doc-identifier-allowlist.txt`.
- Document slips the first run found were fixed in the documents.

## Tests

- `ConsistencyRules` is tested on text samples:
  - a name in a diagram, an imported library name and a file name;
  - a pattern inside and outside its home, and an allowlisted file;
  - a design with and without the table, and two designs with a conflicting fact;
  - a Live check line present or missing.
- That a document change re-runs the tests is checked once by hand: change only a document, run the check, and see the document tests run (their report time changes).
- Live check: not applicable; this design reads only repository files.
