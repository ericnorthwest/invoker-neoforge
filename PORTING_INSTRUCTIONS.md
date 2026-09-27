# Invoker — Forge 1.20.1 → NeoForge 1.21.1

## Original mod

Mod ID: invoker
Original version: 0.3.5
Original Minecraft version: 1.20.1
Original loader: Minecraft Forge 47.4.23
Original package: dev.pavel.invoker

The ORIGINAL directory contains the original compiled JAR.

The Java source in this package was recovered from the original JAR using Vineflower.
The source is therefore decompiled source and may require minor reconstruction.

## Target

Port this mod to:

- Minecraft 1.21.1
- NeoForge
- Java 21

Create a COMPLETE, BUILDABLE NeoForge 1.21.1 Gradle project.

## Main requirement

Preserve the original gameplay and functionality as closely as possible.

Do NOT simply replace:

net.minecraftforge

with:

net.neoforged

NeoForge 1.21.1 has API differences from Forge 1.20.1.
Adapt the code to the actual NeoForge 1.21.1 API.

## Important functionality to preserve

The mod contains:

- Invoker transformation/gameplay
- Quas, Wex and Exort mechanics
- invoked spells
- spell progression
- combat logic
- custom attacks
- custom state/data
- networking
- configuration
- sounds
- custom items
- client key mappings
- HUD rendering
- GUI/screens
- custom renderers
- custom model
- particles/effects
- entity/player events
- commands
- creative tab registration

## Source structure

Main package:

dev.pavel.invoker

Client package:

dev.pavel.invoker.client

## Original resources

The assets/, data/, pack.mcmeta and META-INF directories were extracted directly from the original JAR.

Preserve all relevant resources.

Update metadata appropriately for NeoForge 1.21.1.

Do not remove resources merely because they are not referenced immediately.

## Decompiled source warning

The Java source was generated from compiled bytecode.

Do not assume that every decompiled construct represents the original source exactly.

When necessary, reconstruct equivalent source code while preserving behavior.

## Porting strategy

1. Analyze all source files before making major changes.
2. Identify every Forge API used.
3. Map each Forge API to the corresponding NeoForge 1.21.1 API.
4. Create a clean NeoForge 1.21.1 Gradle project.
5. Move the source into the new project.
6. Move all assets/data/resources.
7. Port registration code.
8. Port event handling.
9. Port networking.
10. Port configuration.
11. Port client-only code.
12. Port rendering and GUI code.
13. Compile the project.
14. Fix compilation errors systematically.
15. Do not hide errors by deleting functionality.
16. Keep the original gameplay behavior.

## Important

Do not rewrite the entire mod unnecessarily.

Prefer small targeted adaptations required by Minecraft 1.21.1 and NeoForge.

If an API has been removed, find its actual NeoForge 1.21.1 replacement rather than inventing an API.

If an API changed semantics, adapt the implementation rather than performing a textual replacement.

The final result must be a complete source project, not just modified Java files.

## Expected output

Provide the complete NeoForge 1.21.1 project containing:

- build.gradle
- settings.gradle
- gradle.properties
- Gradle wrapper
- src/main/java
- src/main/resources
- all required resources
- correct NeoForge mod metadata

The project must be buildable with:

./gradlew build

Do not claim the port is complete until the project compiles successfully.
