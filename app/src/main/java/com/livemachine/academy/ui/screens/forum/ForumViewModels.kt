package com.livemachine.academy.ui.screens.forum

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.livemachine.academy.data.content.MachineStyles
import com.livemachine.academy.data.forum.ForumPrefs
import com.livemachine.academy.data.forum.ForumPrefsRepository
import com.livemachine.academy.data.forum.ForumReply
import com.livemachine.academy.data.forum.ForumService
import com.livemachine.academy.data.forum.ForumTopic
import com.livemachine.academy.data.forum.NewReplyRequest
import com.livemachine.academy.data.forum.NewTopicRequest
import com.livemachine.academy.data.model.MachineProfile
import com.livemachine.academy.data.repository.CourseRepository
import com.livemachine.academy.data.repository.SettingsRepository
import com.livemachine.academy.domain.forum.ForumRules
import com.livemachine.academy.domain.result.AppError
import com.livemachine.academy.domain.result.AppResult
import com.livemachine.academy.ui.appViewModelFactory
import com.livemachine.academy.ui.navigation.ForumTopicRoute
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal fun forumMessage(error: AppError): String = when (error) {
    AppError.Offline -> "Pas de connexion. Le forum a besoin d'Internet ; le reste de l'app marche hors ligne."
    AppError.RateLimited -> "Trop de demandes : réessaie dans quelques minutes."
    AppError.NotAvailable -> "Forum non configuré dans cette version."
    is AppError.Rejected -> error.message
    is AppError.QuotaExceeded -> error.message
    AppError.Unauthorized, AppError.RequiresPremium -> "Accès refusé par le serveur."
    is AppError.Unexpected -> error.message
}

data class ForumListState(
    val loading: Boolean = true,
    val topics: List<ForumTopic> = emptyList(),
    val style: String? = null,
    val error: String? = null,
    val composing: Boolean = false,
    val draftTitle: String = "",
    val draftBody: String = "",
    val draftStyle: String? = null,
    val posting: Boolean = false,
    val formError: String? = null,
)

class ForumViewModel(
    course: CourseRepository,
    settingsRepository: SettingsRepository,
    private val forum: ForumService,
    private val prefsRepository: ForumPrefsRepository,
) : ViewModel() {
    val available = forum.available

    val machine: StateFlow<MachineProfile> = settingsRepository.settings
        .map { course.machine(it.selectedMachineId) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, course.machine(null))

    val prefs: StateFlow<ForumPrefs> = prefsRepository.prefs.stateIn(viewModelScope, SharingStarted.Eagerly, ForumPrefs())

    private val _state = MutableStateFlow(ForumListState())
    val state: StateFlow<ForumListState> = _state.asStateFlow()

    val styles: List<String> get() = MachineStyles.names(machine.value)

    init {
        viewModelScope.launch {
            machine.map { it.id }.distinctUntilChanged().collect {
                _state.update { s -> s.copy(style = null) }
                refresh()
            }
        }
    }

    fun refresh() {
        if (!available) { _state.update { it.copy(loading = false, error = forumMessage(AppError.NotAvailable)) }; return }
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            when (val r = forum.topics(machine.value.id, _state.value.style)) {
                is AppResult.Success -> _state.update { it.copy(loading = false, topics = r.value) }
                is AppResult.Failure -> _state.update { it.copy(loading = false, error = forumMessage(r.error)) }
            }
        }
    }

    fun filter(style: String?) {
        _state.update { it.copy(style = style) }
        refresh()
    }

    fun compose(open: Boolean) = _state.update { it.copy(composing = open, formError = null, draftStyle = it.draftStyle ?: it.style) }
    fun onTitle(v: String) = _state.update { it.copy(draftTitle = v.take(ForumRules.TITLE_MAX), formError = null) }
    fun onBody(v: String) = _state.update { it.copy(draftBody = v.take(ForumRules.BODY_MAX), formError = null) }
    fun onDraftStyle(v: String?) = _state.update { it.copy(draftStyle = v) }

    fun setPseudo(p: String) = viewModelScope.launch { prefsRepository.setPseudo(p.take(ForumRules.PSEUDO_MAX)) }
    fun acceptRules() = viewModelScope.launch { prefsRepository.acceptRules() }

    /** Publie le sujet ; [onCreated] reçoit son id pour l'ouvrir. */
    fun post(onCreated: (String) -> Unit) {
        val s = _state.value
        if (s.posting) return
        val pseudo = prefs.value.pseudo
        val error = ForumRules.pseudoError(pseudo) ?: ForumRules.titleError(s.draftTitle) ?: ForumRules.bodyError(s.draftBody)
        if (error != null) { _state.update { it.copy(formError = error) }; return }
        _state.update { it.copy(posting = true, formError = null) }
        viewModelScope.launch {
            val request = NewTopicRequest(machine.value.id, s.draftStyle, s.draftTitle.trim(), s.draftBody.trim(), pseudo.trim())
            when (val r = forum.createTopic(request)) {
                is AppResult.Success -> {
                    _state.update { it.copy(posting = false, composing = false, draftTitle = "", draftBody = "", draftStyle = null) }
                    refresh()
                    onCreated(r.value.id)
                }
                is AppResult.Failure -> _state.update { it.copy(posting = false, formError = forumMessage(r.error)) }
            }
        }
    }

    companion object {
        val Factory = appViewModelFactory { c, _ -> ForumViewModel(c.courseRepository, c.settingsRepository, c.forumService, c.forumPrefsRepository) }
    }
}

data class ForumThreadState(
    val loading: Boolean = true,
    val topic: ForumTopic? = null,
    val replies: List<ForumReply> = emptyList(),
    val error: String? = null,
    val draft: String = "",
    val sending: Boolean = false,
    val formError: String? = null,
    val notice: String? = null,
)

class ForumTopicViewModel(
    savedStateHandle: SavedStateHandle,
    private val forum: ForumService,
    private val prefsRepository: ForumPrefsRepository,
) : ViewModel() {
    private val topicId = savedStateHandle.toRoute<ForumTopicRoute>().topicId
    val prefs: StateFlow<ForumPrefs> = prefsRepository.prefs.stateIn(viewModelScope, SharingStarted.Eagerly, ForumPrefs())
    private val _state = MutableStateFlow(ForumThreadState())
    val state: StateFlow<ForumThreadState> = _state.asStateFlow()

    init { refresh() }

    fun refresh() {
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            when (val r = forum.thread(topicId)) {
                is AppResult.Success -> _state.update { it.copy(loading = false, topic = r.value.topic, replies = r.value.replies) }
                is AppResult.Failure -> _state.update { it.copy(loading = false, error = forumMessage(r.error)) }
            }
        }
    }

    fun onDraft(v: String) = _state.update { it.copy(draft = v.take(ForumRules.BODY_MAX), formError = null) }
    fun setPseudo(p: String) = viewModelScope.launch { prefsRepository.setPseudo(p.take(ForumRules.PSEUDO_MAX)) }
    fun acceptRules() = viewModelScope.launch { prefsRepository.acceptRules() }

    fun send() {
        val s = _state.value
        if (s.sending) return
        viewModelScope.launch {
            val pseudo = prefsRepository.prefs.first().pseudo
            val error = ForumRules.pseudoError(pseudo) ?: ForumRules.bodyError(s.draft)
            if (error != null) { _state.update { it.copy(formError = error) }; return@launch }
            _state.update { it.copy(sending = true, formError = null) }
            when (val r = forum.reply(topicId, NewReplyRequest(s.draft.trim(), pseudo.trim()))) {
                is AppResult.Success -> _state.update { it.copy(sending = false, draft = "", replies = it.replies + r.value) }
                is AppResult.Failure -> _state.update { it.copy(sending = false, formError = forumMessage(r.error)) }
            }
        }
    }

    /** [kind] : « topic » ou « reply ». */
    fun report(kind: String, id: String) {
        viewModelScope.launch {
            when (val r = forum.report(kind, id)) {
                is AppResult.Success -> _state.update {
                    if (r.value && kind == "reply") it.copy(replies = it.replies.filterNot { x -> x.id == id }, notice = "Merci : message masqué après plusieurs signalements.")
                    else it.copy(notice = "Merci, signalement envoyé à la modération.")
                }
                is AppResult.Failure -> _state.update { it.copy(notice = forumMessage(r.error)) }
            }
        }
    }

    fun dismissNotice() = _state.update { it.copy(notice = null) }

    companion object {
        val Factory = appViewModelFactory { c, handle -> ForumTopicViewModel(handle, c.forumService, c.forumPrefsRepository) }
    }
}
