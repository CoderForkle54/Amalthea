package net.sword_sparks.amalthea

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.language.jvm.tasks.ProcessResources

/**
 * Shared Amalthea layer: extension, common repositories, metadata token
 * expansion, Java toolchain wiring, and root workspace alias tasks
 * (runClientForge, etc.). Deliberately knows nothing about any specific
 * loader plugin's DSL.
 */
class AmaltheaBasePlugin implements Plugin<Project> {

    static final List<String> LOADERS = ['fabric', 'forge', 'neoforge']

    @Override
    void apply(Project project) {
        def amalthea = project.extensions.create('amalthea', AmaltheaExtension)

        // Toolchain from the shared property. NO hard-coded Java version
        // anywhere in Amalthea — consumers choose per Minecraft version:
        // 1.17–1.20.4 -> 17 | 1.20.5–1.21.x -> 21 | 26.x -> 25
        amalthea.javaToolchainVersion.set(
                ((project.findProperty('java_toolchain') ?: '21') as String).toInteger())

        addSharedRepository(project, 'AmaltheaShared_Modrinth',
                'https://api.modrinth.com/maven', ['maven.modrinth'])
        addSharedRepository(project, 'AmaltheaShared_CurseMaven',
                'https://cursemaven.com', ['curse.maven'])
        addSharedRepository(project, 'AmaltheaShared_GeckoLib',
                'https://dl.cloudsmith.io/public/geckolib3/geckolib/maven/',
                ['software.bernie.*', 'com.eliotlash.mclib'])

        configureJavaToolchain(project, amalthea)
        configureMetadataExpansion(project)

        project.afterEvaluate {
            registerWorkspaceAliases(project)
        }
    }

    /** Properties shared by all loaders — one source of truth for metadata. */
    static Map<String, ?> templateProperties(Project project) {
        [
                minecraft_version      : project.findProperty('minecraft_version'),
                minecraft_version_range: project.findProperty('minecraft_version_range'),
                mod_id                 : project.findProperty('mod_id'),
                mod_name               : project.findProperty('mod_name'),
                mod_license            : project.findProperty('mod_license'),
                mod_version            : project.findProperty('mod_version'),
                mod_authors            : project.findProperty('mod_authors'),
                mod_description        : project.findProperty('mod_description'),
        ].findAll { it.value != null }
    }

    static void logBackend(Project project, String loader, String backend, boolean recommended) {
        if (recommended) {
            project.logger.lifecycle("[amalthea] ${loader} backend: ${backend} (recommended)")
        } else {
            project.logger.warn("[amalthea] ${loader} backend: ${backend} — supported side path, NOT Amalthea's tested default.")
        }
    }

    /**
     * Applies the mod's compile toolchain from the shared 'java_toolchain'
     * property in every project Amalthea's base is applied to. This is how
     * one workspace spans multiple Minecraft eras: change java_toolchain,
     * and every loader subproject compiles with the matching JDK.
     */
    private static void configureJavaToolchain(Project project, AmaltheaExtension amalthea) {
        project.plugins.withId('java') {
            project.extensions.configure(JavaPluginExtension) { jpe ->
                jpe.toolchain { tc ->
                    tc.languageVersion = JavaLanguageVersion.of(amalthea.javaToolchainVersion.get())
                }
            }
        }
    }

    private static void addSharedRepository(Project project, String name, String url, List<String> groups) {
        project.repositories.maven { repo ->
            repo.name = name
            repo.url = url
            repo.content { filter ->
                groups.each { g ->
                    if (g.endsWith('.*')) filter.includeGroupByRegex(g.replace('.', '\\.').replace('*', '.*'))
                    else filter.includeGroup(g)
                }
            }
        }
    }

    /**
     * Token expansion for every metadata container, driven by ONE gradle.properties.
     * Prevents metadata drift between fabric.mod.json / mods.toml / neoforge.mods.toml.
     */
    private static void configureMetadataExpansion(Project project) {
        def props = templateProperties(project)

        project.tasks.withType(ProcessResources).configureEach {
            it.inputs.properties(props)
            it.filesMatching(['META-INF/mods.toml',
                              'META-INF/neoforge.mods.toml',
                              'fabric.mod.json',
                              'pack.mcmeta']) {
                it.expand(props)
            }
        }
    }

    /**
     * When applied to a root project owning loader subprojects, generates:
     *   runClientFabric / runClientForge / runClientNeoforge
     *   buildFabric / buildForge / buildNeoforge / buildAll
     */
    private void registerWorkspaceAliases(Project root) {
        def found = LOADERS.findAll { l -> root.subprojects.any { it.name == l } }
        if (found.isEmpty()) return

        root.logger.lifecycle("[amalthea] Workspace loaders detected: ${found.join(', ')}")

        found.each { loader ->
            def sub = root.subprojects.first { it.name == loader }
            def cap = loader.capitalize()
            def runDir = "run/${loader}"

            root.tasks.register("runClient${cap}") {
                group = 'amalthea'
                description = "Boot the ${loader} client (working directory: ${runDir})"
                dependsOn "${sub.path}:runClient"
                doFirst {
                    sub.file(runDir).mkdirs()
                    root.logger.lifecycle("[amalthea] ${loader} run data isolated in ${runDir}/")
                }
            }
            root.tasks.register("build${cap}") {
                group = 'amalthea'
                description = "Build the ${loader} jar"
                dependsOn "${sub.path}:build"
            }
        }

        root.tasks.register('buildAll') {
            group = 'amalthea'
            description = 'Build jars for every configured loader'
            dependsOn found.collect { loader ->
                "${root.subprojects.first { it.name == loader }.path}:build".toString()
            }
        }
    }
}
