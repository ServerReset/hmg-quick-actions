# hmg-quick-actions

Two small [HMG-API](https://github.com/Open-HMG/HMG-API) mods for Hyundai/Kia/Genesis
**Gen5W** head units. Each one is a single button target with a clear toast, usable from
a button mapper or as a home screen icon.

| Mod | What | Store id |
|---|---|---|
| `precondition` | Battery preconditioning on ⇄ off | `hmgapi.quick-precondition` |
| `chargeport` | Charge port door open ⇄ closed, P only | `hmgapi.quick-chargeport` |

Both need **HMG-API 1.1.0 or newer**. No root, no other app.

- [precondition/README.md](precondition/README.md) — the button half of preconditioning;
  pairs with the Precondition app (TUNE knob, schedules) or works alone.
- [chargeport/README.md](chargeport/README.md) — standalone; replaces the older
  "Charge Port Button" package.

Each folder is a complete mod source: `mod.json`, the app under `app/`, its home screen
tiles under `tile/`, and its changelog. Build with the HMG-API mod SDK
(`bin/build-mod.sh`), package with `bin/mkmodpkg.sh`.

AGPL-3.0. Not affiliated with Hyundai, Kia or Genesis.
