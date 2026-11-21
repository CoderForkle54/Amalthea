package net.sword_sparks.amalthea.neoforge

import net.sword_sparks.amalthea.AmaltheaBasePlugin
import net.sword_sparks.amalthea.AmaltheaExtension
import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project

/**
 * NeoForge adapter. BACKEND POLICY:
 *   moddev    = ModDevGradle 2 — RECOMMENDED
 *   neogradle = NeoGradle userdev — side path for users needing subsystem depth
 */
class AmaltheaNeoForgePlugin implements Plugin<Project> {

    @Override
    void apply(Project project) {
        if (!project.pluginManager.hasPlugin('net.sword_sparks.amalthea')) {
            project.pluginManager.apply('net.sword_sparks.amalthea')
        }
        def amalthea = project.extensions.getByType(AmaltheaExtension)
        amalthea.loader.set('neoforge')

        project.afterEvaluate {
            def mdgApplied = project.pluginManager.hasPlugin('net.neoforged.moddev')
            def ngApplied = project.pluginManager.hasPlugin('net.neoforged.gradle.userdev')

            if (!mdgApplied && !ngApplied) {
                throw new GradleException("""[amalthea] No NeoForge loader plugin applied in ${project.path}.
Add exactly ONE of:
    id 'net.neoforged.moddev' version '2.0.148'      <- Amalthea's RECOMMENDED NeoForge backend
    id 'net.neoforged.gradle.userdev' version '<version>'  <- side path, subsystem control""")
            }

            if (mdgApplied) {
                AmaltheaBasePlugin.logBackend(project, 'neoforge', 'ModDevGradle', true)
            } else {
                AmaltheaBasePlugin.logBackend(project, 'neoforge', 'NeoGradle userdev', false)
            }

            def runDir = amalthea.runDirectory.getOrElse('run/neoforge')

            if (mdgApplied) {
                project.extensions.findByName('neoForge')?.with { nf ->
                    nf.runs.configureEach { run ->
                        run.workingDirectory = project.file(runDir) // verify property name per MDG version
                    }
                }
            }
            // NeoGradle users choosing the side path own their subsystem config —
            // Amalthea contributes only the agnostic layer for them.
        }
    }
}
