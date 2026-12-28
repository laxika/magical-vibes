dependencies {
    testImplementation(project(":magical-vibes-application"))
    testImplementation(project(":magical-vibes-card"))
    testImplementation(project(":magical-vibes-engine"))
    testImplementation(project(":magical-vibes-webservice"))
    testImplementation(testFixtures(project(":magical-vibes-engine")))
    testImplementation("org.springframework.boot:spring-boot-starter")
    testImplementation("org.springframework.boot:spring-boot-starter-jackson")
    testImplementation("org.springframework.boot:spring-boot-starter-websocket")
    // The version of the client's own playwright, so that both use one downloaded browser
    testImplementation("com.microsoft.playwright:playwright:1.62.0")
}

group = "com.magicalvibes"
version = "1.0.0-SNAPSHOT"

// `gradlew test` only compiles the scenarios. Its class path is empty, as the application's jar on it would build the client.
tasks.named<Test>("test") {
    dependsOn("testClasses")
    testClassesDirs = files()
    classpath = files()
}

val installBrowser = tasks.register<JavaExec>("installBrowser") {
    description = "Downloads the browser the scenarios run in, unless it is there already"
    // Not the whole test class path: that holds the application's jar, and with it the client's build
    classpath = configurations.detachedConfiguration(
        dependencies.create("com.microsoft.playwright:playwright:1.62.0")
    )
    mainClass.set("com.microsoft.playwright.CLI")
    args("install", "--only-shell", "chromium")
    if (System.getenv("CI") != null) {
        args("--with-deps")
    }
}

tasks.register<Test>("e2eTest") {
    group = "verification"
    description = "Plays the end-to-end scenarios: the real client in a browser against the real server"
    dependsOn(installBrowser)
    val testSources = sourceSets["test"]
    testClassesDirs = testSources.output.classesDirs
    classpath = testSources.runtimeClasspath
    // Each JVM starts a server and a browser of its own, which only pays on a machine with cores to spare
    maxParallelForks = (Runtime.getRuntime().availableProcessors() / 8).coerceIn(1, 4)
    environment("PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD", "1")
    val failures = layout.buildDirectory.dir("e2e-failures")
    systemProperty("e2e.failures-dir", failures.get().asFile.absolutePath)
    // The traces of the last run only
    val failuresDirectory = failures.get().asFile
    doFirst { failuresDirectory.deleteRecursively() }
}
