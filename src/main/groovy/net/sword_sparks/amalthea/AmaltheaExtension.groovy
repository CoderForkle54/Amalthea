package net.sword_sparks.amalthea

import org.gradle.api.provider.Property

/**
 * Amalthea's configuration surface, shared by every loader adapter.
 */
abstract class AmaltheaExtension {

    /** Which loader this subproject builds for. Set automatically by the adapter. */
    abstract Property<String> getLoader()

    /** 'forgegradle' (recommended) | 'legacyforge' (side path, <=1.20.1) */
    abstract Property<String> getForgeBackend()

    /** 'moddev' (recommended) | 'neogradle' (side path) */
    abstract Property<String> getNeoForgeBackend()

    /** Override the run working directory. Default: run/<loader>. */
    abstract Property<String> getRunDirectory()

    /** Java toolchain for compiling this workspace's mod code.
     *  Read from the shared 'java_toolchain' property (base plugin wires it);
     *  17 for 1.20.1-era, 21 for 1.21.x, 25 for 26.x-era. */
    abstract Property<Integer> getJavaToolchainVersion()

    AmaltheaExtension() {
        loader.convention('')
        forgeBackend.convention('forgegradle')
        neoForgeBackend.convention('moddev')
    }
}
