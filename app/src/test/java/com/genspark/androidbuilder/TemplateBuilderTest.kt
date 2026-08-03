package com.genspark.androidbuilder

import com.genspark.androidbuilder.data.template.AndroidProjectBuilder
import com.genspark.androidbuilder.domain.model.NewProjectSpec
import com.genspark.androidbuilder.domain.model.ProjectTemplate
import org.junit.Assert.assertTrue
import org.junit.Test

class TemplateBuilderTest {

    @Test
    fun composeEmptyTemplateGeneratesAndroidProjectFiles() {
        val spec = NewProjectSpec(
            name = "SampleApp",
            packageName = "com.example.sample",
            template = ProjectTemplate.COMPOSE_EMPTY,
            description = "Test sample",
            minSdk = 24,
            targetSdk = 34,
            pushToGitHub = false,
            createCodespace = false,
        )
        val files = AndroidProjectBuilder.build(spec)
        val paths = files.map { it.path }.toSet()

        assertTrue("settings.gradle.kts missing", "settings.gradle.kts" in paths)
        assertTrue("Top-level build.gradle.kts missing", "build.gradle.kts" in paths)
        assertTrue("App module build.gradle.kts missing", "app/build.gradle.kts" in paths)
        assertTrue("AndroidManifest.xml missing", "app/src/main/AndroidManifest.xml" in paths)
        assertTrue(
            "Activity source missing",
            files.any { it.path.startsWith("app/src/main/java/") && it.path.endsWith("MainActivity.kt") }
        )
    }

    @Test
    fun libraryTemplateOmitsActivity() {
        val spec = NewProjectSpec(
            name = "SampleLib",
            packageName = "com.example.samplelib",
            template = ProjectTemplate.LIBRARY_MODULE,
            description = "Test sample lib",
            minSdk = 24,
            targetSdk = 34,
            pushToGitHub = false,
            createCodespace = false,
        )
        val files = AndroidProjectBuilder.build(spec)
        assertTrue(
            "Library template should NOT include MainActivity",
            files.none { it.path.endsWith("MainActivity.kt") }
        )
    }
}
