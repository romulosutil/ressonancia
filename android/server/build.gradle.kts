plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
    application
}
java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
dependencies {
    implementation(project(":core"))
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)
}
application { mainClass.set("br.com.ressonancia.server.RemoteServerKt") }
tasks.named<Sync>("installDist") {
    providers.gradleProperty("serverInstallDir").orNull?.let { destinationDir = rootProject.file(it) }
}
tasks.test { testLogging { events("passed", "failed", "skipped") } }
