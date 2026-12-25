import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.kotlinSerialization)
    application
}

java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
    }
}

application {
    mainClass.set("com.codexrakib.webscraping.server.ApplicationKt")
}

dependencies {
    implementation(project(":shared"))
    implementation(libs.jsoup)
    implementation(libs.logback.classic)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.ktor.server.core)
    implementation(libs.ktor.server.netty)
    implementation(libs.ktor.server.content.negotiation)
    implementation(libs.ktor.server.cors)
    implementation(libs.ktor.serialization.kotlinx.json)
    testImplementation(libs.kotlin.test)
}

tasks.withType<AbstractCopyTask>().configureEach {
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
}

tasks.named<CreateStartScripts>("startScripts") {
    doLast {
        windowsScript.writeText(
            windowsScript.readText().replace(Regex("""set CLASSPATH=.*""")) {
                "set CLASSPATH=%APP_HOME%\\lib\\*"
            }
        )
        unixScript.writeText(
            unixScript.readText().replace(Regex("""CLASSPATH=.*""")) {
                "CLASSPATH=\$APP_HOME/lib/*"
            }
        )
    }
}
