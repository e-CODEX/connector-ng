/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

plugins {
    id("base")
    id("maven-publish")
}

val mockitoAgent: Configuration = configurations.create("mockitoAgent")

val standalonePath = "connector-distribution/standalone"

var bootstrapperJar: Provider<RegularFile> =
    project(":connector-bootstrapper")
        .tasks
        .named("bootJar")
        .flatMap { task ->
            @Suppress("UNCHECKED_CAST")
            (task as AbstractArchiveTask).archiveFile
        }


val copyBootJar = tasks.register<Copy>("copyBootJar") {
    group = "build"
    description = "Copies the connector jar into the distribution directory"
    from(bootstrapperJar)
    into(layout.buildDirectory.dir("$standalonePath/bin"))
}

val copyConfig = tasks.register<Copy>("copyConfig") {
    group = "build"
    description = "Copies the connector configuration into the distribution directory"
    from("src/main/resources/config") {
        include("application.properties", "log4j2.xml", "banner.txt")
    }
    into(layout.buildDirectory.dir("$standalonePath/config"))
}

val copyKeystores = tasks.register<Copy>("copyKeystores") {
    group = "build"
    description = "Copies the connector sample keystores into the distribution directory"
    from("src/main/resources/config/keystores") {
        include("*.jks")
    }
    into(layout.buildDirectory.dir("$standalonePath/config/keystores"))
}

val copyScripts = tasks.register<Copy>("copyScripts") {
    group = "build"
    description = "Copy the connector startup scripts into the distribution directory"
    from("src/main/resources/bin") {
        include("start.sh", "start.bat")
    }
    eachFile {
        if (name == "start.sh") {
            filePermissions { unix("rwxr-xr-x") }
        }
    }
    into(layout.buildDirectory.dir(standalonePath))
}

val copyDocumentation = tasks.register<Copy>("copyDocumentation") {
    group = "build"
    description = "Copy the connector documentation into the distribution directory"
    dependsOn(project(":connector-documentation").tasks.named("build"))
    from(project(":connector-documentation").layout.buildDirectory.dir("docs/asciidoc")) {
        exclude("**/.asciidoctor/**")
    }
    into(layout.buildDirectory.dir("connector-distribution/documentation"))
}

val copyJdbcDrivers = tasks.register<Copy>("copyJdbcDrivers") {
    group = "build"
    description = "Copies JDBC drivers into the distribution lib directory"

    val jdbcDriverNames = setOf("mysql", "mariadb", "postgresql", "ojdbc11")

    val runtimeClasspath =
        project(":connector-infrastructure").configurations.named("runtimeClasspath")
    from(
        runtimeClasspath.map { rc ->
            rc.filter { file -> jdbcDriverNames.any { name -> file.name.startsWith(name) } }
        }
    )
    into(layout.buildDirectory.dir("$standalonePath/lib"))
}

val copyDbScripts = tasks.register<Copy>("copyDbScripts") {
    group = "build"
    description = "Copy the connector database scripts into the distribution directory"
    from("src/main/resources/dbscripts")
    into(layout.buildDirectory.dir("connector-distribution/dbscripts"))
}

// the WAR distribution, laid out like a Tomcat 11 CATALINA_BASE: copy its content into it
val tomcatPath = "connector-distribution/tomcat"

val bootstrapperWar: Provider<RegularFile> =
    project(":connector-bootstrapper")
        .tasks
        .named("bootWar")
        .flatMap { task ->
            @Suppress("UNCHECKED_CAST")
            (task as AbstractArchiveTask).archiveFile
        }

val copyWar = tasks.register<Copy>("copyWar") {
    group = "build"
    description = "Copies the connector WAR into the Tomcat distribution directory"
    from(bootstrapperWar)
    into(layout.buildDirectory.dir("$tomcatPath/webapps"))
}

val copyTomcatConfig = tasks.register<Copy>("copyTomcatConfig") {
    group = "build"
    description = "Copies the connector configuration into the Tomcat distribution directory"
    from("src/main/resources/config") {
        include("application.properties", "log4j2.xml", "banner.txt")
        // the paths relative to the working directory are relative to connector.home instead,
        // as the working directory of Tomcat is not the one of the connector
        filesMatching("application.properties") {
            filter { line ->
                line.replace("file:./", $$"file:${connector.home}/")
                    .replace("=./data", $$"=${connector.home}/data")
            }
        }
    }
    from("src/main/resources/config/keystores") {
        include("*.jks")
        into("keystores")
    }
    into(layout.buildDirectory.dir("$tomcatPath/connector/config"))
}

val copyTomcatScripts = tasks.register<Copy>("copyTomcatScripts") {
    group = "build"
    description = "Copies the Tomcat setenv scripts into the Tomcat distribution directory"
    from("src/main/resources/tomcat/bin")
    eachFile {
        if (name == "setenv.sh") {
            filePermissions { unix("rwxr-xr-x") }
        }
    }
    into(layout.buildDirectory.dir("$tomcatPath/bin"))
}

val copyTomcatJdbcDrivers = tasks.register<Copy>("copyTomcatJdbcDrivers") {
    group = "build"
    description = "Copies JDBC drivers into the lib directory of the Tomcat distribution"

    val jdbcDriverNames = setOf("mysql", "mariadb", "postgresql", "ojdbc11")

    val runtimeClasspath =
        project(":connector-infrastructure").configurations.named("runtimeClasspath")
    from(
        runtimeClasspath.map { rc ->
            rc.filter { file -> jdbcDriverNames.any { name -> file.name.startsWith(name) } }
        }
    )
    into(layout.buildDirectory.dir("$tomcatPath/lib"))
}

val prepareDistribution = tasks.register("prepareDistribution") {
    group = "build"
    description = "Prepares the distribution directory"
    dependsOn(
        copyBootJar,
        copyConfig,
        copyKeystores,
        copyScripts,
        copyDocumentation,
        copyJdbcDrivers,
        copyDbScripts,
        copyWar,
        copyTomcatConfig,
        copyTomcatScripts,
        copyTomcatJdbcDrivers
    )
}

tasks.register<Zip>("distributionZip") {
    group = "build"
    description = "Creates a zip file containing the connector distribution"
    dependsOn(prepareDistribution)
    from(layout.buildDirectory.dir("connector-distribution"))
    archiveFileName.set("connector-distribution-${version}.zip")
    destinationDirectory.set(layout.buildDirectory)
}

tasks.named("assemble") {
    dependsOn("distributionZip")
}

publishing {
    publications {
        create<MavenPublication>("mavenDistribution") {
            artifactId = "connector-distribution"
            artifact(tasks.named<Zip>("distributionZip"))
        }
    }
    repositories {
        val releaseRepo = providers.gradleProperty("artifactory.url.release").get()
        val snapshotRepo = providers.gradleProperty("artifactory.url.snapshot").get()
        val repoId = providers.gradleProperty("artifactory.repo.id")
            .orElse(providers.environmentVariable("MAVEN_REPO_ID"))
            .get()

        maven {
            name = repoId
            url = uri(if (version.toString().endsWith("-SNAPSHOT")) snapshotRepo else releaseRepo)
            credentials {
                username = System.getenv("MAVEN_REPO_USERNAME")
                password = System.getenv("MAVEN_REPO_PASSWORD")
            }
        }
    }
}
