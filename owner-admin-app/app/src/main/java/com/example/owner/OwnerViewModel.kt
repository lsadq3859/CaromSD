package com.example.owner

import android.app.Application
import androidx.credentials.CredentialManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class OwnerViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = OwnerRepository(application)
    private val credentialManager = CredentialManager.create(application)

    private val _uiState = MutableStateFlow(OwnerUiState())
    val uiState: StateFlow<OwnerUiState> = _uiState.asStateFlow()

    fun checkSession(context: android.content.Context) {
        viewModelScope.launch {
            _uiState.update { it.copy(authState = AuthGateState.Checking, statusMessageAr = null) }
            val result = checkExistingOwnerSession(context, credentialManager)
            _uiState.update { it.copy(authState = result) }
            if (result is AuthGateState.Authorized) {
                refreshAll()
            }
        }
    }

    fun signIn(context: android.content.Context) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, statusMessageAr = null) }
            val result = signInOwnerWithGoogle(context, credentialManager)
            _uiState.update { it.copy(authState = result, isBusy = false) }
            if (result is AuthGateState.Authorized) {
                refreshAll()
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            signOutOwner(credentialManager)
            _uiState.update {
                OwnerUiState(authState = AuthGateState.SignedOut())
            }
        }
    }

    fun selectTab(tab: OwnerTab) {
        _uiState.update { it.copy(activeTab = tab, statusMessageAr = null) }
        when (tab) {
            OwnerTab.GIFTS -> {
                val target = resolveTargetUid(_uiState.value)
                if (target != null) refreshPlayerGifts(target)
            }
            OwnerTab.LOGS -> refreshAuditLogs()
            OwnerTab.SEND -> Unit
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun selectPlayer(player: PlayerSummary) {
        _uiState.update {
            it.copy(
                selectedPlayer = player,
                manualTargetUid = player.uid,
                statusMessageAr = null
            )
        }
        refreshPlayerGifts(player.uid)
    }

    fun updateManualTargetUid(uid: String) {
        val cleaned = uid.trim()
        val matched = _uiState.value.players.firstOrNull { it.uid == cleaned }
        _uiState.update {
            it.copy(
                manualTargetUid = uid,
                selectedPlayer = matched,
                statusMessageAr = null
            )
        }
    }

    fun applyPreset(preset: GiftPreset) {
        _uiState.update {
            it.copy(
                coinsInput = preset.coins.toString(),
                gemsInput = preset.gems.toString(),
                titleArInput = preset.titleAr,
                titleEnInput = preset.titleEn,
                statusMessageAr = null
            )
        }
    }

    fun updateCoinsInput(value: String) {
        _uiState.update { it.copy(coinsInput = value.filter { ch -> ch.isDigit() }.take(7)) }
    }

    fun updateGemsInput(value: String) {
        _uiState.update { it.copy(gemsInput = value.filter { ch -> ch.isDigit() }.take(5)) }
    }

    fun updateTitleAr(value: String) {
        _uiState.update { it.copy(titleArInput = value.take(MAX_TITLE_LEN)) }
    }

    fun updateTitleEn(value: String) {
        _uiState.update { it.copy(titleEnInput = value.take(MAX_TITLE_LEN)) }
    }

    fun updateNote(value: String) {
        _uiState.update { it.copy(noteInput = value.take(MAX_NOTE_LEN)) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessageAr = null) }
    }

    fun refreshAll() {
        refreshPlayers()
        refreshAuditLogs()
        val target = resolveTargetUid(_uiState.value)
        if (target != null) refreshPlayerGifts(target)
    }

    fun refreshPlayers() {
        if (_uiState.value.authState !is AuthGateState.Authorized) return
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingPlayers = true) }
            runCatching { repository.loadPlayers() }
                .onSuccess { list ->
                    _uiState.update { current ->
                        val refreshedSelected = current.selectedPlayer?.let { prev ->
                            list.firstOrNull { it.uid == prev.uid } ?: prev
                        } ?: list.firstOrNull()
                        current.copy(
                            players = list,
                            selectedPlayer = refreshedSelected,
                            manualTargetUid = current.manualTargetUid.ifBlank { refreshedSelected?.uid.orEmpty() },
                            isRefreshingPlayers = false
                        )
                    }
                    val target = resolveTargetUid(_uiState.value)
                    if (target != null && _uiState.value.playerGifts.isEmpty()) {
                        refreshPlayerGifts(target)
                    }
                }
                .onFailure {
                    _uiState.update {
                        it.copy(
                            isRefreshingPlayers = false,
                            statusMessageAr = "تعذر تحميل قائمة اللاعبين حاليا.",
                            isStatusError = true
                        )
                    }
                }
        }
    }

    fun refreshPlayerGifts(targetUid: String? = null) {
        if (_uiState.value.authState !is AuthGateState.Authorized) return
        val uid = (targetUid ?: resolveTargetUid(_uiState.value)) ?: return
        if (!isValidFirestoreId(uid)) return

        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingGifts = true) }
            runCatching { repository.loadPlayerGifts(uid) }
                .onSuccess { gifts ->
                    _uiState.update {
                        it.copy(playerGifts = gifts, isRefreshingGifts = false)
                    }
                }
                .onFailure {
                    _uiState.update {
                        it.copy(
                            isRefreshingGifts = false,
                            statusMessageAr = "تعذر تحميل هدايا هذا اللاعب.",
                            isStatusError = true
                        )
                    }
                }
        }
    }

    fun refreshAuditLogs() {
        if (_uiState.value.authState !is AuthGateState.Authorized) return
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingLogs = true) }
            runCatching { repository.loadAuditLogs() }
                .onSuccess { logs ->
                    _uiState.update { it.copy(auditLogs = logs, isRefreshingLogs = false) }
                }
                .onFailure {
                    _uiState.update {
                        it.copy(
                            isRefreshingLogs = false,
                            statusMessageAr = "تعذر تحميل سجل العمليات حاليا.",
                            isStatusError = true
                        )
                    }
                }
        }
    }

    fun sendGift() {
        val state = _uiState.value
        val auth = state.authState as? AuthGateState.Authorized ?: return
        val targetUid = resolveTargetUid(state)
        if (targetUid == null || !isValidFirestoreId(targetUid)) {
            _uiState.update {
                it.copy(
                    statusMessageAr = "اختر لاعبا من القائمة أو أدخل معرف لاعب صحيح.",
                    isStatusError = true
                )
            }
            return
        }
        val coins = state.coinsInput.toLongOrNull() ?: 0L
        val gems = state.gemsInput.toLongOrNull() ?: 0L
        if (coins !in 0L..MAX_GIFT_COINS || gems !in 0L..MAX_GIFT_GEMS) {
            _uiState.update {
                it.copy(
                    statusMessageAr = "الحد الأقصى للهدية الواحدة هو مليون عملة أو خمسون ألف جوهرة.",
                    isStatusError = true
                )
            }
            return
        }
        if (coins <= 0L && gems <= 0L) {
            _uiState.update {
                it.copy(
                    statusMessageAr = "أدخل عددا أكبر من صفر للعملات أو الجواهر.",
                    isStatusError = true
                )
            }
            return
        }

        val targetName = state.selectedPlayer?.takeIf { it.uid == targetUid }?.username.orEmpty()
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, statusMessageAr = null) }
            runCatching {
                repository.sendGiftAndLog(
                    adminUid = auth.uid,
                    targetUid = targetUid,
                    targetName = targetName,
                    coins = coins,
                    gems = gems,
                    titleAr = state.titleArInput,
                    titleEn = state.titleEnInput,
                    note = state.noteInput
                )
            }.onSuccess {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        noteInput = "",
                        statusMessageAr = "تم إرسال الهدية وتسجيلها في السجل بنجاح.",
                        isStatusError = false
                    )
                }
                refreshPlayerGifts(targetUid)
                refreshAuditLogs()
            }.onFailure {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        statusMessageAr = "فشل إرسال الهدية. تحقق من الصلاحيات والاتصال.",
                        isStatusError = true
                    )
                }
            }
        }
    }

    fun cancelGift(gift: GiftRecord) {
        val state = _uiState.value
        val auth = state.authState as? AuthGateState.Authorized ?: return
        if (gift.claimed) {
            _uiState.update {
                it.copy(
                    statusMessageAr = "تم استلام هذه الهدية بالفعل ولا يمكن إلغاؤها.",
                    isStatusError = true
                )
            }
            return
        }
        val targetName = state.players.firstOrNull { it.uid == gift.targetUid }?.username.orEmpty()
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, statusMessageAr = null) }
            runCatching {
                repository.cancelUnclaimedGiftAndLog(
                    adminUid = auth.uid,
                    gift = gift,
                    targetName = targetName
                )
            }.onSuccess {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        statusMessageAr = "تم إلغاء الهدية غير المستلمة وتسجيل العملية.",
                        isStatusError = false
                    )
                }
                refreshPlayerGifts(gift.targetUid)
                refreshAuditLogs()
            }.onFailure {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        statusMessageAr = "تعذر إلغاء الهدية. ربما استلمها اللاعب للتو.",
                        isStatusError = true
                    )
                }
            }
        }
    }

    private fun resolveTargetUid(state: OwnerUiState): String? {
        val manual = state.manualTargetUid.trim()
        if (manual.isNotEmpty()) return manual
        return state.selectedPlayer?.uid
    }
}
