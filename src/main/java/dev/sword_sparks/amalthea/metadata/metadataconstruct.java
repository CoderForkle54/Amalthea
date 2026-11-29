package dev.sword_sparks.amalthea.metadata;

import com.modrinth.minotaur.dependencies.ModDependency;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlEnum;
import jakarta.xml.bind.annotation.XmlEnumValue;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import lombok.Getter;
import lombok.Setter;

/**
 * XML-bound mod metadata model, loaded by Hekate/Amalthea and exported to
 * platform publishers (Modrinth, CurseForge). Schema is fixed: existing
 * metadata files must keep parsing unchanged, so element/attribute names
 * below are frozen.
 */
@Getter
@Setter
@XmlRootElement(name = "ModMetadata")
@XmlAccessorType(XmlAccessType.FIELD)
public final class ModMetadata {

    @XmlElement(name = "ModId")
    private String modId;

    @XmlElement(name = "ModName")
    private String modName;

    @XmlElement(name = "Module")
    private List<Module> modules = new ArrayList<>();

    @Getter
    @Setter
    @XmlAccessorType(XmlAccessType.FIELD)
    public static final class Module {

        @XmlAttribute(name = "name")
        private String name;

        @XmlElement(name = "Environment")
        private Environment environment;

        @XmlElement(name = "CurseForge")
        private Platform curseForge;

        @XmlElement(name = "Modrinth")
        private Platform modrinth;
    }

    @Getter
    @Setter
    @XmlAccessorType(XmlAccessType.FIELD)
    public static final class Platform {

        @XmlAttribute(name = "id")
        private String id;

        @XmlAttribute(name = "slug")
        private String slug;

        @XmlElement(name = "Loader")
        private List<String> loaders = new ArrayList<>();

        @XmlElement(name = "Dependency")
        private List<Dependency> dependencies = new ArrayList<>();

        public Stream<String> streamRequiredDependencies() {
            return dependencies.stream()
                    .filter(Dependency::isRequired)
                    .map(Dependency::getSlug);
        }

        public Stream<String> streamOptionalDependencies() {
            return dependencies.stream()
                    .filter(Dependency::isOptional)
                    .map(Dependency::getSlug);
        }

        public Stream<com.modrinth.minotaur.dependencies.Dependency> modrinthDependencies() {
            return dependencies.stream().map(d -> new ModDependency(
                    d.getSlug(),
                    d.getType() == DependencyType.REQUIRED
                            ? com.modrinth.minotaur.dependencies.DependencyType.REQUIRED
                            : com.modrinth.minotaur.dependencies.DependencyType.OPTIONAL));
        }
    }

    @Getter
    @Setter
    @XmlAccessorType(XmlAccessType.FIELD)
    public static final class Environment {

        @XmlAttribute(name = "client")
        private DependencyType client;

        @XmlAttribute(name = "server")
        private DependencyType server;
    }

    @Getter
    @Setter
    @XmlAccessorType(XmlAccessType.FIELD)
    public static final class Dependency {

        @XmlAttribute(name = "type")
        private DependencyType type;

        @XmlAttribute(name = "slug")
        private String slug;

        public boolean isRequired() {
            return type == DependencyType.REQUIRED;
        }

        public boolean isOptional() {
            return type == DependencyType.OPTIONAL;
        }
    }

    @XmlType
    @XmlEnum
    public enum DependencyType {

        @XmlEnumValue("required")
        REQUIRED,

        @XmlEnumValue("optional")
        OPTIONAL;

        public void ifRequired(Runnable action) {
            if (this == REQUIRED) {
                action.run();
            }
        }
    }
}
