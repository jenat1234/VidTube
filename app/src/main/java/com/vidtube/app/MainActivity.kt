package com.vidtube.app

import android.Manifest
import android.app.PictureInPictureParams
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.vidtube.app.ui.components.MiniPlayerBar
import com.vidtube.app.ui.screens.FoldersScreen
import com.vidtube.app.ui.screens.HomeScreen
import com.vidtube.app.ui.screens.LibraryScreen
import com.vidtube.app.ui.screens.PlayerScreen
import com.vidtube.app.ui.screens.SettingsScreen
import com.vidtube.app.ui.theme.VidTubeTheme
import com.vidtube.app.ui.viewmodel.MainViewModel
import com.vidtube.app.ui.viewmodel.MainViewModelFactory

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        MainViewModelFactory(application as VidTubeApplication)
    }

    private var isInPipState by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val themeMode by viewModel.userPreferences.themeMode.collectAsStateWithLifecycle()
            val currentVideo by viewModel.playerController.currentVideo.collectAsStateWithLifecycle()
            val isPlayerExpanded by viewModel.playerController.isPlayerExpanded.collectAsStateWithLifecycle()
            val isPlaying by viewModel.playerController.isPlaying.collectAsStateWithLifecycle()
            val positionMs by viewModel.playerController.positionMs.collectAsStateWithLifecycle()
            val durationMs by viewModel.playerController.durationMs.collectAsStateWithLifecycle()

            val requiredPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Manifest.permission.READ_MEDIA_VIDEO
            } else {
                Manifest.permission.READ_EXTERNAL_STORAGE
            }

            var hasPermission by remember {
                mutableStateOf(
                    ContextCompat.checkSelfPermission(this, requiredPermission) == PackageManager.PERMISSION_GRANTED
                )
            }

            val permissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { granted ->
                hasPermission = granted
                if (granted) {
                    viewModel.refreshVideos()
                }
            }

            LaunchedEffect(hasPermission) {
                if (hasPermission) {
                    viewModel.refreshVideos()
                } else {
                    permissionLauncher.launch(requiredPermission)
                }
            }

            VidTubeTheme(themeMode = themeMode) {
                val navController = rememberNavController()
                val backStack by navController.currentBackStackEntryAsState()
                val currentRoute = backStack?.destination?.route ?: "home"

                Box(modifier = Modifier.fillMaxSize()) {
                    Scaffold(
                        bottomBar = {
                            if (!isPlayerExpanded && !isInPipState) {
                                Column {
                                    currentVideo?.let { activeVideo ->
                                        MiniPlayerBar(
                                            video = activeVideo,
                                            isPlaying = isPlaying,
                                            positionMs = positionMs,
                                            durationMs = durationMs,
                                            onExpand = { viewModel.playerController.expandPlayer() },
                                            onTogglePlayPause = { viewModel.playerController.togglePlayPause() },
                                            onClose = { viewModel.playerController.closePlayer() }
                                        )
                                    }
                                    NavigationBar {
                                        NavigationBarItem(
                                            selected = currentRoute == "home",
                                            onClick = {
                                                navController.navigate("home") {
                                                    popUpTo("home") { saveState = true }
                                                    launchSingleTop = true
                                                    restoreState = true
                                                }
                                            },
                                            icon = { Icon(Icons.Default.Home, contentDescription = null) },
                                            label = { Text(stringResource(R.string.nav_home)) }
                                        )
                                        NavigationBarItem(
                                            selected = currentRoute == "folders",
                                            onClick = {
                                                navController.navigate("folders") {
                                                    popUpTo("home") { saveState = true }
                                                    launchSingleTop = true
                                                    restoreState = true
                                                }
                                            },
                                            icon = { Icon(Icons.Default.Folder, contentDescription = null) },
                                            label = { Text(stringResource(R.string.nav_folders)) }
                                        )
                                        NavigationBarItem(
                                            selected = currentRoute == "library",
                                            onClick = {
                                                navController.navigate("library") {
                                                    popUpTo("home") { saveState = true }
                                                    launchSingleTop = true
                                                    restoreState = true
                                                }
                                            },
                                            icon = { Icon(Icons.Default.VideoLibrary, contentDescription = null) },
                                            label = { Text(stringResource(R.string.nav_library)) }
                                        )
                                        NavigationBarItem(
                                            selected = currentRoute == "settings",
                                            onClick = {
                                                navController.navigate("settings") {
                                                    popUpTo("home") { saveState = true }
                                                    launchSingleTop = true
                                                    restoreState = true
                                                }
                                            },
                                            icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                                            label = { Text(stringResource(R.string.nav_settings)) }
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        NavHost(
                            navController = navController,
                            startDestination = "home",
                            modifier = Modifier.padding(innerPadding)
                        ) {
                            composable("home") {
                                HomeScreen(
                                    viewModel = viewModel,
                                    hasPermission = hasPermission,
                                    onRequestPermission = { permissionLauncher.launch(requiredPermission) }
                                )
                            }
                            composable("folders") {
                                FoldersScreen(viewModel = viewModel)
                            }
                            composable("library") {
                                LibraryScreen(viewModel = viewModel)
                            }
                            composable("settings") {
                                SettingsScreen(viewModel = viewModel)
                            }
                        }
                    }

                    if (isPlayerExpanded && currentVideo != null) {
                        PlayerScreen(
                            viewModel = viewModel,
                            isInPictureInPicture = isInPipState,
                            onEnterPip = { enterPipIfPossible() }
                        )
                    }
                }
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (viewModel.playerController.isPlayerExpanded.value &&
            viewModel.playerController.isPlaying.value
        ) {
            enterPipIfPossible()
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipState = isInPictureInPictureMode
    }

    private fun enterPipIfPossible() {
        val params = PictureInPictureParams.Builder()
            .setAspectRatio(Rational(16, 9))
            .build()
        enterPictureInPictureMode(params)
    }
}
