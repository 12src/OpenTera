import dev.architectury.pack200.java.Pack200Adapter
import net.fabricmc.loom.task.RemapJarTask
import org.apache.commons.lang3.SystemUtils

plugins {
    java
    id("gg.essential.loom")
    id("dev.architectury.architectury-pack200")
    id("com.gradleup.shadow")
}

val modId = providers.gradleProperty("modId").get()
val modName = providers.gradleProperty("modName").get()
val modVersion = providers.gradleProperty("modVersion").get()
val modGroup = providers.gradleProperty("modGroup").get()
val minecraftVersion = providers.gradleProperty("minecraftVersion").get()
val forgeVersion = providers.gradleProperty("forgeVersion").get()
val mappingsVersion = providers.gradleProperty("mappingsVersion").get()
val mixinRuntimeVersion = providers.gradleProperty("mixinRuntimeVersion").get()
val mixinProcessorVersion = providers.gradleProperty("mixinProcessorVersion").get()

group = modGroup
version = modVersion

java { toolchain.languageVersion.set(JavaLanguageVersion.of(8)) }

val legacyJavaLauncher = javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(8)) }

loom {
    runs {
        named("client") {
            vmArgs("-Dfml.coreMods.load=opentera.launch.MixinLoaderPlugin")
            programArgs("--tweakClass", "org.spongepowered.asm.launch.MixinTweaker")
            if (SystemUtils.IS_OS_MAC_OSX) {
                vmArgs.remove("-XstartOnFirstThread")
            }
        }
        remove(getByName("server"))
    }

    forge {
        pack200Provider.set(Pack200Adapter())
    }

    mixin {
        defaultRefmapName.set("mixins.$modId.refmap.json")
        // Mixin needs the legacy processor to read MCP mappings here.
        useLegacyMixinAp.set(true)
    }
}

sourceSets.main {
    output.setResourcesDir(sourceSets.main.flatMap { it.java.classesDirectory })
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
    options.compilerArgs.add("-Aquiet")
}

repositories {
    mavenCentral()
    maven("https://repo.spongepowered.org/maven/")
}

val shaded =
    configurations.create("shaded") {
        isCanBeConsumed = false
        configurations.implementation.get().extendsFrom(this)
    }

dependencies {
    minecraft("com.mojang:minecraft:$minecraftVersion")
    mappings("de.oceanlabs.mcp:mcp_stable:$mappingsVersion")
    forge("net.minecraftforge:forge:$minecraftVersion-$forgeVersion")

    // Keep the bundled Mixin at the version the original jar ships with.
    shaded("org.spongepowered:mixin:$mixinRuntimeVersion") { isTransitive = false }
    annotationProcessor("org.spongepowered:mixin:$mixinProcessorVersion:processor")
}

tasks.withType<Jar> {
    archiveBaseName.set(modName)
    archiveVersion.set("")
    manifest.attributes.run {
        this["FMLCorePlugin"] = "opentera.launch.MixinLoaderPlugin"
        this["ForceLoadAsMod"] = "true"
        this["TweakClass"] = "org.spongepowered.asm.launch.MixinTweaker"
    }
}

tasks.named<JavaExec>("runClient") {
    javaLauncher.set(legacyJavaLauncher)
}

tasks.named("generateDLIConfig") {
    notCompatibleWithConfigurationCache("Loom reads project state when generating the launch configuration.")
}

tasks.withType<JavaExec>().configureEach {
    notCompatibleWithConfigurationCache("Loom and IDE launch tasks use project state at execution time.")
}

tasks.processResources {
    val properties = mapOf("version" to project.version, "mcversion" to minecraftVersion, "modId" to modId)
    inputs.properties(properties)
    filteringCharset = "UTF-8"
    filesMatching("mcmod.info") { expand(properties) }
}

val remapJar =
    tasks.named<RemapJarTask>("remapJar") {
        dependsOn(tasks.shadowJar)
        archiveBaseName.set(modName)
        archiveVersion.set("")
        archiveClassifier.set("")
        inputFile.set(tasks.shadowJar.get().archiveFile)
    }

tasks.jar { enabled = false }

tasks.shadowJar {
    destinationDirectory.set(layout.buildDirectory.dir("tmp/shadowJar"))
    archiveClassifier.set("dev-shadow")
    configurations = listOf(shaded)
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE

    from(rootProject.file("LICENSE"))
    exclude("LICENSE.txt")
    exclude("META-INF/*.DSA", "META-INF/*.RSA", "META-INF/*.SF")
    // These belong to the annotation processor, never to the runtime jar.
    exclude(
        "org/spongepowered/tools/obfuscation/**",
        "META-INF/services/javax.annotation.processing.Processor",
        "META-INF/services/org.spongepowered.tools.obfuscation.service.IObfuscationService",
    )
}

tasks.assemble { dependsOn(remapJar) }
