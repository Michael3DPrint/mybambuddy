# 12: AMS screen state holders

The AMS and drying UI is driven by three view models, each with one reason to change.
The rule: a view model stays small (the build limits public functions), and view models do not know each other; they signal through events the screen collects.
The design is built.

## Decisions

- Refresh after a change is the `changed` event, not a direct call between view models.
- `requestLoad` receives the list of units from the screen, so assignment does not depend on `AmsViewModel`.
- The screen closes the slot sheet with `AmsViewModel.dismissSlot` before calling the assignment view model.

## Design

```text
AmsViewModel               refresh, chooseSlot, dismissSlot       list, slot sheet, spool choices
SlotAssignmentViewModel    beginLoad, cancelLoad, requestLoad,    assignment, insert pause,
                           cancelInsert, confirmInserted,         confirmation, read-back
                           cancelConfirmation, confirmLoad, unload
DryingViewModel            draftFor, updateDraft, startDrying,    drying drafts, start and stop
                           stopDrying
```

The three view models and the repository calls they make, with the events that return to `FilamentScreen`:

```mermaid
flowchart LR
  ams[AmsViewModel] -- "getAms: list, slot sheet" --> repo[AmsRepository]
  assign[SlotAssignmentViewModel] -- "loadSpool, unloadSpool" --> repo
  drying[DryingViewModel] -- "startDrying, stopDrying" --> repo
  assign -- changed --> screen[FilamentScreen]
  drying -- changed --> screen
  screen -- "calls AmsViewModel.refresh()" --> ams
  assign -- messages --> snack[the screen's one snackbar]
  drying -- messages --> snack
```

## Tests

`AmsViewModelTest`, `SlotAssignmentViewModelTest` and `DryingViewModelTest` share one file of test fixtures; they assert that `changed` is emitted after a successful load, unload, drying start and stop, and not after a refusal.
