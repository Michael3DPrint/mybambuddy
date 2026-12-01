# 62: Mermaid diagrams

Flow and data-flow diagrams in the documents are Mermaid, which GitHub, many editors and most documentation tools draw from plain text.
Wireframes stay ASCII in `text` fences, because Mermaid cannot draw a screen, and screens that readers see first are SVG mocks (design 57).
The design is built, and every design draws its flows in Mermaid.

## Decisions

- A flow, a state machine or a data flow is a Mermaid fence: `flowchart`, `stateDiagram-v2` or `sequenceDiagram`.
- A wireframe or a table-like sketch stays a `text` fence.
- Node ids are lowercase words, and the real class names go in the labels, so the build still checks that every named class exists.
- A diagram has at most 25 lines, so it is read at a glance; a longer flow is split in two.
- `DocumentationIdentifiersTest` reads `mermaid` fences as well as `text` fences.
- `MermaidDiagramsTest` checks that each fence starts with a known diagram keyword and has no tabs or empty body, and that no design has a flow drawn with arrows in a `text` fence.
- Every older design was converted with its names checked against the code, and the arrow check applies to all designs.
- A wireframe line that needs an arrow uses a word or `=>`, so the check can tell it from a flow.

## Design

Facts shown: none; this design changes how diagrams are written.

```mermaid
flowchart LR
  doc[Design document] --> fence{Fence language}
  fence -- mermaid --> check[MermaidDiagramsTest]
  fence -- text --> wire[Wireframe]
  check --> names[DocumentationIdentifiersTest reads the labels]
```

## Behavior

- A design fails the check when a `text` fence holds an arrow made of `->`, `-->` or `►`.

## Tests

- `MermaidDiagramsTest` runs on every `check` and re-runs when a document changes.
- The build cannot draw the diagram, so a reader checks that GitHub shows it.
- Live check: not applicable.
