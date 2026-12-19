# RivalsCraft Experience

A Minecraft **1.20.1 NeoForge / Forge 47** mod that turns the existing Rivals Craft arena into a competitive 1v1 FPS: four-slot loadout, tactical slide, server-authoritative match scoring, custom HUD, fists, grenades, and a TaCZ gun pack.

This is **not** a prototype. The repository contains:

| Artifact | Path after `./gradlew build` |
| --- | --- |
| Gameplay mod | `dist/rivalscraft-experience-1.20.1-1.0.0.jar` |
| TaCZ gun pack | `dist/RivalsCraft-Experience-GunPack.zip` |
| Resource pack | `dist/RivalsCraft-Experience-ResourcePack.zip` |

## What you get

- **1v1 match system** — first to **5** points wins. Server is authoritative.
- **FPS HUD** — player-skin heads, live scores, round countdown, victory / defeat, ammo, four-slot bar.
- **Tactical slide** — Left Shift **and** Left Control (both remappable). Momentum, camera tilt, FOV, third-person swimming pose, cooldown. Vanilla sneak is unchanged outside matches.
- **Four weapon slots only** during a match: Primary (AR *or* sniper), Secondary (handgun), Melee (fists), Utility (grenade). Original inventory is saved and restored.
- **TaCZ 1.1.4+ gun pack** with original low-poly 3D models matching the supplied RIVALS-style references. If TaCZ is missing, built-in hitscan firearms still work.
- **Fists** and **grenades** implemented in this mod (server-side hit / explosion). Grenades never break blocks during matches.

## Versions

- Minecraft **1.20.1**
- Loader **Forge 47.x / NeoForge 47.x** (the Rivals Craft Modpack uses NeoForge `47.1.106`)
- Java **17**
- Optional: **TaCZ 1.1.8** (`tacz-1.20.1-1.1.8-release.jar`) as shipped by the Rivals Craft Modpack

See [docs/INSTALL.md](docs/INSTALL.md) and [docs/COMPATIBILITY.md](docs/COMPATIBILITY.md).

## Commands

```
/rivalscraft match start <player1> <player2>
/rivalscraft match end
/rivalscraft match leave
/rivalscraft primary assault|sniper
/rivalscraft practice
```

`practice` gives the four-slot loadout without starting a scored match. Inventory is still restored when you leave.

## Controls (in a match / practice)

| Action | Default |
| --- | --- |
| Slide | Left Shift **or** Left Control |
| Primary / Secondary / Melee / Utility | 1 / 2 / 3 / 4 and mouse wheel |
| Reload (fallback guns) | R |
| Choose AR vs sniper | B, or `/rivalscraft primary` |

## Build

Java 17 is downloaded by the Gradle toolchain. Java 21 can run Gradle.

```bash
python3 scripts/generate_assets.py   # regenerates textures, models, sounds
./gradlew build
```

Compiled files land in `dist/`.
