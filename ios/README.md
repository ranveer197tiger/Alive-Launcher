# Alive Launcher for iPad

A SwiftUI launcher-interface prototype targeting iPadOS 16.0 and later.

## Current scope

- Landscape-first purple space-themed interface
- Home, versions, mods, resource-pack and profile navigation
- Version selector UI
- iPadOS 16 deployment target

## Important limitation

This is currently a launcher UI prototype. It does **not** contain a Minecraft Java runtime, Microsoft authentication, game downloading, or the ability to launch Minecraft Java Edition. iPadOS does not provide the same Java runtime environment as Android.

## Build

Open `AliveiPad.xcodeproj` in Xcode on macOS, select an iPad simulator or a provisioned iPad, then build. Installing on a physical iPad requires signing with an Apple development team and a compatible provisioning profile. A generated unsigned build cannot be installed by simply opening it in Files.
