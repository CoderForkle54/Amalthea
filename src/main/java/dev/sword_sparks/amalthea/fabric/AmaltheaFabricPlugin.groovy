package dev.sword_sparks.amalthea.fabric

import dev.sword_sparks.amalthea.AmaltheaBasePlugin
import dev.sword_sparks.amalthea.AmaltheaExtension
import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project

/**
 * Fabric adapter on Fabric Loom (loom is the only sanctioned backend).
 */
class AmaltheaFabricPlugin implements Plugin<Project> {

    @Override
    void apply(Project project) {
        if (!project.pluginManager.hasPlugin('net.sword_sparks.amalthea')) {
            project.pluginManager.apply('net.sword_sparks.amalthea')
        }
        def amalthea = project.extensions.getByType(AmaltheaExtension)
        amalthea.loader.set('fabric')

        project.afterEvaluate {
            def loomApplied = project.pluginManager.hasPlugin('fabric-loom') ||
                    project.pluginManager.hasPlugin('net.fabricmc.fabric-loom') ||
                    project.pluginManager.hasPlugin('net.fabricmc.fabric-loom-remap')

            if (!loomApplied) {
                throw new GradleException("""[amalthea] Fabric Loom not applied in ${project.path}.
Add the Loom plugin matching your Minecraft version:
    id 'net.fabricmc.fabric-loom-remap' version '<pin current from Loom releases>'   // obfuscated MC
    id 'net.fabricmc.fabric-loom' version '<pin current from Loom releases>'         // non-obfuscated MC""")
            }

            AmaltheaBasePlugin.logBackend(project, 'fabric', 'Fabric Loom', true)

            def runDir = amalthea.runDirectory.getOrElse('run/fabric')
            project.extensions.findByName('loom')?.with { loom ->
                loom.runs.configureEach { run ->
                    run.runDir = runDir // Loom Run: runDir property — verify per pinned Loom version
                }
            }
        }
    }
}
