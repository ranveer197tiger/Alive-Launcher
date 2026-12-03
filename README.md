# Alive Launcher

Alive is a landscape Android launcher UI for Minecraft: Java Edition, with a separate Java game-engine APK built from the LGPL Amethyst-Android project.

## Components

- **Alive Launcher APK:** cosmic purple Compose UI, version list, local profile screen, Modrinth browser and manual JAR importer.
- **Alive Java Engine APK:** actual Android Java runtime, native rendering/input stack, version installation, Microsoft authentication, Fabric/Forge support and in-engine mod management. It is built from the upstream Amethyst-Android source at `v3_openjdk`, with Alive package branding applied by `scripts/prepare_amethyst_engine.py`.
- The Alive Play button opens the companion engine. Android currently runs these as two installed apps; the engine is not yet merged into the same APK/activity.

## Build artifacts

GitHub Actions:
- `Build Android APK` creates the Alive UI APK.
- `Build Alive Java Engine` checks out Amethyst-Android, downloads its multi-architecture JRE bundle, applies Alive branding and builds the engine APK.

Install both APKs. Launch Alive Launcher and press Play to open Alive Java Engine. Sign in with a Microsoft account in the engine, install a Minecraft version and Fabric/Forge as needed, then launch from the engine.

## Performance

The game engine exposes renderer and JVM settings. Start with a compatible fast renderer, a modest render distance (4–6 chunks), no shaders, and a conservative resolution scale. Increase settings gradually and keep enough memory free for Android. Actual FPS depends on the device, Minecraft version, renderer and mods.

## Licensing

The engine is based on Amethyst-Android and PojavLauncher. See [ENGINE_NOTICE.md](ENGINE_NOTICE.md) and retain upstream LGPL-3.0 notices.
