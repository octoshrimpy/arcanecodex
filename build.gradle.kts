plugins {
    java
    id("io.papermc.paperweight.userdev") version "2.0.0-beta.14" apply false
}

// NOTE: If targeting Paper 1.21.4+, uncomment the paperweight plugin above
// and use the paper-api dependency below. For now we use the Paper API directly.

group = "com.arcanecodex"
version = "1.0.0-SNAPSHOT"
description = "Enchanting & Material Overhaul — knowledge-based enchanting, material transmutation, no RNG"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:1.21.11-R0.1-SNAPSHOT")
}

tasks {
    processResources {
        val props = mapOf(
            "version" to project.version,
            "description" to project.description
        )
        inputs.properties(props)
        filesMatching("plugin.yml") {
            expand(props)
        }
    }

    jar {
        archiveBaseName.set("ArcaneCodex")
    }

    compileJava {
        options.encoding = "UTF-8"
        options.release.set(21)
    }
}
