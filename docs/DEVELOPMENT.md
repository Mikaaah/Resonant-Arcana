# Development

Use Java 21 and run `./gradlew clean check assemble`. The build targets Minecraft 1.21.1 and NeoForge 21.1.219. It compiles the mod from `src/main/java` and packages the assets and data from `src/main/resources`. Gradle downloads the external mod dependencies and produces both the mod JAR and a sources JAR in `build/libs`.

## Source recovery

The checkout preserves the original Java from the 1.1.0 source archive wherever the released classes matched, and uses the [original 1.2.0 elemental burst source](https://github.com/Mikaaah/Resonant-Arcana-1.1.4/commit/8fa753cfd9678a0fcee5c5bac8ed76f03350857b). The remaining classes and assets were recovered against the [published 1.2.2 release](https://www.curseforge.com/minecraft/mc-mods/resonant-arcana/files/9628094). Some comments and local names in recovered methods could only be reconstructed.

The five bursts are implemented in `ElementalBursts`, `BurstStatus` and `BurstClientEffects`. `BurstAudio`, `PlanetBefallModel` and `PlanetBefallRenderer` handle the 1.2.2 presentation. The build obtains its version from `src/main/resources/release.json`.

## Runtime checks

`./gradlew runServer -Dresonant_arcana.burstChecks=true` runs the burst integration fixture and writes `build/validation/burst-server-checks.json`. Add `-PwithOptionalMods` to include Bosses’Rise, Alex’s Caves and Citadel on the development runtime classpath. Those mods are optional when installing Resonant Arcana.

For first-person visibility testing, copy the server test world to `run-client/saves/ArcanaQA`, then run `./gradlew runClient -Dresonant_arcana.visibilityClientChecks=true` with a graphical display.
