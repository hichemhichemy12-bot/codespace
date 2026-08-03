package com.genspark.androidbuilder.ui.nav

sealed class Routes(val path: String) {
    data object Login : Routes("login")
    data object Repos : Routes("repos")
    data object Creator : Routes("creator")
    data object Codespace : Routes("codespace/{owner}/{repo}/{branch}") {
        fun build(owner: String, repo: String, branch: String) = "codespace/$owner/$repo/$branch"
    }
    data object Editor : Routes("editor/{owner}/{repo}/{branch}/{path}") {
        fun build(owner: String, repo: String, branch: String, path: String): String {
            val encodedPath = path.split("/").joinToString("/") {
                java.net.URLEncoder.encode(it, "UTF-8")
            }
            return "editor/$owner/$repo/$branch/$encodedPath"
        }
    }
    data object Export : Routes("export")
}
