package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.RequestStatus
import com.example.data.SongRequestEntity
import com.example.data.StageEntity
import com.example.data.UiState
import com.example.ui.viewmodel.KatarasaViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StageSessionScreen(
    viewModel: KatarasaViewModel,
    activeMenu: KatarasaMenu,
    onSelectMenu: (KatarasaMenu) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val stageState by viewModel.stageState.collectAsStateWithLifecycle()
    val requestsState by viewModel.requestsState.collectAsStateWithLifecycle()
    val isAdminUnlocked by viewModel.isAdminUnlocked.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()
    val savedGuestName by viewModel.savedGuestName.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    var editingRequest by remember { mutableStateOf<SongRequestEntity?>(null) }
    var showNewRequestSheet by remember { mutableStateOf(false) }
    var showAddPlaylistSheet by remember { mutableStateOf(false) }
    var showEditArtistDialog by remember { mutableStateOf(false) }
    var showEditSawerDialog by remember { mutableStateOf(false) }

    LaunchedEffect(feedbackMessage) {
        val msg = feedbackMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    val stage = (stageState as? UiState.Success)?.data
    val allRequests = (requestsState as? UiState.Success)?.data.orEmpty()
    val guestQueueCount = allRequests.count {
        !it.isMusicianPlaylist && it.requestStatus == RequestStatus.QUEUED
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 840.dp

        Scaffold(
            topBar = {
                TopAppBar(
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("back_navigation_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Kembali"
                            )
                        }
                    },
                    title = {
                        Column {
                            Text(
                                text = activeMenu.title,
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
                        if (isAdminUnlocked) {
                            Surface(
                                onClick = { viewModel.lockAdminMode() },
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .padding(end = 12.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("section_admin_chip")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LockOpen,
                                        contentDescription = "Mode Admin aktif — ketuk untuk kunci",
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Admin",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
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
            bottomBar = {
                if (!useNavigationRail) {
                    val navMenus = if (isAdminUnlocked) {
                        KatarasaMenu.entries
                    } else {
                        listOf(KatarasaMenu.REQUEST, KatarasaMenu.PLAYLIST, KatarasaMenu.SAWER)
                    }
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        navMenus.forEach { menu ->
                            NavigationBarItem(
                                selected = activeMenu == menu,
                                onClick = { onSelectMenu(menu) },
                                icon = {
                                    MenuIconWithBadge(
                                        menu = menu,
                                        guestQueueCount = guestQueueCount,
                                        isAdminUnlocked = isAdminUnlocked
                                    )
                                },
                                label = {
                                    Text(
                                        text = menu.shortLabel,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("nav_bar_${menu.name.lowercase()}")
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (stage != null) {
                    when {
                        activeMenu == KatarasaMenu.PLAYLIST && isAdminUnlocked -> {
                            ExtendedFloatingActionButton(
                                onClick = { showAddPlaylistSheet = true },
                                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                                text = { Text("Tambah Lagu") },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.testTag("fab_add_playlist_song")
                            )
                        }

                        activeMenu == KatarasaMenu.REQUEST && !isAdminUnlocked && stage.acceptingRequests -> {
                            ExtendedFloatingActionButton(
                                onClick = { showNewRequestSheet = true },
                                icon = { Icon(Icons.Rounded.MusicNote, contentDescription = null) },
                                text = { Text("Request Lagu") },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.testTag("fab_request_guest_song")
                            )
                        }
                    }
                }
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    val navMenus = if (isAdminUnlocked) {
                        KatarasaMenu.entries
                    } else {
                        listOf(KatarasaMenu.REQUEST, KatarasaMenu.PLAYLIST, KatarasaMenu.SAWER)
                    }
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        navMenus.forEach { menu ->
                            NavigationRailItem(
                                selected = activeMenu == menu,
                                onClick = { onSelectMenu(menu) },
                                icon = {
                                    MenuIconWithBadge(
                                        menu = menu,
                                        guestQueueCount = guestQueueCount,
                                        isAdminUnlocked = isAdminUnlocked
                                    )
                                },
                                label = { Text(menu.shortLabel) },
                                modifier = Modifier.testTag("nav_rail_${menu.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    when (val st = stageState) {
                        is UiState.Loading -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            }
                        }

                        is UiState.Error -> {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(st.message, color = MaterialTheme.colorScheme.error)
                                Button(onClick = onBack) { Text("Kembali") }
                            }
                        }

                        is UiState.Success -> {
                            val activeStage = st.data
                            if (activeStage == null) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .widthIn(max = 700.dp)
                                ) {
                                    when (activeMenu) {
                                        KatarasaMenu.ARTIST -> {
                                            ArtistProfileContent(
                                                stage = activeStage,
                                                isAdminUnlocked = isAdminUnlocked,
                                                onEditArtistProfile = { showEditArtistDialog = true },
                                                onArtistPhotoPicked = { path ->
                                                    viewModel.updateArtistImage(
                                                        stageId = activeStage.id,
                                                        imagePath = path,
                                                        feedback = "Foto artis berhasil diperbarui."
                                                    )
                                                },
                                                onResetArtistPhoto = {
                                                    viewModel.updateArtistImage(
                                                        stageId = activeStage.id,
                                                        imagePath = null,
                                                        feedback = "Foto artis dikembalikan ke default."
                                                    )
                                                }
                                            )
                                        }

                                        KatarasaMenu.PLAYLIST -> {
                                            PlaylistTodayContent(
                                                stage = activeStage,
                                                requestsState = requestsState,
                                                allRequests = allRequests,
                                                isAdminUnlocked = isAdminUnlocked,
                                                onAddPlaylistSong = { showAddPlaylistSheet = true },
                                                onToggleUpvote = { viewModel.toggleUpvote(it) },
                                                onEditRequest = { editingRequest = it },
                                                onDeleteRequest = { viewModel.deleteRequest(it.id) },
                                                onSetNowPlaying = { viewModel.setNowPlaying(activeStage.id, it) },
                                                onMarkPlayed = { viewModel.markPlayed(activeStage.id, it) },
                                                onDecline = { viewModel.declineRequest(activeStage.id, it) }
                                            )
                                        }

                                        KatarasaMenu.REQUEST -> {
                                            GuestRequestsContent(
                                                stage = activeStage,
                                                requestsState = requestsState,
                                                allRequests = allRequests,
                                                isAdminUnlocked = isAdminUnlocked,
                                                onOpenRequestSheet = { showNewRequestSheet = true },
                                                onPromoteGuestRequest = { viewModel.promoteGuestRequestToPlaylist(it) },
                                                onSetNowPlaying = { viewModel.setNowPlaying(activeStage.id, it) },
                                                onMarkPlayed = { viewModel.markPlayed(activeStage.id, it) },
                                                onDeleteRequest = { viewModel.deleteRequest(it.id) }
                                            )
                                        }

                                        KatarasaMenu.SAWER -> {
                                            SawerQrisContent(
                                                stage = activeStage,
                                                isAdminUnlocked = isAdminUnlocked,
                                                onEditSawerInfo = { showEditSawerDialog = true },
                                                onQrisImagePicked = { path ->
                                                    viewModel.updateQrisImage(
                                                        stageId = activeStage.id,
                                                        imagePath = path,
                                                        feedback = "Gambar barcode QRIS berhasil diperbarui."
                                                    )
                                                },
                                                onResetQrisImage = {
                                                    viewModel.updateQrisImage(
                                                        stageId = activeStage.id,
                                                        imagePath = null,
                                                        feedback = "Barcode QRIS dikembalikan ke default."
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewRequestSheet && stage != null) {
        RequestSongSheet(
            initialRequesterName = savedGuestName,
            initialSongTitle = "",
            initialArtistName = "",
            initialTableNumber = "",
            initialDedication = "",
            isEditing = false,
            isSubmitting = isSubmitting,
            onDismiss = { if (!isSubmitting) showNewRequestSheet = false },
            onSubmit = { requesterName, songTitle, artistName, tableNumber, dedication, vibeTag ->
                viewModel.submitRequest(
                    stageId = stage.id,
                    requesterName = requesterName,
                    tableNumber = tableNumber,
                    songTitle = songTitle,
                    artistName = artistName,
                    dedication = dedication,
                    vibeTag = vibeTag,
                    onSuccess = { showNewRequestSheet = false }
                )
            }
        )
    }

    val editTarget = editingRequest
    if (editTarget != null && stage != null) {
        RequestSongSheet(
            initialRequesterName = editTarget.requesterName.ifBlank { savedGuestName },
            initialSongTitle = editTarget.songTitle,
            initialArtistName = editTarget.artistName,
            initialTableNumber = editTarget.tableNumber.orEmpty(),
            initialDedication = editTarget.dedication.orEmpty(),
            isEditing = true,
            isSubmitting = isSubmitting,
            onDismiss = { if (!isSubmitting) editingRequest = null },
            onSubmit = { requesterName, songTitle, artistName, tableNumber, dedication, vibeTag ->
                viewModel.editRequest(
                    requestId = editTarget.id,
                    requesterName = requesterName,
                    tableNumber = tableNumber,
                    songTitle = songTitle,
                    artistName = artistName,
                    dedication = dedication,
                    vibeTag = vibeTag,
                    onSuccess = { editingRequest = null }
                )
            }
        )
    }

    if (showAddPlaylistSheet && stage != null) {
        AddPlaylistSongSheet(
            isSubmitting = isSubmitting,
            onDismiss = { if (!isSubmitting) showAddPlaylistSheet = false },
            onSubmit = { title, artist, note ->
                viewModel.addPlaylistSong(
                    stageId = stage.id,
                    title = title,
                    artist = artist,
                    note = note,
                    onSuccess = { showAddPlaylistSheet = false }
                )
            }
        )
    }

    if (showEditArtistDialog && stage != null) {
        EditArtistProfileDialog(
            stage = stage,
            onDismiss = { showEditArtistDialog = false },
            onSave = { performer, date, time ->
                viewModel.updateArtistProfile(
                    stageId = stage.id,
                    performerName = performer,
                    artistGenre = stage.artistGenre,
                    artistBio = stage.artistBio,
                    performDate = date,
                    performTime = time,
                    onSuccess = { showEditArtistDialog = false }
                )
            }
        )
    }

    if (showEditSawerDialog && stage != null) {
        EditSawerDialog(
            stage = stage,
            onDismiss = { showEditSawerDialog = false },
            onSave = { recipient, message ->
                viewModel.updateSawerInfo(
                    stageId = stage.id,
                    recipient = recipient,
                    message = message,
                    onSuccess = { showEditSawerDialog = false }
                )
            }
        )
    }
}

@Composable
private fun MenuIconWithBadge(
    menu: KatarasaMenu,
    guestQueueCount: Int,
    isAdminUnlocked: Boolean
) {
    if (menu == KatarasaMenu.REQUEST && isAdminUnlocked && guestQueueCount > 0) {
        BadgedBox(
            badge = {
                Badge {
                    Text(guestQueueCount.toString())
                }
            }
        ) {
            Icon(imageVector = menu.icon, contentDescription = null)
        }
    } else {
        Icon(imageVector = menu.icon, contentDescription = null)
    }
}

@Composable
private fun PlaylistTodayContent(
    stage: StageEntity,
    requestsState: UiState<List<SongRequestEntity>>,
    allRequests: List<SongRequestEntity>,
    isAdminUnlocked: Boolean,
    onAddPlaylistSong: () -> Unit,
    onToggleUpvote: (SongRequestEntity) -> Unit,
    onEditRequest: (SongRequestEntity) -> Unit,
    onDeleteRequest: (SongRequestEntity) -> Unit,
    onSetNowPlaying: (SongRequestEntity) -> Unit,
    onMarkPlayed: (SongRequestEntity) -> Unit,
    onDecline: (SongRequestEntity) -> Unit
) {
    val playingRequests = allRequests.filter { it.requestStatus == RequestStatus.PLAYING }
    val playlistSongs = allRequests.filter {
        it.isMusicianPlaylist && it.requestStatus == RequestStatus.QUEUED
    }
    val historyPlaylist = allRequests.filter {
        it.isMusicianPlaylist &&
            (it.requestStatus == RequestStatus.PLAYED || it.requestStatus == RequestStatus.DECLINED)
    }

    when (requestsState) {
        is UiState.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }

        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Text(
                    text = requestsState.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        is UiState.Success -> {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    NowPlayingSpotlightCard(stage = stage)
                }

                if (isAdminUnlocked) {
                    item {
                        FilledTonalButton(
                            onClick = onAddPlaylistSong,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("add_playlist_song_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Tambah Lagu ke Playlists Hari Ini")
                        }
                    }
                }

                if (playingRequests.isEmpty() && playlistSongs.isEmpty() && historyPlaylist.isEmpty()) {
                    item {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_empty_queue_vinyl),
                                    contentDescription = "Ilustrasi piringan hitam dan kopi kafe",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(116.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                )
                                Text(
                                    text = stringResource(R.string.empty_queue_title),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = if (isAdminUnlocked) {
                                        "Tambahkan daftar lagu yang akan dibawakan malam ini agar pengunjung bisa vote lagu favoritnya."
                                    } else {
                                        stringResource(R.string.empty_queue_subtitle)
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    if (playingRequests.isNotEmpty()) {
                        item {
                            Text(
                                text = "Sedang Dibawakan",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                        items(playingRequests, key = { "playing_${it.id}" }) { req ->
                            SongRequestCard(
                                request = req,
                                queueRank = null,
                                isAdminUnlocked = isAdminUnlocked,
                                onToggleUpvote = {},
                                onEdit = { onEditRequest(req) },
                                onDelete = { onDeleteRequest(req) },
                                onSetNowPlaying = {},
                                onMarkPlayed = { onMarkPlayed(req) },
                                onDecline = { onDecline(req) }
                            )
                        }
                    }

                    if (playlistSongs.isNotEmpty()) {
                        item {
                            Text(
                                text = "Playlists Hari Ini (Vote Agar Segera Dinyanyikan)",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = if (playingRequests.isNotEmpty()) 6.dp else 0.dp)
                            )
                        }
                        itemsIndexed(playlistSongs, key = { _, it -> "playlist_${it.id}" }) { idx, req ->
                            SongRequestCard(
                                request = req,
                                queueRank = idx + 1,
                                isAdminUnlocked = isAdminUnlocked,
                                onToggleUpvote = { onToggleUpvote(req) },
                                onEdit = { onEditRequest(req) },
                                onDelete = { onDeleteRequest(req) },
                                onSetNowPlaying = { onSetNowPlaying(req) },
                                onMarkPlayed = { onMarkPlayed(req) },
                                onDecline = { onDecline(req) }
                            )
                        }
                    }

                    if (historyPlaylist.isNotEmpty()) {
                        item {
                            Text(
                                text = "Sudah Dimainkan / Riwayat",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                        items(historyPlaylist, key = { "hist_${it.id}" }) { req ->
                            SongRequestCard(
                                request = req,
                                queueRank = null,
                                isAdminUnlocked = isAdminUnlocked,
                                onToggleUpvote = {},
                                onEdit = {},
                                onDelete = {},
                                onSetNowPlaying = {},
                                onMarkPlayed = {},
                                onDecline = {}
                            )
                        }
                    }
                }

                item {
                    YutarayaFooter()
                }
            }
        }
    }
}

@Composable
private fun GuestRequestsContent(
    stage: StageEntity,
    requestsState: UiState<List<SongRequestEntity>>,
    allRequests: List<SongRequestEntity>,
    isAdminUnlocked: Boolean,
    onOpenRequestSheet: () -> Unit,
    onPromoteGuestRequest: (SongRequestEntity) -> Unit,
    onSetNowPlaying: (SongRequestEntity) -> Unit,
    onMarkPlayed: (SongRequestEntity) -> Unit,
    onDeleteRequest: (SongRequestEntity) -> Unit
) {
    val queuedGuestRequests = allRequests.filter {
        !it.isMusicianPlaylist && it.requestStatus == RequestStatus.QUEUED
    }
    val playingGuestRequests = allRequests.filter {
        !it.isMusicianPlaylist && it.requestStatus == RequestStatus.PLAYING
    }
    val historyGuestRequests = allRequests.filter {
        !it.isMusicianPlaylist &&
            (it.requestStatus == RequestStatus.PLAYED || it.requestStatus == RequestStatus.DECLINED)
    }

    when (requestsState) {
        is UiState.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }

        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Text(
                    text = requestsState.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        is UiState.Success -> {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!stage.acceptingRequests) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PauseCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Musisi sedang menutup sementara pengiriman request lagu baru.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                } else if (!isAdminUnlocked) {
                    item {
                        Button(
                            onClick = onOpenRequestSheet,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("open_guest_request_sheet_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Kirim Request Lagu Baru")
                        }
                    }
                }

                if (playingGuestRequests.isNotEmpty()) {
                    item {
                        Text(
                            text = "Sedang Dibawakan",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    items(playingGuestRequests, key = { "g_play_${it.id}" }) { req ->
                        SongRequestCard(
                            request = req,
                            queueRank = null,
                            isAdminUnlocked = isAdminUnlocked,
                            onToggleUpvote = {},
                            onEdit = {},
                            onDelete = { onDeleteRequest(req) },
                            onSetNowPlaying = {},
                            onMarkPlayed = { onMarkPlayed(req) },
                            onDecline = {}
                        )
                    }
                }

                if (queuedGuestRequests.isEmpty() && playingGuestRequests.isEmpty() && historyGuestRequests.isEmpty()) {
                    item {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(40.dp)
                                )
                                Text(
                                    text = "Belum ada request lagu masuk",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = if (isAdminUnlocked) {
                                        "Request lagu yang dikirim pengunjung akan muncul di sini."
                                    } else {
                                        "Jadilah pengunjung pertama yang mengirim request lagu untuk musisi malam ini!"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else if (queuedGuestRequests.isNotEmpty()) {
                    item {
                        Text(
                            text = "Request Lagu dari Pengunjung (${queuedGuestRequests.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    items(queuedGuestRequests, key = { "g_req_${it.id}" }) { req ->
                        if (isAdminUnlocked) {
                            GuestRequestAdminCard(
                                request = req,
                                onPromoteToPlaylist = { onPromoteGuestRequest(req) },
                                onSetNowPlaying = { onSetNowPlaying(req) },
                                onDelete = { onDeleteRequest(req) }
                            )
                        } else {
                            GuestRequestPublicCard(request = req)
                        }
                    }
                }

                if (historyGuestRequests.isNotEmpty()) {
                    item {
                        Text(
                            text = "Riwayat Request Pengunjung",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    items(historyGuestRequests, key = { "g_hist_${it.id}" }) { req ->
                        GuestRequestPublicCard(request = req)
                    }
                }

                item {
                    YutarayaFooter()
                }
            }
        }
    }
}

@Composable
private fun GuestRequestPublicCard(request: SongRequestEntity) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("public_guest_request_card_${request.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = request.songTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = request.artistName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = buildString {
                            append("Oleh ")
                            append(request.requesterName)
                            if (!request.tableNumber.isNullOrBlank()) {
                                append(" • ")
                                append(request.tableNumber)
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = when (request.requestStatus) {
                            RequestStatus.QUEUED -> "Masuk"
                            RequestStatus.PLAYING -> "Dimainkan"
                            RequestStatus.PLAYED -> "Selesai"
                            RequestStatus.DECLINED -> "Dilewati"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            if (!request.dedication.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FormatQuote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = request.dedication,
                            style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}
