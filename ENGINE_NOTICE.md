# Alive Java Engine attribution

Alive Java Engine packages the Android Minecraft Java runtime from [Amethyst-Android](https://github.com/AngelAuraMC/Amethyst-Android), branch `v3_openjdk`.

Amethyst is based on PojavLauncher and is licensed under the GNU Lesser General Public License v3.0 (LGPL-3.0). The upstream source and its license are available at:
- Source: https://github.com/AngelAuraMC/Amethyst-Android
- License: https://github.com/AngelAuraMC/Amethyst-Android/blob/v3_openjdk/LICENSE

Alive's CI checks out the upstream source and applies the branding changes in `scripts/prepare_amethyst_engine.py` before building. The engine remains a separate companion APK for now; the Alive Compose interface opens it through Android's app-launch mechanism. The engine includes its own version, account, Java runtime, renderer, and mod-loader management.

All upstream notices and licenses are retained in the engine source checkout used for the build.
