# Compatibility

## Target pack

[rivals craft modpack map inclued](https://modrinth.com/modpack/rivals-craft-modpack-map-inclued) version **1.0.0**:

- Minecraft **1.20.1**
- NeoForge **47.1.106** (Forge 47 family; mods.toml depends on `forge` `[47,)`)
- TaCZ **1.20.1-1.1.8-release**
- TACZ LesRaisins Tactical Equipements (`lrtactical-1.20.1-0.4.1`)
- Embeddium, Oculus, ModernFix, FerriteCore, ImmediatelyFast, and other optimization mods from the pack

This mod is compiled with ModDevGradle Legacy against **Forge 1.20.1-47.1.3**, which is binary-compatible with NeoForge 47.1.x on 1.20.1. It does **not** use NeoForge 1.20.2+ APIs (`neoforge` mod id, capabilities rewrite, etc.).

## TaCZ

Detection: `ModList.get().isLoaded("tacz")`.

Integration uses only **public item ids and NBT**, not invented API methods:

| Item | NBT | Purpose |
| --- | --- | --- |
| `tacz:modern_kinetic_gun` | `GunId`, `GunFireMode`, `GunCurrentAmmoCount`, `HasBulletInBarrel` | Firearms |
| `tacz:ammo` | `AmmoId` (`tacz:556x45`, `tacz:9mm`, `tacz:338`) | Reserve ammo stored in the 3×9 inventory, not on the four hotbar slots |

Gun pack format is the **TaCZ 1.1.4+** layout (`gunpack.meta.json`, `assets/<ns>/…`, `data/<ns>/…`) documented by the official wiki. Namespace: `rivalscraft`. Dependency range: `tacz: [1.1.4,)`.

Custom Lua state machines are **not** used. Displays set `use_default_animation` to `rifle` or `pistol` so missing clips fall back to TaCZ defaults, plus bundled shoot / reload / draw animations and sounds.

If TaCZ is absent or the gun item is missing, the mod switches to **fallback hitscan items** (`rivalscraft:assault_rifle`, `sniper_rifle`, `handgun`). Fists and grenades always come from this mod.

## Map

The mod never writes, replaces or deletes the Rivals Craft arena. Match spawns are the players' positions at `/rivalscraft match start`. Configure nothing extra unless you want to stand on specific pads before starting.

## Optimization mods

No mixins. Rendering is vanilla `GuiGraphics` plus Forge overlay / camera events. That combination is compatible with Embeddium, Oculus and ImmediatelyFast. If another HUD overlay also cancels the vanilla hotbar, both can coexist; RivalsCraft only cancels hotbar / item name / XP / crosshair **while a match or practice loadout is active**.

## Inventory safety

On match/practice enter the full `Inventory` NBT is copied to player persistent data (`RivalsCraftSavedInventory`). On leave, disconnect, or `/rivalscraft match end` it is loaded back. Extra hotbar slots 4–8 are kept empty during a match so players cannot carry a fifth weapon. Pickup of world items is blocked in a match.

## Known limits

- Full TaCZ first-person animation quality depends on TaCZ's default rifle/pistol state machines plus this pack's geo models. The supplied references are 2D illustrations; 3D models were built to match their silhouettes and colors rather than stretching the PNGs over a mesh.
- Player-animator third-person clips from TaCZ apply to TaCZ guns. Slide third-person uses vanilla `Pose.SWIMMING` (forced pose) because this mod does not ship a PlayerAnimator dependency.
- Scope zoom on the TaCZ sniper uses TaCZ iron_zoom / FOV fields. Fallback sniper uses item-use ADS (bow use animation) plus recoil packets.
- In-game client testing of the full Minecraft window is not part of this headless Gradle build; `./gradlew build` compiles and remaps the production jar.
