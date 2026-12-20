package dev.sword_sparks.amalthea.fabric;

import dev.sword_sparks.amalthea.AmaltheaBasePlugin;
import dev.sword_sparks.amalthea.AmaltheaExtension;
import net.fabricmc.loom.api.LoomGradleExtensionAPI;
import net.fabricmc.loom.api.RunModel;
import org.gradle.api.GradleException;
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
     * Groovy duck-typed 'loom.runs.configureEach { run.runDir = ... }'.
     * Loom PUBLISHES its API (net.fabricmc.loom.api), so Java gets real types:
     * LoomGradleExtensionAPI / RunModel. Unlike the MDG case in the NeoForge
     * adapter, no reflection or side-channel needed — just a compileOnly dep.
     * RunModel.setRunDir exists in Loom 1.x; verify against your pinned Loom.
     */
    private static void configureLoomRunDirectories(Project project, String runDir) {
        Object loom = project.getExtensions().findByName("loom");
        if (loom instanceof LoomGradleExtensionAPI api) {
            api.getRunConfigs().configureEach((RunModel run) -> run.setRunDir(runDir));
        }
    }
}
