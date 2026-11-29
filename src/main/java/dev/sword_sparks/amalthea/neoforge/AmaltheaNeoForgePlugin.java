package net.sword_sparks.amalthea.neoforge;

import net.sword_sparks.amalthea.AmaltheaBasePlugin;
import net.sword_sparks.amalthea.AmaltheaExtension;
import org.gradle.api.GradleException;
import org.gradle.api.Plugin;
import org.gradle.api.Project;

/**
 * NeoForge adapter. BACKEND POLICY:
 *   moddev    = ModDevGradle 2 — RECOMMENDED
 *   neogradle = NeoGradle userdev — side path for users needing subsystem depth
 */
public class AmaltheaNeoForgePlugin implements Plugin<Project> {

    @Override
    public void apply(Project project) {
        if (!project.getPluginManager().hasPlugin("net.sword_sparks.amalthea")) {
            project.getPluginManager().apply("net.sword_sparks.amalthea");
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
                configureMdglRunDirectory(project, runDir);
            }
            // NeoGradle users choosing the side path own their subsystem config —
            // Amalthea contributes only the agnostic layer for them.
        });
    }

    /**
     * Groovy version duck-typed 'neoForge.runs.configureEach { run.workingDirectory = ... }'.
     * Java needs the real types, so this is isolated in one method — the ONLY
     * place in Amalthea that imports an MDG class. If the accessor name differs
     * in your MDG version, this is the single spot to fix.
     */
    private static void configureMdglRunDirectory(Project project, String runDir) {
        Object nf = project.getExtensions().findByName("neoForge");
        if (nf instanceof net.neoforged.moddevgradle.dsl.NeoForgeExtension mdg) {
            mdg.getRuns().configureEach(run -> run.getWorkingDirectory().set(project.file(runDir)));
        }
    }
}
