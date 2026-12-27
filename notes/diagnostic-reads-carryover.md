# Reading the car's controllers from the head unit: carryover (2026-12-26)

For whoever picks this up next, with no other context. **Nothing here is built, and nothing has been sent to a car.** The path was read from
the firmware code of an Ioniq 5 US, 260903. The full review of the first use, the charge counts, is in `notes/charge-counts.md`.

## Where it stands

- It started with a user's question: can Kilowatch show the lifetime AC and DC charge counts that an OBD scanner shows?
- They're in the battery controller. No stock service gives them out, and the car's own polls haven't been seen asking for that block. So we'd have to ask ourselves.
- A stock service would carry our request without root. The same way could reach more: battery current and voltage (real DC charging
  power), charger, 12 V converter and motor readings.
- One battery read a day, parked, looks low risk from the code. Repeated reads during a charge need a review of their own.

**Next: the listening stick (below). It sends nothing. Nick has been offered it and hasn't answered yet.**

## Rules (Nick's, and proposed)

Already in force:
- No raw message of ours to the car without Nick's OK for that message. **He has not approved this one.**
- Never read, log or publish the VIN, serials, keys or Plug & Charge ids. Never log or export raw `MicomD` lines: the VIN is in them.
- No raw frames in this repo, in issues or in chats. Builds for cars come from GitHub Actions.

Proposed for this:
- Only the read request (`22`), from a fixed list in the code. No function takes raw bytes. The same service would pass on writes too.
- No scanning to see what answers. Leave airbag, brakes, steering and driver assistance alone.
- Never `requestDiag`, `requestVCRMRegularDiag` (their report goes to the maker) or `setDiagInfo`.

## The path

```
app -> HscanMicomService (automotive-service, binder) -> micomd (serial) -> MICOM (splits and joins, ISO-TP) -> CAN -> controller
```

| Piece | What |
|---|---|
| Service | `HSCAN_MICOM_SERVICE`: `com.hkmc.micom.HscanMicomService`, interface `com.hkmc.hscan.IHscanMicomService` |
| Send | `sendPacket(byte, byte, byte, byte, byte, byte[])`: sender, receiver, type, function high, function low, data |
| Listen | `registerHscanMicomListener(IHscanMicomListener, IBinder)`, `unregisterHscanMicomListener(...)` |
| Listener | `onEventFromMicom(byte, byte, byte, byte[])`, `onMicomReadyChanged(boolean)`, `onSystemReadyChanged(boolean)` |
| Checks | MICOM ready, arguments valid. We found no check of who calls |
| Controller | One byte in the data, from the car's own table: `MiComDefine.TP_DEVICE_*` (`com.infobank.odex`). `TP_DEVICE_BMS` is the battery |

- The car builds its own polls in `VCRMPeriodDiagUnit` and sends them with `TPFrameManger.sendTPSingleFrame` (the misspelling is theirs). Copy the
  arguments from there. Its battery polls are `07e4`, blocks 02-05 and 0a-0c, about every 5 minutes.
- The table has some 35 names for petrol, hybrid and electric cars. A name doesn't mean this car has the controller, or that the MICOM passes it on.
- Use the framework's own classes, not transaction numbers. Every listener call must be answered: use `CarReply`. A listener without it
  restarted the head unit in Kilowatch 0.1.0-0.1.2.

## Request and answer

Request: `22` and a two-byte block number, e.g. `22 01 11`.

| Answer starts with | Meaning | Do |
|---|---|---|
| `62` + our block | Data | Check the length, decode, drop the bytes |
| `7f 22 78` | Still working | Wait, up to the limit |
| `7f 22` + other | Refused | Mark unsupported on this car |
| Anything else | Not ours, maybe the VIN | Ignore, never log |

A refusal doesn't name the block, so it only counts as ours while our own request is the only one waiting.

## The main danger: the car mixing up answers

Answers go to every listener. The car's `TPFrameManger.receivedTPData` takes one as its own if the controller and the service match. **It doesn't
compare the block number.** An answer of ours that comes while it waits for a battery block would be taken for that block, and could end up in a report to
the maker. Outside a poll it does nothing with it. So the timing below is a requirement. It can't rule out a check the maker
starts at that same moment.

## Blocks

| Block (battery, 7E4/7EC) | What | When | Known |
|---|---|---|---|
| `01 11` | AC and DC counts and kWh | READY, Park, not charging, once a day | 246 recorded answers in OBDb fit; 77 bytes |
| `01 01` | Current, voltage, temperatures | Fast charging, about every 30 s | Community layout; check it here |
| `01 05` | Health, level, energy left | Never sent by us | The car asks; Battery Watchdog reads it from the log |
| `01 02`-`04` | Cell voltages | Never sent by us | Same |

`01 11`, counted from the byte after `62 01 11` (1 = the first), four bytes each, big-endian: 5-8 AC charges, 9-12 DC charges, 13-16 AC kWh,
17-20 DC kWh. The AC count seems to include pauses and restarts (an EV6: 2,071 for 5,920 kWh), so show the kWh first.

## The reader (proposed)

- One queue, one request at a time. It learns the car's poll from the listener and sends after 20 s of quiet, well before the next one.
- 3 s limit, no retry straight away, three failures in a row switch it off. Stop if an answer comes that neither we nor the car asked for:
  someone's OBD tool is plugged in.
- Off by default, with its own switch. The listener is only registered around a read.
- One layout per block and model, tested on recorded answers. Counts never go down; voltage x current should fit how fast the level rises.
  If it doesn't fit, hide the value.
- Only one app ever sends. Build it in Kilowatch and give decoded values to Battery Watchdog through `ShareProvider`; its own package later if it earns it.

## What Battery Watchdog already has

It never sends a request to a controller. Its `bms_watch` / `bms_line` (`package/svc/watchdog.sh`) read the car's own polls from `MicomD`'s log
and keep numbers only, never a line. That is the base for the stick. It trusts a block only when the level in it is within 2 points of the car's.
Its 12 V level (`getBatSoc`) and normal health (`getXEV_Bms_GDS_SOH`) come from `tm_hscan_service`.

## Order of work

1. **Listening stick.** Ten minutes of `MicomD`'s log while the owner's scanner reads the counts. Write down only: whether a `62 01 11` answer came,
   its length, the four numbers. The owner compares them with the scanner. go-micomd's notes say the relay also shows answers another tester
   asked for. Shows whether 77 bytes arrive whole (the longest seen is 47). Doesn't show that our own request works.
2. **Stand-in relay tests** off the car: mixed, cut-off, refused and missing answers, and the car's poll at the same moment.
3. **One manual read** on Nick's car, parked, with the car's next two polls checked. Needs his yes to that request, separately.
4. **Daily read** of the counts, off by default. Not in 0.2.0.
5. **`01 01` while fast charging**, after its own review. The hardest: every 30 s has to fit around the car's polls.

A way with no car access: "Charges before Kilowatch", the scanner's figures typed in once, added to Kilowatch's own log.

## Not known

- Whether the relay carries 77 bytes, and what the MICOM does if it can't.
- Whether it keeps two requests apart.
- Which controllers besides the battery it passes on.
- Whether anything else on the head unit minds an answer it didn't ask for.
- Whether other cars and firmware are the same: only 260903 (Ioniq 5 US) was read.

## Waiting for Nick

- Build the listening stick, and ask the user with the scanner to run it?
- "Charges before Kilowatch": 0.2.0 or later?
- The first request of our own (order 3): only after 1 and 2.

## What it would open up, and where the line is (2026-12-26)

Nick asked this straight: if the relay works, it's a big jump in what the head unit can reach in software alone. True. This section is
for the decision, so it stays high-level on purpose. It is **not** a map of frames or a how-to. No controller is to be talked to until it
has its own review, and nothing here changes the hard rule: **no CAN frames of our own, only reviewed reads, writes never without a
separate review and the owner's OK.**

### The jump

Today each feature calls a named stock service (the EV service, the body controller, climate) and gets back what that service chose to
expose. The relay is different in kind: it's a general request-and-answer path to the car's controllers, so it isn't limited to what a
service author decided to surface. That's the whole reason it's powerful, and the reason to be careful.

### What reads could reach (categories only)

The car's own code names about 35 controllers. An Ioniq 5 has some of them. Broadly, reads could reach:

- **Battery:** real current and voltage (so real DC power), module temperatures, cell voltages, lifetime energy and charge counts, insulation. The useful one for Kilowatch.
- **Charger and 12 V converter:** temperatures, input and output. Useful for Battery Watchdog and ICCU warnings.
- **Motor and vehicle control:** motor and inverter temperatures, drive-train state.
- **Body, tyres, climate:** sensor values, tyre pressures, stored fault codes.
- **Safety systems** (airbag, brakes, steering, driver assistance): named, but **off limits** — see below.

Having a name is not having the data: the layout has to be worked out and checked per model, the MICOM may not pass a given controller
on, and a controller may refuse. So "could reach" is a ceiling, not a promise.

### The real concern: the same path could write

Diagnostic protocols aren't read-only by design. The same relay that sends a read could, in principle, send a write: clearing fault
codes, actuator tests, session changes, coding. As far as the code shows, the stock service doesn't check who's calling. So the power
here cuts both ways, and the project's existing line is the right one:

- **Reads only, from a fixed list in the code.** No function that takes raw bytes from anywhere else.
- **No scanning** to discover what answers.
- **Never** a write, a session change, a reset, an actuator test or fault-code clearing on this path. A write would be a CAN-frame-class
  change and is out under the hard rules, full stop — not something a later review "unlocks" lightly.
- **Safety systems left alone entirely:** airbag, brakes, steering, driver assistance. Not read, not probed.
- **Never** the VIN, serials, keys or Plug & Charge ids, even though they pass by on the same channel.

### Why keep it narrow even for reads

- Every controller added is another layout to get wrong, and a wrong decode shown as fact is its own harm.
- More reads mean more traffic on the car's network and more timing clashes with the car's own polls (see the mix-up risk above).
- The point of the first use (charge counts, one read a day, parked) is to prove the path is safe and polite before anything leans on it.
  Breadth comes one reviewed controller at a time, if at all — not as a "diagnostics mode".

### So, for the decision

Yes, it would significantly widen what the head unit can see in software. That is the upside (real DC power, battery and charger health)
and the reason for restraint (the same door opens onto writes and safety systems). The stance stays: prove the narrow read first, keep a
fixed allow-list, never write on this path without its own review, and leave safety controllers out. Nothing is built until Nick says yes
to step 3 on its own.
