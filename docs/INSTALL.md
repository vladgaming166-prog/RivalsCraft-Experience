# Installation

Use the **Rivals Craft Modpack** (Minecraft 1.20.1, NeoForge 47.1.106) as the instance. Do not replace NeoForge with Fabric.

Built files are in `dist/` after `./gradlew build`.

## 1. Gameplay mod (required)

Copy:

```
dist/rivalscraft-experience-1.20.1-1.0.0.jar
```

into:

```
<instance>/mods/
```

Keep TaCZ, Embeddium, Oculus, ModernFix, FerriteCore, ImmediatelyFast, and the rest of the modpack. Do not delete the arena world/map.

## 2. TaCZ gun pack (required for custom AR / sniper / pistol models)

Copy:

```
dist/RivalsCraft-Experience-GunPack.zip
```

into:

```
<instance>/tacz/
```

**Do not** put this zip in `mods/` or `resourcepacks/`. Leave it zipped.

The gameplay jar also copies the pack into `tacz/RivalsCraft-Experience-GunPack/` on first launch if that folder is missing. Either the zip **or** the auto-extracted folder is enough.

In-game, run `/tacz reload` if the guns do not appear immediately.

Give the guns (creative / commands):

```
/give @p tacz:modern_kinetic_gun{GunId:"rivalscraft:assault_rifle"}
/give @p tacz:modern_kinetic_gun{GunId:"rivalscraft:sniper_rifle"}
/give @p tacz:modern_kinetic_gun{GunId:"rivalscraft:handgun"}
```

Matches grant these automatically.

## 3. Resource pack (HUD / slot icons)

Copy:

```
dist/RivalsCraft-Experience-ResourcePack.zip
```

into:

```
<instance>/resourcepacks/
```

Enable **RivalsCraft Experience** in Options → Resource Packs. The mod already contains the same HUD textures, so the HUD works without the pack; the resource pack is the standalone visual pack requested for icons, frames and inventory art.

## 4. Start a match

1. Both players join the existing Rivals Craft arena (do not replace the map).
2. An operator runs `/rivalscraft match start <player1> <player2>`.
3. Original inventories are stored, the four-slot loadout is applied, a countdown runs, and the first player to **5** round wins takes the match.
4. `/rivalscraft match end` or disconnect restores inventories.

Solo testing: `/rivalscraft practice` then Shift/Ctrl to slide, 1–4 to switch weapons.

## 5. Dedicated server

Install the **same jar** in the server `mods/` folder and the **same gun pack** in the server `tacz/` folder. The resource pack is client-only. Score, damage, grenades, slides and slot selection are server-authoritative.
