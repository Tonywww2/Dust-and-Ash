import org.gradle.api.publish.maven.MavenPublication
import org.gradle.api.tasks.compile.JavaCompile
import org.gradle.jvm.tasks.Jar
import org.gradle.language.jvm.tasks.ProcessResources
import java.util.zip.ZipFile

plugins {
    id("dev.architectury.loom") version "1.11.458"
    id("eclipse")
    id("idea")
    id("maven-publish")
    id("me.modmuss50.mod-publish-plugin") version "2.1.1"
}

val modId = property("mod.id").toString()
val modName = property("mod.name").toString()
val modVersion = property("mod.version").toString()
val modGroup = property("mod.group").toString()
val modAuthors = property("mod.authors").toString()
val modDescription = property("mod.description").toString()
val modLicense = property("mod.license").toString()

val minecraftVersion = property("vers.mcVersion").toString()
val forgeVersion = property("vers.deps.fml").toString()
val jeiVersion = property("deps.jei").toString()
val geckolibVersion = property("deps.geckolib").toString()
val patchouliVersion = property("deps.patchouli").toString()
val curiosVersion = property("deps.curios").toString()
val athenaVersion = property("deps.athena").toString()

group = modGroup
version = "$modVersion+$minecraftVersion"

base {
    archivesName.set("$modId-forge")
}

java {
    withSourcesJar()
    toolchain.languageVersion.set(JavaLanguageVersion.of(17))
}

loom {
    silentMojangMappingsLicense()
    forge { mixinConfig("$modId.mixins.json") }
    runConfigs.named("server") { programArgs("--nogui") }
    // Runs the game tests in an empty world of its own and stops; the exit code is the number of failed tests.
    runConfigs.register("gameTestServer") {
        environment("gameTestServer")
        forgeTemplate("gameTestServer")
        property("forge.enabledGameTestNamespaces", modId)
        runDir(project.relativePath(rootProject.file("run/gametest/${project.name}")))
    }
    if (stonecutter.current.isActive) {
        runConfigs.all {
            ideConfigGenerated(true)
            if (name != "gameTestServer") {
                runDir(project.relativePath(rootProject.file(providers.gradleProperty("dustandash.runDir").getOrElse("run"))))
            }
        }
        runConfigs.register("data") {
            data()
            ideConfigGenerated(true)
            runDir(project.relativePath(rootProject.file(providers.gradleProperty("dustandash.runDir").getOrElse("run"))))
            programArgs.addAll(listOf(
                "--mod", modId,
                "--all",
                "--output", rootProject.file("src/generated/resources").absolutePath,
                "--existing", rootProject.file("src/main/resources").absolutePath
            ))
        }
    }
}

sourceSets {
    main {
        resources.srcDir(rootProject.file("src/generated/resources"))
    }
}

repositories {
    mavenCentral()
    maven {
        name = "Progwml6"
        url = uri("https://dvs1.progwml6.com/files/maven/")
    }
    maven {
        name = "BlameJared"
        url = uri("https://maven.blamejared.com/")
    }
    maven {
        name = "ModMaven"
        url = uri("https://modmaven.dev/")
    }
    maven {
        name = "GeckoLib"
        url = uri("https://dl.cloudsmith.io/public/geckolib3/geckolib/maven/")
        content {
            includeGroupByRegex("software\\.bernie.*")
            includeGroup("com.eliotlash.mclib")
        }
    }
    maven {
        name = "Curios"
        url = uri("https://maven.theillusivec4.top/")
    }
    maven {
        name = "Modrinth"
        url = uri("https://api.modrinth.com/maven")
        content { includeGroup("maven.modrinth") }
    }
}

dependencies {
    "minecraft"("com.mojang:minecraft:$minecraftVersion")
    "mappings"(loom.officialMojangMappings())
    "forge"("net.minecraftforge:forge:$minecraftVersion-$forgeVersion")

    "modCompileOnly"("mezz.jei:jei-$minecraftVersion-common-api:$jeiVersion")
    "modCompileOnly"("mezz.jei:jei-$minecraftVersion-forge-api:$jeiVersion")
    "modRuntimeOnly"("mezz.jei:jei-$minecraftVersion-forge:$jeiVersion")

    "modImplementation"("software.bernie.geckolib:geckolib-forge-$minecraftVersion:$geckolibVersion")
    "forgeRuntimeLibrary"("com.eliotlash.mclib:mclib:20")

    "modCompileOnly"("vazkii.patchouli:Patchouli:$minecraftVersion-$patchouliVersion")
    "modRuntimeOnly"("vazkii.patchouli:Patchouli:$minecraftVersion-$patchouliVersion")

    "modImplementation"("top.theillusivec4.curios:curios-forge:$curiosVersion")

    "modRuntimeOnly"("maven.modrinth:athena-ctm:$athenaVersion")

    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

// The architecture test (docs/ARCHITECTURE.md) reads the shared sources.
tasks.test {
    useJUnitPlatform()
    inputs.dir(rootProject.file("src/main/java"))
    inputs.dir(rootProject.file("src/test"))
    inputs.dir(rootProject.file("src/main/resources"))
}

tasks.configureEach {
    if (name == "createMinecraftArtifacts") {
        dependsOn("stonecutterGenerate")
    }
}

tasks.withType<JavaCompile>().configureEach {
    dependsOn("stonecutterGenerate")
    options.encoding = "UTF-8"
    options.release.set(17)
}

tasks.withType<JavaExec>().configureEach { standardInput = System.`in` }

tasks.named<ProcessResources>("processResources") {
    dependsOn("stonecutterGenerate")

    val replaceProperties = mapOf(
        "minecraft_version" to minecraftVersion,
        "minecraft_version_range" to project.property("vers.minecraftRange"),
        "forge_version" to forgeVersion,
        "forge_version_range" to project.property("vers.forgeRange"),
        "loader_version_range" to project.property("vers.loaderRange"),
        "curios_version_range" to project.property("vers.curiosRange"),
        "java_version" to 17,
        "mod_id" to modId,
        "mod_name" to modName,
        "mod_license" to modLicense,
        "mod_version" to modVersion,
        "mod_authors" to modAuthors,
        "mod_description" to modDescription,
    )
    inputs.properties(replaceProperties)

    filesMatching(listOf("META-INF/mods.toml", "pack.mcmeta", "$modId.mixins.json")) {
        expand(replaceProperties + mapOf("project" to project))
    }
    exclude("META-INF/neoforge.mods.toml")
    exclude(".cache/**")
}
apply(from = rootProject.file("gradle/unwritten-book.gradle.kts"))

// The jar leaves out what only the development environment needs: the data run and the game tests.
val developmentClasses = listOf("dev/**", "platform/dev/**", "platform/datagen/**", "core/datagen/**", "content/**/data/**")
    .map { "com/tonywww/dustandash/$it" }
tasks.named<Jar>("jar") { exclude(developmentClasses) }

tasks.withType<Jar>().configureEach {
    manifest {
        attributes(
            "Specification-Title" to modId,
            "Specification-Vendor" to modAuthors,
            "Specification-Version" to "1",
            "Implementation-Title" to project.name,
            "Implementation-Version" to archiveVersion.get(),
            "Implementation-Vendor" to modAuthors,
        )
    }
}

publishing {
    publications {
        create<MavenPublication>("mavenJava") {
            from(components["java"])
        }
    }
    repositories {
        maven {
            url = uri(rootProject.layout.projectDirectory.dir("mcmodsrepo"))
        }
    }
}

val publicationDryRun = providers.gradleProperty("publish.dryRun").map { it.toBooleanStrict() }.orElse(false)
val releaseJar = tasks.named<net.fabricmc.loom.task.RemapJarTask>("remapJar").flatMap { it.archiveFile }
publishMods {
    file = releaseJar
    version = project.version.toString()
    displayName = "$modName $modVersion - MC $minecraftVersion (forge)"
    modLoaders.add("forge")
    type = providers.gradleProperty("curseforge.releaseType").orElse("release").map {
        when (it) {
            "release" -> STABLE
            "beta" -> BETA
            "alpha" -> ALPHA
            else -> error("curseforge.releaseType must be release, beta or alpha")
        }
    }
    dryRun = publicationDryRun
    changelog = providers.environmentVariable("CHANGELOG").filter { it.isNotBlank() }
        .orElse(providers.fileContents(rootProject.layout.projectDirectory.file("CHANGELOG.md")).asText)
    curseforge {
        projectId = providers.gradleProperty("curseforge.projectId")
        accessToken = if (publicationDryRun.get()) providers.provider { "dry-run" }
            else providers.environmentVariable("CURSEFORGE_TOKEN").filter { it.isNotBlank() }
                .orElse(providers.gradleProperty("curseforge.token").filter { it.isNotBlank() })
        minecraftVersions.add(minecraftVersion)
        javaVersions.add(JavaVersion.VERSION_17)
        client = true
        server = true
        requires("geckolib", "curios")
        optional("jei", "patchouli", "athena")
    }
}
tasks.matching { it.name == "publishCurseforge" }.configureEach {
    dependsOn("build", rootProject.tasks.named("validateCurseForgePublish"))
    doFirst {
        ZipFile(releaseJar.get().asFile).use { jar ->
            check(jar.getEntry("META-INF/mods.toml") != null) { "Missing Forge mod metadata." }
            check(jar.entries().asSequence().none { it.name.startsWith("com/tonywww/dustandash/dev/") }) {
                "The jar contains classes of the development environment."
            }
        }
    }
}
