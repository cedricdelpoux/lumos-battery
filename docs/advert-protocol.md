# Advert protocol (firmware V1.67)

[Back to the README](../README.md)

The app reads the battery level of the lights from their Bluetooth adverts. It never connects to a light.

- Advertised name `FFMini`; while on, "LMM" adverts with manufacturer data company id `0x0F04` (`0b ff 04 0f ...` or `0c ff 04 0f ...` in the raw record).
- Manufacturer payload (bytes after the company id): `type(1) cc(1) netid(4) flag(1) 06(1) [param(1)]`, for example `03 cc 1a2b3c4d 80 06 42`.
- `type == 0x03`: the last byte (`param`, index 8) is the battery level in percent. Measured on a red light in steady mode, the remaining time is roughly proportional to it (36 % → 43 min, 16 % → 12 min, 7 % → 5 min) and the light switches off around 1 %. The app shows the advertised percent as is, red under 15 % (about 15 min left) and orange under 30 %. It is sent about every 78 s per light. Other types (`0x00` with param `04` or none, `0x06` with param `00`) are not battery and are ignored.
- The FFMini advert also carries manufacturer data with company id `0x0000` holding the firmware version as `major minor patch` (`01 06 07` is 1.6.7, shown as "V1.6(7)" by the official tool).
- The standard GATT Battery characteristic (`0x2A19`) always reads 100, so it is useless. Connecting to a light switches it off a few seconds later, so the app never connects.

The discharge measurements per mode (red steady and blinking, white normal and boost) and the reasons behind the color and recharge thresholds are in [battery-measurements.md](battery-measurements.md).
