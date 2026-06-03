package pe.bloqueallamadas.antispam.ui.screens.history

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import pe.bloqueallamadas.antispam.data.db.entity.CallLogEntity
import pe.bloqueallamadas.antispam.data.repository.CallRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*

data class HistoryUiState(
    val items: List<CallLogEntity> = emptyList(),
    val currentPage: Int = 0,
    val totalPages: Int = 1,
    val totalResults: Int = 0,
    val query: String = "",
    val filter: String = "all"
)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class HistoryViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = CallRepository(application)

    private val _filter = MutableStateFlow("all")
    val selectedFilter: StateFlow<String> = _filter

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query

    private val _currentPage = MutableStateFlow(0)

    private val debouncedQuery = _query
        .debounce { if (it.isEmpty()) 0L else 250L }
        .distinctUntilChanged()

    val uiState: StateFlow<HistoryUiState> = combine(
        _filter, debouncedQuery, _currentPage
    ) { filter, query, page -> Triple(filter, query, page) }
        .flatMapLatest { (filter, query, page) ->
            repository.observeCallsCount(filter, query).map { total ->
                val totalPages = ((total + PAGE_SIZE - 1) / PAGE_SIZE).coerceAtLeast(1)
                val safePage = page.coerceAtMost(totalPages - 1).coerceAtLeast(0)
                val items = repository.getCallsPage(filter, query, safePage, PAGE_SIZE)
                HistoryUiState(
                    items = items,
                    currentPage = safePage,
                    totalPages = totalPages,
                    totalResults = total,
                    query = query,
                    filter = filter
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryUiState())

    fun setFilter(filter: String) {
        _filter.value = filter
        _currentPage.value = 0
    }

    fun setQuery(q: String) {
        _query.value = q
        _currentPage.value = 0
    }

    fun nextPage() { _currentPage.update { it + 1 } }
    fun prevPage() { _currentPage.update { (it - 1).coerceAtLeast(0) } }

    companion object {
        private const val PAGE_SIZE = CallRepository.HISTORY_PAGE_SIZE
    }
}
