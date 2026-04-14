import org.bezsahara.jsonlan.core.InconsistentFieldPolicy

plugins {
    kotlin("jvm") version "2.3.20"
    kotlin("plugin.serialization") version "2.3.20"
    id("org.bezsahara.jsonlan") version "1.0.3"
    id("com.gradleup.shadow") version "9.4.1"
    application
}

application {
    mainClass = "org.bezsahara.kittychat.MainKt"
}

jsonLan {
    language("en", project.layout.projectDirectory.file("src/main/resources/lang/en.json"))
    language("uk", project.layout.projectDirectory.file("src/main/resources/lang/uk.json"))
    language("ru", project.layout.projectDirectory.file("src/main/resources/lang/ru.json"))
    outputDirectory.set(project.layout.projectDirectory.dir("generated"))
    inconsistentFieldPolicy.set(InconsistentFieldPolicy.GENERATE_ERROR_MEMBERS)
}

group = "org.bezsahara"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
    mavenLocal()
}

dependencies {
    testImplementation(kotlin("test"))
    // Source: https://mvnrepository.com/artifact/org.xerial/sqlite-jdbc
    implementation("org.xerial:sqlite-jdbc:3.51.3.0")
    implementation("org.bezsahara:kittybot:2.1.4")
    implementation("org.bezsahara:kittybot-client:2.1.4")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")

    val ktorVersion = "3.4.2"

    implementation("io.ktor:ktor-client-core:$ktorVersion")
    implementation("io.ktor:ktor-client-cio:$ktorVersion")
    implementation("io.ktor:ktor-client-content-negotiation:$ktorVersion")
    implementation("io.ktor:ktor-serialization-kotlinx-json:$ktorVersion")
    testImplementation("io.ktor:ktor-client-mock:$ktorVersion")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
//    implementation("com.aallam.openai:openai-client:4.1.0")
}

kotlin {
    jvmToolchain(25)
    compilerOptions {
        freeCompilerArgs.add("-Xcontext-parameters")
    }
}

tasks.withType<JavaExec>().configureEach {
    systemProperty("prop", project.layout.projectDirectory.file("app.properties").asFile.absolutePath)
}

tasks.test {
    useJUnitPlatform()
}
