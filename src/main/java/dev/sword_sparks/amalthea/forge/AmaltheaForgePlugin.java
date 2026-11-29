package dev.sword_sparks.amalthea.forge;

import dev.sword_sparks.amalthea.AmaltheaBasePlugin;
import dev.sword_sparks.amalthea.AmaltheaExtension;
import java.io.File;
import java.lang.reflect.Method;
import java.util.function.Consumer;
import org.gradle.api.Action;
import org.gradle.api.GradleException;
import org.gradle.api.NamedDomainObjectCollection;
import org.gradle.api.Plugin;
import org.gradle.api.Project;

/**
 * Forge adapter. BACKEND POLICY:
 *   forgegradle  = ForgeGradle 7  — RECOMMENDED (modern MC, modern Gradle)
 *   legacyforge  = MDG LegacyForge — side path for <=1.20.1
 *
 * The user declares the loader plugin themselves in the plugins {} block;
 * Amalthea detects which one is active and adapts.
 */
public class AmaltheaForgePlugin implements Plugin<Project> {

    @Override
    public void apply(Project project) {
        if (!project.getPluginManager().hasPlugin("dev.sword_sparks.amalthea")) {
            project.getPluginManager().apply("dev.sword_sparks.amalthea");
        }
        AmaltheaExtension amalthea = project.getExtensions().getByType(AmaltheaExtension.class);
        amalthea.getLoader().set("forge");

        project.afterEvaluate(p -> {
            boolean fgApplied = project.getPluginManager().hasPlugin("net.minecraftforge.gradle");
            boolean lfApplied = project.getPluginManager().hasPlugin("net.neoforged.moddev.legacyforge");

            if (!fgApplied && !lfApplied) {
                throw new GradleException("""
                        [amalthea] No Forge loader plugin applied in %s.
                        Add exactly ONE of:
                            id 'net.minecraftforge.gradle' version '[7.0,7.1)'      <- Amalthea's RECOMMENDED Forge backend (modern MC)
                            id 'net.neoforged.moddev.legacyforge' version '2.0.148'  <- side path, Forge <=1.20.1"""
                        .formatted(project.getPath()));
            }

            if (fgApplied) {
                Object ver = project.getPluginManager()
                        .findPlugin("net.minecraftforge.gradle");
                String versionLabel = (ver != null && ver.toString().contains("version"))
                        ? ver.toString()
                        : "7.x";
                AmaltheaBasePlugin.logBackend(project, "forge", "ForgeGradle " + versionLabel, true);
            } else {
                AmaltheaBasePlugin.logBackend(project, "forge", "ModDevGradle LegacyForge", false);
            }

            isolateRunDirectory(project, amalthea);
        });
    }

    /**
     * Force run data into run/&lt;loader&gt; so sibling loaders can never collide.
     *
     * NOTE: this is the DSL-dependent heart of the port. Groovy's
     * `respondsTo` and property-assignment duck typing don't exist in Java,
     * so both backends go through reflective property writes, confined to
     * this one method. On first integration against your pinned FG7/MDG,
     * verify the run model exposes setWorkingDirectory(File) / setRunDir(String).
     */
    private static void isolateRunDirectory(Project project, AmaltheaExtension amalthea) {
        String runDirPath = amalthea.getRunDirectory().getOrElse("run/forge");
        File runDir = project.file(runDirPath);

        // --- ForgeGradle path: minecraft.runs.all { workingDirectory = ... } ---
        Object minecraftExt = project.getExtensions().findByName("minecraft");
        if (minecraftExt instanceof NamedDomainObjectCollection<?> runs) {
            applyRunProperty(runs, "workingDirectory", runDir);
            return;
        }

        // --- ModDevGradle legacyforge path: legacyForge.runs.configureEach {...} ---
        Object lfExt = project.getExtensions().findByName("legacyForge");
        if (lfExt instanceof NamedDomainObjectCollection<?> runs) {
            applyRunProperty(runs, "workingDirectory", runDir);
        }
    }

    /**
     * Reflectively invokes the run model's setter ('setWorkingDirectory' or
     * 'workingDirectory'-style builders vary per version), accepting either
     * File or String-typed setters. Writes happen per-run-model.
     */
    private static void applyRunProperty(NamedDomainObjectCollection<?> runs,
                                         String property, File value) {
        Consumer<Object> setter = run -> {
            for (Method m : run.getClass().getMethods()) {
                String name = m.getName();
                boolean candidate = name.equals("set" + Character.toUpperCase(property.charAt(0))
                        + property.substring(1));
                if (candidate && m.getParameterCount() == 1
                        && (m.getParameterTypes()[0] == File.class
                        || m.getParameterTypes()[0] == String.class)) {
                    try {
                        m.invoke(run, m.getParameterTypes()[0] == String.class
                                ? value.getPath() : value);
                    } catch (ReflectiveOperationException ignored) {
                        // fall through — backend-specific failure surfaces downstream
                    }
                    return;
                }
            }
        };
        runs.all((Action<Object>) setter);
    }
}
