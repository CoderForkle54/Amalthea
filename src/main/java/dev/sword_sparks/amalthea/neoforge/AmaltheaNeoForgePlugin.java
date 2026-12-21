package dev.sword_sparks.amalthea.neoforge;

import dev.sword_sparks.amalthea.AmaltheaBasePlugin;
import dev.sword_sparks.amalthea.AmaltheaExtension;
import org.gradle.api.GradleException;
import org.gradle.api.NamedDomainObjectContainer;
import org.gradle.api.Plugin;
import org.gradle.api.Project;

import java.io.File;

/**
 * NeoForge adapter. BACKEND POLICY:
 *   moddev    = ModDevGradle 2 — RECOMMENDED
 *   neogradle = NeoGradle userdev — side path for users needing subsystem depth
 */
public class AmaltheaNeoForgePlugin implements Plugin<Project> {

    @Override
    public void apply(Project project) {
        if (!project.getPluginManager().hasPlugin("dev.sword_sparks.amalthea")) {
            project.getPluginManager().apply("dev.sword_sparks.amalthea");
        }
        AmaltheaExtension amalthea = project.getExtensions().getByType(AmaltheaExtension.class);
        amalthea.getLoader().set("neoforge");

        project.afterEvaluate(p -> {
            boolean mdgApplied = project.getPluginManager().hasPlugin("net.neoforged.moddev");
            boolean ngApplied = project.getPluginManager().hasPlugin("net.neoforged.gradle.userdev");

            if (!mdgApplied && !ngApplied) {
                throw new GradleException("""
                        [amalthea] No NeoForge loader plugin applied in %s.
                        Add exactly ONE of:
                            id 'net.neoforged.moddev' version '2.0.148'      <- Amalthea's RECOMMENDED NeoForge backend
                            id 'net.neoforged.gradle.userdev' version '<version>'  <- side path, subsystem control"""
                        .formatted(project.getPath()));
            }

            if (mdgApplied) {
                AmaltheaBasePlugin.logBackend(project, "neoforge", "ModDevGradle", true);
            } else {
                AmaltheaBasePlugin.logBackend(project, "neoforge", "NeoGradle userdev", false);
            }

            String runDir = amalthea.getRunDirectory().getOrElse("run/neoforge");

            if (mdgApplied) {
                configureMdgRunDirectory(project, runDir);
            }
            // NeoGradle users choosing the side path own their subsystem config —
            // Amalthea contributes only the agnostic layer for them.
        });
    }

    /**
     * Reflective equivalent of 'neoForge.runs.configureEach { run.workingDirectory = ... }'.
     * No compile-time dependency on MDG's DSL types, so Amalthea builds without
     * pinning a ModDevGradle version and survives its class renames.
     */
    private static void configureMdgRunDirectory(Project project, String runDir) {
        Object nf = project.getExtensions().findByName("neoForge");
        if (nf == null) {
            return;
        }
        try {
            Object runs = nf.getClass().getMethod("getRuns").invoke(nf);
            if (runs instanceof NamedDomainObjectContainer<?> container) {
                container.configureEach(run -> {
                    try {
                        Object wd = run.getClass().getMethod("getWorkingDirectory").invoke(run);
                        if (wd != null) {
                            // Property<File>.set(File)
                            wd.getClass().getMethod("set", File.class).invoke(wd, project.file(runDir));
                        }
                    } catch (ReflectiveOperationException ignored) {
                        // older/newer MDG run model shape — leave defaults
                    }
                });
            }
        } catch (ReflectiveOperationException e) {
            project.getLogger().debug("[amalthea] skipped MDG run-dir configuration: {}", e.getMessage());
        }
    }
}
