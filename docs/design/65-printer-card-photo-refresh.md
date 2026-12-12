# 65: Printer card photos refresh when the list opens

Each printer card on the Printers tab fetches one new camera photo when the tab opens, and keeps showing the saved photo until the new one arrives.
A photo that failed to load is tried once more.
The open item is OI-78.

## Why

`PrinterCard` loads its photo with `skipInitialFetchIfCached = true`.
Once a photo is saved from an earlier visit, the card never fetches when the list opens, and only a pull to refresh changes `snapshotTick` from 0.
The printer detail screen is not affected: its first live state carries a fresh timestamp, so its photo loads when it opens.

Not verified: how the owner's Bambuddy answers a snapshot request while the camera is busy.

## Decisions

- The Printers tab records the time it came to the foreground and passes it to each card as the freshness line.
- A card skips its first fetch only when the photo in memory was fetched after that line.
  A card that scrolls out of the list and back in therefore does not fetch again, and a card shown after the tab opens fetches once.
- The rule is a pure function (`SnapshotFreshness`), tested without a device.
- The saved photo stays on screen until the new one has loaded, as `RefreshingImage` does today.
- A fetch that fails is repeated once after 3 s.
  A second failure keeps the saved photo and does nothing more until the next refresh.
  This is the only retry: the camera client takes no part in the read retry of design 64, so the two never multiply.
- Pull to refresh still fetches every photo.
- Rejected: fetching on every poll, because photos are not polled today (the detail view model takes one when asked) and a poll would multiply the camera requests.
- Rejected: dropping `skipInitialFetchIfCached`, because every scroll would fetch again.

## Design

Facts shown: none; the photo is an image and no new text is shown.

```mermaid
flowchart TD
  open["Printers tab comes to the foreground"] --> line["record freshness line = now"]
  line --> card["each card is composed"]
  card --> fresh{"photo in memory fetched after the line?"}
  fresh -- yes --> keep["show it, no fetch"]
  fresh -- no --> show["show the saved photo if there is one"]
  show --> fetch["fetch a new photo"]
  fetch -- ok --> replace["replace the photo, record the fetch time, save it"]
  fetch -- failed --> retry{"first failure?"}
  retry -- yes --> wait["wait 3 s, fetch once more"]
  wait --> fetch
  retry -- no --> stay["keep the saved photo"]
```

```mermaid
flowchart LR
  screen[PrintersScreen] --> card[PrinterCard]
  card --> image[RefreshingImage]
  image --> cache["SnapshotCache: memory, disk, fetch time"]
  image --> coil["Coil loader with the camera client"]
  coil --> server["GET printers/{id}/camera/snapshot"]
```

## Behavior

- The only request is the existing snapshot `GET`; there is no write.
- The detail card and the full-screen viewer store their photo under the same printer key, so a photo fetched there also counts as fresh for the list card.
- The fetch time is kept in memory next to the photo and leaves the cache with it.
- Only the cards the list has composed fetch, so a long list does not send a request per printer at once; the server may take up to 15 s to grab a frame.
- With no saved photo the placeholder shows until the first photo arrives.
- A printer whose server sends no snapshot address shows the existing "no camera" state.

## Tests

- `SnapshotFreshnessTest` checks that a photo fetched after the line skips the fetch, that an older or missing one fetches, and that a photo fetched exactly at the line is fresh.
- `PrintersViewModelTest` is unchanged; the freshness line lives in the screen, so only a device shows the card.
  The owner's check is to open the Printers tab and see the photos change without pulling.
- Not verified: the retry on a real failed fetch.
- Live check: not run.
  The snapshot request and its address are unchanged; only when it is sent changes.
