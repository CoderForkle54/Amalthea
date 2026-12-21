package dev.sword_sparks.amalthea.fabric;

import dev.sword_sparks.amalthea.AmaltheaBasePlugin;
import dev.sword_sparks.amalthea.AmaltheaExtension;
import org.gradle.api.GradleException;
import org.gradle.api.NamedDomainObjectContainer;
import org.gradle.api.Plugin;
import org.gradle.api.Project;

/**
 * Fabric adapter on Fabric Loom (loom is the only sanctioned backend).
 */
public class AmaltheaFabricPlugin implements Plugin<Project> {

    private static final String[] LOOM_PLUGIN_IDS = {
            "fabric-loom",
            "net.fabricmc.fabric-loom",
            "net.fabricmc.fabric-loom-remap"
    };

    @Override
    public void apply(Project project) {
        if (!project.getPluginManager().hasPlugin("dev.sword_sparks.amalthea")) {
            project.getPluginManager().apply("dev.sword_sparks.amalthea");
        }
        AmaltheaExtension amalthea = project.getExtensions().getByType(AmaltheaExtension.class);
        amalthea.getLoader().set("fabric");

        project.afterEvaluate(p -> {
            boolean loomApplied = false;
            for (String id : LOOM_PLUGIN_IDS) {
                if (project.getPluginManager().hasPlugin(id)) {
                    loomApplied = true;
                    break;
                }
            }

            if (!loomApplied) {
                throw new GradleException("""
                        [amalthea] Fabric Loom not applied in %s.
                        Add the Loom plugin matching your Minecraft version:
                            id 'net.fabricmc.fabric-loom-remap' version '<pin current from Loom releases>'   // obfuscated MC
                            id 'net.fabricmc.fabric-loom' version '<pin current from Loom releases>'         // non-obfuscated MC"""
                        .formatted(project.getPath()));
            }

            AmaltheaBasePlugin.logBackend(project, "fabric", "Fabric Loom", true);

            String runDir = amalthea.getRunDirectory().getOrElse("run/fabric");
            configureLoomRunDirectories(project, runDir);
        });
    }

    /**
     * Reflective equivalent of Groovy's 'loom.runs.configureEach { run.runDir = ... }'.
     * No compile-time dependency on Loom's API, so Amalthea builds without pinning
     * a Loom version and survives Loom renaming RunModel / RunConfigSettings.
     */
    private static void configureLoomRunDirectories(Project project, String runDir) {
        Object loom = project.getExtensions().findByName("loom");
        if (loom == null) {
            return;
        }
        try {
            Object runConfigs = loom.getClass().getMethod("getRunConfigs").invoke(loom);
            if (runConfigs instanceof NamedDomainObjectContainer<?> container) {
                container.configureEach(run -> {
                    try {
                        run.getClass().getMethod("setRunDir", String.class).invoke(run, runDir);
                    } catch (ReflectiveOperationException ignored) {
                        // older Loom: run dir property not settable this way — leave defaults
                    }
                });
            }
        } catch (ReflectiveOperationException e) {
            project.getLogger().debug("[amalthea] skipped Loom run-dir configuration: {}", e.getMessage());
        }
    }
}
