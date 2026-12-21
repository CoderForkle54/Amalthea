package dev.sword_sparks.amalthea;

import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.Property;

import java.net.URI;
import java.util.List;

/**
 * Amalthea's configuration surface, shared by every loader adapter.
 */
public abstract class AmaltheaExtension {

    /** Which loader this subproject builds for. Set automatically by the adapter. */
    public abstract Property<String> getLoader();

    /** 'forgegradle' (recommended) | 'legacyforge' (side path, <=1.20.1) */
    public abstract Property<String> getForgeBackend();

    /** 'moddev' (recommended) | 'neogradle' (side path) */
    public abstract Property<String> getNeoForgeBackend();

    /** Override the run working directory. Default: run/<loader>. */
    public abstract Property<String> getRunDirectory();

    /** Java toolchain for compiling this workspace's mod code.
     *  Read from the shared 'java_toolchain' property (base plugin wires it);
     *  17 for 1.20.1-era, 21 for 1.21.x, 25 for 26.x-era. */
    public abstract Property<Integer> getJavaToolchainVersion();

    /** Path/URI of the ModMetadata XML (publisher metadata: IDs, loaders, deps). */
    public abstract Property<URI> getMetadata();

    /** Minecraft versions for uploads. Empty -> falls back to minecraft_version. */
    public abstract ListProperty<String> getMinecraftVersions();

    public AmaltheaExtension() {
        getForgeBackend().convention("forgegradle");
        getNeoForgeBackend().convention("moddev");
        getMinecraftVersions().convention(List.of());
        // getLoader(): no convention — set by the adapter; get() throws if unset
    }
}
