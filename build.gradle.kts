buildscript {
    repositories {
        google()
        mavenCentral()
    }
    dependencies {
        classpath("com.android.tools.build:gradle:8.4.0")
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.5.0")
        classpath("io.gitlab.arturbosch.detekt:detekt-gradle-plugin:1.23.4")
    }
}

tasks.register("clean") {
    doLast {
        rootProject.buildDir.deleteRecursively()
    }
}
