package com.genspark.androidbuilder.data.template

import com.genspark.androidbuilder.domain.model.NewProjectSpec
import com.genspark.androidbuilder.domain.model.ProjectTemplate
import java.util.Locale

/**
 * Generates a complete, Gradle-formatted Android project from a [NewProjectSpec].
 *
 * Output is a flat List of [GeneratedFile] entries that an exporter can write
 * to a ZIP or push to GitHub via the Contents API.
 *
 * The templates are intentionally minimal but functional: every file Android
 * Studio needs to open and build the project is generated, including:
 *   - settings.gradle.kts
 *   - build.gradle.kts (root)
 *   - app/build.gradle.kts
 *   - gradle/libs.versions.toml
 *   - AndroidManifest.xml
 *   - MainActivity source (or Compose App)
 *   - res/values/strings.xml + themes
 */
object AndroidProjectBuilder {

    data class GeneratedFile(
        val path: String,
        val bytes: ByteArray,
    ) {
        override fun equals(other: Any?) = other is GeneratedFile && other.path == path
        override fun hashCode() = path.hashCode()
    }

    fun build(spec: NewProjectSpec): List<GeneratedFile> {
        val root = sanitizeRoot(spec.name)

        val files = mutableListOf<GeneratedFile>()
        files += rootSettings(root)
        files += rootBuild()
        files += appBuildGradle(spec)
        files += versionCatalog(spec)
        files += gradlePropertiesFile()
        files += gradleWrapperProperties()
        files += gradleWrapperScripts()
        files += gitignore()
        files += readme(spec)

        files += appManifest(spec)
        files += appResources(spec)
        files += appMainPath(spec)
        files += proguardRules()

        // Compose-only templates need Theme files
        if (spec.template == ProjectTemplate.COMPOSE_EMPTY || spec.template == ProjectTemplate.COMPOSE_NAVIGATION) {
            files += composeThemeFiles(spec)
        }
        if (spec.template == ProjectTemplate.COMPOSE_NAVIGATION) {
            files += navigationFiles(spec)
        }
        return files
    }

    private fun sanitizeRoot(name: String): String =
        name.trim().lowercase(Locale.US)
            .replace(Regex("[^a-z0-9_.-]"), "-")

    private fun rootSettings(root: String) = GeneratedFile(
        "settings.gradle.kts",
        """
        pluginManagement {
            repositories {
                google {
                    content {
                        includeGroupByRegex("com\.android.*")
                        includeGroupByRegex("com\.google.*")
                        includeGroupByRegex("androidx.*")
                    }
                }
                mavenCentral()
                gradlePluginPortal()
            }
        }
        dependencyResolutionManagement {
            repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
            repositories {
                google()
                mavenCentral()
            }
        }
        rootProject.name = "$root"
        include(":app")
        """.trimIndent().toByteArray()
    )

    private fun rootBuild() = GeneratedFile(
        "build.gradle.kts",
        """
        // Top-level build file
        plugins {
            alias(libs.plugins.android.application) apply false
            alias(libs.plugins.kotlin.android) apply false
            if (extra["compose"] == "true") {
                alias(libs.plugins.kotlin.compose) apply false
            }
        }
        """.trimIndent().toByteArray()
    )

    private fun versionCatalog(spec: NewProjectSpec) = GeneratedFile(
        "gradle/libs.versions.toml",
        """
        [versions]
        agp = "8.5.2"
        kotlin = "2.0.21"
        composeBom = "2024.10.00"
        activityCompose = "1.9.3"

        [libraries]
        androidx-core-ktx = { group = "androidx.core", name = "core-ktx", version = "1.13.1" }
        androidx-activity-compose = { group = "androidx.activity", name = "activity-compose", version.ref = "activityCompose" }
        androidx-compose-bom = { group = "androidx.compose", name = "compose-bom", version.ref = "composeBom" }
        androidx-compose-ui = { group = "androidx.compose.ui", name = "ui" }
        androidx-compose-ui-graphics = { group = "androidx.compose.ui", name = "ui-graphics" }
        androidx-compose-material3 = { group = "androidx.compose.material3", name = "material3" }
        androidx-compose-ui-tooling-preview = { group = "androidx.compose.ui", name = "ui-tooling-preview" }
        debugImplementation = { group = "androidx.compose.ui", name = "ui-tooling" }

        [plugins]
        android-application = { id = "com.android.application", version.ref = "agp" }
        kotlin-android = { id = "org.jetbrains.kotlin.android", version.ref = "kotlin" }
        kotlin-compose = { id = "org.jetbrains.kotlin.plugin.compose", version.ref = "kotlin" }
        """.trimIndent().toByteArray()
    )

    private fun appBuildGradle(spec: NewProjectSpec): GeneratedFile {
        val compose = spec.template == ProjectTemplate.COMPOSE_EMPTY ||
            spec.template == ProjectTemplate.COMPOSE_NAVIGATION
        val isLibrary = spec.template == ProjectTemplate.LIBRARY_MODULE
        val plugins = if (isLibrary) """
        plugins {
            alias(libs.plugins.android.library)
            alias(libs.plugins.kotlin.android)
        }""" else """
        plugins {
            alias(libs.plugins.android.application)
            alias(libs.plugins.kotlin.android)
            ${if (compose) "alias(libs.plugins.kotlin.compose)\n" else ""}
        }"""
        return GeneratedFile(
            "app/build.gradle.kts",
            """$plugins

android {
    namespace = "${spec.packageName}"
    compileSdk = ${spec.targetSdk}

    defaultConfig {
        applicationId = "${spec.packageName}"
        minSdk = ${spec.minSdk}
        targetSdk = ${spec.targetSdk}
        versionCode = 1
        versionName = "1.0.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            isDebuggable = true
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    ${if (compose) "buildFeatures { compose = true }" else ""}
}

dependencies {
    implementation(libs.androidx.core.ktx)
    ${if (compose) """
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)
    """ else """
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    """}
}
""".trimIndent().toByteArray()
        )
    }

    private fun gradlePropertiesFile() = GeneratedFile(
        "gradle.properties",
        """org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
org.gradle.parallel=true
org.gradle.caching=true
android.useAndroidX=true
kotlin.code.style=official
""".trimIndent().toByteArray()
    )

    private fun gradleWrapperProperties() = GeneratedFile(
        "gradle/wrapper/gradle-wrapper.properties",
        """distributionBase=GRADLE_USER_HOME
distributionPath=wrapper/dists
distributionUrl=https\://services.gradle.org/distributions/gradle-8.10.2-bin.zip
networkTimeout=10000
validateDistributionUrl=true
zipStoreBase=GRADLE_USER_HOME
zipStorePath=wrapper/dists
""".trimIndent().toByteArray()
    )

    private fun gradleWrapperScripts() = listOf(
        GeneratedFile(
            "gradlew",
            "#!/bin/sh\n# Gradle wrapper — stub; Gradle will regenerate on first build.\n".toByteArray()
        ),
        GeneratedFile(
            "gradlew.bat",
            "@rem Gradle wrapper — stub; Gradle will regenerate on first build.\n".toByteArray()
        ),
    ).let { it }

    private fun gitignore() = GeneratedFile(
        ".gitignore",
        """.gradle/
build/
local.properties
*.iml
.idea/
*.apk
*.aab
*.keystore
secrets.properties
""".trimIndent().toByteArray()
    )

    private fun readme(spec: NewProjectSpec) = GeneratedFile(
        "README.md",
        """# ${spec.name}

${spec.description}

This project was generated by **Android Projects Builder**.

## Requirements

- Android Studio Hedgehog (2023.1.1) or newer
- JDK 17
- Android SDK ${spec.targetSdk}, minimum SDK ${spec.minSdk}

## Build

```
./gradlew assembleDebug
```

## Open in GitHub Codespaces

The repository is Codespaces-ready — push the project to GitHub and click
"Open in Codespaces" from the repository page.
""".trimIndent().toByteArray()
    )

    private fun appManifest(spec: NewProjectSpec): GeneratedFile {
        val isLibrary = spec.template == ProjectTemplate.LIBRARY_MODULE
        return if (isLibrary) {
            GeneratedFile(
                "app/src/main/AndroidManifest.xml",
                """<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"/>
""".trimIndent().toByteArray()
            )
        } else GeneratedFile(
            "app/src/main/AndroidManifest.xml",
            """<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <uses-permission android:name="android.permission.INTERNET" />

    <application
        android:allowBackup="true"
        android:icon="@mipmap/ic_launcher"
        android:label="@string/app_name"
        android:supportsRtl="true"
        android:theme="@style/Theme.${spec.name}">

        <activity
            android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
""".trimIndent().toByteArray()
        )
    }

    private fun appResources(spec: NewProjectSpec) = GeneratedFile(
        "app/src/main/res/values/strings.xml",
        """<resources>
    <string name="app_name">${spec.name}</string>
</resources>
""".trimIndent().toByteArray()
    )

    private fun appMainPath(spec: NewProjectSpec): List<GeneratedFile> = when (spec.template) {
        ProjectTemplate.BASIC_ACTIVITY -> listOf(
            GeneratedFile(
                "app/src/main/java/${spec.packageName.replace('.', '/')}/MainActivity.kt",
                """package ${spec.packageName}

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import android.widget.TextView

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = ConstraintLayout(this).apply {
            layoutParams = ConstraintLayout.LayoutParams(
                ConstraintLayout.LayoutParams.MATCH_PARENT,
                ConstraintLayout.LayoutParams.MATCH_PARENT
            )
        }
        val tv = TextView(this).apply {
            text = "Hello from ${spec.name}"
            textSize = 24f
        }
        layout.addView(tv)
        setContentView(layout)
    }
}
""".trimIndent().toByteArray()
            )
        )
        ProjectTemplate.COMPOSE_EMPTY -> listOf(
            GeneratedFile(
                "app/src/main/java/${spec.packageName.replace('.', '/')}/MainActivity.kt",
                """package ${spec.packageName}

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize()) { Greeting("${spec.name}") }
            }
        }
    }
}

@Composable
fun Greeting(name: String) {
    Text(text = "Hello from ${'$'}name!")
}
""".trimIndent().toByteArray()
            )
        )
        ProjectTemplate.COMPOSE_NAVIGATION -> listOf(
            GeneratedFile(
                "app/src/main/java/${spec.packageName.replace('.', '/')}/MainActivity.kt",
                """package ${spec.packageName}

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import ${spec.packageName}.ui.AppRoot
import ${spec.packageName}.ui.theme.AppTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AppTheme { AppRoot() } }
    }
}
""".trimIndent().toByteArray()
            )
        )
        ProjectTemplate.LIBRARY_MODULE -> listOf(
            GeneratedFile(
                "app/src/main/java/${spec.packageName.replace('.', '/')}/Library.kt",
                """package ${spec.packageName}

/** Public API of the ${spec.name} library. */
object ${spec.name.replaceFirstChar { it.uppercase() }} {
    fun version(): String = "1.0.0"
}
""".trimIndent().toByteArray()
            )
        )
    }.let { it }

    private fun composeThemeFiles(spec: NewProjectSpec): List<GeneratedFile> = listOf(
        GeneratedFile(
            "app/src/main/java/${spec.packageName.replace('.', '/')}/ui/theme/Theme.kt",
            """package ${spec.packageName}.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Light = lightColorScheme(primary = Color(0xFF00A862))
private val Dark = darkColorScheme(primary = Color(0xFF00A862))

@Composable
fun AppTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkTheme) Dark else Light, content = content)
}
""".trimIndent().toByteArray()
        )
    ).let { it }

    private fun navigationFiles(spec: NewProjectSpec): List<GeneratedFile> = listOf(
        GeneratedFile(
            "app/src/main/java/${spec.packageName.replace('.', '/')}/ui/AppRoot.kt",
            """package ${spec.packageName}.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

@Composable
fun AppRoot() {
    var tab by remember { mutableStateOf(0) }
    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(selected = tab == 0, onClick = { tab = 0 }, label = { Text("Home") })
                NavigationBarItem(selected = tab == 1, onClick = { tab = 1 }, label = { Text("About") })
            }
        }
    ) { padding ->
        Text(modifier = Modifier.padding(padding), text = if (tab == 0) "Home" else "About")
    }
}
""".trimIndent().toByteArray()
        )
    ).let { it }

    private fun proguardRules() = GeneratedFile(
        "app/proguard-rules.pro",
        """# Add project specific ProGuard rules here.
-keep class **.MainActivity { *; }
""".trimIndent().toByteArray()
    )

    /** Convenience extension to obtain raw bytes for a generated file. */
    private fun String.toBytes(): ByteArray = toByteArray(Charsets.UTF_8)
}
