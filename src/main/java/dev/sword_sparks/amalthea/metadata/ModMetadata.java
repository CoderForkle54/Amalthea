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
import lombok.Generated;

@XmlRootElement( name = "ModMetadata" ) @XmlAccessorType(XmlAccessType.FIELD) public final class ModMetadata { @XmlElement( name = "ModId" ) private String modId; @XmlElement( name = "ModName" ) private String modName; @XmlElement( name = "Module" ) private List<Module> modules = new ArrayList();

@Generated public String getModId() { return this.modId; }

@Generated public void setModId(String modId) { this.modId = modId; }

@Generated public String getModName() { return this.modName; }

@Generated public void setModName(String modName) { this.modName = modName; }

@Generated public List<Module> getModules() { return this.modules; }

@Generated public void setModules(List<Module> modules) { this.modules = modules; }

@XmlAccessorType(XmlAccessType.FIELD) public static final class Module { @XmlAttribute( name = "name" ) private String name; @XmlElement( name = "Environment" ) private Environment environment; @XmlElement( name = "CurseForge" ) private Platform curseForge; @XmlElement( name = "Modrinth" ) private Platform modrinth;

  @Generated
  public String getName() {
     return this.name;
  }

  @Generated
  public void setName(String name) {
     this.name = name;
  }

  @Generated
  public Environment getEnvironment() {
     return this.environment;
  }

  @Generated
  public void setEnvironment(Environment environment) {
     this.environment = environment;
  }

  @Generated
  public Platform getCurseForge() {
     return this.curseForge;
  }

  @Generated
  public void setCurseForge(Platform curseForge) {
     this.curseForge = curseForge;
  }

  @Generated
  public Platform getModrinth() {
     return this.modrinth;
  }

  @Generated
  public void setModrinth(Platform modrinth) {
     this.modrinth = modrinth;
  }
}

@XmlAccessorType(XmlAccessType.FIELD) public static final class Platform { @XmlAttribute( name = "id" ) private String id; @XmlAttribute( name = "slug" ) private String slug; @XmlElement( name = "Loader" ) private List<String> loaders = new ArrayList(); @XmlElement( name = "Dependency" ) private List<Dependency> dependencies = new ArrayList();

  public Stream<String> streamRequiredDependencies() {
     return this.dependencies.stream().filter(Dependency::isRequired).map(Dependency::getSlug);
  }

  public Stream<String> streamOptionalDependencies() {
     return this.dependencies.stream().filter(Dependency::isOptional).map(Dependency::getSlug);
  }

  public Stream<com.modrinth.minotaur.dependencies.Dependency> modrinthDependencies() {
     return this.dependencies.stream().map((dependency) -> new ModDependency(dependency.getSlug(), dependency.getType() == ModMetadata.DependencyType.REQUIRED ? com.modrinth.minotaur.dependencies.DependencyType.REQUIRED : com.modrinth.minotaur.dependencies.DependencyType.OPTIONAL));
  }

  @Generated
  public String getId() {
     return this.id;
  }

  @Generated
  public void setId(String id) {
     this.id = id;
  }

  @Generated
  public String getSlug() {
     return this.slug;
  }

  @Generated
  public void setSlug(String slug) {
     this.slug = slug;
  }

  @Generated
  public List<String> getLoaders() {
     return this.loaders;
  }

  @Generated
  public void setLoaders(List<String> loaders) {
     this.loaders = loaders;
  }

  @Generated
  public List<Dependency> getDependencies() {
     return this.dependencies;
  }

  @Generated
  public void setDependencies(List<Dependency> dependencies) {
     this.dependencies = dependencies;
  }
}

@XmlAccessorType(XmlAccessType.FIELD) public static final class Environment { @XmlAttribute( name = "client" ) private DependencyType client; @XmlAttribute( name = "server" ) private DependencyType server;

  @Generated
  public DependencyType getClient() {
     return this.client;
  }

  @Generated
  public void setClient(DependencyType client) {
     this.client = client;
  }

  @Generated
  public DependencyType getServer() {
     return this.server;
  }

  @Generated
  public void setServer(DependencyType server) {
     this.server = server;
  }
}

@XmlAccessorType(XmlAccessType.FIELD) public static final class Dependency { @XmlAttribute( name = "type" ) private DependencyType type; @XmlAttribute( name = "slug" ) private String slug;

  public boolean isRequired() {
     return this.type == ModMetadata.DependencyType.REQUIRED;
  }

  public boolean isOptional() {
     return this.type == ModMetadata.DependencyType.OPTIONAL;
  }

  @Generated
  public DependencyType getType() {
     return this.type;
  }

  @Generated
  public void setType(DependencyType type) {
     this.type = type;
  }

  @Generated
  public String getSlug() {
     return this.slug;
  }

  @Generated
  public void setSlug(String slug) {
     this.slug = slug;
  }
}

@XmlType @XmlEnum public static enum DependencyType { @XmlEnumValue("required") REQUIRED, @XmlEnumValue("optional") OPTIONAL;

  public void ifRequired(Runnable runnable) {
     if (this == REQUIRED) {
        runnable.run();
     }

  }

  // $FF: synthetic method
  private static DependencyType[] $values() {
     return new DependencyType[]{REQUIRED, OPTIONAL};
  }
} }
