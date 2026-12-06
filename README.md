# Dwarpal

*Dwarpal (द्वारपाल) — the guardian who stands at the door and decides who gets in.*

Dwarpal is a spam call and SMS blocker for Android 10+, tuned for India. It is a fork of
[SpamBlocker](https://github.com/aj3423/SpamBlocker) by **aj3423**, used under the MIT License.
All of the core blocking engine is aj3423's work; this fork adds India-specific presets and is
built for personal use and sharing with friends.

## What's different from SpamBlocker

| Area | Change |
|---|---|
| Name / package | `Dwarpal`, `io.github.m4roon3d.dwarpal` (installs alongside SpamBlocker) |
| Number presets | **India: Telemarketing (140)** — blocks 140-series promo calls and allows 1600-series bank/financial service calls |
| SMS sender preset | **India: Promotional SMS (-P)** — blocks business senders whose header ends in `-P` |
| SMS content preset | **India: Scam SMS** — link + scam trigger (KYC, PAN/Aadhaar, account blocked, electricity cut, refund, parcel/customs, reward points, lottery, challan, income tax), any `.apk` link, or "digital arrest" |
| Foreign number preset | Treats `+91` as local (upstream default was `+39`) |

Presets are not switched on automatically. In the app's settings, open the number-rule or content-rule section,
open its presets list and add the India presets you want.

## Install

Download the latest `Dwarpal-*.apk` from [Releases](../../releases) and open it on your phone
(allow "install unknown apps" for your browser or file manager). After that, open Dwarpal and set it as the
default **caller ID & spam app** when Android asks.

Every release is signed with the same key, so you can install a newer APK over the old one without losing settings.

## Building

GitHub Actions builds a signed APK and publishes a release on every push to `main`
(`.github/workflows/build.yml`). It needs these repository secrets:

- `ANDROID_SIGNING_KEY` — base64 of the release keystore (`.jks`)
- `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`

Keep a backup of the keystore: if it is lost, existing installs can't be updated and have to be reinstalled.

## Credits

- [aj3423/SpamBlocker](https://github.com/aj3423/SpamBlocker) — the original app and nearly all of the code.
- License: MIT (see `LICENSE`).
