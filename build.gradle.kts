plugins {
    kotlin("jvm") version "2.2.21"
    application
}

group = "com.matboegli.githubworkflowcli"
version = "1.0"

repositories {
    mavenCentral()
}

dependencies {
    implementation("com.google.code.gson:gson:2.13.2")
}

kotlin {
    jvmToolchain(21)
}

application {
    mainClass = "com.matboegli.githubworkflowcli.MainKt"
}

tasks.jar {
    manifest {
        attributes["Main-Class"] = "com.matboegli.githubworkflowcli.MainKt"
    }
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    from(configurations.runtimeClasspath.get().map { if (it.isDirectory) it else zipTree(it) })
}

tasks.test {
    useJUnitPlatform()
}