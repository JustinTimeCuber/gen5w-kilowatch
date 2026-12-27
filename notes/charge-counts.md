# AC and DC charge counts from the battery controller: review (2026-12-26)

Asked for by a user: an OBD scanner shows how often the car has charged on AC and on DC, over its whole life. Can the
head unit show it? **Review only: nothing is built and nothing was sent to a car.**

## In short

- The counts exist, and where they are is well supported. No stock service gives them to an app.
- The head unit doesn't ask for them by itself, so there is nothing to read along with today.
- Asking ourselves would be a new kind of message from us on the car's network. **Recommended: not now.**
- Do the two harmless steps first: look for the answer in the log while an owner's OBD tool asks for it (step 1), and
  let the owner type the scanner's counts in as a starting point (step 2).

## Where they are

Battery controller (request `7E4`, answer `7EC`), UDS read `22 01 11`. Counted from the byte after `62 01 11` (1 = the first),
each four bytes, big-endian:

| Bytes | What |
|---|---|
| 5-8 | AC charges |
| 9-12 | DC charges |
| 13-16 | AC energy, kWh |
| 17-20 | DC energy, kWh |

Source: OBDb's signal lists and recorded answers (github.com/OBDb). All 246 recorded answers in 12 sets we decoded (Ioniq 5 2022-2026,
Ioniq 6 2023-2024, EV6 2022-2024, EV9 2024, GV60 2023) have this layout, with plausible values that don't fall within a car. Not checked by us on a car.

A second place, `744` / `22 E0 03` (the charging controller), has AC and DC counters and charging hours in OBDb's list. Not
looked at further: another controller to talk to, for the same thing.

What the numbers mean is less clear:
- The AC count isn't "times plugged in". One recorded EV6 has 2,071 AC charges for 5,920 kWh, under 3 kWh each, so pauses and
  restarts seem to count. Show the kWh first and the count second.
- They can start again at 0 with a new battery or controller (owners' reports on forums). They won't match Kilowatch's own log.

## What the head unit has now

- `HEVManager`, `HEVService`, the telematics CAN service (`tm_hscan_service`) and the EV app, 260903: no such reading. The nearest is
  `getXEV_Bms_GDS_SOH`.
- The car's own diagnosis asks the battery controller about every 5 minutes: `22 01 02`-`05` in our logs, also `0a`-`0c` in
  go-micomd's EV6 logs. Not `11` in any of them.
- go-micomd's notes say the MICOM also passes on answers that **another** tester on the OBD port asked for (seen with Car Scanner).
  So an answer to `22 01 11` may show up in `MicomD`'s log while a scanner reads it. That is step 1.

## Ways to get them

### 1. Listen while an owner's scanner asks (first; sends nothing)

A one-off test stick: watch `MicomD`'s log for ten minutes while the owner reads the counts with their own tool, and write down
only: whether a `62 01 11` answer came, its length, and the four numbers. The owner compares them with the scanner's screen.
It proves the layout on a real car, and shows whether the relay carries the whole answer (77 bytes, longer than those of `05`).
It doesn't show that we could ask for it.

### 2. Type them in once (no car access at all)

Settings > Rates and battery: "Charges before Kilowatch", AC and DC, with kWh if known. Lifetime = that + Kilowatch's own log from then on.
Label it as the owner's own figure. It covers what the user asked for, for anyone who has had a scan.

### 3. Ask ourselves (needs the owner's OK; not recommended now)

One read through the MICOM's diagnosis relay, as the car's own diagnosis does.

What speaks for it: it's a read (service `22`), it changes nothing in the controller, OBD tools do it all the time, and once a day is plenty.

What speaks against it:

| Risk | Why | What it would need |
|---|---|---|
| Two askers at once | The car's service would take our answer for its own if it's waiting for one (below) | Only once its own poll is over (our listener sees its last block, then 20 s of quiet); one try, never repeated straight away |
| An owner's OBD tool is plugged in | Same clash, with a tool we can't see | Stop if any answer comes that neither we nor the car asked for |
| The wrong controller answers | The controller is one byte in the frame | The car's own byte for the battery controller, fixed in the code; nothing else can be sent |
| Privacy | The same log carries the VIN | No line is ever kept: only the four numbers |
| Keeping the car awake | A message as the car goes to sleep may hold the network up and drain the 12 V battery | Only with the car READY and in Park |
| A new way in | Until now we call named commands; this is a raw message through a stock service that would pass on anything | One fixed request in the code, no parameters, checked again right before sending, off by default |

How it would work (read from 260903's `automotive-service`, 2026-12-26; not run):
- The stock service behind `HSCAN_MICOM_SERVICE` (`HscanMicomService`, `IHscanMicomService`) has `sendPacket(BBBBB[B)` and
  `registerHscanMicomListener`. It checks that the MICOM is ready and the arguments aren't the invalid value, not who calls. So no root, no
  serial port and no log reading: the app would use it by name, as the others.
- Send: the frame type the car's own battery poll uses, with `22 01 11` in place of its block number. One call.
- Receive: our listener gets everything that comes in on that channel, the VIN's answer too. Look only at answers that start with
  `62 01 11` or `7f 22`; let the rest go unread, unlogged and unkept. Every call on the listener must be answered (`CarReply`).
- Take the listener off again after the answer or 3 s.
- The controller is named by one byte in the frame. The car's telematics service (`com.infobank.odex`) builds its own polls in Java, not in
  `hscand` as we thought: `VCRMPeriodDiagUnit` asks `07e4` for blocks 02-05 and 0a-0c with service `22`, and `MiComDefine.TP_DEVICE_BMS` is the
  byte. It's the same one as in the logged polls. So no guess is needed, and the MICOM does the splitting and joining of long answers.
- The car's service takes an answer as its own if the controller and the service match (`TPFrameManger.receivedTPData`); it doesn't look at the block
  number. If ours came while it waits for one of its blocks, it would take ours for that block, and that goes into its report. Outside a poll it does nothing
  with it. So the timing rule below isn't politeness, it's needed.
- Not known: whether the relay carries 77 bytes (the longest seen is 47), and whether the MICOM keeps two requests apart.

### Not these

- `requestVCRMRegularDiag` / `requestDiag` (telematics): they start the car's own full check, whose report goes to the maker.
- `setDiagInfo` and anything else that writes. Never a session change, a reset or clearing codes.

## If step 3 is ever built

1. Step 1 has shown the layout on that model, and that the relay carries the whole answer.
2. Off by default, with its own switch: "Read lifetime charge counts". Not under "allow changes", as it changes nothing.
3. Once a day at most: READY, Park, not charging, 20 s after the car's own poll. No answer in 3 s: give up until tomorrow. Three
   failures in a row: off, and say so.
4. Taken only if the answer is whole, all four numbers are plausible (kWh under 500,000; kWh not falling), and the same on two days.
5. Tests off the car against a stand-in relay: mixed answers, cut-off answers, a refusal (`7f`), silence, the car's poll at the same time.
6. First on Nick's car, parked, with the car's own 5-minute poll checked before and after.

## Decisions for Nick

- Step 1: make the listening stick and ask this user to run it?
- Step 2: add "Charges before Kilowatch", in 0.2.0 or later?
- Step 3: stays closed until step 1 is done and he says yes to it on its own.
