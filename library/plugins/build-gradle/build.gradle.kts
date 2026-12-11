import com.vanniktech.maven.publish.GradlePlugin
import com.vanniktech.maven.publish.JavadocJar
import com.vanniktech.maven.publish.SourcesJar

plugins {
    `kotlin-dsl`
    `java-gradle-plugin`
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.dokka)
    alias(libs.plugins.gradle.maven.publish.plugin)
}

// -------------------
// Informations
// -------------------

val description = "a gradle build file plugin that provides common functions for kmp libraries"

// Module
val artifactId = "plugins-build-gradle"
val artifactId2 = "plugins-publish-gradle"

// Library
val libraryName = "kmp-devtools"
val libraryDescription = "$libraryName - $artifactId module - $description"
val groupID = "io.github.mflisar.kmpdevtools"
val release = 2025
val github = "https://github.com/MFlisar/kmp-devtools"
val license = "Apache License 2.0"
val licenseUrl = "$github/blob/main/LICENSE"

// -------------------
// Plugins
// -------------------

gradlePlugin {
    plugins {
        create("buildPlugin") {
            id = "$groupID.$artifactId"
            implementationClass = "com.michaelflisar.kmpdevtools.BuildFilePlugin"
        }
        create("publishPlugin") {
            id = "$groupID.$artifactId2"
            implementationClass = "com.michaelflisar.kmpdevtools.PublishPlugin"
        }
        isAutomatedPublishing = true
    }
}

dependencies {

    implementation(libs.gradle.maven.publish.plugin)
    implementation(libs.play.publisher)
    implementation(libs.kotlin.gradle.plugin)
    implementation(libs.android.build.tools)
    implementation(libs.android.library)
    implementation(libs.compose)
    implementation(libs.kotlin.compose)
    implementation(libs.launch4j)
    implementation(libs.buildkonfig.plugin)
    implementation(libs.buildkonfig.compiler)
    implementation(libs.dokka)

    implementation(deps.yaml)
    implementation(libs.kotlinx.serialization.json)

    implementation(gradleApi())
    implementation(gradleKotlinDsl())

    implementation("com.android.built-in-kotlin:com.android.built-in-kotlin.gradle.plugin:9.1.0")
    implementation("com.android.library:com.android.library.gradle.plugin:9.1.0")
    implementation("com.android.kotlin.multiplatform.library:com.android.kotlin.multiplatform.library.gradle.plugin:9.1.0")

    api(project(":library:core"))

    testImplementation(kotlin("test"))
}

tasks.test {
    useJUnitPlatform()
}

mavenPublishing {

    configure(
        GradlePlugin(
            javadocJar = JavadocJar.Dokka("dokkaGeneratePublicationHtml"),
            sourcesJar = SourcesJar.Sources()
        )
    )

    coordinates(
        groupId = groupID,
        artifactId = artifactId,
        version = System.getenv("TAG") ?: "LOCAL-SNAPSHOT"
    )

    pom {
        name.set(libraryName)
        description.set(libraryDescription)
        inceptionYear.set("$release")
        url.set(github)

        licenses {
            license {
                name.set(license)
                url.set(licenseUrl)
            }
        }

        developers {
            developer {
                id.set("mflisar")
                name.set("Michael Flisar")
                email.set("mflisar.development@gmail.com")
            }
        }

        scm {
            url.set(github)
        }
    }

    // Configure the explicitly selected publishing destination.
    if (System.getenv("PUBLISH_TARGET") != "github")
        publishToMavenCentral(true)

    // Enable GPG signing for all publications
    if (System.getenv("CI")?.toBoolean() == true && System.getenv("PUBLISH_TARGET") != "github")
        signAllPublications()
}

if (System.getenv("PUBLISH_TARGET") == "github") {
    publishing.repositories.maven {
        name = "GitHub"
        url = layout.buildDirectory.dir("maven-repo").get().asFile.toURI()
    }
}