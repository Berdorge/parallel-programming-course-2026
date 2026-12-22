plugins {
    java
}

sourceSets.main {
    java.setSrcDirs(listOf("student-java/src"))
    java.destinationDirectory.set(file("student-java/out"))
}

tasks.register<JavaExec>("run") {
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass = "lab2.Main"
}

tasks.register<JavaExec>("stress") {
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass = "lab2.Stress"
}

tasks.register<JavaExec>("ministress") {
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass = "lab2.MiniStress"
}
