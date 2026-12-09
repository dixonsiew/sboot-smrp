plugins {
	java
	id("org.springframework.boot") version "4.2.0"
	id("io.spring.dependency-management") version "1.1.7"
}

group = "org.smrp"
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
	implementation("org.springframework.boot:spring-boot-starter")
	implementation("org.springframework.boot:spring-boot-starter-webflux")
	implementation("org.springdoc:springdoc-openapi-starter-webflux-ui:3.2.1")
	implementation("org.springframework.boot:spring-boot-starter-data-r2dbc")
	implementation("org.springframework.boot:spring-boot-starter-data-mongodb-reactive")
	implementation("org.springframework.boot:spring-boot-starter-security")
	implementation("org.springframework.kafka:spring-kafka")
	implementation("org.springframework.boot:spring-boot-starter-kafka")
	implementation("io.r2dbc:r2dbc-pool")
	implementation("org.mindrot:jbcrypt:0.4")
	implementation("org.apache.poi:poi-ooxml:5.5.1")
	implementation("com.github.luben:zstd-jni:1.6.0-1")
	implementation("jakarta.xml.bind:jakarta.xml.bind-api:4.0.5")
	implementation("org.glassfish.jaxb:jaxb-runtime:4.0.9")
	compileOnly("io.jsonwebtoken:jjwt-api:0.13.0")
	runtimeOnly("org.postgresql:r2dbc-postgresql")
	runtimeOnly("io.jsonwebtoken:jjwt-impl:0.13.0")
	runtimeOnly("io.jsonwebtoken:jjwt-jackson:0.13.0")
	testImplementation("org.springframework.boot:spring-boot-starter-test")
	testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<Test> {
	useJUnitPlatform()
}
