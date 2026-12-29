# SolarSkies Fishing Tracker

Client-side Fabric mod that reads your SolarSkies catch messages and adds them up.

- A small panel on screen with this session's fish, money, Prestige XP, hourly rates and rarest catch.
- **F8** opens the tracker: session and all-time totals, rarities, the rarest catch and recent catches. Change the key under Options → Controls → Key Binds.
- **Move panel** in the tracker lets you drag the small panel; the switch next to it hides it.

Works next to SolarSkies Chat Tabs, including when the Fishing tab hides catches from the main chat. Hourly rates leave out breaks of more than two minutes.

## Versions
Each Minecraft version has its own branch:

| Branch | Minecraft | Fabric API | Java |
|---|---|---|---|
| `1.21.11` (default) | 1.21.11 | 0.141.6+1.21.11 or newer | 21 or newer |
| `26.2` | 26.2 | 0.161.0+26.2 or newer | 25 or newer |

This is the `1.21.11` branch.

## Install
Put the jar for your Minecraft version in your `mods` folder, next to Fabric API. Needs Fabric Loader 0.19.5 or newer.
All-time totals are saved in `config/solarskies-fishing-tracker.json`.

## Build
`./gradlew build` with JDK 25; the jar is in `build/libs`. `./gradlew runClientGameTest` runs the in-game test.
