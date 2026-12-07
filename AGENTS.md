# Development guidance

Target Minecraft 1.21.1, NeoForge and Java 21. Preserve spell IDs, balance, optional integrations and per-spell visibility behavior.

`src/main/java` holds the entire mod implementation. `src/main/resources` holds the complete packaged resources. See [development notes](docs/DEVELOPMENT.md) for source provenance.

Run `./gradlew clean check assemble` for build validation. The runtime fixtures and optional mod settings are documented in the development notes. Report only checks that actually ran.
