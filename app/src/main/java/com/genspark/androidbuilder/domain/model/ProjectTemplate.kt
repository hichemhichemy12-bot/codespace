package com.genspark.androidbuilder.domain.model

/**
 * The template chosen by the user when creating a new project.
 *
 * A template generates a complete Gradle Android project layout that Android
 * Studio can open without further configuration.
 */
enum class ProjectTemplate(val display: String, val description: String) {
    BASIC_ACTIVITY("Basic Activity", "Single MainActivity, Material 3 theme, no Compose."),
    COMPOSE_EMPTY("Compose - Empty", "Compose-only project with a Material 3 theme."),
    COMPOSE_NAVIGATION("Compose + Navigation", "Compose with a typed bottom navigation graph."),
    LIBRARY_MODULE("Android Library", "Library module exposing a public API."),
}

/** The user-selected parameters that fully describe a new project. */
data class NewProjectSpec(
    val name: String,
    val packageName: String,
    val template: ProjectTemplate,
    val description: String,
    val minSdk: Int,
    val targetSdk: Int,
    val pushToGitHub: Boolean,
    val createCodespace: Boolean,
)
