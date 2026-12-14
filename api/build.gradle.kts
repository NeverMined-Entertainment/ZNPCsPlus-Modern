plugins {
    id("buildlogic.java-17")
    `maven-publish`
}

java {
    withSourcesJar()
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 8
}

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/") // Paper API
}

dependencies {
    compileOnly(libs.paper.get1().get9())
    compileOnly(libs.annotations)
}

publishing {
    repositories {
        maven {
            url = uri("https://git.bigteam.pw/api/v4/projects/322/packages/maven")
            credentials(HttpHeaderCredentials::class) {
                name = "Deploy-Token"
                value = findProperty("gitLabPrivateToken") as String?
            }
            authentication {
                create("header", HttpHeaderAuthentication::class)
            }
        }
    }

    publications {
        create<MavenPublication>("maven") {
            groupId = project.group.toString()
            artifactId = "znpcsplus-api"
            version = project.version.toString()

            from(components["java"])
        }
    }
}
