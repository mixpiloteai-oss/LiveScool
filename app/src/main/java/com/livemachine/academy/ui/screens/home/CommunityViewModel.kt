package com.livemachine.academy.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.livemachine.academy.data.account.AccountRepository
import com.livemachine.academy.data.account.AccountState
import com.livemachine.academy.data.admin.AdminClient
import com.livemachine.academy.domain.result.AppResult
import com.livemachine.academy.ui.appViewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Annonce de l'admin (réseau, facultative : sans connexion, rien ne s'affiche) et accès à l'administration. */
class CommunityViewModel(private val admin: AdminClient?, accounts: AccountRepository) : ViewModel() {
    private val _announcement = MutableStateFlow("")
    val announcement: StateFlow<String> = _announcement.asStateFlow()
    val isAdmin: StateFlow<Boolean> = accounts.state.map { (it as? AccountState.SignedIn)?.isAdmin == true }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    init { refresh() }

    fun refresh() {
        val client = admin ?: return
        viewModelScope.launch {
            (client.config() as? AppResult.Success)?.let { _announcement.value = it.value.announcement }
        }
    }

    companion object {
        val Factory = appViewModelFactory { c, _ -> CommunityViewModel(c.adminClient, c.accountRepository) }
    }
}
