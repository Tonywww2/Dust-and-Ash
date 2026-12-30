import org.gradle.api.tasks.compile.JavaCompile
import org.gradle.jvm.tasks.Jar
import java.util.zip.ZipFile

plugins {
    id("dev.isxander.modstitch.base") version "0.8.5"
    // Not applied here: ModStitch uses it and brings an older version, which cannot set up 26.4.
    id("net.neoforged.moddev") version "2.0.151" apply false
    id("maven-publish")
    id("me.modmuss50.mod-publish-plugin") version "2.1.1"
}

val modId = property("mod.id").toString()
val mcVersion = property("deps.minecraft").toString()
val javaVersion = if (stonecutter.current.parsed >= "26.1") 25 else 21
val targetNeoForgeVersion = property("deps.neoforge").toString()
val artifactVersion = "${property("mod.version")}+$mcVersion"
/** Empty where Patchouli does not exist. */
val patchouli = property("deps.patchouli").toString()
/** Every version has its own, because worlds and options of a newer version cannot be read by an older one. */
val runDirectory = if (mcVersion == "1.21.1") "run/neoforge" else "run/neoforge-$mcVersion"

group = property("mod.group").toString()
version = artifactVersion
base.archivesName = "$modId-neoforge"

modstitch {
    minecraftVersion = mcVersion
    moddevgradle {
        neoForgeVersion = targetNeoForgeVersion
        defaultRuns()
    }
}

extensions.configure<net.neoforged.moddevgradle.dsl.NeoForgeExtension> {
    runs.configureEach {
        gameDirectory.set(rootProject.file(providers.gradleProperty("dustandash.runDir").getOrElse(runDirectory)))
        if (name == "server") programArgument("--nogui")
    }
    // Runs the game tests in an empty world of its own and stops; the exit code is the number of failed tests.
    runs.register("gameTestServer") {
        type = "gameTestServer"
        systemProperty("neoforge.enabledGameTestNamespaces", modId)
        gameDirectory.set(rootProject.file("run/gametest/${project.name}"))
    }
}

// ModStitch adds the repository of Modrinth itself.
repositories {
    mavenCentral()
    maven("https://maven.neoforged.net/releases/")
    exclusiveContent {
        forRepository { maven("https://maven.theillusivec4.top/") }
        filter { includeGroup("top.theillusivec4.curios") }
    }
    exclusiveContent {
        forRepository { maven("https://maven.blamejared.com/") }
        filter { includeGroup("mezz.jei"); includeGroup("net.mezzdev.config"); includeGroup("vazkii.patchouli") }
    }
    exclusiveContent {
        forRepository { maven("https://dl.cloudsmith.io/public/geckolib3/geckolib/maven/") }
        filter { includeGroupByRegex("software\\.bernie.*"); includeGroup("com.geckolib") }
    }
}

dependencies {
    val geckolibGroup = if (stonecutter.current.parsed >= "26.1") "com.geckolib" else "software.bernie.geckolib"
    implementation("$geckolibGroup:geckolib-neoforge-$mcVersion:${property("deps.geckolib")}")
    implementation("top.theillusivec4.curios:curios-neoforge:${property("deps.curios")}")
    compileOnly("mezz.jei:jei-$mcVersion-neoforge-api:${property("deps.jei")}")
    runtimeOnly("mezz.jei:jei-$mcVersion-neoforge:${property("deps.jei")}") {
        // The jar holds all parts of JEI; from 26.1 on it needs the library mezz_config besides.
        exclude(group = "mezz.jei")
        exclude(group = "net.fabricmc")
    }
    if (patchouli.isNotEmpty()) {
        compileOnly(patchouli)
        runtimeOnly(patchouli)
    }
    runtimeOnly("maven.modrinth:athena-ctm:${property("deps.athena")}")

    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testImplementation("com.google.code.gson:gson:2.10.1")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

// The architecture test (docs/ARCHITECTURE.md) reads the shared sources.
tasks.test {
    useJUnitPlatform()
    inputs.dir(rootProject.file("src/main/java"))
    inputs.dir(rootProject.file("src/test"))
    inputs.dir(rootProject.file("src/main/resources"))
}

sourceSets.main {
    resources.srcDir(rootProject.file("src/generated/resources"))
    // Only Forge 1.20.1 has a data run; the converted files are the same for all.
    java.exclude(listOf("dev/DataRun.java", "platform/datagen/**", "core/datagen/**", "content/**/data/**").map { "com/tonywww/dustandash/$it" })
}

tasks.processResources {
    dependsOn("stonecutterGenerate")
    val props = mapOf(
        "java_version" to javaVersion,
        "mod_id" to modId,
        "mod_name" to project.property("mod.name"),
        "mod_version" to project.property("mod.version"),
        "mod_authors" to project.property("mod.authors"),
        "mod_description" to project.property("mod.description"),
        "mod_license" to project.property("mod.license"),
        "loader_version_range" to project.property("vers.loaderRange"),
        "minecraft_version_range" to project.property("vers.minecraftRange"),
        "neoforge_version_range" to project.property("vers.neoForgeRange"),
        "geckolib_version_range" to project.property("vers.geckolibRange"),
        "curios_version_range" to project.property("vers.curiosRange"),
    )
    inputs.properties(props)
    filesMatching(listOf("META-INF/neoforge.mods.toml", "$modId.mixins.json")) { expand(props) }
    exclude("META-INF/mods.toml")
    exclude(".cache/**")
    includeEmptyDirs = false
}
apply(from = rootProject.file("gradle/neoforge-resources.gradle.kts"))
apply(from = rootProject.file("gradle/unwritten-book.gradle.kts"))

tasks.withType<JavaCompile>().configureEach {
    dependsOn("stonecutterGenerate")
    options.encoding = "UTF-8"
    options.release.set(javaVersion)
    options.compilerArgs.addAll(listOf("-Xmaxerrs", "1000"))
}
// The jar leaves out what only the development environment needs: the game tests.
val developmentClasses = listOf("dev/**", "platform/dev/**").map { "com/tonywww/dustandash/$it" }
tasks.named<Jar>("jar") { exclude(developmentClasses) }

tasks.withType<Jar>().configureEach { archiveVersion.set(artifactVersion) }
java { withSourcesJar(); toolchain.languageVersion.set(JavaLanguageVersion.of(javaVersion)) }

tasks.withType<JavaExec>().configureEach { standardInput = System.`in` }

val publicationDryRun = providers.gradleProperty("publish.dryRun").map { it.toBooleanStrict() }.orElse(false)
val releaseJar = tasks.named<Jar>("jar").flatMap { it.archiveFile }
publishMods {
    file = releaseJar
    version = project.version.toString()
    displayName = "${property("mod.name")} ${property("mod.version")} - MC $mcVersion (neoforge)"
    modLoaders.add("neoforge")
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
        minecraftVersions.add(mcVersion)
        javaVersions.add(JavaVersion.toVersion(javaVersion))
        client = true
        server = true
        requires("geckolib", "curios")
        optional("jei", "athena")
        if (patchouli.isNotEmpty()) optional("patchouli")
    }
}
tasks.matching { it.name == "publishCurseforge" }.configureEach {
    dependsOn("build", rootProject.tasks.named("validateCurseForgePublish"))
    doFirst {
        ZipFile(releaseJar.get().asFile).use { jar ->
            check(jar.getEntry("META-INF/neoforge.mods.toml") != null) { "Missing NeoForge mod metadata." }
            check(jar.entries().asSequence().none { it.name.startsWith("com/tonywww/dustandash/dev/") }) {
                "The jar contains classes of the development environment."
            }
        }
    }
}
