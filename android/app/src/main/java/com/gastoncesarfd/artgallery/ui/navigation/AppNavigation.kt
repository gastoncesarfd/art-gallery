package com.gastoncesarfd.artgallery.ui.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.gastoncesarfd.artgallery.di.AppContainer
import com.gastoncesarfd.artgallery.ui.detail.DetailScreen
import com.gastoncesarfd.artgallery.ui.detail.DetailViewModel
import com.gastoncesarfd.artgallery.ui.home.HomeScreen
import com.gastoncesarfd.artgallery.ui.home.HomeViewModel
import com.gastoncesarfd.artgallery.ui.login.LoginScreen
import com.gastoncesarfd.artgallery.ui.login.LoginViewModel

object Routes {
    const val LOGIN = "login"
    const val HOME = "home"
    const val DETAIL_ARG = "artworkId"
    const val DETAIL = "detail/{$DETAIL_ARG}"
    fun detail(id: Int) = "detail/$id"
}

@Composable
fun AppNavigation(container: AppContainer) {
    val navController = rememberNavController()
    val start = if (container.session.isLoggedIn) Routes.HOME else Routes.LOGIN

    NavHost(navController = navController, startDestination = start) {
        composable(Routes.LOGIN) {
            val vm: LoginViewModel = viewModel(
                factory = viewModelFactory { initializer { LoginViewModel(container.authRepository) } },
            )
            LoginScreen(viewModel = vm, onLoggedIn = {
                navController.navigate(Routes.HOME) { popUpTo(Routes.LOGIN) { inclusive = true } }
            })
        }
        composable(Routes.HOME) {
            val vm: HomeViewModel = viewModel(
                factory = viewModelFactory {
                    initializer { HomeViewModel(container.artworkRepository, container.authRepository) }
                },
            )
            HomeScreen(
                viewModel = vm,
                onArtworkClick = { id -> navController.navigate(Routes.detail(id)) },
                onLogout = {
                    navController.navigate(Routes.LOGIN) { popUpTo(Routes.HOME) { inclusive = true } }
                },
            )
        }
        composable(
            route = Routes.DETAIL,
            arguments = listOf(navArgument(Routes.DETAIL_ARG) { type = NavType.IntType }),
        ) { entry ->
            val id = checkNotNull(entry.arguments).getInt(Routes.DETAIL_ARG)
            val vm: DetailViewModel = viewModel(
                factory = viewModelFactory {
                    initializer { DetailViewModel(id, container.artworkRepository) }
                },
            )
            DetailScreen(viewModel = vm, onBack = { navController.popBackStack() })
        }
    }
}
