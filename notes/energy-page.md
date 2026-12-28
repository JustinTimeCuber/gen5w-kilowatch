# Energy page: plan for 0.2.3

Agreed with Nick, 2026-12-28, from mockups. Not built yet. Starts once 0.2.2 has been tried on a car.

## Build order

1. Smooth motion (improves the page people already have).
2. Range at this rate, the graph's three views, the design changes.
3. ccNC Energy widget.
4. Tap a row for its sheet.

## Layout (both looks)

- **Right side:** the big number is "Range at this rate", with the same title size and number weight as "Using now". Under it: Car's estimate,
  This drive (miles and kWh), Efficiency, Recovered. "Climate used" moves to the Climate sheet; "In the battery" goes (it's on the Charging page).
- **Table:** units in the headings ("Now, kW", "Drive, kWh"), larger numbers, "Now" bolder than the drive. A part at zero is grey, the whole row.
- **Graph:** blue above the line (energy out), green below it (energy back). No gradient along its length.
- **Graph views:** a tap anywhere on it goes from the last 10 minutes to this drive to mi/kWh over distance (dotted line: the usual). Three small dots
  beside the title show which. Not three buttons: ccNC's look has about 40 px there.
- Kilowatch's own look: the graph uses the empty strip under it.
- Unchanged: the car, the ribbons, the rows' height, Losses with nothing under "Now".

## Range at this rate

- What's in the battery (level x pack size now) times the efficiency of the last 15 miles or so. Not under the drive's first 5 miles: until then the
  usual efficiency, titled "Range at your usual rate", so the layout never changes.
- The car's own: `ELECTRIC_DTE` (0 for a moment as the car goes on or off: no reading).
- Everything counts, losses too.

## Motion

- Ribbon thickness: 0.7 s, ease in and out, no overshoot; done before the next reading, a second later.
- Ease the thickness with its sign, not the kW: it's each part's share of the power, and easing the kW through zero would make the others swell.
  Regen then narrows to nothing and grows back in green.
- On and off: from and to the thin line. The battery cells fade between blue and green.
- Graph: the scale and the newest point glide the same way.
- **Numbers don't animate.** They change with each reading, as before, the big one too (Nick: counting was distracting, 2026-12-28).
- Paths are made once per reading today. While something eases they're made per frame: only then, and only the ones that move. Look at it on a car in
  the first beta; if it stutters, ease only the drivetrain's.

## Sheets

- Climate: its kWh and share of this drive, the range it cost, the usual, its power over the drive.
- Losses: one line on what it is and where the figure comes from.
- The others the same way.

## ccNC widget

Exists already (kW, efficiency, climate). Add range at this rate. With the car off: the last drive, in place of "Shows while the car is on".

## Left out

A parked page with the last 7 days (Nick, 2026-12-28), a live figure for losses, scores or tips while driving, more rows.
