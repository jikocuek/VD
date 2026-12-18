package com.code2video.studio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.code2video.studio.ui.components.NavItem
import com.code2video.studio.ui.screens.*
import com.code2video.studio.ui.theme.Background
import com.code2video.studio.ui.theme.Code2VideoTheme
import com.code2video.studio.ui.theme.Surface

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Code2VideoTheme {
                Code2VideoAppRoot()
            }
        }
    }
}

@Composable
fun Code2VideoAppRoot(viewModel: MainViewModel = viewModel()) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: "home"

    Scaffold(
        containerColor = Background,
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Surface)
                    .padding(horizontal = 8.dp, vertical = 8.dp)
                    .navigationBarsPadding(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                NavItem(
                    icon = if (currentRoute == "home") Icons.Filled.Home else Icons.Outlined.Home,
                    label = "Home",
                    selected = currentRoute == "home",
                    onClick = { navController.navigate("home") { launchSingleTop = true; popUpTo("home") { inclusive = false } } }
                )
                NavItem(
                    icon = if (currentRoute == "editor") Icons.Filled.Code else Icons.Outlined.Code,
                    label = "Editor",
                    selected = currentRoute == "editor",
                    onClick = { navController.navigate("editor") { launchSingleTop = true } }
                )
                NavItem(
                    icon = if (currentRoute == "preview") Icons.Filled.PlayCircle else Icons.Outlined.PlayCircle,
                    label = "Preview",
                    selected = currentRoute == "preview",
                    onClick = { navController.navigate("preview") { launchSingleTop = true } }
                )
                NavItem(
                    icon = if (currentRoute == "projects") Icons.Filled.Folder else Icons.Outlined.Folder,
                    label = "Projects",
                    selected = currentRoute == "projects",
                    onClick = { navController.navigate("projects") { launchSingleTop = true } }
                )
                NavItem(
                    icon = if (currentRoute == "settings") Icons.Filled.Settings else Icons.Outlined.Settings,
                    label = "Settings",
                    selected = currentRoute == "settings",
                    onClick = { navController.navigate("settings") { launchSingleTop = true } }
                )
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.padding(padding)
        ) {
            composable("home") {
                HomeScreen(
                    viewModel = viewModel,
                    onNavigateToEditor = { navController.navigate("editor") },
                    onNavigateToProjects = { navController.navigate("projects") }
                )
            }
            composable("editor") {
                EditorScreen(
                    viewModel = viewModel,
                    onNavigateToPreview = { navController.navigate("preview") }
                )
            }
            composable("preview") {
                PreviewScreen(viewModel = viewModel)
            }
            composable("projects") {
                ProjectsScreen(
                    viewModel = viewModel,
                    onOpenProject = { navController.navigate("editor") }
                )
            }
            composable("settings") {
                SettingsScreen(viewModel = viewModel)
            }
        }
    }
}
