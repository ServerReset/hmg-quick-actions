# Precondition toggle (HMG-API mod)

One button target for battery preconditioning. Press it and the car either starts
conditioning or stops, whichever is the opposite of what it is doing now.

## What it needs

| Needs | Why |
|---|---|
| **HMG-API 1.1.0 or newer** | the `conditioning` command and the `conditioning.state` reading |
| a button mapper, or anything that starts an activity | this mod ships no button of its own |

Nothing else. It does **not** need the Precondition app, NEMESIS Manager, or root.
Both can be installed side by side; they don't fight (the app holds the TUNE knob,
this holds a button you choose).

## Why HMG-API

Preconditioning is a session with the car's own vehicle services: start, watch the
indicator, stop. HMG-API already speaks to them, with the car's rules built in (READY,
Battery Conditioning enabled in the EV settings, already-conditioning, warm pack).
Talking to it keeps this app small and rootless, and means the rules don't have to be
re-derived here every time firmware changes.

## Bind it

Pick the app **Precondition** in your button mapper (it is an exported activity with
a `MAIN` action and no `LAUNCHER` category, so it's listable but leaves the car's app
menu alone). By hand:

```
am start -n com.adiprehets.quickprecondition/.Toggle
```

## What it says

- `Precondition: ON` — asked the car to heat the battery, with the pack's state of
  charge and minimum temperature when the car reports them, e.g. "(62%, pack 8 °C)".
- `Precondition: OFF` — stopped, naming whoever had started it.
- `not started` — with the car's own reason (not READY, Battery Conditioning off in
  the EV settings, already conditioning).
- Battery already warm — press again within a minute to force it.
- `still working` — the previous press hadn't answered yet; nothing extra was sent.

## Guards it inherits

HMG-API refuses a start when the car isn't READY, when Battery Conditioning is off in
the car's EV settings, or when something else is already conditioning. A manual stop
pauses automatic starts (for example from a mod routing to a charger) until the next
manual start — that is HMG-API's rule, not this app's.

AGPL-3.0. Not affiliated with Hyundai, Kia or Genesis.
