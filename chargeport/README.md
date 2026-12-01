# Charge port toggle (HMG-API mod)

One button target for the charge port door. Press it and the door opens or closes,
whichever is the opposite of last time.

## What it needs

| Needs | Why |
|---|---|
| **HMG-API 1.1.0 or newer** | the `charge_door` command, and the `charging` / `gear.park` readings |
| a button mapper, or anything that starts an activity | this mod ships no button of its own |

It replaces the older "Charge Port Button" package, which fires
`service call com.hkmc.micom.bcm 84 i32 0` directly. This one goes through HMG-API's
guarded command instead, so it needs no root and cannot act while driving. Uninstall
the old package if you keep only one.

## Why HMG-API

The car's charge door is a Binder service on the head unit. HMG-API already owns that
call, with the car's rules built in: P only, one command every five seconds. Talking to
it means this app is a few hundred lines instead of a copy of the OEM vehicle client,
needs no root, and can't drift from the rules when the firmware changes.

## Bind it

Pick the app **Charge Port** in your button mapper (exported activity with a `MAIN`
action, no `LAUNCHER` category). By hand:

```
am start -n com.adiprehets.quickchargeport/.Toggle
```

## Only when parked

If the car isn't in P, the door does not move and the toast says so. No command is
sent at all, rather than being sent and refused.

## Which way it goes

The car reports no charge-door state, so it decides like this:

1. **Charging?** Then the door is open, so it closes.
2. **Otherwise** — the opposite of what this button last did (remembered for a day).
3. **Nothing known** (first press, or after a day) — it opens.

The toast always names the reason, e.g. "The car is charging, so the door is open."

AGPL-3.0. Not affiliated with Hyundai, Kia or Genesis.
