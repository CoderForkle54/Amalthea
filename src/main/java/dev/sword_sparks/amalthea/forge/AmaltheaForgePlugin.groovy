package net.sword_sparks.amalthea.forge

import net.sword_sparks.amalthea.AmaltheaBasePlugin
import net.sword_sparks.amalthea.AmaltheaExtension
import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project

/**
 * Forge adapter. BACKEND POLICY:
 *   forgegradle  = ForgeGradle 7  — RECOMMENDED (modern MC, modern Gradle)
 *   legacyforge  = MDG LegacyForge — side path for <=1.20.1
 *
 * The user declares the loader plugin themselves in the plugins {} block;
 * Amalthea detects which one is active and adapts. This keeps plugin
 * version management where Gradle handles it best.
 */
class AmaltheaForgePlugin implements Plugin<Project> {

    @Override
    void apply(Project project) {
        if (!project.pluginManager.hasPlugin('net.sword_sparks.amalthea')) {
            project.pluginManager.apply('net.sword_sparks.amalthea')
        }
        def amalthea = project.extensions.getByType(AmaltheaExtension)
        amalthea.loader.set('forge')

        project.afterEvaluate {
            def fgApplied = project.pluginManager.hasPlugin('net.minecraftforge.gradle')
            def lfApplied = project.pluginManager.hasPlugin('net.neoforged.moddev.legacyforge')

            if (!fgApplied && !lfApplied) {
                throw new GradleException("""[amalthea] No Forge loader plugin applied in ${project.path}.
Add exactly ONE of:
    id 'net.minecraftforge.gradle' version '[7.0,7.1)'      <- Amalthea's RECOMMENDED Forge backend (modern MC)
    id 'net.neoforged.moddev.legacyforge' version '2.0.148'  <- side path, Forge <=1.20.1""")
            }

            if (fgApplied) {
                AmaltheaBasePlugin.logBackend(project, 'forge', "ForgeGradle ${project.pluginManager.findPlugin('net.minecraftforge.gradle')?.version ?: '7.x'}", true)
            } else {
                AmaltheaBasePlugin.logBackend(project, 'forge', 'ModDevGradle LegacyForge', false)
            }

            isolateRunDirectory(project, 'forge', amalthea)
        }
    }

    /**
     * Force run data into run/<loader> so sibling loaders can never collide
     * with each other's saves, options.txt, logs, or mods folder.
     *
     * NOTE: the exact property names for run working directories differ per
     * plugin version. FG6 exposed minecraft.runs.all { workingDirectory ... };
     * verify against your pinned FG7/MDG version on first integration and
     * adjust this one method — everything else in Amalthea is DSL-independent.
     */
    private static void isolateRunDirectory(Project project, String loader, AmaltheaExtension amalthea) {
        def runDir = amalthea.runDirectory.getOrElse("run/${loader}")

        // --- ForgeGradle path ---
        def minecraftExt = project.extensions.findByName('minecraft')
        if (minecraftExt != null && minecraftExt.respondsTo('getRuns')) {
            minecraftExt.runs.all { run ->
                run.workingDirectory = project.file(runDir)
            }
            return
        }

        // --- ModDevGradle legacyforge path ---
        def lfExt = project.extensions.findByName('legacyForge')
        if (lfExt != null) {
            lfExt.runs.configureEach { run ->
                // MDG RunModel working-directory property — verify name per version
                run.workingDirectory = project.file(runDir)
            }
        }
    }
}
