plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.ktor)
}

group = "no.nav.sosialhjelp"

kotlin {
    jvmToolchain(25)
}

application {
    mainClass.set("no.nav.sosialhjelp.fagsystem.ApplicationKt")
}

repositories {
    mavenCentral()
}

dependencies {
    // Ktor
    implementation(libs.ktor.server.netty)
    implementation(libs.ktor.server.content.negotiation)
    implementation(libs.ktor.server.status.pages)
    implementation(libs.ktor.server.call.logging)
    implementation(libs.ktor.server.auth)
    implementation(libs.ktor.server.metrics.micrometer)
    implementation(libs.ktor.serialization.jackson)
    implementation(libs.ktor.client.cio)
    implementation(libs.ktor.client.content.negotiation)
    implementation(libs.micrometer.registry.prometheus)
    implementation(libs.jackson.datatype.jsr310)

    implementation(platform(libs.jackson.bom))

    // Database
    implementation(libs.postgresql)
    implementation(libs.hikaricp)
    implementation(libs.kotliquery)
    implementation(libs.flyway.database.postgresql)

    // Fiks
    implementation(libs.digisos.klient)
    implementation(libs.fiks.io.klient.java)
    implementation(libs.kryptering)
    implementation(libs.google.cloud.secretmanager)

    // Logging
    implementation(libs.logback.classic)
    implementation(libs.logstash.logback.encoder)

    testImplementation(kotlin("test"))
    testImplementation(libs.ktor.server.test.host)
    testImplementation(libs.ktor.client.mock)
    testImplementation(libs.kotest.assertions.core.jvm)
    testImplementation(libs.testcontainers.postgresql)
    testImplementation(libs.mockk)
}

tasks.test {
    useJUnitPlatform()
}
