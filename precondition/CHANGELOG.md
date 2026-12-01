# Changes

## 1.2.0

- The toast now shows the car's own numbers: state of charge and minimum pack
  temperature, e.g. "Heating the battery (62%, pack 8 °C)".
- A second press while the first is still talking to HMG-API says "still working"
  instead of sending a second command.
- Every call to HMG-API times out after 20 s instead of waiting forever.
- Failures now name the cause (a timeout, a refused socket) rather than the raw
  exception text.
- The package carries its own source and AGPL-3.0 licence.

## 1.1.0

- A home screen tile in HMG-API's stock style (day, night, and greyed-out variants),
  so it can be used as an icon as well as a button target.

## 1.0.0

- First release: one button target, a toggle, with toasts that say what happened.
