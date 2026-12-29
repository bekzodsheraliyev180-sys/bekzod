package com.example.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ProjectRepository
import com.example.model.MakerProject
import com.example.model.QuizQuestion
import com.example.model.ShopProduct
import com.example.model.StarterTemplates
import com.example.model.ThemeKey
import com.example.model.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MainViewModel(
    private val repository: ProjectRepository,
    private val currentUserId: String,
    private val currentUserName: String
) : ViewModel() {

    val myProjectsState: StateFlow<UiState<List<MakerProject>>> = repository
        .observeMyProjects(currentUserId)
        .map<List<MakerProject>, UiState<List<MakerProject>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiState.Error((firestoreError ?: error).localizedMessage ?: "Loyihalarni yuklab bo'lmadi"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val publicProjectsState: StateFlow<UiState<List<MakerProject>>> = repository
        .observePublicProjects()
        .map<List<MakerProject>, UiState<List<MakerProject>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiState.Error((firestoreError ?: error).localizedMessage ?: "Hamjamiyat loyihalari yuklanmadi"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    private val _editorDraft = MutableStateFlow<MakerProject?>(null)
    val editorDraft: StateFlow<MakerProject?> = _editorDraft.asStateFlow()

    private val _activePlayerProject = MutableStateFlow<MakerProject?>(null)
    val activePlayerProject: StateFlow<MakerProject?> = _activePlayerProject.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _isLookingUpCode = MutableStateFlow(false)
    val isLookingUpCode: StateFlow<Boolean> = _isLookingUpCode.asStateFlow()

    private val _shareSheetProject = MutableStateFlow<MakerProject?>(null)
    val shareSheetProject: StateFlow<MakerProject?> = _shareSheetProject.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun openShareSheet(project: MakerProject) {
        _shareSheetProject.value = project
    }

    fun closeShareSheet() {
        _shareSheetProject.value = null
    }

    fun startNewQuiz() {
        _editorDraft.value = StarterTemplates.createQuiz(currentUserId, currentUserName)
    }

    fun startNewShop() {
        _editorDraft.value = StarterTemplates.createShop(currentUserId, currentUserName)
    }

    fun openEditorForProject(project: MakerProject) {
        _editorDraft.value = project.copy()
    }

    fun updateDraft(transform: (MakerProject) -> MakerProject) {
        _editorDraft.update { current -> current?.let(transform) }
    }

    fun setDraftTitle(title: String) = updateDraft { it.copy(title = title.take(80)) }
    fun setDraftDescription(desc: String) = updateDraft { it.copy(description = desc.take(300)) }
    fun setDraftTheme(themeKey: ThemeKey) = updateDraft { it.copy(themeKey = themeKey.name) }
    fun setDraftEmoji(emoji: String) = updateDraft { it.copy(coverEmoji = emoji, coverImageData = null) }
    fun setDraftCoverImage(dataUri: String?) = updateDraft { it.copy(coverImageData = dataUri) }
    fun setDraftPublic(visible: Boolean) = updateDraft { it.copy(publicVisible = visible) }

    fun setQuizTimer(seconds: Long) = updateDraft { it.copy(quizTimerSeconds = seconds.coerceIn(0L, 180L)) }
    fun setQuizShuffle(shuffle: Boolean) = updateDraft { it.copy(quizShuffle = shuffle) }
    fun setQuizPoints(points: Long) = updateDraft { it.copy(quizPointsPerCorrect = points.coerceIn(1L, 1000L)) }

    fun addQuizQuestion() = updateDraft {
        if (it.quizQuestions.size >= 30) return@updateDraft it
        it.copy(
            quizQuestions = it.quizQuestions + QuizQuestion(
                prompt = "",
                options = listOf("", "", "", ""),
                correctIndex = 0,
                explanation = ""
            )
        )
    }

    fun updateQuizQuestion(index: Int, updated: QuizQuestion) = updateDraft {
        if (index !in it.quizQuestions.indices) return@updateDraft it
        val mutable = it.quizQuestions.toMutableList()
        mutable[index] = updated
        it.copy(quizQuestions = mutable)
    }

    fun removeQuizQuestion(index: Int) = updateDraft {
        if (it.quizQuestions.size <= 1 || index !in it.quizQuestions.indices) return@updateDraft it
        it.copy(quizQuestions = it.quizQuestions.toMutableList().also { list -> list.removeAt(index) })
    }

    fun setShopCurrency(currency: String) = updateDraft { it.copy(shopCurrency = currency.take(16)) }
    fun setShopContact(contact: String) = updateDraft { it.copy(shopContact = contact.take(80)) }
    fun setShopButtonLabel(label: String) = updateDraft { it.copy(shopButtonLabel = label.take(40)) }

    fun addShopProduct() = updateDraft {
        if (it.shopProducts.size >= 40) return@updateDraft it
        it.copy(
            shopProducts = it.shopProducts + ShopProduct(
                name = "",
                price = 0L,
                description = "",
                emoji = "📦"
            )
        )
    }

    fun updateShopProduct(index: Int, updated: ShopProduct) = updateDraft {
        if (index !in it.shopProducts.indices) return@updateDraft it
        val mutable = it.shopProducts.toMutableList()
        mutable[index] = updated
        it.copy(shopProducts = mutable)
    }

    fun removeShopProduct(index: Int) = updateDraft {
        if (it.shopProducts.size <= 1 || index !in it.shopProducts.indices) return@updateDraft it
        it.copy(shopProducts = it.shopProducts.toMutableList().also { list -> list.removeAt(index) })
    }

    fun openPlayer(project: MakerProject) {
        _activePlayerProject.value = project
        viewModelScope.launch {
            repository.incrementPlayCount(project)
        }
    }

    fun openProjectByCode(code: String, onFound: (MakerProject) -> Unit) {
        if (_isLookingUpCode.value) return
        viewModelScope.launch {
            _isLookingUpCode.value = true
            val result = repository.findByShareCode(code)
            _isLookingUpCode.value = false
            result.fold(
                onSuccess = { project ->
                    if (project != null) {
                        openPlayer(project)
                        onFound(project)
                    } else {
                        _snackbarMessage.value = "Bu kod bo'yicha loyiha topilmadi."
                    }
                },
                onFailure = { e ->
                    _snackbarMessage.value = e.message ?: "Kodni tekshirishda xatolik."
                }
            )
        }
    }

    fun publishCurrentDraft(onPublished: (MakerProject) -> Unit) {
        val draft = _editorDraft.value ?: return
        if (draft.title.isBlank()) {
            _snackbarMessage.value = "Avval loyiha nomini kiriting."
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveProject(draft)
            _isSaving.value = false
            result.fold(
                onSuccess = { saved ->
                    _editorDraft.value = saved
                    _shareSheetProject.value = saved
                    _snackbarMessage.value = "Nashr qilindi! Kod: ${saved.shareCode}"
                    onPublished(saved)
                },
                onFailure = { e ->
                    _snackbarMessage.value = e.localizedMessage ?: "Saqlashda xatolik yuz berdi."
                }
            )
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            val result = repository.deleteProject(projectId)
            result.fold(
                onSuccess = { _snackbarMessage.value = "Loyiha o'chirildi." },
                onFailure = { e -> _snackbarMessage.value = e.localizedMessage ?: "O'chirishda xatolik." }
            )
        }
    }
}
