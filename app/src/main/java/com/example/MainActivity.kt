package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.ProjectsHubScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.TraceCraftTheme
import com.example.viewmodel.AppScreen
import com.example.viewmodel.PcbStudioViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            TraceCraftTheme {
                val vm: PcbStudioViewModel = viewModel()
                val state by vm.uiState.collectAsStateWithLifecycle()

                Crossfade(targetState = state.screen, label = "screen_crossfade") { screen ->
                    when (screen) {
                        AppScreen.ProjectsHub -> ProjectsHubScreen(
                            state = state,
                            onOpenBoard = { vm.openBoard(it) },
                            onCreateBoard = { name, w, h, mask ->
                                vm.createNewBoard(name, w, h, mask)
                            },
                            onDuplicateBoard = { vm.duplicateBoard(it) },
                            onDeleteBoard = { vm.deleteBoard(it) },
                            onToggleLanguage = { vm.toggleLanguage() }
                        )

                        AppScreen.Studio -> StudioScreen(
                            state = state,
                            viewModel = vm
                        )
                    }
                }
            }
        }
    }
}
