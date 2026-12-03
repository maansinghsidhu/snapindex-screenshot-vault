package io.appfactory.snapindex.ui.screens

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import io.appfactory.snapindex.AppContainer
import io.appfactory.snapindex.R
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
    @StringRes val statusMessageRes: Int? = null,
    @StringRes val statusPlanTitleRes: Int? = null,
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
        val (msg, resId, planRes) =
            when {
                state.isFoss ->
                    Triple(
                        "You are using the open-source edition. Enable Pro tools anytime in " +
                            "Settings → Developer & QA Preview.",
                        R.string.sub_status_foss,
                        null,
                    )
                state.isBillingLive ->
                    Triple(
                        "Opening Google Play checkout for ${state.selectedPlan.title}…",
                        R.string.sub_status_live_format,
                        state.selectedPlan.titleRes,
                    )
                else ->
                    Triple(
                        "Google Play checkout is opening soon. Test every Pro workflow tool anytime in " +
                            "Settings → Developer & QA Preview.",
                        R.string.sub_status_preview,
                        null,
                    )
            }
        _uiState.update {
            it.copy(statusMessage = msg, statusMessageRes = resId, statusPlanTitleRes = planRes)
        }
    }

    fun restorePurchases() {
        if (_uiState.value.isProcessing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true) }
            val result = container.entitlements.restorePurchases()
            val (msg, resId) =
                result.fold(
                    onSuccess = { restoredTier ->
                        if (restoredTier == AppTier.PRO) {
                            "SnapIndex Pro access restored." to R.string.sub_restore_pro
                        } else {
                            "Checked Google Play purchases — currently on Free Plan." to R.string.sub_restore_free
                        }
                    },
                    onFailure = {
                        "Unable to verify purchases right now. Please check your connection." to
                            R.string.sub_restore_error
                    },
                )
            _uiState.update {
                it.copy(
                    isProcessing = false,
                    statusMessage = msg,
                    statusMessageRes = resId,
                    statusPlanTitleRes = null,
                )
            }
        }
    }

    fun clearStatus() {
        _uiState.update { it.copy(statusMessage = null, statusMessageRes = null, statusPlanTitleRes = null) }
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
