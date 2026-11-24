package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PromoCode
import com.example.data.PromoCodeDraft
import com.example.data.PromoCodeRepository
import com.example.data.RedemptionRecord
import com.example.data.formatArabicFirestoreError
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class PromoFilter {
    ALL,
    ACTIVE,
    INACTIVE,
    EXPIRED,
}

sealed interface AdminScreenDestination {
    data object Dashboard : AdminScreenDestination
    data class Editor(val editingCode: PromoCode? = null) : AdminScreenDestination
    data class Redemptions(val promoCode: PromoCode) : AdminScreenDestination
}

@OptIn(ExperimentalCoroutinesApi::class)
class PromoAdminViewModel(
    private val repository: PromoCodeRepository,
) : ViewModel() {

    private val retryTrigger = MutableStateFlow(0)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedFilter = MutableStateFlow(PromoFilter.ALL)
    val selectedFilter: StateFlow<PromoFilter> = _selectedFilter.asStateFlow()

    private val _destination = MutableStateFlow<AdminScreenDestination>(AdminScreenDestination.Dashboard)
    val destination: StateFlow<AdminScreenDestination> = _destination.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _pendingToggleCodes = MutableStateFlow<Set<String>>(emptySet())
    val pendingToggleCodes: StateFlow<Set<String>> = _pendingToggleCodes.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessages = _snackbarMessages.asSharedFlow()

    val promoCodesState: StateFlow<UiState<List<PromoCode>>> = retryTrigger
        .flatMapLatest {
            repository.observePromoCodes()
                .map<List<PromoCode>, UiState<List<PromoCode>>> { UiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    Log.w(TAG, "Error observing promo codes", rootError)
                    emit(UiState.Error(formatArabicFirestoreError(rootError)))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    // Live redemption counts per promo code from /promo_codes/{codeId}/redemptions
    val redemptionCounts: StateFlow<Map<String, Int>> = promoCodesState
        .map { state ->
            when (state) {
                is UiState.Success -> state.data.map { it.effectiveCode }.distinct()
                else -> emptyList()
            }
        }
        .flatMapLatest { codeIds ->
            if (codeIds.isEmpty()) {
                flowOf(emptyMap())
            } else {
                val countFlows: List<Flow<Pair<String, Int>>> = codeIds.map { codeId ->
                    repository.observeRedemptionCount(codeId).map { count -> codeId to count }
                }
                combine(countFlows) { pairs -> pairs.toMap() }
            }
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing redemption counts", error)
            emit(emptyMap())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyMap(),
        )

    private val activeRedemptionsCodeId: Flow<String?> = destination.map { dest ->
        (dest as? AdminScreenDestination.Redemptions)?.promoCode?.effectiveCode
    }

    val redemptionsState: StateFlow<UiState<List<RedemptionRecord>>> = activeRedemptionsCodeId
        .flatMapLatest { codeId ->
            if (codeId.isNullOrBlank()) {
                flowOf(UiState.Loading)
            } else {
                repository.observeRedemptions(codeId)
                    .map<List<RedemptionRecord>, UiState<List<RedemptionRecord>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Error observing redemptions for $codeId", rootError)
                        emit(UiState.Error(formatArabicFirestoreError(rootError)))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    fun retryLoad() {
        retryTrigger.value += 1
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectFilter(filter: PromoFilter) {
        _selectedFilter.value = filter
    }

    fun openCreateEditor() {
        _destination.value = AdminScreenDestination.Editor(editingCode = null)
    }

    fun openEditEditor(promoCode: PromoCode) {
        _destination.value = AdminScreenDestination.Editor(editingCode = promoCode)
    }

    fun openRedemptions(promoCode: PromoCode) {
        _destination.value = AdminScreenDestination.Redemptions(promoCode = promoCode)
    }

    fun navigateBackToDashboard() {
        _destination.value = AdminScreenDestination.Dashboard
    }

    fun showMessage(message: String) {
        _snackbarMessages.tryEmit(message)
    }

    fun savePromoCode(
        editingCodeId: String?,
        draft: PromoCodeDraft,
        onError: (String) -> Unit,
    ) {
        if (_isSaving.value) return
        viewModelScope.launch {
            _isSaving.value = true
            val result = if (editingCodeId == null) {
                repository.createPromoCode(draft)
            } else {
                repository.updatePromoCode(editingCodeId, draft)
            }
            _isSaving.value = false

            result.onSuccess {
                val msg = if (editingCodeId == null) {
                    "تم إنشاء الكود ${draft.code} بنجاح"
                } else {
                    "تم تحديث الكود $editingCodeId بنجاح"
                }
                _snackbarMessages.tryEmit(msg)
                _destination.value = AdminScreenDestination.Dashboard
            }.onFailure { error ->
                val message = when (error) {
                    is IllegalArgumentException, is IllegalStateException ->
                        error.message ?: "يرجى التحقق من البيانات المدخلة."
                    else -> formatArabicFirestoreError(error)
                }
                onError(message)
            }
        }
    }

    fun togglePromoCodeActive(promoCode: PromoCode, newActive: Boolean) {
        val codeId = promoCode.effectiveCode
        if (codeId in _pendingToggleCodes.value) return
        viewModelScope.launch {
            _pendingToggleCodes.value = _pendingToggleCodes.value + codeId
            val result = repository.togglePromoCodeActive(codeId, newActive)
            _pendingToggleCodes.value = _pendingToggleCodes.value - codeId

            result.onSuccess {
                val msg = if (newActive) {
                    "تم تفعيل الكود $codeId"
                } else {
                    "تم إيقاف الكود $codeId"
                }
                _snackbarMessages.tryEmit(msg)
            }.onFailure { error ->
                _snackbarMessages.tryEmit(formatArabicFirestoreError(error))
            }
        }
    }

    fun deletePromoCode(promoCode: PromoCode) {
        val codeId = promoCode.effectiveCode
        viewModelScope.launch {
            val result = repository.deletePromoCode(codeId)
            result.onSuccess {
                _snackbarMessages.tryEmit("تم حذف الكود $codeId نهائياً")
            }.onFailure { error ->
                _snackbarMessages.tryEmit(formatArabicFirestoreError(error))
            }
        }
    }

    private companion object {
        const val TAG = "PromoAdminVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
