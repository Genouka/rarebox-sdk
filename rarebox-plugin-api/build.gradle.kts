plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
    `java-library`
    `maven-publish`
    `signing`
}

group = "top.genouka"
version = libs.versions.sdk.get()

val javadocJar by tasks.registering(Jar::class) {
    archiveClassifier.set("javadoc")
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
    withSourcesJar()
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    api(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            from(components["java"])
            artifact(javadocJar)
            artifactId = "rarebox-plugin-api"
            pom {
                name.set("RareBox Plugin API")
                description.set("RareBox plugin manifest and capability contract")
                url.set("https://github.com/Genouka/rarebox-sdk")
                licenses {
                    license {
                        name.set("PolyForm Noncommercial License 1.0.0")
                        url.set("https://polyformproject.org/licenses/noncommercial/1.0.0/")
                    }
                    license {
                        name.set("PolyForm Perimeter License 1.0.1")
                        url.set("https://polyformproject.org/licenses/perimeter/1.0.1/")
                    }
                }
                developers {
                    developer {
                        id.set("Genouka")
                        name.set("秋冥散雨_Genouka")
                        email.set("master@genouka.top")
                        url.set("https://github.com/Genouka")
                    }
                }
                scm {
                    url.set("https://github.com/Genouka/rarebox-sdk")
                    connection.set("scm:git:https://github.com/Genouka/rarebox-sdk.git")
                    developerConnection.set("scm:git:ssh://git@github.com/Genouka/rarebox-sdk.git")
                }
            }
        }
    }
    repositories {
        rareMavenRepository(project)
    }
}

signing {
    val signingKey = providers.gradleProperty("signingKey")
        .orElse(providers.environmentVariable("SIGNING_KEY"))
    val signingPassword = providers.gradleProperty("signingPassword")
        .orElse(providers.environmentVariable("SIGNING_PASSWORD"))
    if (signingKey.isPresent && signingPassword.isPresent) {
        useInMemoryPgpKeys(signingKey.get(), signingPassword.get())
        sign(publishing.publications)
    }
}

fun rareMavenRepository(project: Project) {
    project.publishing.repositories.maven {
        name = "RareMaven"
        val mavenUrl = project.providers.gradleProperty("rareMavenUrl")
            .orElse(project.providers.environmentVariable("RARE_MAVEN_URL"))
            .orElse("https://maven.example.invalid/releases")
        url = project.uri(mavenUrl.get())
        val mavenUser = project.providers.gradleProperty("rareMavenUsername")
            .orElse(project.providers.environmentVariable("RARE_MAVEN_USERNAME"))
        val mavenPassword = project.providers.gradleProperty("rareMavenPassword")
            .orElse(project.providers.environmentVariable("RARE_MAVEN_PASSWORD"))
        if (mavenUser.isPresent && mavenPassword.isPresent) {
            credentials {
                username = mavenUser.get()
                password = mavenPassword.get()
            }
        }
    }
}
