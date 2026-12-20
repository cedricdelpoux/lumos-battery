# Battery measurements

These measurements were taken on 2026-12-19 with Lumos Firefly Mini lights on firmware V1.67, by reading the battery
level from their adverts (see the [advert protocol](advert-protocol.md)). Each light sends its level about every 78 s, so every
figure below comes from 19 to 26 readings per mode.

## How the level was found

- The standard GATT Battery Level characteristic (`0x2A19`) always reads 100 %, from a full charge down to empty. The
  official Ride Lumos app reads it every 15 s, which is why it seems to stay at 100 % and then drop to nothing.
- Connecting to a light from another app makes the light switch itself off a few seconds after the disconnection. The
  app therefore never connects.
- The "LMM" adverts carry the real level: manufacturer data `0x0F04`, message type `0x03`, last byte. It went down
  steadily from 66 % to 37 % in 50 minutes, read 19 % after a 5-minute charge from empty, and 98 % on a fully charged
  light. It is a true percentage.

## End of discharge

A red light in steady mode, from 36 % until it switched off:

| Advertised level | Time before the light switched off |
| ---------------- | ---------------------------------- |
| 36 %             | 43 min                             |
| 27 %             | 27 min                             |
| 21 %             | 18 min                             |
| 16 %             | 12 min                             |
| 7 %              | 5 min                              |
| 1 %              | the light switches off             |

The remaining time stays roughly proportional to the level down to the end, with a slightly faster drop under 20 %.
A light switched off at 1 %. A light charged for only 5 minutes jumped from 10 % to 1 % in one advert, so a short
charge gives an unreliable level.

When a light switches off because its battery is empty, the other lights keep running, even with the "All Power Off"
sync enabled. Only a press on the button switches the whole group off.

## Discharge rate per mode

| Mode                            | Minutes per percent | Estimated 100 % to 0 | One 15-minute ride |
| ------------------------------- | ------------------- | -------------------- | ------------------ |
| Red, blinking (high visibility) | 8.1                 | about 13 h 30        | about 2 %          |
| Red, steady                     | 3.0                 | about 5 h            | about 5 %          |
| White, normal                   | 2.0                 | about 3 h 25         | about 7 %          |
| White, boost                    | 1.4                 | about 2 h 20         | about 11 %         |

Each rate is a linear fit over about 27 to 57 minutes, so it is accurate to about 10 %. The estimates for a full
discharge assume the level keeps falling at the same speed, which was only checked to the end in red steady mode. A
second red light in steady mode measured 2.5 minutes per percent over 30 minutes, so lights in the same mode can
differ by about 20 %, depending on their brightness settings and battery wear.

## Thresholds chosen from these measurements

- Red under 15 %: about 15 minutes left in red steady mode, less in white.
- Orange under 30 %: a school ride takes about 15 minutes, and 30 % still leaves about 40 minutes even in white boost.
- The low battery alert is optional and off by default. Its default threshold is 30 % (`DEFAULT_ALERT_THRESHOLD`),
  adjustable from 5 to 50 % in the settings.
- Green from 30 %.
