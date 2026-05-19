package ru.mobile.mob5lab

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FlightViewModel(
    private val repository: FlightRepository,
    private val preferences: UserPreferencesRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _selectedAirport = MutableStateFlow<Airport?>(null)
    val selectedAirport = _selectedAirport.asStateFlow()

    init {
        // Восстановление состояния при перезапуске приложения
        viewModelScope.launch {
            preferences.searchQuery.collect { savedQuery ->
                if (_searchQuery.value.isEmpty() && savedQuery.isNotEmpty()) {
                    _searchQuery.value = savedQuery

                    // Пытаемся автоматически выбрать аэропорт, если сохраненный запрос - это точный код IATA
                    val match = repository.searchAirports(savedQuery).find { it.iataCode == savedQuery }
                    if (match != null) {
                        _selectedAirport.value = match
                    }
                }
            }
        }
    }

    // Вызывается только при ручном вводе текста пользователем
    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        _selectedAirport.value = null // Сбрасываем выбранный аэропорт, так как пользователь снова ищет
        viewModelScope.launch {
            preferences.saveSearchQuery(query)
        }
    }

    // Вызывается при клике на подсказку из автозаполнения
    fun selectAirport(airport: Airport) {
        _searchQuery.value = airport.iataCode
        _selectedAirport.value = airport // Фиксируем выбор, чтобы показать список рейсов
        viewModelScope.launch {
            preferences.saveSearchQuery(airport.iataCode)
        }
    }

    fun toggleFavorite(flight: Flight) {
        repository.toggleFavorite(flight)
    }

    // Реактивное автозаполнение: показываем подсказки, только если аэропорт еще НЕ выбран
    val autocompleteResults: StateFlow<List<Airport>> = combine(searchQuery, selectedAirport) { query, selected ->
        if (selected != null) emptyList() else repository.searchAirports(query)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Главная логика отображения: Рейсы выбранного аэропорта ИЛИ Избранное
    val displayedFlights: StateFlow<List<Flight>> = combine(
        selectedAirport, searchQuery, repository.favoriteRoutes
    ) { selected, query, _ ->
        when {
            // Если кликнули на аэропорт - показываем все возможные рейсы из него
            selected != null -> repository.getFlightsFrom(selected.iataCode)
            // Если очистили строку поиска - показываем сохраненные избранные направления
            query.isBlank() -> repository.getFavoriteFlights()
            // Иначе (в процессе ввода) - ничего не показываем
            else -> emptyList()
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}

// Фабрика для ViewModel
class FlightViewModelFactory(
    private val repository: FlightRepository,
    private val preferences: UserPreferencesRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return FlightViewModel(repository, preferences) as T
    }
}