package com.example.viewmodel

import android.util.Log
import com.example.data.CareerFirestoreRepository
import com.example.data.CareerState
import com.example.data.CareerStateEngine
import com.example.data.CareerStateStorage
import com.example.data.DailyStreakDoc
import com.example.firebase.unwrapFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private const val SYNC_TAG = "WorkspaceSyncCoordinator"

internal class WorkspaceSyncCoordinator(
    private val userId: String?,
    private val localStorage: CareerStateStorage,
    private val firestoreRepository: CareerFirestoreRepository?,
    private val scope: CoroutineScope,
    private val uiState: MutableStateFlow<CareerOsUiState>,
    private val personalizedFreshProvider: () -> CareerState,
    private val hasUserMutated: () -> Boolean,
    private val emitToast: (title: String, detail: String) -> Unit
) {
    private var seededInitialWorkspace = false

    val isCloudSession: Boolean
        get() = !userId.isNullOrBlank() && firestoreRepository != null

    fun currentIsoDate(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time)

    fun yesterdayIsoDate(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    fun loadGuestLocalState() {
        scope.launch {
            val savedState = localStorage.loadState()
            val savedStreak = localStorage.loadDailyStreak()
            uiState.update { current ->
                current.copy(
                    careerState = if (!hasUserMutated() && savedState != null) savedState else current.careerState,
                    dailyStreak = if (!hasUserMutated()) savedStreak else current.dailyStreak,
                    todayIso = currentIsoDate(),
                    cloudSyncStatus = CloudSyncStatus.LOCAL_GUEST,
                    cloudSyncError = null
                )
            }
        }
    }

    fun startCloudListeners(uid: String) {
        val repo = firestoreRepository ?: return
        scope.launch {
            repo.observeWorkspace(uid)
                .catch { error ->
                    val firestoreError = unwrapFirestoreException(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    val message = firestoreError?.localizedMessage
                        ?: error.localizedMessage
                        ?: "Failed to sync VeloCareer workspace."
                    uiState.update {
                        it.copy(cloudSyncStatus = CloudSyncStatus.ERROR, cloudSyncError = message)
                    }
                }
                .collect { remoteState ->
                    if (remoteState == null) {
                        if (!seededInitialWorkspace) {
                            seededInitialWorkspace = true
                            val starter = localStorage.loadState() ?: personalizedFreshProvider()
                            uiState.update { it.copy(careerState = starter) }
                            persistWorkspace(starter)
                        }
                    } else {
                        seededInitialWorkspace = true
                        uiState.update {
                            it.copy(careerState = remoteState, cloudSyncStatus = CloudSyncStatus.SYNCED, cloudSyncError = null)
                        }
                    }
                }
        }

        scope.launch {
            repo.observeDailyStreak(uid)
                .catch { error ->
                    val firestoreError = unwrapFirestoreException(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w(SYNC_TAG, "Daily streak listener error: ${error.message}")
                }
                .collect { streakDoc ->
                    uiState.update { it.copy(dailyStreak = streakDoc, todayIso = currentIsoDate()) }
                }
        }
    }

    fun persistWorkspace(state: CareerState) {
        scope.launch {
            localStorage.saveState(state)
            val repo = firestoreRepository
            if (!isCloudSession || repo == null) {
                uiState.update { it.copy(cloudSyncStatus = CloudSyncStatus.LOCAL_GUEST, cloudSyncError = null) }
                return@launch
            }
            uiState.update { it.copy(cloudSyncStatus = CloudSyncStatus.SYNCING) }
            repo.saveWorkspace(state)
                .onSuccess {
                    uiState.update { it.copy(cloudSyncStatus = CloudSyncStatus.SYNCED, cloudSyncError = null) }
                }.onFailure { error ->
                    uiState.update {
                        it.copy(cloudSyncStatus = CloudSyncStatus.ERROR, cloudSyncError = error.localizedMessage ?: "Cloud sync failed.")
                    }
                }
        }
    }

    fun submitDailyCheckIn(goalTitle: String, prevStreak: DailyStreakDoc) {
        val today = currentIsoDate()
        val yesterday = yesterdayIsoDate()
        scope.launch {
            uiState.update { it.copy(isStreakSubmitting = true, todayIso = today) }
            val repo = firestoreRepository
            if (isCloudSession && repo != null) {
                repo.recordDailyCheckIn(goalTitle, today, yesterday)
                    .onSuccess { updatedDoc ->
                        uiState.update {
                            it.copy(
                                dailyStreak = updatedDoc,
                                todayIso = today,
                                isStreakSubmitting = false,
                                cloudSyncStatus = CloudSyncStatus.SYNCED,
                                cloudSyncError = null
                            )
                        }
                        emitToast(
                            "Day ${updatedDoc.streakCount} Streak Synced",
                            "Checked in today (${updatedDoc.totalCheckIns} total wins) • Cloud saved"
                        )
                    }.onFailure { error ->
                        uiState.update {
                            it.copy(
                                isStreakSubmitting = false,
                                cloudSyncStatus = CloudSyncStatus.ERROR,
                                cloudSyncError = error.localizedMessage ?: "Could not save streak check-in."
                            )
                        }
                    }
            } else {
                val updatedDoc = CareerStateEngine.computeNextDailyStreak(
                    prev = prevStreak,
                    promptTitle = goalTitle,
                    todayIso = today,
                    yesterdayIso = yesterday
                )
                uiState.update {
                    it.copy(
                        dailyStreak = updatedDoc,
                        todayIso = today,
                        isStreakSubmitting = false,
                        cloudSyncStatus = CloudSyncStatus.LOCAL_GUEST
                    )
                }
                emitToast(
                    "Day ${updatedDoc.streakCount} Streak Saved",
                    "Checked in today (${updatedDoc.totalCheckIns} total wins) • Saved on device"
                )
                localStorage.saveDailyStreak(updatedDoc)
            }
        }
    }
}
