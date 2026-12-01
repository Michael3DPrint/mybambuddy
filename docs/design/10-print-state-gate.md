# 10: Print-state gate and slot reconfiguration

Assigning a spool to an AMS slot is not a record-only change: Bambuddy pushes the spool's settings to the printer over MQTT.
A pure preflight rule, `SlotLoadPolicy`, refuses the change before anything is sent when the printer is printing, offline, without an AMS, has Developer LAN mode off, cannot be read, or when the slot holds a Bambu RFID spool.
After the request the app reads the slot back and reports what the printer actually shows, because a refusal by the printer does not fail the HTTP call.
The design is built; the Bambuddy facts below come from its 1.3.0 source.

## Decisions

- One preflight function, `SlotLoadPolicy.preflight`, returns all blockers.
  It runs twice: early on the data on screen, and again in `AmsRepositoryImpl.loadSpool` on a fresh status read right before the request.
  All entry points go through the repository, so stale data cannot slip through.
- Printer-wide block while printing: the app does not know which slot feeds the print.
  Passing the feeding slot through would allow changes to idle slots; that is not built.
- The RFID blocker keys on the tag fields (`AmsTray.hasRfidTag`), not on the sub-brand text, which is free text.
- `PrintActivity` is derived from the raw `state` text of the status reply, so FAILED counts as idle, as Bambuddy treats it.
- The read-back polls the status; the app does not open a WebSocket.
- Rejected: treating HTTP 200 as success, and any client-side retry of a refused push (control commands are never retried).

## Design

How Bambuddy handles an assign request (from the Bambuddy 1.3.0 source; not checked against a running server):

```mermaid
sequenceDiagram
  participant phone as Phone
  participant bb as Bambuddy
  participant printer as Printer (MQTT)
  phone->>bb: 1 POST assign
  bb->>bb: 2 validate spool (404 / 400)
  bb->>bb: 3 read last known tray state (cached telemetry, no live query)
  bb->>bb: 4 DB under locks: move=true deletes the spool's other slots, replaces the row for this slot, inserts, commits (from here the record is saved)
  bb->>bb: 5 slot definitely empty (state 9/10, no presence bit)? yes: skip the push, mark pending_config. no: continue with 6
  bb->>printer: 6 publish ams_filament_setting (type, sub-brand, color, nozzle temps, tray_info_idx, setting_id)
  Note right of printer: firmware applies or refuses (a refusal is only logged)
  bb->>printer: 7 publish extrusion_cali_sel
  Note right of printer: stored K profile, or cali_idx = -1 = reset to default
  bb->>bb: 8 register read-back (30 s) and request a status push
  bb-->>phone: 9 HTTP 200 (built-in route: configured / pending_config, Spoolman route: spool only)
  printer->>bb: 10 pushes tray telemetry
  bb->>bb: Bambuddy compares tray_info_idx
  Note over bb: match: WebSocket spool_assignment_verified true
  Note over bb: no match after 30 s: same event, verified false (web UI only)
```

The app's flow:

```mermaid
flowchart TD
  req[requestLoad] --> v1{"validate ids"}
  v1 -- bad --> m1[message]
  v1 -- ok --> early{"early preflight (shown data)"}
  early -- blocker --> m2["message naming it, no dialog"]
  early -- ok --> dlg["ConfirmLoadDialog (warnings + calibration note)"]
  dlg -- Cancel --> n1[nothing]
  dlg -- Load --> ls[loadSpool]
```

Then loadSpool checks again before it writes.

```mermaid
flowchart TD
  ls[loadSpool] --> v2["validate ids again"]
  v2 --> get{"GET printers/{id}/status"}
  get -- failed --> m1["Can't check #lt;printer#gt; right now, nothing sent"]
  get -- ok --> slot{"slot in the reply?"}
  slot -- no --> m2["That slot was not found on the printer., nothing sent"]
  slot -- yes --> pf{"SlotLoadPolicy.preflight(status)"}
  pf -- blocker --> m3["message, nothing sent"]
  pf -- ok --> post["POST assign (one attempt)"]
  post -- "Spoolman route" --> sm["reply body not read, so no pending_config and the read-back follows"]
  post -- "pending_config true" --> pc["Saved. The slot looks empty, so Bambuddy will set it up when you insert the spool."]
  post -- otherwise --> rb["Sent to the printer. Checking the slot...<br/>then read the slot back (after 3 s, then 7 s more)"]
  sm --> rb
  rb -- match --> ok["Printer confirmed: ..."]
  rb -- "no match" --> nm["Saved, but the printer still shows ... It may have refused the change."]
  rb -- "never readable" --> nr["Saved, but the slot couldn't be re-read to confirm it."]
```

```mermaid
flowchart LR
  dlg[ConfirmLoadDialog] --> vm["SlotAssignmentViewModel.requestLoad / confirmLoad"]
  vm --> load[AmsRepository.loadSpool]
  load --> impl[AmsRepositoryImpl]
  impl --> e1["early: AmsUnit.capabilities + AmsTray.hasRfidTag<br/>from AmsRepositoryImpl.getAms"]
  e1 --> pre1[SlotLoadPolicy.preflight]
  pre1 --> msg["first blocker's message"]
  impl --> l1["late: AmsApi.getPrinterAmsStatus<br/>GET printers/{id}/status"]
  l1 --> dto[PrinterAmsStatusDto]
  dto --> cap["toCapabilities()"]
  cap --> pre2[SlotLoadPolicy.preflight]
```

The write, the read-back and the refresh follow.

```mermaid
flowchart LR
  w1["write: AmsApi.assignInventorySlot or assignSpoolmanSlot (POST)"] --> body[reply body]
  body --> parse[SlotAssignResultDto.parseOrNull]
  parse --> res["SlotLoadResult(pendingConfig)"]
  b1["back: SlotAssignmentViewModel.readBack"] --> tray[AmsRepository.getTray]
  tray --> status[AmsApi.getPrinterAmsStatus]
  status --> cmp[SlotReadBack.compare]
  cmp --> msg[message]
  ev["event: SlotAssignmentViewModel.changed"] --> screens["FilamentScreen and PrinterFilamentSection"]
  screens --> refresh[AmsViewModel.refresh]
```

## Behavior

Facts about Bambuddy 1.3.0 and the printer, from the Bambuddy source (the issue numbers are Bambuddy GitHub issues); not checked against a running server:

- An assign can change the slot's type, color, temperature range and filament preset on the physical printer.
- With no stored K profile for the spool, Bambuddy resets the slot's flow calibration to the default.
  The confirmation dialog says so.
- Neither assign route (built-in inventory, Spoolman) checks whether the printer is printing.
- The printer refuses the setting for the slot that feeds a running print (Bambuddy issue #3434).
  Whether it accepts settings for other slots mid-print is not stated in the source.
- A refusal by the printer does not make the HTTP call fail (Bambuddy issue #2756).
- The only confirmation is the read-back, which Bambuddy reports over WebSocket to its web UI.
  The REST reply does not carry it.
- The built-in route returns `configured` and `pending_config`.
  The Spoolman route returns the spool only, and a push failure there is swallowed, so only the app's read-back tells the user.
- Bambuddy defines busy as gcode_state PREPARE, SLICING, RUNNING or PAUSE.
  IDLE, FINISH and FAILED are valid targets.
  `PrintActivity` also counts PAUSED and PRINTING as busy.
- Nothing in the source distinguishes an RFID-read Bambu spool when pushing.
  What the firmware does with a push onto an RFID slot is not in the source.
- With Developer LAN mode off, the printer rejects MQTT commands ("mqtt message verify failed").
  Bambuddy reports it as `developer_mode` (true, false or unknown) on the status API.
- Without a live MQTT client the push is silently skipped and the assignment is still saved.
- Assigning over a slot that holds another spool deletes that row.
  `move=true` also removes the spool from its other slots in the same commit.
- The status API carries what the gate needs: per tray `tag_uid`, `tray_uuid`, `exists`, `state`; per printer `state`, `connected`, `developer_mode`.

Blockers (no override; nothing is sent):

| Blocker | Detected from | Evidence |
|---|---|---|
| Printer is printing, preparing, slicing or paused | `PrintActivity.BUSY` | Bambuddy's busy states; the printer refuses the feeding slot |
| RFID-identified Bambu spool in the slot | tray `tag_uid` or `tray_uuid` present and not all zeros | The source has no guard and the firmware refusal is not confirmed. Blocked because the printer is the authority for tagged spools |
| Developer LAN mode off | `developer_mode == false`, through the `SLOT_CHANGE` tool | Bambuddy source |
| Printer offline, or the printer has no AMS | `connected == false`, `ams_exists == false`, through the `SLOT_CHANGE` tool | Bambuddy source |
| Cannot tell | state missing or unrecognized while the printer is not reported offline; or the fresh status read failed | Fail safe |
| Invalid ids | `SlotLoadPolicy.validate`, tray limit `SlotLoadPolicy.MAX_TRAY_ID` | The tray limit is the server's, not verified |

Allowed, with a note or warning:

- Slot empty: Bambuddy saves the assignment and configures the slot when a spool is inserted.
- Developer mode not reported: allowed with a "may be refused" warning, because some printers never report it.
- Filament in the slot with no recorded spool and no tag: the `SlotWarning.OverwritesDetected` warning.
- Replacing a recorded spool, moving a spool from another slot, material mismatch and AMS drying: warnings from `SlotLoadPolicy.assess`.

Limits:

- A print can start between the fresh status read and the request.
  The client cannot close that gap.
- `SlotReadBack` compares material and the RGB part of the color only.
  A wrong preset id with the same material and color reads as confirmed.
- A blank printer name is worded as "The printer".

## Tests

- `SlotLoadPolicyTest`: each busy state, RFID, developer mode off, offline and no AMS blocking, an unknown state blocking, several blockers in a stable order, an empty slot and an unknown developer mode giving notes only.
- `CapabilityMapperTest`: IDLE, FINISH and FAILED map to idle; RFID by tag and by UUID; an all-zero tag is not RFID.
- `AmsRepositoryTest`: busy, offline, RFID, developer mode off, a missing slot or a failed status read gives an error and no POST; IDLE, FINISH and FAILED proceed; `pending_config` is parsed.
- `SlotReadBackTest`: match, color-only difference, empty or missing tray, case, `#` and alpha handling.
- `SlotAssignmentViewModelTest`: a busy or RFID slot shows a message and no dialog; pending configuration, read-back confirmed, refused and unreadable wording.
- Only a real printer shows whether the firmware accepts or refuses the push, and whether the RFID blocker is stricter than the firmware.
