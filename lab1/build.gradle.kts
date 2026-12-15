plugins {
    java
}

repositories {
    mavenCentral()
}

sourceSets {
    main {
        java.srcDirs("src")
    }
}

tasks.register<JavaExec>("bench") {
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass = "lab1.Main"
    args = listOf(
        (project.findProperty("mode") ?: "baseline").toString(),
        (project.findProperty("threads") ?: "1").toString()
    )
}

tasks.register<JavaExec>("stress") {
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass = "lab1.Stress"
    args = listOf((project.findProperty("mode") ?: "baseline").toString())
}
