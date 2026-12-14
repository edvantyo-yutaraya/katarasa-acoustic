package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class KatarasaRepository(
    private val dao: KatarasaDao,
    private val passcodeStore: AdminPasscodeStore
) {
    fun observeActiveStage(): Flow<StageEntity?> = dao.observeActiveStage()

    suspend fun ensureDefaultStage(): StageEntity {
        val existing = dao.getActiveStageOnce()
        if (existing != null) return existing
        val now = System.currentTimeMillis()
        val initial = StageEntity(
            cafeName = "Katarasa",
            title = "Katarasa Friday Night Acoustic",
            performerName = "Katarasa Acoustic",
            acceptingRequests = true,
            activeSession = true,
            createdAtMillis = now,
            updatedAtMillis = now
        )
        val id = dao.insertStage(initial)
        return initial.copy(id = id)
    }

    fun observeRequests(stageId: Long): Flow<List<SongRequestEntity>> =
        dao.observeRequestsForStage(stageId).map { list ->
            list.sortedWith(
                compareBy<SongRequestEntity> {
                    when (it.requestStatus) {
                        RequestStatus.PLAYING -> 0
                        RequestStatus.QUEUED -> 1
                        RequestStatus.PLAYED -> 2
                        RequestStatus.DECLINED -> 3
                    }
                }
                    .thenByDescending { it.upvoteCount }
                    .thenBy { it.createdAtMillis }
            )
        }

    fun observeRepertoire(stageId: Long): Flow<List<RepertoireSongEntity>> =
        dao.observeRepertoireForStage(stageId)

    suspend fun verifyAdminPasscode(code: String): Boolean =
        passcodeStore.verifyPasscode(code)

    suspend fun updateAdminPasscode(currentCode: String, newCode: String): Result<Unit> =
        passcodeStore.updatePasscode(currentCode, newCode)

    suspend fun getSavedGuestName(): String =
        passcodeStore.getLastGuestName()

    suspend fun submitSongRequest(
        stageId: Long,
        requesterName: String,
        tableNumber: String?,
        songTitle: String,
        artistName: String,
        dedication: String?,
        vibeTag: String?
    ): Result<Unit> {
        val cleanTitle = songTitle.trim().take(100)
        val cleanArtist = artistName.trim().take(80)
        if (cleanTitle.isEmpty()) {
            return Result.failure(IllegalArgumentException("Judul lagu wajib diisi."))
        }
        if (cleanArtist.isEmpty()) {
            return Result.failure(IllegalArgumentException("Nama penyanyi/band wajib diisi."))
        }
        val cleanRequester = requesterName.trim().take(50)
        if (cleanRequester.isEmpty()) {
            return Result.failure(IllegalArgumentException("Nama kamu wajib diisi."))
        }
        passcodeStore.saveLastGuestName(cleanRequester)

        val now = System.currentTimeMillis()
        dao.insertRequest(
            SongRequestEntity(
                stageId = stageId,
                requesterName = cleanRequester,
                tableNumber = tableNumber?.trim()?.takeIf { it.isNotEmpty() }?.take(20),
                songTitle = cleanTitle,
                artistName = cleanArtist,
                dedication = dedication?.trim()?.takeIf { it.isNotEmpty() }?.take(160),
                vibeTag = vibeTag?.trim()?.takeIf { it.isNotEmpty() }?.take(30),
                status = RequestStatus.QUEUED.raw,
                source = RequestSource.GUEST.raw,
                upvoteCount = 0,
                guestUpvoted = false,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
        return Result.success(Unit)
    }

    suspend fun addPlaylistSong(
        stageId: Long,
        songTitle: String,
        artistName: String,
        note: String?
    ): Result<Unit> {
        val cleanTitle = songTitle.trim().take(100)
        val cleanArtist = artistName.trim().take(80)
        if (cleanTitle.isEmpty()) {
            return Result.failure(IllegalArgumentException("Judul lagu wajib diisi."))
        }
        if (cleanArtist.isEmpty()) {
            return Result.failure(IllegalArgumentException("Nama penyanyi/band wajib diisi."))
        }
        val now = System.currentTimeMillis()
        dao.insertRequest(
            SongRequestEntity(
                stageId = stageId,
                requesterName = "Playlist Musisi",
                tableNumber = null,
                songTitle = cleanTitle,
                artistName = cleanArtist,
                dedication = note?.trim()?.takeIf { it.isNotEmpty() }?.take(160),
                vibeTag = null,
                status = RequestStatus.QUEUED.raw,
                source = RequestSource.MUSICIAN.raw,
                upvoteCount = 0,
                guestUpvoted = false,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
        return Result.success(Unit)
    }

    suspend fun promoteGuestRequestToPlaylist(requestId: Long) {
        dao.updateRequestSource(
            requestId = requestId,
            source = RequestSource.MUSICIAN.raw,
            now = System.currentTimeMillis()
        )
    }

    suspend fun editSongRequest(
        requestId: Long,
        requesterName: String,
        tableNumber: String?,
        songTitle: String,
        artistName: String,
        dedication: String?,
        vibeTag: String?
    ): Result<Unit> {
        val cleanTitle = songTitle.trim().take(100)
        val cleanArtist = artistName.trim().take(80)
        if (cleanTitle.isEmpty()) {
            return Result.failure(IllegalArgumentException("Judul lagu wajib diisi."))
        }
        if (cleanArtist.isEmpty()) {
            return Result.failure(IllegalArgumentException("Nama penyanyi/band wajib diisi."))
        }
        val cleanRequester = requesterName.trim().take(50)
        if (cleanRequester.isEmpty()) {
            return Result.failure(IllegalArgumentException("Nama kamu wajib diisi."))
        }
        passcodeStore.saveLastGuestName(cleanRequester)

        dao.updateQueuedRequest(
            requestId = requestId,
            songTitle = cleanTitle,
            artistName = cleanArtist,
            requesterName = cleanRequester,
            tableNumber = tableNumber?.trim()?.takeIf { it.isNotEmpty() }?.take(20),
            dedication = dedication?.trim()?.takeIf { it.isNotEmpty() }?.take(160),
            vibeTag = vibeTag?.trim()?.takeIf { it.isNotEmpty() }?.take(30),
            now = System.currentTimeMillis()
        )
        return Result.success(Unit)
    }

    suspend fun toggleUpvote(request: SongRequestEntity) {
        if (request.requestStatus != RequestStatus.QUEUED) return
        val nextUpvoted = !request.guestUpvoted
        val nextCount = if (nextUpvoted) request.upvoteCount + 1 else (request.upvoteCount - 1).coerceAtLeast(0)
        dao.updateUpvote(
            requestId = request.id,
            upvoteCount = nextCount,
            guestUpvoted = nextUpvoted,
            now = System.currentTimeMillis()
        )
    }

    suspend fun deleteRequest(requestId: Long) {
        dao.deleteRequestById(requestId)
    }

    suspend fun setRequestAsNowPlaying(stageId: Long, request: SongRequestEntity) {
        dao.setRequestAsNowPlaying(stageId, request, System.currentTimeMillis())
    }

    suspend fun updateRequestStatus(
        stageId: Long,
        requestId: Long,
        newStatus: RequestStatus,
        clearNowPlaying: Boolean
    ) {
        dao.updateStatusAndSyncNowPlaying(
            stageId = stageId,
            requestId = requestId,
            newStatus = newStatus,
            clearNowPlaying = clearNowPlaying,
            now = System.currentTimeMillis()
        )
    }

    suspend fun toggleAcceptingRequests(stageId: Long, accepting: Boolean) {
        dao.updateAcceptingRequests(stageId, accepting, System.currentTimeMillis())
    }

    suspend fun updateStageDetails(
        stageId: Long,
        cafeName: String,
        title: String,
        performerName: String
    ): Result<Unit> {
        val cleanCafe = cafeName.trim().take(80)
        val cleanTitle = title.trim().take(80)
        val cleanPerformer = performerName.trim().take(60)
        if (cleanCafe.isEmpty() || cleanTitle.isEmpty() || cleanPerformer.isEmpty()) {
            return Result.failure(IllegalArgumentException("Semua informasi panggung wajib diisi."))
        }
        dao.updateStageDetails(
            stageId = stageId,
            cafeName = cleanCafe,
            title = cleanTitle,
            performerName = cleanPerformer,
            now = System.currentTimeMillis()
        )
        return Result.success(Unit)
    }

    suspend fun updateArtistProfile(
        stageId: Long,
        performerName: String,
        artistGenre: String,
        artistBio: String,
        performDate: String,
        performTime: String
    ): Result<Unit> {
        val cleanPerformer = performerName.trim().take(60)
        val cleanGenre = artistGenre.trim().take(60)
        val cleanBio = artistBio.trim().take(240)
        val cleanDate = performDate.trim().take(60)
        val cleanTime = performTime.trim().take(40)
        if (cleanPerformer.isEmpty() || cleanDate.isEmpty()) {
            return Result.failure(IllegalArgumentException("Nama artis dan tanggal perform wajib diisi."))
        }
        dao.updateArtistProfile(
            stageId = stageId,
            performerName = cleanPerformer,
            artistGenre = cleanGenre.ifBlank { "Acoustic Live" },
            artistBio = cleanBio.ifBlank { "Live music performance di Katarasa." },
            performDate = cleanDate,
            performTime = cleanTime.ifBlank { "20:00 WIB" },
            now = System.currentTimeMillis()
        )
        return Result.success(Unit)
    }

    suspend fun updateArtistImage(stageId: Long, imagePath: String?) {
        dao.updateArtistImage(stageId, imagePath, System.currentTimeMillis())
    }

    suspend fun updateSawerInfo(
        stageId: Long,
        recipient: String,
        message: String
    ): Result<Unit> {
        val cleanRecipient = recipient.trim().take(60)
        val cleanMessage = message.trim().take(180)
        if (cleanRecipient.isEmpty()) {
            return Result.failure(IllegalArgumentException("Nama penerima sawer wajib diisi."))
        }
        dao.updateSawerInfo(
            stageId = stageId,
            recipient = cleanRecipient,
            message = cleanMessage.ifBlank { "Scan barcode QRIS untuk mendukung musisi malam ini." },
            now = System.currentTimeMillis()
        )
        return Result.success(Unit)
    }

    suspend fun updateQrisImage(stageId: Long, imagePath: String?) {
        dao.updateQrisImage(stageId, imagePath, System.currentTimeMillis())
    }

    suspend fun resetQueueForNewNight(stageId: Long) {
        dao.clearRequestsForStage(stageId)
        dao.updateNowPlaying(stageId, null, null, null, System.currentTimeMillis())
        dao.updateAcceptingRequests(stageId, true, System.currentTimeMillis())
    }

    suspend fun addRepertoireSong(
        stageId: Long,
        title: String,
        artist: String,
        genre: String?
    ): Result<Unit> {
        val cleanTitle = title.trim().take(100)
        val cleanArtist = artist.trim().take(80)
        if (cleanTitle.isEmpty() || cleanArtist.isEmpty()) {
            return Result.failure(IllegalArgumentException("Judul lagu dan artis wajib diisi."))
        }
        dao.insertRepertoireSong(
            RepertoireSongEntity(
                stageId = stageId,
                title = cleanTitle,
                artist = cleanArtist,
                genre = genre?.trim()?.takeIf { it.isNotEmpty() }?.take(30),
                createdAtMillis = System.currentTimeMillis()
            )
        )
        return Result.success(Unit)
    }

    suspend fun deleteRepertoireSong(songId: Long) {
        dao.deleteRepertoireSongById(songId)
    }
}
