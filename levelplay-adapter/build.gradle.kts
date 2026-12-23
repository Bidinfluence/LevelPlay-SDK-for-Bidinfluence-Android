import org.gradle.plugins.signing.Sign

plugins {
    id("com.android.library")
    id("maven-publish")
    id("signing")
}

android {
    namespace = "com.ironsource.adapters.custom.bidinfluence"
    compileSdk = 36

    defaultConfig {
        minSdk = 24
        consumerProguardFiles("consumer-rules.pro")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    publishing {
        singleVariant("release")
    }
}

dependencies {
    implementation(libs.bidinfluence.sdk.full.video)
    implementation(libs.unity.mediation.sdk)
    implementation(libs.jetbrains.annotations)
    testImplementation(libs.junit)
}

val adapterVersion = libs.versions.levelplay.adapter.get()

afterEvaluate {
    publishing {
        publications {
            create<MavenPublication>("release") {
                groupId = "com.bidinfluence"
                artifactId = "levelplay-bidinfluence-adapter"
                version = adapterVersion

                from(components["release"])

                pom {
                    name.set("LevelPlay Bidinfluence Adapter")
                    description.set("IronSource LevelPlay custom-network adapter for native Bidinfluence Android SDK.")
                    url.set("https://github.com/Bidinfluence/LevelPlay-SDK-for-Bidinfluence-Android")

                    licenses {
                        license {
                            name.set("MIT License")
                            url.set("https://github.com/Bidinfluence/LevelPlay-SDK-for-Bidinfluence-Android/blob/main/LICENSE")
                        }
                    }

                    developers {
                        developer {
                            id.set("bidinfluence-team")
                            name.set("Bidinfluence Team")
                            email.set("dev@bidinfluence.com")
                            organization.set("Bidinfluence")
                            organizationUrl.set("https://bidinfluence.com")
                        }
                    }

                    scm {
                            connection.set("scm:git:git://github.com/Bidinfluence/LevelPlay-SDK-for-Bidinfluence-Android.git")
                            developerConnection.set("scm:git:ssh://github.com/Bidinfluence/LevelPlay-SDK-for-Bidinfluence-Android.git")
                            url.set("https://github.com/Bidinfluence/LevelPlay-SDK-for-Bidinfluence-Android")
                    }
                }
            }
        }
    }
}

signing {
    useGpgCmd()
}

tasks.withType<Sign>().configureEach {
    onlyIf { System.getenv("BIDINFLUENCE_REQUIRE_SIGNING")?.equals("true", ignoreCase = true) == true }
}

afterEvaluate {
    publishing.publications.findByName("release")?.let { signing.sign(it) }
}
