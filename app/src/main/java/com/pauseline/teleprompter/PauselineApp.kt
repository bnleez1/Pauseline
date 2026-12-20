package com.pauseline.teleprompter

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.pauseline.teleprompter.data.AppDatabase
import com.pauseline.teleprompter.data.ScriptEntity
import com.pauseline.teleprompter.ui.editor.ScriptEditorScreen
import com.pauseline.teleprompter.ui.library.ScriptLibraryScreen
import com.pauseline.teleprompter.ui.manual.UserManualScreen
import com.pauseline.teleprompter.ui.prompter.PrompterScreen
import com.pauseline.teleprompter.ui.prompter.PrompterViewModel
import kotlinx.coroutines.launch

@Composable
fun PauselineApp(initialRoute: String? = null) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val dao = AppDatabase.getInstance(context).scriptDao()
    val scripts by dao.observeAll().collectAsState(initial = emptyList())

    LaunchedEffect(initialRoute) {
        if (!initialRoute.isNullOrBlank() && initialRoute != "library") {
            navController.navigate(initialRoute)
        }
    }

    NavHost(
        navController = navController,
        startDestination = "library"
    ) {
        composable("library") {
            ScriptLibraryScreen(
                scripts = scripts,
                onPromptScript = { id -> navController.navigate("prompter/$id") },
                onEditScript = { id -> navController.navigate("editor/$id") },
                onCreateScript = { navController.navigate("editor/-1") },
                onImportScript = { title, content ->
                    scope.launch {
                        dao.insert(ScriptEntity(title = title, content = content))
                    }
                },
                onDuplicateScript = { script ->
                    scope.launch {
                        dao.insert(
                            ScriptEntity(
                                title = "${script.title} (Copy)",
                                content = script.content
                            )
                        )
                    }
                },
                onDeleteScript = { script ->
                    scope.launch { dao.delete(script) }
                },
                onOpenManual = { navController.navigate("manual") }
            )
        }

        composable(
            route = "editor/{scriptId}",
            arguments = listOf(navArgument("scriptId") { type = NavType.LongType })
        ) { backStackEntry ->
            val scriptId = backStackEntry.arguments?.getLong("scriptId") ?: -1L
            val existing = scripts.firstOrNull { it.id == scriptId }

            ScriptEditorScreen(
                existingScript = existing,
                onNavigateBack = { navController.popBackStack() },
                onSave = { title, content, andPrompt ->
                    scope.launch {
                        val savedId = if (existing != null) {
                            dao.update(
                                existing.copy(
                                    title = title,
                                    content = content,
                                    updatedAt = System.currentTimeMillis(),
                                    lastWordIndex = 0
                                )
                            )
                            existing.id
                        } else {
                            dao.insert(ScriptEntity(title = title, content = content))
                        }

                        if (andPrompt) {
                            navController.navigate("prompter/$savedId") {
                                popUpTo("library")
                            }
                        } else {
                            navController.popBackStack()
                        }
                    }
                }
            )
        }

        composable(
            route = "prompter/{scriptId}",
            arguments = listOf(navArgument("scriptId") { type = NavType.LongType })
        ) { backStackEntry ->
            val scriptId = backStackEntry.arguments?.getLong("scriptId") ?: -1L
            val prompterVm: PrompterViewModel = viewModel()

            PrompterScreen(
                scriptId = scriptId,
                viewModel = prompterVm,
                onNavigateBack = { navController.popBackStack() },
                onOpenManual = { navController.navigate("manual") }
            )
        }

        composable("manual") {
            UserManualScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
