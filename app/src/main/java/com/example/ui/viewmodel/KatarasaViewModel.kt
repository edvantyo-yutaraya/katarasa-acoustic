package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.KatarasaRepository
import com.example.data.RequestStatus
import com.example.data.SongRequestEntity
import com.example.data.StageEntity
import com.example.data.UiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class KatarasaViewModel(
    private val repository: KatarasaRepository
) : ViewModel() {

    private val _isAdminUnlocked = MutableStateFlow(false)
    val isAdminUnlocked: StateFlow<Boolean> = _isAdminUnlocked.asStateFlow()

    private val _passcodeError = MutableStateFlow<String?>(null)
    val passcodeError: StateFlow<String?> = _passcodeError.asStateFlow()

    private val _isVerifyingPasscode = MutableStateFlow(false)
    val isVerifyingPasscode: StateFlow<Boolean> = _isVerifyingPasscode.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _savedGuestName = MutableStateFlow("")
    val savedGuestName: StateFlow<String> = _savedGuestName.asStateFlow()

    val stageState: StateFlow<UiState<StageEntity?>> = repository.observeActiveStage()
        .map<StageEntity?, UiState<StageEntity?>> { UiState.Success(it) }
        .catch { err -> emit(UiState.Error(err.localizedMessage ?: "Gagal memuat data panggung.")) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    private val activeStageIdFlow = repository.observeActiveStage()
        .filterNotNull()
        .map { it.id }

    val requestsState: StateFlow<UiState<List<SongRequestEntity>>> = activeStageIdFlow
        .flatMapLatest { stageId -> repository.observeRequests(stageId) }
        .map<List<SongRequestEntity>, UiState<List<SongRequestEntity>>> { UiState.Success(it) }
        .catch { err -> emit(UiState.Error(err.localizedMessage ?: "Gagal memuat Playlist Hari Ini.")) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    init {
        viewModelScope.launch {
            repository.ensureDefaultStage()
            _savedGuestName.value = repository.getSavedGuestName()
        }
    }

    fun verifyAndUnlockAdmin(
        passcode: String,
        onUnlocked: () -> Unit
    ) {
        if (_isVerifyingPasscode.value) return
        viewModelScope.launch {
            _isVerifyingPasscode.value = true
            _passcodeError.value = null
            val valid = repository.verifyAdminPasscode(passcode)
            _isVerifyingPasscode.value = false
            if (valid) {
                _isAdminUnlocked.value = true
                _feedbackMessage.value = "Mode Admin Musisi & Kafe aktif."
                onUnlocked()
            } else {
                _passcodeError.value = "Kata kunci salah. Coba periksa kembali."
            }
        }
    }

    fun lockAdminMode() {
        _isAdminUnlocked.value = false
        _feedbackMessage.value = "Kembali ke mode pengunjung."
    }

    fun clearPasscodeError() {
        _passcodeError.value = null
    }

    fun updateAdminPasscode(
        currentCode: String,
        newCode: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            repository.updateAdminPasscode(currentCode, newCode)
                .onSuccess {
                    _feedbackMessage.value = "Kata kunci admin berhasil diperbarui."
                    onSuccess()
                }
                .onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "Gagal memperbarui kata kunci."
                }
        }
    }

    fun submitRequest(
        stageId: Long,
        requesterName: String,
        tableNumber: String?,
        songTitle: String,
        artistName: String,
        dedication: String?,
        vibeTag: String?,
        onSuccess: () -> Unit
    ) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.submitSongRequest(
                stageId = stageId,
                requesterName = requesterName,
                tableNumber = tableNumber,
                songTitle = songTitle,
                artistName = artistName,
                dedication = dedication,
                vibeTag = vibeTag
            )
            _savedGuestName.value = repository.getSavedGuestName()
            _isSubmitting.value = false
            result
                .onSuccess {
                    _feedbackMessage.value = "Request \"$songTitle\" berhasil dikirim ke musisi!"
                    onSuccess()
                }
                .onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "Gagal mengirim request."
                }
        }
    }

    fun editRequest(
        requestId: Long,
        requesterName: String,
        tableNumber: String?,
        songTitle: String,
        artistName: String,
        dedication: String?,
        vibeTag: String?,
        onSuccess: () -> Unit
    ) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.editSongRequest(
                requestId = requestId,
                requesterName = requesterName,
                tableNumber = tableNumber,
                songTitle = songTitle,
                artistName = artistName,
                dedication = dedication,
                vibeTag = vibeTag
            )
            _savedGuestName.value = repository.getSavedGuestName()
            _isSubmitting.value = false
            result
                .onSuccess {
                    _feedbackMessage.value = "Request lagu diperbarui."
                    onSuccess()
                }
                .onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "Gagal mengubah request."
                }
        }
    }

    fun toggleUpvote(request: SongRequestEntity) {
        viewModelScope.launch {
            repository.toggleUpvote(request)
        }
    }

    fun deleteRequest(requestId: Long) {
        viewModelScope.launch {
            repository.deleteRequest(requestId)
            _feedbackMessage.value = "Request dihapus dari playlist."
        }
    }

    fun setNowPlaying(stageId: Long, request: SongRequestEntity) {
        viewModelScope.launch {
            repository.setRequestAsNowPlaying(stageId, request)
            _feedbackMessage.value = "Sekarang dimainkan: ${request.songTitle}"
        }
    }

    fun markPlayed(stageId: Long, request: SongRequestEntity) {
        viewModelScope.launch {
            val wasPlaying = request.requestStatus == RequestStatus.PLAYING
            repository.updateRequestStatus(
                stageId = stageId,
                requestId = request.id,
                newStatus = RequestStatus.PLAYED,
                clearNowPlaying = wasPlaying
            )
        }
    }

    fun declineRequest(stageId: Long, request: SongRequestEntity) {
        viewModelScope.launch {
            val wasPlaying = request.requestStatus == RequestStatus.PLAYING
            repository.updateRequestStatus(
                stageId = stageId,
                requestId = request.id,
                newStatus = RequestStatus.DECLINED,
                clearNowPlaying = wasPlaying
            )
        }
    }

    fun toggleAcceptingRequests(stageId: Long, accepting: Boolean) {
        viewModelScope.launch {
            repository.toggleAcceptingRequests(stageId, accepting)
            _feedbackMessage.value = if (accepting) {
                "Request lagu dari pengunjung dibuka."
            } else {
                "Request lagu dijeda sementara."
            }
        }
    }

    fun updateStageDetails(
        stageId: Long,
        cafeName: String,
        title: String,
        performerName: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            repository.updateStageDetails(stageId, cafeName, title, performerName)
                .onSuccess {
                    _feedbackMessage.value = "Info panggung diperbarui."
                    onSuccess()
                }
                .onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "Gagal memperbarui panggung."
                }
        }
    }

    fun updateArtistProfile(
        stageId: Long,
        performerName: String,
        artistGenre: String,
        artistBio: String,
        performDate: String,
        performTime: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            repository.updateArtistProfile(
                stageId = stageId,
                performerName = performerName,
                artistGenre = artistGenre,
                artistBio = artistBio,
                performDate = performDate,
                performTime = performTime
            )
                .onSuccess {
                    _feedbackMessage.value = "Profil artis & jadwal perform diperbarui."
                    onSuccess()
                }
                .onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "Gagal memperbarui profil artis."
                }
        }
    }

    fun updateArtistImage(stageId: Long, imagePath: String?, feedback: String) {
        viewModelScope.launch {
            repository.updateArtistImage(stageId, imagePath)
            _feedbackMessage.value = feedback
        }
    }

    fun updateSawerInfo(
        stageId: Long,
        recipient: String,
        message: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            repository.updateSawerInfo(stageId, recipient, message)
                .onSuccess {
                    _feedbackMessage.value = "Info Sawer QRIS diperbarui."
                    onSuccess()
                }
                .onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "Gagal memperbarui info Sawer."
                }
        }
    }

    fun updateQrisImage(stageId: Long, imagePath: String?, feedback: String) {
        viewModelScope.launch {
            repository.updateQrisImage(stageId, imagePath)
            _feedbackMessage.value = feedback
        }
    }

    fun resetQueueForNewNight(stageId: Long) {
        viewModelScope.launch {
            repository.resetQueueForNewNight(stageId)
            _feedbackMessage.value = "Playlist Hari Ini dibersihkan untuk sesi baru."
        }
    }

    fun addPlaylistSong(
        stageId: Long,
        title: String,
        artist: String,
        note: String?,
        onSuccess: () -> Unit
    ) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.addPlaylistSong(stageId, title, artist, note)
            _isSubmitting.value = false
            result
                .onSuccess {
                    _feedbackMessage.value = "\"$title\" ditambahkan ke Playlist Hari Ini."
                    onSuccess()
                }
                .onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "Gagal menambah lagu ke playlist."
                }
        }
    }

    fun promoteGuestRequestToPlaylist(request: SongRequestEntity) {
        viewModelScope.launch {
            repository.promoteGuestRequestToPlaylist(request.id)
            _feedbackMessage.value = "\"${request.songTitle}\" dimasukkan ke Playlist Hari Ini."
        }
    }

    fun showMessage(message: String) {
        _feedbackMessage.value = message
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }
}
