package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AdminPasscodeStore
import com.example.data.KatarasaDatabase
import com.example.data.KatarasaRepository
import com.example.ui.screens.AdminHubScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.KatarasaMenu
import com.example.ui.screens.StageSessionScreen
import com.example.ui.theme.NadaKafeTheme
import com.example.ui.viewmodel.KatarasaViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NadaKafeTheme {
                KatarasaApp()
            }
        }
    }
}

private const val ROUTE_HOME = "home"
private const val ROUTE_ADMIN_HUB = "admin_hub"
private const val ROUTE_SECTION = "section"

@Composable
fun KatarasaApp() {
    val viewModel: KatarasaViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val database = KatarasaDatabase.getInstance(app)
                val passcodeStore = AdminPasscodeStore(app)
                val repository = KatarasaRepository(database.katarasaDao(), passcodeStore)
                KatarasaViewModel(repository)
            }
        }
    )

    val isAdminUnlocked by viewModel.isAdminUnlocked.collectAsStateWithLifecycle()

    var currentRoute by rememberSaveable { mutableStateOf(ROUTE_HOME) }
    var selectedMenuName by rememberSaveable { mutableStateOf(KatarasaMenu.PLAYLIST.name) }
    var openedFromAdminHub by rememberSaveable { mutableStateOf(false) }

    val selectedMenu = KatarasaMenu.entries.firstOrNull { it.name == selectedMenuName }
        ?: KatarasaMenu.PLAYLIST

    when (currentRoute) {
        ROUTE_HOME -> {
            HomeScreen(
                viewModel = viewModel,
                onOpenMenu = { menu ->
                    selectedMenuName = menu.name
                    openedFromAdminHub = false
                    currentRoute = ROUTE_SECTION
                },
                onEnterAdminHub = {
                    currentRoute = ROUTE_ADMIN_HUB
                }
            )
        }

        ROUTE_ADMIN_HUB -> {
            if (isAdminUnlocked) {
                AdminHubScreen(
                    viewModel = viewModel,
                    onSelectMenu = { menu ->
                        selectedMenuName = menu.name
                        openedFromAdminHub = true
                        currentRoute = ROUTE_SECTION
                    },
                    onBackToHome = {
                        currentRoute = ROUTE_HOME
                    }
                )
            } else {
                currentRoute = ROUTE_HOME
            }
        }

        ROUTE_SECTION -> {
            StageSessionScreen(
                viewModel = viewModel,
                activeMenu = selectedMenu,
                onSelectMenu = { menu -> selectedMenuName = menu.name },
                onBack = {
                    currentRoute = if (openedFromAdminHub && isAdminUnlocked) {
                        ROUTE_ADMIN_HUB
                    } else {
                        ROUTE_HOME
                    }
                }
            )
        }
    }
}
