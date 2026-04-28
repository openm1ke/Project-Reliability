plugins {
    id("java")
    id("checkstyle")
    id("pmd")
    id("org.springframework.boot") version "3.4.4"
    id("io.spring.dependency-management") version "1.1.7"
}

group = "ru.school21"
version = "0.0.1-SNAPSHOT"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

repositories {
    mavenCentral()
}

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-aop")
    implementation("org.springframework.boot:spring-boot-starter-cache")
    implementation("org.springframework.retry:spring-retry")
    implementation("com.github.ben-manes.caffeine:caffeine:3.1.8")
    implementation("io.github.resilience4j:resilience4j-spring-boot3:2.2.0")
    implementation("org.wiremock:wiremock-standalone:3.13.2")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

tasks.withType<Javadoc>().configureEach {
    options.encoding = "UTF-8"
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}

checkstyle {
    toolVersion = "10.17.0"
    val checkstyleToolJar = configurations.named("checkstyle").get().filter {
        it.name.startsWith("checkstyle-")
    }.singleFile
    config = resources.text.fromArchiveEntry(
            checkstyleToolJar,
            "google_checks.xml"
    )
}

pmd {
    toolVersion = "7.3.0"
}
