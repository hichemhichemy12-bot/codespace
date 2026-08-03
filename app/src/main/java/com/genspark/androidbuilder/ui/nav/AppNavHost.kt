package com.genspark.androidbuilder.ui.nav

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.genspark.androidbuilder.ui.codespace.CodespaceScreen
import com.genspark.androidbuilder.ui.creator.CreatorScreen
import com.genspark.androidbuilder.ui.editor.EditorScreen
import com.genspark.androidbuilder.ui.export.ExportScreen
import com.genspark.androidbuilder.ui.login.LoginScreen
import com.genspark.androidbuilder.ui.repos.ReposScreen

@Composable
fun AppNavHost(navController: NavHostController) {
    NavHost(navController = navController, startDestination = Routes.Login.path) {

        composable(Routes.Login.path) {
            LoginScreen(
                onLoggedIn = {
                    navController.navigate(Routes.Repos.path) {
                        popUpTo(Routes.Login.path) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.Repos.path) {
            ReposScreen(
                onOpenCreator = { navController.navigate(Routes.Creator.path) },
                onOpenRepo = { owner, repo, branch ->
                    navController.navigate(Routes.Codespace.build(owner, repo, branch))
                }
            )
        }

        composable(Routes.Creator.path) {
            CreatorScreen(
                onCreated = { navController.popBackStack() },
                onExport = { navController.navigate(Routes.Export.path) }
            )
        }

        composable(
            route = Routes.Codespace.path,
            arguments = listOf(
                navArgument("owner") { type = NavType.StringType },
                navArgument("repo") { type = NavType.StringType },
                navArgument("branch") { type = NavType.StringType },
            )
        ) { entry ->
            val owner = entry.arguments?.getString("owner") ?: ""
            val repo = entry.arguments?.getString("repo") ?: ""
            val branch = entry.arguments?.getString("branch") ?: "main"
            CodespaceScreen(
                owner = owner,
                repo = repo,
                branch = branch,
                onOpenFile = { path -> navController.navigate(Routes.Editor.build(owner, repo, branch, path)) }
            )
        }

        composable(
            route = Routes.Editor.path,
            arguments = listOf(
                navArgument("owner") { type = NavType.StringType },
                navArgument("repo") { type = NavType.StringType },
                navArgument("branch") { type = NavType.StringType },
                navArgument("path") { type = NavType.StringType },
            )
        ) { entry ->
            val owner = entry.arguments?.getString("owner") ?: ""
            val repo = entry.arguments?.getString("repo") ?: ""
            val branch = entry.arguments?.getString("branch") ?: "main"
            val path = entry.arguments?.getString("path") ?: ""
            EditorScreen(owner = owner, repo = repo, branch = branch, path = path)
        }

        composable(Routes.Export.path) { ExportScreen() }
    }
}
