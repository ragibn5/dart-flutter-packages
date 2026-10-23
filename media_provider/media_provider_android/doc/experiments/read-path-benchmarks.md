# Read path benchmarks (DFP-65)

Experiments on how fast `MediaReadSession.openRead()` can stream one
`MediaStore` item to Dart. All runs read the same 204,488-byte JPEG on the
same device, in a debug build, timed from the first request sent to the last
reply received.

Reading the whole file natively with `FileInputStream`, in one go, takes
0–1 ms: everything above that is overhead of getting bytes to Dart.

## Variants

All live in `MediaStoreService.kt`; `readFromSession` picks one.

| Variant | Opens the file | Seeks with | Reads with | Thread |
|---|---|---|---|---|
| V1 | every call, `openInputStream` | `BufferedInputStream.skip` (return value ignored: bug) | `BufferedInputStream`, 8 KB copy buffer, `ByteArrayOutputStream` | main → IO |
| V2 | every call, `openFileDescriptor` | `FileChannel.position` | `FileChannel.read` into the result array | main → IO |
| V3 | every call, `openFileDescriptor` | `FileChannel.position` | `BufferedInputStream` (bypassed for large reads, so same as V2) | main → IO |
| V4 | once, cached `FileChannel` on the session | none: positional `read(buf, pos)` | `FileChannel.read` | main → IO |
| V5 | once, cached `FileChannel` | none: positional read | `FileChannel.read`, on the calling thread | background task queue channel `media_provider_android/read` |

## Results

| Setup | Chunk | Round trips | Total |
|---|---|---|---|
| V1 | 8 KB | 26 | ~600 ms |
| V2 | 8 KB | 26 | ~581 ms |
| V3 | 8 KB | 26 | ~579 ms |
| V4 | 8 KB | 26 | ~350 ms (346 ms; another run 488 ms with one 289 ms stall) |
| V5 | 8 KB | 26 | ~73 ms for 24 calls (2 calls overlapping `queryMedia` excluded; 349 ms with them) |
| V4 | 512 KB | 2 | 32 ms |
| V5 | 512 KB | 2 | 30 ms (native read 9.2 ms while `queryMedia` busy) |
| V5 | 512 KB | 2 | 13 ms |
| V5 | 512 KB | 2 | 26 ms (native read 10.4 ms, overlapping `queryMedia`) |
| V5 | 512 KB, 5 runs back to back, no overlap | 2 each | 15, 8, 13, 11, 12 ms |

Per call, steady state:

| | V4 (main channel) | V5 (background queue) |
|---|---|---|
| Round trip, 8 KB | 4–6 ms | 1.1–1.6 ms |
| Coroutine dispatch + main ↔ IO hops | ~1.5–2.5 ms | none |
| Native read of 8 KB | 0.05–0.4 ms | 0.05–0.4 ms |
| Native read of 200 KB in one call | ~0.3–0.5 ms (9–10 ms when `queryMedia` overlaps) | same |
| JSON request encode + decode | ~0.2–0.5 ms | same |

`openMediaReadSession` costs 19–51 ms per session: more than the read itself.

## Findings

1. **Reopening the file every call** cost ~9 ms per call (V2/V3 → V4).
2. **Chunk size is the biggest lever**: the cost is per message, not per byte.
   8 KB → 512 KB took V4 from ~350 ms to 32 ms. 256 KB–1 MB is a sensible
   range; native should cap the length whatever Dart asks for, since V2–V5
   allocate `request.length` up front.
3. **The Android main thread is the variable cost.** On the main channel, each
   read waits on main twice (dispatch and `result.success`), and stalls of
   4–257 ms there landed directly on reads. A background task queue channel
   removes those hops: 8 KB calls went from 4–6 ms to 1.1–1.6 ms.
4. **Remaining stalls are on the Dart UI isolate**: replies waited up to
   ~248 ms while the app handled `queryMedia`'s result. Only a background
   isolate, or not going through the channel at all, avoids that.
5. **Slow large native reads (9–10 ms) were not a cold cache**: five back to
   back runs read at 0.27–0.43 ms, the first included. They lined up with
   `queryMedia` running at the same time (cause unproven: MediaProvider/FUSE
   contention or CPU contention).
6. **EventChannel is not worth it**: events must be sent from the main thread
   and land on the UI isolate, the two places the stalls come from, and it
   has no flow control.
7. The background queue is serial but not pinned to one thread
   (`flutter-worker-0` and `-1` both seen): the session registry and cached
   channel must be thread-safe before this is real code.

## Tooling

- `utils/Timing.kt` and `lib/src/utils/timing.dart`: `timed`, `Laps`,
  `logMark` (wall-clock marks comparable across sides). Filter with
  `adb logcat -s MPTiming flutter`.
- `MethodChannelMediaProviderAndroid.useBackgroundReadChannel` toggles V5's
  channel vs the main one.
- The intellisync app's `GetMediaItemsInSourceUseCaseImpl._benchmarkReads`
  reads the first item N times after a start delay, to avoid overlapping the
  dashboard's own queries.

## Next

- `/proc/self/fd/<n>`: hand Dart the session's descriptor and read it with
  `RandomAccessFile`, bypassing the channel for data entirely.
- Fallback for non-reopenable sources: a named pipe (`Os.mkfifo`) written by
  Kotlin, read by Dart.
