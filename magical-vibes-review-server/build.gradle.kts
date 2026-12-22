apply(plugin = "org.springframework.boot")

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-jackson")
    // Plain libraries instead of starters: every run has its own database, so there is no single one to auto-configure.
    implementation("org.springframework:spring-jdbc")
    implementation("com.zaxxer:HikariCP")
    implementation("org.liquibase:liquibase-core")
    runtimeOnly("org.xerial:sqlite-jdbc:3.47.1.0")
    testImplementation("org.springframework.boot:spring-boot-starter-test")
}

tasks.named<JavaExec>("bootRun") {
    workingDir = rootProject.projectDir
}
