# 56: Live camera reconnects instead of freezing

The live camera view reconnects by itself when its stream ends or fails, and never leaves a stale frame on screen as if it were live.
After a bounded number of failed attempts it shows the existing "unavailable, tap LIVE" text.
Built with its tests; the open item is OI-75.

## Decisions

- The cause of the frozen image is in `LiveCameraView`.
  Leaving the screen or the app cancels the stream but keeps the last frame, and a failure after a restart sets a flag that the view ignores while a frame exists.
  A stream that the server closes also ends the read quietly and leaves the last frame.
- The view clears its frame whenever a connection starts or fails, so the spinner or a message shows instead of an old picture.
- A stream that ends or fails is opened again after a wait: the existing `Backoff` class with a 1 s base and a 15 s ceiling.
- A frame that arrives resets the failure count, so a long healthy stream that drops once starts again at the short wait.
- After 5 consecutive failures with no frame the view stops and shows its "unavailable" text, which asks the owner to tap LIVE to try again.
  The retry limit keeps a dead camera from being polled forever.
- The rule is a pure object, `CameraReconnect`, so it is tested without a device.
- Rejected: reconnecting without a limit, because a stopped camera would be requested for as long as the screen is open.
- Rejected: a refresh button on the live view, because the LIVE button already stops and starts it.

## Design

Facts shown: none; this design changes when the stream is opened, not what any screen reports.

```text
 +---------------------------------+
 | [ live frame ]        [LIVE ● ] |      healthy
 +---------------------------------+
 | (spinner) Reconnecting…         |      between attempts, no old frame
 +---------------------------------+
 | Live view unavailable.          |      after 5 failures
 | Tap LIVE to try again.          |
 +---------------------------------+
```

```text
 screen STARTED
   -> clear frame, failures = 0
   -> open stream (GET camera/stream)
        frame arrives            -> show it, failures = 0
        ends or fails            -> clear frame, failures + 1
             failures < 5        -> wait Backoff(1 s .. 15 s), open again
             failures = 5        -> show "unavailable"; stop
 screen STOPPED (background, navigate away) -> connection closed, nothing retried
```

```text
 PrinterCameraCard -> LiveCameraView -> MjpegStream.frames (GET) -> frame
 LiveCameraView -> CameraReconnect.shouldRetry / CameraReconnect.waitMillis
```

## Behavior

- The only request is the stream GET already made today; there is no write and no new endpoint.
- Turning LIVE off and on again starts the failure count at zero.
- An HTTP error answer counts as a failure like a dropped connection.

## Tests

- `CameraReconnectTest`: waits grow from 1 s and stay at or under 15 s; retry stops at 5 failures; 0 to 4 failures retry.
- Only a device shows the view.
  The reconnect on return from the background is the owner's check.
- Not verified: how the owner's Bambuddy answers when the camera is busy or the phone's network returns slowly.
- Live check: not run.
  The stream URL and its `fps` query are unchanged.
