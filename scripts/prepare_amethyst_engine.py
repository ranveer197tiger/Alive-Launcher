#!/usr/bin/env python3
"""Apply Alive branding to the LGPL Amethyst Android engine checkout."""
from pathlib import Path

root = Path("engine-source")
gradle = root / "app_pojavlauncher/build.gradle"
text = gradle.read_text()

replacements = {
    'applicationId "org.angelauramc.amethyst"': 'applicationId "com.alivemc.engine"',
    'resValue "string", "app_name", "Amethyst (Debug)"': 'resValue "string", "app_name", "Alive Java Engine"',
    'resValue "string", "app_short_name", "Amethyst (Debug)"': 'resValue "string", "app_short_name", "Alive Engine"',
    "resValue 'string', 'application_package', 'org.angelauramc.amethyst.debug'": "resValue 'string', 'application_package', 'com.alivemc.engine.debug'",
    "resValue 'string', 'storageProviderAuthorities', 'org.angelauramc.amethyst.scoped.gamefolder.debug'": "resValue 'string', 'storageProviderAuthorities', 'com.alivemc.engine.scoped.gamefolder.debug'",
    "resValue 'string', 'shareProviderAuthority', 'org.angelauramc.amethyst.scoped.controlfolder.debug'": "resValue 'string', 'shareProviderAuthority', 'com.alivemc.engine.scoped.controlfolder.debug'",
    'resValue "string", "app_name", "Amethyst"': 'resValue "string", "app_name", "Alive Java Engine"',
    'resValue "string", "app_short_name", "Amethyst"': 'resValue "string", "app_short_name", "Alive Engine"',
    "resValue 'string', 'application_package', 'org.angelauramc.amethyst'": "resValue 'string', 'application_package', 'com.alivemc.engine'",
    "resValue 'string', 'storageProviderAuthorities', 'org.angelauramc.amethyst.scoped.gamefolder'": "resValue 'string', 'storageProviderAuthorities', 'com.alivemc.engine.scoped.gamefolder'",
    "resValue 'string', 'shareProviderAuthority', 'org.angelauramc.amethyst.scoped.controlfolder'": "resValue 'string', 'shareProviderAuthority', 'com.alivemc.engine.scoped.controlfolder'",
}
for old, new in replacements.items():
    if old not in text:
        raise SystemExit(f"Expected upstream build setting not found: {old}")
    text = text.replace(old, new, 1)
gradle.write_text(text)

print("Alive branding applied to Amethyst engine build.")
