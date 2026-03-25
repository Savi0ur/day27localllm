package ru.haraev.localllmchat.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import ru.haraev.localllmchat.app.LocalLlmChatApp
import ru.haraev.localllmchat.feature.chat.presentation.compose.ChatScreen
import ru.haraev.localllmchat.feature.chat.presentation.viewmodel.ChatViewModel
import ru.haraev.localllmchat.feature.model_selection.presentation.compose.ModelSelectionScreen
import ru.haraev.localllmchat.feature.model_selection.presentation.viewmodel.ModelSelectionViewModel

private const val TRANSITION_DURATION = 300

@Composable
fun NavGraph(navController: NavHostController) {
    val appComponent = (LocalContext.current.applicationContext as LocalLlmChatApp).appComponent

    NavHost(
        navController = navController,
        startDestination = Screen.ModelSelection.route,
        enterTransition = {
            slideIntoContainer(
                AnimatedContentTransitionScope.SlideDirection.Start,
                tween(TRANSITION_DURATION)
            )
        },
        exitTransition = {
            slideOutOfContainer(
                AnimatedContentTransitionScope.SlideDirection.Start,
                tween(TRANSITION_DURATION)
            )
        },
        popEnterTransition = {
            slideIntoContainer(
                AnimatedContentTransitionScope.SlideDirection.End,
                tween(TRANSITION_DURATION)
            )
        },
        popExitTransition = {
            slideOutOfContainer(
                AnimatedContentTransitionScope.SlideDirection.End,
                tween(TRANSITION_DURATION)
            )
        }
    ) {
        composable(Screen.ModelSelection.route) {
            val viewModel: ModelSelectionViewModel = viewModel(
                factory = appComponent.viewModelFactory()
            )
            ModelSelectionScreen(
                viewModel = viewModel,
                onNavigateToChat = { modelPath, modelName ->
                    navController.navigate(Screen.Chat.createRoute(modelPath, modelName))
                }
            )
        }

        composable(
            route = Screen.Chat.route,
            arguments = listOf(
                navArgument("modelPath") { type = NavType.StringType },
                navArgument("modelName") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val modelPath = Screen.Chat.decodePath(
                backStackEntry.arguments?.getString("modelPath") ?: ""
            )
            val modelName = Screen.Chat.decodeName(
                backStackEntry.arguments?.getString("modelName") ?: ""
            )
            val viewModel: ChatViewModel = viewModel(
                factory = ChatViewModel.provideFactory(
                    appComponent.chatViewModelFactory(),
                    modelPath,
                    modelName
                )
            )
            ChatScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
