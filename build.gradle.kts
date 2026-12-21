import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("net.fabricmc.fabric-loom")
    kotlin("jvm")
    `maven-publish`
}

group = property("maven_group")!!
version = property("mod_version")!!

repositories {
    mavenCentral()
    google() // Compose runtime used by Odin
    maven("https://jitpack.io")
    maven("https://pkgs.dev.azure.com/djtheredstoner/DevAuth/_packaging/public/maven/v1")
}

dependencies {
    minecraft("com.mojang:minecraft:${property("minecraft_version")}")
    implementation("net.fabricmc:fabric-loader:${property("loader_version")}")
    implementation("net.fabricmc:fabric-language-kotlin:${property("fabric_kotlin_version")}")
    implementation("net.fabricmc.fabric-api:fabric-api:${property("fabric_api_version")}")

    runtimeOnly("me.djtheredstoner:DevAuth-fabric:${property("devauth_version")}")
    implementation("com.github.odtheking:odin:${property("odin_version")}")
    // implementation(files("libs/Odin-${property("odin_version")}.jar"))

    implementation("com.github.stivais:Commodore:${property("commodore_version")}")
}

loom {
    runConfigs.named("client") {
        generateRunConfig.set(true)
        jvmArguments.addAll(
            "-Dmixin.debug.export=true",
            "-Ddevauth.enabled=true",
            "-Ddevauth.account=main",
            "-XX:+AllowEnhancedClassRedefinition",
            "-XX:+IgnoreUnrecognizedVMOptions", // AllowEnhancedClassRedefinition is only available on JBR
        )
        jvmArguments.add(configurations.compileClasspath.map { classpath ->
            "-javaagent:${classpath.first { it.name.startsWith("sponge-mixin") }}"
        })
    }

    runConfigs.named("server") {
        generateRunConfig.set(false)
    }
}

tasks {
    processResources {
        filesMatching("fabric.mod.json") {
            expand(
                mapOf(
                    "mod_version" to project.property("mod_version"),
                    "loader_version" to project.property("loader_version"),
                    "fabric_api_version" to project.property("fabric_api_version"),
                    "minecraft_version_range" to project.property("minecraft_version_range"),
                    "fabric_kotlin_version" to project.property("fabric_kotlin_version"),
                    "odin_version" to project.property("odin_version")
                )
            )
        }
    }

    compileKotlin {
        compilerOptions {
            jvmTarget = JvmTarget.JVM_25
            freeCompilerArgs.add("-Xlambdas=class") //Commodore
        }
    }

    compileJava {
        sourceCompatibility = "25"
        targetCompatibility = "25"
        options.encoding = "UTF-8"
        options.compilerArgs.addAll(listOf("-Xlint:deprecation", "-Xlint:unchecked"))
    }
}

base {
    archivesName.set(project.property("archives_base_name") as String)
}

val targetJavaVersion = 25
java {
    toolchain.languageVersion = JavaLanguageVersion.of(targetJavaVersion)

    withSourcesJar()
}

fabricApi {
    configureDataGeneration {
        client = true
    }
}