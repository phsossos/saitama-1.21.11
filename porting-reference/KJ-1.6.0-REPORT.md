# Saitama TSB Forge 1.6.0 — KJ report

## Build result
**Not built and not tested in game.** The authoring sandbox has no network and no Gradle, so there is no JAR and no
Gradle Wrapper JAR. Only a structural check was run (duplicate members, redeclared locals, lambda captures,
keyframe sizes). It does not verify Minecraft/Forge method names.

## How to build
- Local: JDK 17 + Gradle 8.8, run `setup-wrapper.bat` once, then `gradlew.bat build`.
- Without local setup: push this folder to a GitHub repository; the `build` workflow (Actions tab) uploads the JAR.
- Output name: `Saitama-TSB-Forge-1.6.0.jar` (delete older Saitama jars from `mods`).

## Controls
Z/X/C/V moves · G 20 Series (full meter) · left click: punch, punch, punch, kick · shield block for Black Flash.

| Key | Base | 20 Series |
|---|---|---|
| Z | Ravage: rush, grab one target, 4 blows, finishing kick | Stoic Bomb: rise, charge at the feet, dive to the aimed spot |
| X | Swift Sweep: one-target sweep, then follow-up kick | 20-20-20 Dropkick: rush, two hits, hop back, dropkick |
| C | Collateral Ruin: charge, rush, slam | Five Seasons: five giant fists on the aimed area |
| V | Spiraling Storm: counter, 2 hits, grab, spin, throw | Unlimited Flex Works: claps, dance, 6 blows, tunnel, finisher |

## Passives (adapted to Minecraft)
- Unleashed Potential: raise a shield just before a hit; the next M1 within 5 s is a Black Flash (4.5x).
- This Should End It: an M1 finisher with a wall within 2.5 blocks behind the target starts the wall combo (4 s).

## Fixed
- Dropkick / Flex Works are no longer consumed without a target.
- Flex Works needs 700 damage (`kjFlexDamageRequired`). One hit counts at most 100.
- KJ has its own M1; Saitama's is unchanged.
- Missed counter costs a third of the cooldown (design choice, not from the original game).

## Config (`config/saitama_tsb.json`, KJ only)
`kjPvp` false · `kjDamageMobs` true · `kjHurtPetsAndVillagers` false · `kjBreaksBlocks` false ·
`kjVfxQuality` 0–1.5 (`particleQuality` also applies) · PvP also needs `pvp=true` on the server.

## Limitations and assumptions
- No custom KJ model or skin. Vanilla player bones have no elbows, knees or neck.
- No custom sounds (vanilla only) and no motion-trail renderer (particle trails).
- Fists are block displays and may look steppy in 1.20.1 (no display position interpolation).
- Exact timings, damage, hit counts and the look of Five Seasons / Flex Works are approximations of the original.
- The Fabric project was not updated in this version.
