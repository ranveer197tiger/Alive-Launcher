# Alive Launcher for iPad

A SwiftUI iPad app prototype with a minimum deployment target of **iPadOS 16.0**. It is designed to run on iPadOS **16.7.16** as far as the UI/API compatibility is concerned.

## Current scope

- Landscape-first purple space-themed interface
- iPad-only target (device family 2)
- Home, versions, mods, resource-pack and profile navigation
- Version selector UI
- Deployment target: iPadOS 16.0

The interface uses SwiftUI APIs available on iPadOS 16.

## Important limitation

This is currently a launcher UI prototype. It does **not** contain a Minecraft Java runtime, Microsoft authentication, game downloading, or the ability to launch Minecraft Java Edition. iPadOS does not provide the same Java runtime environment as Android.

## Build and install

The GitHub Actions workflow builds an unsigned iPad app bundle. An unsigned build is useful for checking compilation, but it cannot be installed by simply opening it in Files. Installing on a physical iPad requires signing with an Apple development team and a compatible provisioning profile, or a supported sideloading workflow.
