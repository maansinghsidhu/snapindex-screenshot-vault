package io.appfactory.snapindex.ui.screens

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import io.appfactory.snapindex.AppContainer
import io.appfactory.snapindex.platform.AppTier
import io.appfactory.snapindex.platform.BillingPlan
import io.appfactory.snapindex.platform.DistributionInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SubscriptionUiState(
    val tier: AppTier = AppTier.FREE,
    val isBillingLive: Boolean = false,
    val isFoss: Boolean = DistributionInfo.IS_FOSS,
    val selectedPlan: BillingPlan = BillingPlan.YEARLY,
    val isProcessing: Boolean = false,
    val statusMessage: String? = null,
)

class SubscriptionViewModel(
    private val container: AppContainer,
    private val savedState: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {
    private val _uiState =
        MutableStateFlow(
            SubscriptionUiState(
                tier = container.entitlements.tier.value,
                isBillingLive = container.entitlements.isBillingLive,
                selectedPlan =
                savedState
                    .get<String>(KEY_PLAN)
                    ?.let { runCatching { BillingPlan.valueOf(it) }.getOrNull() }
                    ?: BillingPlan.YEARLY,
            ),
        )
    val uiState: StateFlow<SubscriptionUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            container.entitlements.tier.collect { currentTier ->
                _uiState.update { it.copy(tier = currentTier) }
            }
        }
    }

    fun selectPlan(plan: BillingPlan) {
        savedState[KEY_PLAN] = plan.name
        _uiState.update { it.copy(selectedPlan = plan) }
    }

    fun requestUpgrade() {
        val state = _uiState.value
        val msg =
            when {
                state.isFoss ->
                    "You are using the open-source edition. Enable Pro tools anytime in " +
                        "Settings → Developer & QA Preview."
                state.isBillingLive ->
                    "Opening Google Play checkout for ${state.selectedPlan.title}…"
                else ->
                    "Google Play checkout is opening soon. Test every Pro workflow tool anytime in " +
                        "Settings → Developer & QA Preview."
            }
        _uiState.update { it.copy(statusMessage = msg) }
    }

    fun restorePurchases() {
        if (_uiState.value.isProcessing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true) }
            val result = container.entitlements.restorePurchases()
            val msg =
                result.fold(
                    onSuccess = { restoredTier ->
                        if (restoredTier == AppTier.PRO) {
                            "SnapIndex Pro access restored."
                        } else {
                            "Checked Google Play purchases — currently on Free Plan."
                        }
                    },
                    onFailure = { "Unable to verify purchases right now. Please check your connection." },
                )
            _uiState.update { it.copy(isProcessing = false, statusMessage = msg) }
        }
    }

    fun clearStatus() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T =
            SubscriptionViewModel(container, extras.createSavedStateHandle()) as T
    }

    private companion object {
        const val KEY_PLAN = "sub.plan"
    }
}
