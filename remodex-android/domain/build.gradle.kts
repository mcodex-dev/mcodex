import java.io.File

plugins {
    alias(libs.plugins.jetbrains.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    jvmToolchain(17)
}

val forbiddenImportPrefixes = listOf(
    "import android.",
    "import androidx.",
    "import okhttp3.",
    "import androidx.compose.",
    "import androidx.room."
)

val verifyPureKotlinDomain by tasks.registering {
    group = "verification"
    description = "Fails if domain imports Android, Compose, Room, or OkHttp types."

    doLast {
        val kotlinFiles = fileTree("src/main/kotlin") { include("**/*.kt") }.files
        val violations = mutableListOf<String>()

        kotlinFiles.forEach { file: File ->
            file.readLines().forEachIndexed { index, line ->
                val trimmed = line.trimStart()
                if (forbiddenImportPrefixes.any(trimmed::startsWith)) {
                    violations += "${file.relativeTo(projectDir)}:${index + 1}: $trimmed"
                }
            }
        }

        if (violations.isNotEmpty()) {
            error(
                buildString {
                    appendLine("Forbidden imports detected in domain module:")
                    violations.forEach(::appendLine)
                }
            )
        }
    }
}

tasks.named("compileKotlin").configure {
    dependsOn(verifyPureKotlinDomain)
}

tasks.named("check").configure {
    dependsOn(verifyPureKotlinDomain)
}

dependencies {
    implementation(project(":core-model"))
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.kotlinx.serialization.json)
}
