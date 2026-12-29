import org.jetbrains.kotlin.gradle.dsl.KotlinVersion
import org.w3c.dom.Element

plugins {
    id("com.android.library")
    id("maven-publish")
}

android {
    namespace = "com.loyltworks.cricketgame"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    // All resources of the game start with this, so they never clash with the resources of an app.
    resourcePrefix = "cricket_"

    defaultConfig {
        minSdk = 24
        consumerProguardFiles("consumer-rules.pro")

        // An app that uses this library needs at least this compileSdk.
        aarMetadata {
            minCompileSdk = 34
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        viewBinding = true
    }

    // JitPack publishes the release version, together with its source code.
    publishing {
        singleVariant("release") {
            withSourcesJar()
        }
    }
}

// Kotlin 2.0 level, so apps with an older Kotlin version can use the library too.
kotlin {
    compilerOptions {
        languageVersion.set(KotlinVersion.KOTLIN_2_0)
        apiVersion.set(KotlinVersion.KOTLIN_2_0)
    }
}

// The Kotlin standard library that an app gets together with this library.
val kotlinStdlibVersion = "2.0.21"

// These versions are not the newest on purpose: newer ones do not work in older projects.
dependencies {
    api("org.jetbrains.kotlin:kotlin-stdlib:$kotlinStdlibVersion")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.activity:activity:1.9.3")
    implementation("androidx.fragment:fragment-ktx:1.8.5")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-livedata-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7")
    implementation("androidx.navigation:navigation-fragment-ktx:2.8.5")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    testImplementation("junit:junit:4.13.2")
}

// JitPack sets GROUP, ARTIFACT and VERSION. The other values are only for a build on your computer.
publishing {
    publications {
        register<MavenPublication>("release") {
            groupId = System.getenv("GROUP") ?: "com.loyltworks"
            artifactId = System.getenv("ARTIFACT") ?: "CricketGame"
            version = System.getenv("VERSION") ?: "1.0.3"

            afterEvaluate {
                from(components["release"])
            }

            // The Android plugin can add its own, newer Kotlin version to the published file.
            // Apps with an older Kotlin cannot read it, so the version is changed back here.
            pom.withXml {
                val dependencies = asElement().getElementsByTagName("dependency")
                for (index in 0 until dependencies.length) {
                    val dependency = dependencies.item(index) as Element
                    val name = dependency.getElementsByTagName("artifactId").item(0).textContent
                    if (name == "kotlin-stdlib") {
                        val version = dependency.getElementsByTagName("version").item(0)
                        version.textContent = kotlinStdlibVersion
                    }
                }
            }
        }
    }
}

// Without this extra file, every app uses the versions of the file above (the POM).
tasks.withType<GenerateModuleMetadata>().configureEach {
    enabled = false
}
