# HMG-API catalogue review (AwsomeFox, Open-HMG/HMG-API#685, 0.2.2, 2026-12-28)

Done in 0.2.3: star keys, putting settings back, the README, mod.json's description, release files never replaced.
Read in HMG-API 1.1.0's code and docs; nothing below was tried on a car.

## `charge_door` and `conditioning` through `hmgapid vehicle-do`: not in 0.2.3

- The same calls to the same services as ours. What HMG-API adds: one conditioning state for all mods, so ours and an EV routing
  mod's can't work against each other. That's the reason to move.
- Kilowatch never starts conditioning by itself: only the button, a star key, or an owner's own ccNC routine. So `start` fits, not `auto-start`.
- The first use of each command is refused while HMG-API asks the owner (Allow / Don't allow, kept). A press has to say so and be
  tried again. A routine would fail that first time. `stop` never waits.
- `charge_door`: only in P, once in 5 s. It doesn't check that nothing is plugged in or that the door reads open: ours have to stay.
- `conditioning start`: READY, the car's setting on, the indicator off, a pack limit per model (Ioniq 5 21 C, EV6 and Ioniq 6 20 C; ours is 21
  for all). It doesn't check the battery level (ours 20 %) or Utility Mode: ours have to stay. It does the 5 s keep-alive, the time limit
  and the stop, so `PrecondControl`'s own would have to be off, or both would send.
- The NEMESIS package still needs the direct calls: two ways to keep and test.
- Before it: someone with HMG-API on a car to try both commands. Conditioning first, as that's where two mods can clash.

## `"wifi": {"home": true}`

- HMG-API keeps every mod off the car's cellular link, DNS included. So as the mod, Kilowatch's server and Home Assistant need Wi-Fi either way.
- With the car's own Wi-Fi client on, nothing more is needed.
- With HMG-API's Home Wi-Fi (the owner's switch; joins the home network while the car is off and the hotspot is off, so CarPlay isn't
  disturbed) only mods that ask are routed there: without it our server and Home Assistant don't work that way. The phone page wasn't worked out.
- Asking turns nothing on by itself: no file, no restart. With the owner's switch off, HMG-API's plan says the mod "has no internet until it's
  on", which isn't so for an owner on the car's own Wi-Fi client.
- Worth adding once an owner with Home Wi-Fi can try it. Kilowatch only reports while the head unit is awake, so for how long after
  switching off is the thing to look at.

## The Ioniq 6's firewall (US 260507)

- Seen on `wlan0` as the hotspot: only DNS, DHCP and Bonjour are let in, the policy is drop both ways. If the same rules hold while
  `wlan0` is a Wi-Fi client, the phone page (8080 in), Home Assistant (1883 out by default) and the server are all blocked.
- To ask an Ioniq 6 owner, on home Wi-Fi: does the phone page open; does Home Assistant connect.
- If blocked: as the HMG-API mod, `"network"` rules in mod.json (its `hotspot` interface only covers 192.168.0.0/24, so a home network's
  addresses need a rule the owner has to allow). The NEMESIS package would need a root service: its own review.
