## Asynchronous lifecycle and writer changes (2026-12-13)

Maven resolves org.gurux:gurux.common:2.0.4 from Maven Central. Install
gurux.serial.java/development 2.0.1-SNAPSHOT locally before building this
project and its examples. GXTerminal
uses GXSerial for port settings, native I/O and the receive thread. Maven includes
org.gurux:gurux.serial transitively. For manual classpaths, include its JAR
alongside Common. The native libraries are packaged in the Serial JAR.

Java follows the C# IGXAsyncMedia lifecycle using CompletableFuture. Blocking
open, close and send share admission with asynchronous callers. Concurrent opens
fail except for MQTT, where another caller can observe the pending handshake
without cancelling its owner. Reopening an open connection is a no-op.

Use try-with-resources for media and for `beginSynchronous()` scopes. Media
no longer close themselves through finalization. Legacy `GXSync` tokens can
be closed explicitly. Exiting a synchronized block alone does not close one.

`setMaxPendingWrites(n)` limits active and waiting writes across all peers.
Zero preserves unlimited admission. Reducing the limit keeps existing work.
Excess submissions fail with `RejectedExecutionException`. A closed transport
rejects sends with `IllegalStateException`. Explicit cancellation reports
`CancellationException` and an expired operation reports `TimeoutException`.

Closing waits for receiver termination after releasing transport resources.
Use a timed close to bound the caller's wait if a driver or callback can hang.
Cleanup continues after the caller times out. MQTT accounts for 16 MiB of
incoming payloads per session, charging at least 4 KiB per frame. Exceeding
that budget fails the session to prevent gaps in a fragmented reply.

Writes wait in submission order per writer.
Only the active writer uses a worker. Applications should limit outstanding
requests and serialize entire request/reply exchanges. Cancelling a waiting
write removes it. Cancelling an active blocking operation may require closing
the transport. A TCP server uses one writer per client and aborts only that
peer on active write cancellation. Attach a TCP peer before buffered receive.
MQTT copies outgoing bytes and includes writer wait in the publication timeout.
The SMS example can issue its three status queries together because the media
serializes modem commands. Buffered receives remain independent of writes.

Java retains its existing public types, Java 8 blocking transport adapters,
and synchronous receive compatibility API. Calling close from an owned callback
acknowledges shutdown without waiting for that callback. External close waits
for cleanup. No C# source was changed.

## Async operations update, 2026-12-13

Common 2.0.4 provides GXMediaBase, GXDeadline and the extended IGXAsyncMedia.
GXMediaBase owns the operation queue, receive scopes, counters and event dispatch.

Open, send and close accept a positive duration and TimeUnit. The deadline covers
queued work. TimeoutException indicates expiry. Cancelling queued work prevents
transmission. Interrupting a running write or modem command may close the session
and cancel other pending operations. Partial transmission is possible. Await
closeAsync() before retrying. Timing out a close leaves cleanup running.

receiveAsync retains immediate argument and closed-state exceptions for compatibility.
receiveResultAsync reports them through the returned future. Both use the existing
ReceiveParameters wait time and preserve packet, partial-data and cancellation rules.
Enter beginSynchronous before sending and release it after the entire exchange.

GXSMS adds readAsync, deleteAsync(index), deleteAllAsync, getInfoAsync,
getBatteryChargeAsync, getSignalQualityAsync, getNetworkStateAsync and
getMemoryCapacityAsync. They share the transport queue with sends.
The SMS example now submits these operations through the media API.
The existing Swing module layout is preserved.

# Media 2.0.1-SNAPSHOT migration

All media now depend on org.gurux:gurux.common:2.0.4. Asynchronous operations implement gurux.common.IGXAsyncMedia (the published interface name).

Legacy boolean accessors remain available as deprecated delegating methods. No enum constants or GX class names were renamed.

| Class | Legacy method | Recommended method |
| --- | --- | --- |
| GXMqtt | getIsSynchronous() | isSynchronous() |
| GXMedia | getUseOpticalHead() | isUseOpticalHead() |
| ConnectionEventArgs | getAccept() | isAccept() |
| GXNet | getIsSynchronous() | isSynchronous() |
| GXNet | getServer() | isServer() |
| GXSerial | getIsSynchronous() | isSynchronous() |
| GXSerial | getRtsEnable() | isRtsEnable() |
| GXSerial | getDtrEnable() | isDtrEnable() |
| GXSerial | getDsrHolding() | isDsrHolding() |
| GXSerial | getCtsHolding() | isCtsHolding() |
| GXSerial | getCDHolding() | isCdHolding() |
| GXSerial | getBreakState() | isBreakState() |
| GXSMS | getAutoDelete() | isAutoDelete() |
| GXSMS | getIsSynchronous() | isSynchronous() |
| GXSMS | getRtsEnable() | isRtsEnable() |
| GXSMS | getDtrEnable() | isDtrEnable() |
| GXSMS | getDsrHolding() | isDsrHolding() |
| GXSMS | getCtsHolding() | isCtsHolding() |
| GXSMS | getCDHolding() | isCdHolding() |
| GXSMS | getBreakState() | isBreakState() |
| GXTerminal | getIsSynchronous() | isSynchronous() |
| GXTerminal | getRtsEnable() | isRtsEnable() |
| GXTerminal | getDtrEnable() | isDtrEnable() |
| GXTerminal | getDsrHolding() | isDsrHolding() |
| GXTerminal | getCtsHolding() | isCtsHolding() |
| GXTerminal | getCDHolding() | isCdHolding() |
| GXTerminal | getBreakState() | isBreakState() |

Applications that previously imported gurux.compression must migrate to gurux.common. These are distinct Java types; recompilation is required for those pre-migration signatures. The existing Common API package and native gurux.io entry points are retained.

The development version is 2.0.1-SNAPSHOT. No release or publication is performed.

## Localization

Media errors, settings labels and settings trace messages use gurux.common.Messages.forBundle with package-specific bundles (gurux.<media>.Messages) and the component class loader. English and Finnish resources cover component message keys. Existing network translations are preserved; untranslated keys fall back to English. Legacy root Resources bundles remain available for compatibility. Net and MQTT respect their explicit locale property and otherwise default to the display locale. Serial, SMS and Terminal use the current display locale. Serial UI options map to enum values by index, independently of translated labels. NetBeans form expressions use the same resource helper.

## Lifecycle and receive corrections

Asynchronous cleanup has an independent executor and connection ownership. Opening during cleanup fails until closeAsync completes. Writes wait per destination. Legacy GXSync tokens now share the component counter; prefer beginSynchronous scopes for deterministic release. Common performs packet matching across fragments and alternative terminators. Native handles and MQTT callbacks retain their owning session identity. MQTT zero AsyncWaitTime uses a ten-second total operation deadline, and readiness requires a matching bridge acknowledgement. SMS asynchronous bytes represent UTF-8 message text. Terminal shutdown closes the native transport directly; verify modem hangup behavior on hardware. Public API signatures and the 2.0.1-SNAPSHOT media version are retained.

Reentrant close requests made inside this media's own event callback acknowledge admission without awaiting the worker which is delivering that callback. Call closeAsync outside the callback to await full cleanup. Ordinary external close callers always wait for resources and operation settlement. This prevents receive/open/closing callbacks from waiting for themselves.

## 2026-12-13: completion across media and examples

Missing production JavaDoc and source headers have been completed. Examples now
use localized resource bundles with documented English fallback and keep transport
I/O off the Swing event dispatch thread. `SerialListener` and `SerialTerminal`
replace the recommended use of `app` and `mainApp`; both legacy types remain as
deprecated delegating compatibility types. Internal GUI names and NetBeans forms
use lower camel case. Existing boolean aliases, GX names, enum identities and JNI
contracts are preserved. See `AGENTS-IMPLEMENTATION.md` in the media workspace for
migration details and validation commands. No release versions were changed.
