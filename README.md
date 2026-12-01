# Alive Launcher

An Android companion launcher project for Minecraft: Java Edition.

## Current starter features
- Purple/black Android UI
- Modrinth project search (mods)
- Download selected mod JARs to app storage
- FPS preset settings (client-side recommendations; no device overclocking)
- RAM preference saved locally
- Detects/opens an installed PojavLauncher app as the game-engine handoff

## Important engine limitation
This starter does **not yet contain a Minecraft Java runtime**. Android Minecraft Java launching requires a compatible runtime, native libraries, account/session handling, version installation, and game process management. The current **Open Game Engine** button opens an installed PojavLauncher if present; it does not silently start a world or claim that the engine is bundled.

Mod downloads currently land in Alive Launcher's app-specific files directory. They must be imported into the actual game instance's mods folder before use. The next integration milestone is a supported PojavLauncher runtime/instance handoff.

## Build
Open this repository in Android Studio, or use the included GitHub Actions workflow. The workflow builds a debug APK on pushes and manual runs.

## Requirements
- Android 8.0+ (API 26)
- Internet access for Modrinth search/downloads
- Optional: PojavLauncher installed for the engine handoff
