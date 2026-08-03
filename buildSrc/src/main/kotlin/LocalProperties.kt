// Helper extension used by app/build.gradle.kts to read local.properties values.
import java.io.File
import java.util.Properties

fun gradle.localProperties(rootDir: File): Properties {
    val file = rootDir.resolve("local.properties")
    val props = Properties()
    if (file.exists()) {
        file.inputStream().use { props.load(it) }
    }
    return props
}

private fun Properties.getProperty(key: String, default: String): String =
    getProperty(key) ?: default
