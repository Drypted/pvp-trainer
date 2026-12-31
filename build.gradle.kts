plugins {
    // Applies the correct Loom variant based on the Minecraft version.
    id("dev.kikugie.loom-back-compat")
}

// DO NOT set group = ...! loom-back-compat manages it per Loom variant.
version = "${sc.properties["mod.version"]}+${sc.current.version}"
base.archivesName = sc.properties["mod.id"]

val requiredJava: JavaVersion = when {
    sc.current.parsed >= "26.1" -> JavaVersion.VERSION_25
    sc.current.parsed >= "1.20.5" -> JavaVersion.VERSION_21
    else -> JavaVersion.VERSION_17
}

repositories {
    fun strictMaven(url: String, alias: String, vararg groups: String) = exclusiveContent {
        forRepository { maven(url) { name = alias } }
        filter { groups.forEach(::includeGroup) }
    }
    strictMaven("https://api.modrinth.com/maven", "Modrinth", "maven.modrinth")
    maven("https://maven.shedaniel.me/") { name = "Shedaniel" }
    maven("https://maven.terraformersmc.com/releases/") { name = "TerraformersMC" }
}

loom {
    splitEnvironmentSourceSets()

    mods {
        create("pvp-trainer") {
            sourceSet(sourceSets["main"])
            sourceSet(sourceSets["client"])
        }
    }

    runConfigs.all {
        preferGradleTask = true
        generateRunConfig = true
        runDirectory = rootProject.file("run")
    }
}

dependencies {
    minecraft("com.mojang:minecraft:${sc.current.version}")
    // Mojang mappings on every version (obfuscated versions get remapped)
    loomx.applyMojangMappings()

    modImplementation("net.fabricmc:fabric-loader:${sc.properties["deps.fabric_loader"]}")
    modImplementation("net.fabricmc.fabric-api:fabric-api:${sc.properties["deps.fabric_api"]}")

    // Cloth Config (via Modrinth maven, version pinned per Minecraft version)
    modImplementation("maven.modrinth:cloth-config:${sc.properties["deps.cloth_config"]}") {
        exclude(group = "net.fabricmc.fabric-api")
    }

    // Mod Menu (optional)
    modCompileOnly("maven.modrinth:modmenu:${sc.properties["deps.modmenu"]}")
    modRuntimeOnly("maven.modrinth:modmenu:${sc.properties["deps.modmenu"]}")
}

// Fabric's client gametest framework is only available for 1.21.4+.
// Enable it on the versions used for the self-test.
if (sc.current.version == "1.21.4" || sc.current.version == "26.4.1") {
    fabricApi {
        configureTests {
            createSourceSet = true
            modId = "pvp-trainer-selftest"
            enableGameTests = false
            enableClientGameTests = true
            eula = true
        }
    }

    dependencies {
        // The client gametest module is not bundled in the fabric-api jar.
        // Adding it through modImplementation makes Loom remap it for obfuscated versions;
        // the gametest source set inherits the main/client classpath.
        modImplementation(fabricApi.module("fabric-client-gametest-api-v1", sc.properties["deps.fabric_api"]))
    }
}

java {
    withSourcesJar()
    targetCompatibility = requiredJava
    sourceCompatibility = requiredJava

    toolchain {
        vendor = JvmVendorSpec.ADOPTIUM
        languageVersion = JavaLanguageVersion.of(requiredJava.majorVersion.toInt())
    }
}

tasks {
    withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        options.release.set(requiredJava.majorVersion.toInt())
    }

    val resourceProps = mapOf(
        "id" to sc.properties["mod.id"],
        "name" to sc.properties["mod.name"],
        "version" to sc.properties["mod.version"],
        "minecraft" to sc.properties["mod.mc_compat"],
        "loader" to sc.properties["deps.fabric_loader"],
        "java" to "JAVA_${requiredJava.majorVersion}",
    )

    // Both main and client resources contain mixin configs with placeholders.
    listOf("processResources", "processClientResources").forEach { taskName ->
        named<org.gradle.language.jvm.tasks.ProcessResources>(taskName) {
            resourceProps.forEach { (key, value) -> inputs.property(key, value) }
            filesMatching("fabric.mod.json") { expand(resourceProps) }
            filesMatching("*.mixins.json") { expand(resourceProps) }
            filteringCharset = "UTF-8"
        }
    }

    // Includes the license file in the built mod
    withType<Jar> {
        val name = sc.properties["mod.id"]
        inputs.property("mod_id", name)
        from(rootProject.file("LICENSE.txt")) { rename { "$it-$name" } }
    }

    register<Copy>("buildAndCollect") {
        group = "build"
        description = "Builds mod jars and copies results to `build/libs/{version}/`"

        inputs.property("version", sc.current.version)
        from(loomx.modJar.flatMap { it.archiveFile }, loomx.modSourcesJar.flatMap { it.archiveFile })
        into(rootProject.layout.buildDirectory.dir("libs/${sc.current.version}"))
    }
}
