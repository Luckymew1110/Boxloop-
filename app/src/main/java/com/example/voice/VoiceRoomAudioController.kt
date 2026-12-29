package com.example.voice

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Snapshot of live voice room audio state.
 * Ready to be driven by Agora, LiveKit, or WebRTC without rewriting any Compose UI.
 */
data class VoiceAudioState(
    val roomId: String? = null,
    val localUserId: String? = null,
    val isConnected: Boolean = false,
    val isMicMuted: Boolean = true,
    val isSpeakerOn: Boolean = true,
    val activeSeatIndex: Int? = null,
    val speakingUserIds: Set<String> = emptySet(),
    val sdkProvider: String = "NONE"
)

/**
 * Clean modular interface for real-time voice streaming in Boxloop voice rooms.
 * Replace [NoOpVoiceAudioController] with an Agora / LiveKit / WebRTC implementation
 * when ready to attach live audio transport.
 */
interface VoiceRoomAudioController {
    val audioState: StateFlow<VoiceAudioState>

    suspend fun joinChannel(roomId: String, localUserId: String, initialSeatIndex: Int? = null): Result<Unit>
    suspend fun leaveChannel(): Result<Unit>
    suspend fun setMicMuted(muted: Boolean): Result<Unit>
    suspend fun setSpeakerOn(enabled: Boolean): Result<Unit>
    suspend fun switchSeat(seatIndex: Int?): Result<Unit>
    fun release()
}

/**
 * Safe placeholder controller used until an external real-time audio SDK is connected.
 * Mirrors seat/mic/speaker state locally while Firestore `rooms/{roomId}/seats` remains
 * the source of truth for multi-user occupancy and mute flags.
 */
class NoOpVoiceAudioController : VoiceRoomAudioController {
    private val _audioState = MutableStateFlow(VoiceAudioState())
    override val audioState: StateFlow<VoiceAudioState> = _audioState.asStateFlow()

    override suspend fun joinChannel(
        roomId: String,
        localUserId: String,
        initialSeatIndex: Int?
    ): Result<Unit> {
        _audioState.update {
            it.copy(
                roomId = roomId,
                localUserId = localUserId,
                isConnected = false, // Flips to true once a real audio SDK joins
                activeSeatIndex = initialSeatIndex,
                isMicMuted = true,
                speakingUserIds = emptySet()
            )
        }
        return Result.success(Unit)
    }

    override suspend fun leaveChannel(): Result<Unit> {
        _audioState.update {
            VoiceAudioState(isSpeakerOn = it.isSpeakerOn)
        }
        return Result.success(Unit)
    }

    override suspend fun setMicMuted(muted: Boolean): Result<Unit> {
        _audioState.update { it.copy(isMicMuted = muted) }
        return Result.success(Unit)
    }

    override suspend fun setSpeakerOn(enabled: Boolean): Result<Unit> {
        _audioState.update { it.copy(isSpeakerOn = enabled) }
        return Result.success(Unit)
    }

    override suspend fun switchSeat(seatIndex: Int?): Result<Unit> {
        _audioState.update {
            it.copy(
                activeSeatIndex = seatIndex,
                isMicMuted = if (seatIndex == null) true else it.isMicMuted
            )
        }
        return Result.success(Unit)
    }

    override fun release() {
        _audioState.value = VoiceAudioState()
    }
}
