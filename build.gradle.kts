import org.jetbrains.kotlin.gradle.dsl.KotlinVersion

plugins {
    kotlin("jvm") version "2.4.21"
    application
}

group = "jd.mg.ships"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencies {
    testImplementation(kotlin("test"))
}

kotlin {
    jvmToolchain(26)
    compilerOptions {
        allWarningsAsErrors = true
        languageVersion = KotlinVersion.KOTLIN_2_2
        apiVersion = KotlinVersion.KOTLIN_2_2
    }
}

application {
    mainClass = "jd.mg.ships.MainKt"
}

tasks.test {
    useJUnitPlatform()
}
