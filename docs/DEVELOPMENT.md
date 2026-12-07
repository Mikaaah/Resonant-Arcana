# Development

Use Java 21 and run `./gradlew clean visibilityChecks burstChecks jar`. The build targets Minecraft 1.21.1 and NeoForge 21.1.219. Gradle resolves the Iron’s Spells 3.16.3 API from the author’s Maven repository unless `libs/irons-spellbooks.jar` is present.

## Source and build inputs

The active checkout contains the [original 1.2.0 elemental burst source](https://github.com/Mikaaah/Resonant-Arcana-1.1.4/commit/8fa753cfd9678a0fcee5c5bac8ed76f03350857b) and the model, sound, and particle updates recovered from the [published 1.2.2 release](https://www.curseforge.com/minecraft/mc-mods/resonant-arcana/files/9628094).

The build starts with the exact 1.1.3 release in `baseline/`. It replaces classes and resources with matching paths from `src/main/`. This retains the current versions of gameplay, animations and optional integrations whose original source is unavailable. Before editing a baseline-only class, recover the matching source against this JAR. The 0.3.1 code and its generators are available in Git history.

The five bursts are implemented in `ElementalBursts`, `BurstStatus` and `BurstClientEffects`. `BurstAudio`, `PlanetBefallModel` and `PlanetBefallRenderer` handle the 1.2.2 presentation. The recipes, icons, block models and audio are in `src/main/resources`.

## Runtime checks

Put Iron’s Spells and its required dependencies in `run-server/mods` for server tests or `run-client/mods` for client tests. See [the recorded dependency versions](../verification/1.1.4/Validation-Dependencies.json).

- Run `./gradlew runServer -Dresonant_arcana.burstChecks=true` for the burst integration fixture. It writes `build/validation/burst-server-checks.json`.
- For first-person visibility testing, copy the server test world to `run-client/saves/ArcanaQA`, then run `./gradlew runClient -Dresonant_arcana.visibilityClientChecks=true` with a graphical display.
