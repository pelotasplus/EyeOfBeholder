plugins {
    alias(libs.plugins.kotlinJvm)
}

dependencies {
    testImplementation(libs.kotlin.test)
}

// Not `run`: a bare `./gradlew run` runs every project's `run`, and staging
// is not something to do on the way to starting the game.
tasks.register<JavaExec>("stage") {
    group = "game data"
    description = "Stages the games' data where the app reads it; see the README's \"Getting the game data\"."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("pl.pelotasplus.eyeofbeholder.gamedata.StageGamesKt")
    // the paths a person types are relative to the checkout, not to this module
    workingDir = rootDir
}
