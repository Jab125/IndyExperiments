plugins {
    id("java")
}

group = "dev.jab125"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencies {
    testImplementation(platform("org.junit:junit-bom:6.0.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}

tasks.register("postProcessClasses") {
    dependsOn(tasks.classes)
    doLast {
        val classesDirs = sourceSets.main.get().output.classesDirs
        classesDirs.forEach { classesDir ->
            if (classesDir.exists()) {
                fileTree(classesDir).matching { include("**/*.class") }.forEach { classFile ->
                    dev.jab125.postprocess.ClassPostProcessor.processClass(classFile.toPath())
                }
            }
        }
    }
}

tasks.classes {
    finalizedBy(tasks.named("postProcessClasses"))
}


tasks.jar {
    dependsOn(tasks.named("postProcessClasses"))
}