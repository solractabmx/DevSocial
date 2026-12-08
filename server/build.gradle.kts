plugins {
    kotlin("jvm") version "2.1.20"
    kotlin("plugin.serialization") version "2.1.20"
    id("io.ktor.plugin") version "3.1.1"
    application
}

group = "com.devsocial.server"
version = "0.2.0"

application {
    mainClass.set("com.devsocial.server.ApplicationKt")
}

dependencies {
    implementation("io.ktor:ktor-server-core-jvm:3.1.1")
    implementation("io.ktor:ktor-server-netty-jvm:3.1.1")
    implementation("io.ktor:ktor-server-auth-jvm:3.1.1")
    implementation("io.ktor:ktor-server-auth-jwt-jvm:3.1.1")
    implementation("io.ktor:ktor-server-websockets-jvm:3.1.1")
    implementation("io.ktor:ktor-server-content-negotiation-jvm:3.1.1")
    implementation("io.ktor:ktor-serialization-kotlinx-json-jvm:3.1.1")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.0")
    implementation("org.postgresql:postgresql:42.7.5")
    implementation("org.mindrot:jbcrypt:0.4")
    implementation("ch.qos.logback:logback-classic:1.5.16")
}
