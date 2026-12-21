package dev.sword_sparks.amalthea;

import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.artifacts.repositories.MavenArtifactRepository;
import org.gradle.api.plugins.ExtensionAware;
import org.gradle.api.plugins.JavaPluginExtension;
import org.gradle.api.provider.Provider;
import org.gradle.jvm.toolchain.JavaLanguageVersion;
import org.gradle.language.jvm.tasks.ProcessResources;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Shared Amalthea layer: extension, common repositories, metadata token
 * expansion, Java toolchain wiring, and root workspace alias tasks
 * (runClientForge, etc.). Deliberately knows nothing about any specific
 * loader plugin's DSL.
 */
public abstract class AmaltheaBasePlugin implements Plugin<Project> {

    public static final List<String> LOADERS = List.of("fabric", "forge", "neoforge");

    @Override
    public void apply(Project project) {
        AmaltheaExtension amalthea = project.getExtensions().create("amalthea", AmaltheaExtension.class);

        // Toolchain from the shared property. NO hard-coded Java version
        // anywhere in Amalthea — consumers choose per Minecraft version:
        // 1.17–1.20.4 -> 17 | 1.20.5–1.21.x -> 21 | 26.x -> 25
        Object raw = project.findProperty("java_toolchain");
        String rawString = raw != null ? raw.toString() : "21";
        amalthea.getJavaToolchainVersion().set(Integer.parseInt(rawString));
        //Mod Websites
        addSharedRepository(project, "AmaltheaShared_Modrinth",
                "https://api.modrinth.com/maven", List.of("maven.modrinth"));
        addSharedRepository(project, "AmaltheaShared_CurseMaven",
                "https://cursemaven.com", List.of("curse.maven"));
       addSharedRepository(project, "AmaltheaShared_FabricMC",
        "https://maven.fabricmc.net/", List.of("net.fabricmc"));
        //addSharedRepository(project, "AmaltheaShared_QuiltMC",
        //"https://maven.quiltmc.org/repository/release/", List.of("org.quiltmc"));

        configureJavaToolchain(project);
        configureMetadataExpansion(project);

        project.afterEvaluate(p -> registerWorkspaceAliases(p));
    }

    /** Properties shared by all loaders — one source of truth for metadata. */
    public static Map<String, Provider<?>> templateProperties(Project project) {
        Map<String, Provider<?>> result = new LinkedHashMap<>();
        for (String key : List.of("minecraft_version", "minecraft_version_range",
                "forge_version_range", "loader_version_range",
                "mod_id", "mod_name", "mod_license", "mod_version",
                "mod_authors", "mod_description")) {
            Object value = project.findProperty(key);
            if (value != null) {
                result.put(key, project.provider(() -> project.findProperty(key)));
            }
        }
        return result;
    }

    public static void logBackend(Project project, String loader, String backend, boolean recommended) {
        if (recommended) {
            project.getLogger().lifecycle("[amalthea] " + loader + " backend: " + backend + " (recommended)");
        } else {
            project.getLogger().warn("[amalthea] " + loader + " backend: " + backend
                    + " — supported side path, NOT Amalthea's tested default.");
        }
    }

    /**
     * Applies the mod's compile toolchain from the shared 'java_toolchain'
     * property in every project Amalthea's base is applied to. This is how
     * one workspace spans multiple Minecraft eras: change java_toolchain,
     * and every loader subproject compiles with the matching JDK.
     */
    private static void configureJavaToolchain(Project project) {
        project.getPlugins().withId("java", p ->
                project.getExtensions().configure(JavaPluginExtension.class, jpe ->
                        jpe.getToolchain().getLanguageVersion()
                                .convention(JavaLanguageVersion.of(
                                        project.getExtensions().getByType(AmaltheaExtension.class)
                                                .getJavaToolchainVersion().get()))));
    }

    private static void addSharedRepository(Project project, String name, String url, List<String> groups) {
        project.getRepositories().maven(repo -> {
            MavenArtifactRepository r = (MavenArtifactRepository) repo;
            r.setName(name);
            r.setUrl(url);
            ((ExtensionAware) repo).getExtensions().configure(
                    org.gradle.api.artifacts.repositories.RepositoryContentDescriptor.class,
                    filter -> {
                        for (String g : groups) {
                            if (g.endsWith(".*")) {
                                String regex = g.replace(".", "\\.").replace("*", ".*");
                                filter.includeGroupByRegex(regex);
                            } else {
                                filter.includeGroup(g);
                            }
                        }
                    });
        });
    }

    /**
     * Token expansion for every metadata container, driven by ONE gradle.properties.
     * Prevents metadata drift between fabric.mod.json / mods.toml / neoforge.mods.toml.
     */
    private static void configureMetadataExpansion(Project project) {
        Map<String, Provider<?>> props = templateProperties(project);

        project.getTasks().withType(ProcessResources.class).configureEach(task -> {
            task.getInputs().properties(props);
            task.filesMatching(List.of(
                    "META-INF/mods.toml",
                    "META-INF/neoforge.mods.toml",
                    "fabric.mod.json",
                    "pack.mcmeta"), fte -> fte.expand(props));
        });
    }

    /**
     * When applied to a root project owning loader subprojects, generates:
     *   runClientFabric / runClientForge / runClientNeoforge
     *   buildFabric / buildForge / buildNeoforge / buildAll
     */
    private void registerWorkspaceAliases(Project root) {
        List<Project> found = new ArrayList<>();
        for (String loader : LOADERS) {
            for (Project sub : root.getSubprojects()) {
                if (sub.getName().equals(loader)) {
                    found.add(sub);
                    break;
                }
            }
        }
        if (found.isEmpty()) {
            return;
        }

        List<String> loaderNames = found.stream().map(Project::getName).toList();
        root.getLogger().lifecycle("[amalthea] Workspace loaders detected: " + String.join(", ", loaderNames));

        for (Project sub : found) {
            String loader = sub.getName();
            String cap = Character.toUpperCase(loader.charAt(0)) + loader.substring(1);
            String runDir = "run/" + loader;

            root.getTasks().register("runClient" + cap, task -> {
                task.setGroup("amalthea");
                task.setDescription("Boot the " + loader + " client (working directory: " + runDir + ")");
                task.dependsOn(sub.getPath() + ":runClient");
                task.doFirst(t -> {
                    sub.file(runDir).mkdirs();
                    root.getLogger().lifecycle("[amalthea] " + loader + " run data isolated in " + runDir + "/");
                });
            });
            root.getTasks().register("build" + cap, task -> {
                task.setGroup("amalthea");
                task.setDescription("Build the " + loader + " jar");
                task.dependsOn(sub.getPath() + ":build");
            });
        }

        root.getTasks().register("buildAll", task -> {
            task.setGroup("amalthea");
            task.setDescription("Build jars for every configured loader");
            for (Project sub : found) {
                task.dependsOn(sub.getPath() + ":build");
            }
        });
    }
}
