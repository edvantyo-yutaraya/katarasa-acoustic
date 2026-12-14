package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.RequestStatus
import com.example.data.UiState
import com.example.ui.viewmodel.KatarasaViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminHubScreen(
    viewModel: KatarasaViewModel,
    onSelectMenu: (KatarasaMenu) -> Unit,
    onBackToHome: () -> Unit
) {
    BackHandler { onBackToHome() }

    val stageState by viewModel.stageState.collectAsStateWithLifecycle()
    val requestsState by viewModel.requestsState.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showMenu by remember { mutableStateOf(false) }
    var showEditStageDialog by remember { mutableStateOf(false) }
    var showChangePasscodeDialog by remember { mutableStateOf(false) }
    var showResetQueueDialog by remember { mutableStateOf(false) }

    LaunchedEffect(feedbackMessage) {
        val msg = feedbackMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    val stage = (stageState as? UiState.Success)?.data
    val allRequests = (requestsState as? UiState.Success)?.data.orEmpty()
    val playlistCount = allRequests.count { it.isMusicianPlaylist && it.requestStatus == RequestStatus.QUEUED }
    val guestRequestCount = allRequests.count { !it.isMusicianPlaylist && it.requestStatus == RequestStatus.QUEUED }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = onBackToHome,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("admin_back_to_home_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Kembali ke beranda"
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "Panel Khusus Musisi & Kafe",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (stage != null) {
                            Text(
                                text = "${stage.cafeName} • ${stage.performerName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                actions = {
                    Surface(
                        onClick = {
                            viewModel.lockAdminMode()
                            onBackToHome()
                        },
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("admin_lock_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "Kunci panel admin",
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Kunci",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }

                    if (stage != null) {
                        Box {
                            IconButton(
                                onClick = { showMenu = true },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("admin_hub_more_menu")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "Pengaturan admin"
                                )
                            }
                            DropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Ubah Info Panggung") },
                                    leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        showEditStageDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Ubah Kata Kunci Admin") },
                                    leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        showChangePasscodeDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Bersihkan Playlist Malam Ini") },
                                    leadingIcon = { Icon(Icons.Rounded.RestartAlt, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        showResetQueueDialog = true
                                    }
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (stage != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f),
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Terima Request Pengunjung",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = if (stage.acceptingRequests) {
                                        "Pengunjung bisa mengirim request lagu"
                                    } else {
                                        "Request pengunjung dijeda sementara"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = stage.acceptingRequests,
                                onCheckedChange = {
                                    viewModel.toggleAcceptingRequests(stage.id, it)
                                },
                                modifier = Modifier.testTag("admin_hub_toggle_requests")
                            )
                        }
                    }

                    NowPlayingSpotlightCard(stage = stage)
                }

                Text(
                    text = "Menu Pengelolaan Panggung",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )

                val adminMenuItems = remember(stage, playlistCount, guestRequestCount) {
                    listOf(
                        MenuCardItem(
                            menu = KatarasaMenu.ARTIST,
                            subtitle = if (stage != null) {
                                "${stage.performerName} • ${stage.performDate}"
                            } else {
                                "Atur profil artis & jadwal perform"
                            },
                            testTag = "admin_menu_artist_card"
                        ),
                        MenuCardItem(
                            menu = KatarasaMenu.PLAYLIST,
                            subtitle = "Kelola $playlistCount lagu & pilih yang dimainkan",
                            testTag = "admin_menu_playlist_card"
                        ),
                        MenuCardItem(
                            menu = KatarasaMenu.REQUEST,
                            subtitle = if (guestRequestCount > 0) {
                                "$guestRequestCount request masuk dari pengunjung"
                            } else {
                                "Pantau request lagu dari pengunjung"
                            },
                            testTag = "admin_menu_request_card"
                        ),
                        MenuCardItem(
                            menu = KatarasaMenu.SAWER,
                            subtitle = "Atur gambar barcode QRIS & penerima",
                            testTag = "admin_menu_sawer_card"
                        )
                    )
                }

                FourMenuGrid(
                    items = adminMenuItems,
                    onSelect = onSelectMenu
                )

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showEditStageDialog && stage != null) {
        EditStageDialog(
            stage = stage,
            onDismiss = { showEditStageDialog = false },
            onSave = { cafe, title, performer ->
                viewModel.updateStageDetails(stage.id, cafe, title, performer) {
                    showEditStageDialog = false
                }
            }
        )
    }

    if (showChangePasscodeDialog) {
        ChangePasscodeDialog(
            onDismiss = { showChangePasscodeDialog = false },
            onSave = { current, next ->
                viewModel.updateAdminPasscode(current, next) {
                    showChangePasscodeDialog = false
                }
            }
        )
    }

    if (showResetQueueDialog && stage != null) {
        AlertDialog(
            onDismissRequest = { showResetQueueDialog = false },
            title = { Text("Bersihkan Playlist Hari Ini?") },
            text = {
                Text("Semua lagu di Playlist Hari Ini dan request masuk akan dihapus untuk memulai malam baru.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetQueueDialog = false
                        viewModel.resetQueueForNewNight(stage.id)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Bersihkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetQueueDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}
