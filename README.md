# Amalthea

One workspace, three loader environments. Amalthea isolates run data per
loader, expands one `gradle.properties` into every metadata file, and
generates clean entry-point tasks (`runClientForge`, `buildAll`, ...).
Works for ANY Minecraft version: pick the right backend per version
(ForgeGradle 7 for modern Forge, MDG LegacyForge for ≤1.20.1) and set
`java_toolchain` to match (17 / 21 / 25 — see the toolchain table).

Backends: ForgeGradle 7 (Forge, recommended), ModDevGradle (NeoForge,
recommended), Fabric Loom. Side paths: MDG LegacyForge (≤1.20.1), NeoGradle.

Published to GitHub Packages: `net.sword_sparks:amalthea`
Plugin ids: net.sword_sparks.amalthea / .forge / .neoforge / .fabric
