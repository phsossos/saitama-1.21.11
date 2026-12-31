# Fabric 1.21.11 source-port status

## Source and target

- Original archive: `Saitama-TSB-Forge-1_17_0-source.zip`
- Original project target: **Minecraft 1.20.1 / Forge 47.3.0**
- Original mod release label: **1.17.0**
- Requested target: **Minecraft 1.21.11 / Fabric**

The Minecraft version in the original Gradle configuration was 1.20.1. The `1_17_0` in the archive name is the mod's own release identifier.

## Converted in this source tree

- Gradle project changed to Fabric Loom 1.14 and official Mojang mappings.
- Minecraft, Fabric Loader (0.20.1), Fabric API (0.141.7+1.21.11), Java and Gradle target properties updated for 1.21.11.
- Fabric `fabric.mod.json` created; Forge `mods.toml` removed.
- Common and client Fabric entrypoints created.
- Entity, item, particle and creative-tab registration moved to Fabric/vanilla registries.
- Networking converted to Fabric custom-payload registration and receivers.
- Command, tick, connection, damage, respawn and attack callbacks moved off the Forge event bus.
- Config and progression data now resolve through Fabric Loader's config directory.
- Particle factories, HUD layer and world-render event registration moved to Fabric APIs.
- Lam Trieu's mob renderer uses the 1.21.11 humanoid render-state shape.
- Entity extra-save data uses `ValueInput` / `ValueOutput`; giant-fist display data uses `TagValueInput` / `TagValueOutput`.
- Recipe JSON moved from `recipes/` to `recipe/`, with updated result schema. `pack.mcmeta` uses resource-pack format 75.

## Known gaps and compatibility changes

1. **No successful Gradle build is available.** The provided archive lacked `gradle-wrapper.jar`; there was no installed Gradle executable, cached Minecraft dependencies, or external Maven access in the build environment. Consequently, no compile/test claim is made and no JAR is included.
2. **Player model/skin layer port is incomplete.** The former Forge/1.20 player-model mixins and Lam Trieu player render layer are saved under `porting-reference/legacy-rendering/` but excluded from active sources. The Lam Trieu boss renderer is registered; the custom player skin/layer behavior is not.
3. **Water-bottle recipe matching changed.** The converted vanilla recipes use `minecraft:potion` as the potion ingredient, which accepts any potion. They do not currently enforce the old Forge partial-NBT water-bottle condition.
4. **Claim-mod integration changed.** Forge's break-event hook was removed. Generic block filtering remains, but third-party region/claim protection compatibility must be connected through the relevant Fabric APIs of those mods.
5. **Runtime balancing and multiplayer behavior remain unverified.** All 72 Java source files were retained in the active or reference source tree, but server/client startup, packet synchronization, rendering, recipes, boss persistence, and gameplay need testing on a clean 1.21.11 Fabric instance.
6. **Build bootstrap.** `gradle/wrapper/gradle-wrapper.properties` targets Gradle 9.2.1. The archive includes `setup-wrapper.bat`, but the wrapper JAR and launcher scripts must be generated on a machine with Gradle installed before `gradlew.bat build` can run.

## Suggested local verification sequence

1. Use Java 21 and Gradle 9.2.1; run `setup-wrapper.bat` once if the wrapper launcher/JAR is absent.
2. Run `gradlew.bat build` and resolve any compiler errors against the 1.21.11 mappings and Fabric API versions in `gradle.properties`.
3. Launch a dedicated 1.21.11 Fabric client and server. Test first startup, recipe loading, commands, player abilities, Lam Trieu boss spawn/transform/death persistence, packet sync, particles, HUD and reconnect/respawn behavior.
4. Implement the player-specific render-state layer and any third-party claim protection adapters before describing the port as feature-complete.

This file documents the current source conversion only. It is not a certification that the project compiles or runs.
