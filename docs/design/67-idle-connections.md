# 67: Idle connections are closed before the server closes them

The app closes an idle connection to the server after 3 s, so it never sends on one the server has already closed.
A read dropped on a closed connection is repeated up to twice at once instead of once.
The open item is OI-77.

## Why

A phone log of the running app shows the same failure again and again: `unexpected end of stream` on a read that fails in a few milliseconds.
It hits the printer detail poll and a camera photo, and each one makes the detail screen fall back to the saved copy of the printer.

A read-only test on the owner's server shows why.
A connection left idle for 4 s is still open, and one left idle for 5 s or more is closed by the server.
The app polls every 5 s and the HTTP client keeps an idle connection for 5 minutes.
Every few polls the app sends on a connection the server closed at the same moment, and the request fails.

The failures that reach the screen are not slow starts, so design 64's cold-start handling is not what fixes them.
The first live answer after launch took under a second in that log.

## Decisions

- The shared client keeps an idle connection for 3 s, below the server's 5 s, so a connection the server is about to close is not reused.
  The camera client and the upload client are built from the shared client and share the same setting.
- A read that is dropped after it was sent is repeated up to twice at once, so a second dead connection in the pool does not defeat the repeat.
  A timeout after sending is still never repeated, and a write is never repeated.
- Rejected: a poll slower than 5 s, because it would only move the race and make every screen less current.
- Rejected: turning the connection reuse off, because every request would pay a new connection even while a connection is live.

## Design

Facts shown: none; this changes when a connection is reused and adds nothing to a screen.

```mermaid
flowchart TD
  poll["poll every 5 s"] --> idle{"connection idle for 3 s or more?"}
  idle -- yes --> close["the app has already closed it"]
  close --> fresh["a new connection is made"]
  idle -- no --> reuse["reuse the open connection"]
  fresh --> answer["answer"]
  reuse --> dropped{"dropped after it was sent?"}
  dropped -- no --> answer
  dropped -- yes --> again{"fewer than 2 repeats used?"}
  again -- yes --> reuse
  again -- no --> error["error as today"]
```

```mermaid
flowchart LR
  api["ApiClient shared client"] --> pool["idle connection limit: 3 s"]
  api --> retry["ReadRetryInterceptor and ReadRetryPolicy"]
  api --> camera["camera client"]
  api --> upload["upload client"]
  pool --> server[server]
```

## Behavior

- A request on a connection idle for less than 3 s reuses it, as before.
- The setting applies to every request the app makes to the server, including the photo and stream requests.
- A new connection costs one extra round trip on the owner's network, which is a few milliseconds in the log.

## Tests

- `ClientWiringTest` checks that the shared client drops its idle connection after about 3 s.
- `ReadRetryInterceptorTest` checks that a read dropped twice is repeated twice and then succeeds, that a read dropped three times fails after three tries, and that a write dropped once is not repeated.
- Only a device shows the effect over time.
  The owner's check is to read the log for a few minutes and see no `unexpected end of stream`.
- Not verified: other servers' idle limits.
  The 5 s limit was measured on the owner's server only.
- Live check: the idle test above, one read-only `GET` per idle time, no key and no write.
