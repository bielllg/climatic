package com.example.viewmodel

import android.app.Application
import android.location.Location
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.api.WeatherApi
import com.example.data.database.AppDatabase
import com.example.data.model.WeatherResult
import com.example.data.model.CitySuggestion
import com.example.data.model.CityNotFoundException
import com.example.data.repository.WeatherRepository
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

sealed interface WeatherUiState {
    object Idle : WeatherUiState
    object Loading : WeatherUiState
    data class Success(val weather: WeatherResult) : WeatherUiState
    data class Error(val message: String) : WeatherUiState
    data class CityNotFound(val query: String, val suggestions: List<CitySuggestion>) : WeatherUiState
}

class WeatherViewModel(application: Application) : AndroidViewModel(application) {

    // Initialize network, db and repositories directly inside ViewModel or Factory to be robust
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        })
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl("https://api.openweathermap.org/data/2.5/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    private val weatherApi = retrofit.create(WeatherApi::class.java)
    private val database = AppDatabase.getDatabase(application)
    private val repository = WeatherRepository(weatherApi, database.weatherDao(), moshi)

    // UI States
    private val _uiState = MutableStateFlow<WeatherUiState>(WeatherUiState.Idle)
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _isSplashScreen = MutableStateFlow(true)
    val isSplashScreen: StateFlow<Boolean> = _isSplashScreen.asStateFlow()

    // Search History State Flow from Database
    val searchHistory: StateFlow<List<String>> = repository.searchHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Check if real API keys are present
    val isApiConfigured: Boolean
        get() = repository.isRealApiKeyConfigured()

    // Fused Location Client for geolocalization features
    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(application)

    // Job representing the automatic updates loop
    private var autoUpdateJob: Job? = null

    init {
        // Run splash screen delay then load cached weather or default city
        viewModelScope.launch {
            delay(2000) // Show beautiful splash screen for 2s
            
            // Try to load cached weather first
            repository.lastWeatherCache.first()?.let { cached ->
                _uiState.value = WeatherUiState.Success(cached)
                _isSplashScreen.value = false
                startAutoUpdateLoop(cached.current.cityName)
            } ?: run {
                // If no cache, fetch default city (e.g. "São Paulo" or geoloc)
                fetchWeatherData("São Paulo", isInitialLoad = true)
            }
        }
    }

    /**
     * Search and retrieve weather for a custom city query
     */
    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun searchCity(city: String) {
        if (city.trim().isEmpty()) return
        fetchWeatherData(city)
    }

    fun refreshWeather() {
        val currentState = _uiState.value
        if (currentState is WeatherUiState.Success) {
            viewModelScope.launch {
                _isRefreshing.value = true
                try {
                    val result = repository.fetchWeather(currentState.weather.current.cityName)
                    _uiState.value = WeatherUiState.Success(result)
                } catch (e: Exception) {
                    // Fail gracefully, keep existing success state but trigger toast/event
                } finally {
                    _isRefreshing.value = false
                }
            }
        }
    }

    fun deleteHistoryItem(item: String) {
        viewModelScope.launch {
            repository.deleteHistoryItem(item)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }

    /**
     * Fetch weather data either using city name
     */
    private fun fetchWeatherData(city: String, isInitialLoad: Boolean = false) {
        viewModelScope.launch {
            if (!isInitialLoad) _uiState.value = WeatherUiState.Loading
            try {
                val result = repository.fetchWeather(city)
                _uiState.value = WeatherUiState.Success(result)
                startAutoUpdateLoop(result.current.cityName)
            } catch (e: CityNotFoundException) {
                _uiState.value = WeatherUiState.CityNotFound(e.query, e.suggestions)
            } catch (e: Exception) {
                _uiState.value = WeatherUiState.Error(
                    e.localizedMessage ?: "Erro ao obter dados de clima. Verifique sua conexão."
                )
            } finally {
                _isSplashScreen.value = false
            }
        }
    }

    /**
     * Geolocalisation trigger to discover automatic current city
     */
    fun fetchWeatherFromLocation() {
        _uiState.value = WeatherUiState.Loading
        try {
            // First check lastLocation which is fast and extremely reliable on emulators/devices
            fusedLocationClient.lastLocation.addOnSuccessListener { lastLoc: Location? ->
                if (lastLoc != null) {
                    fetchWeatherForLocationResult(lastLoc)
                } else {
                    // Fallback to getCurrentLocation with HIGH_ACCURACY if lastLocation is null
                    fetchFreshLocation()
                }
            }.addOnFailureListener { e ->
                // Fallback to getCurrentLocation directly if lastLocation fails
                fetchFreshLocation()
            }
        } catch (unsecured: SecurityException) {
            _uiState.value = WeatherUiState.Error("Permissão de localização negada pelo sistema.")
            viewModelScope.launch {
                delay(2000)
                fetchWeatherData("São Paulo")
            }
        }
    }

    private fun fetchFreshLocation() {
        try {
            fusedLocationClient.getCurrentLocation(
                Priority.PRIORITY_HIGH_ACCURACY,
                null
            ).addOnSuccessListener { freshLoc: Location? ->
                if (freshLoc != null) {
                    fetchWeatherForLocationResult(freshLoc)
                } else {
                    handleLocationFailure("Não foi possível determinar a localização atual.")
                }
            }.addOnFailureListener { e ->
                handleLocationFailure("Erro ao buscar localização em tempo real: ${e.message}")
            }
        } catch (unsecured: SecurityException) {
            handleLocationFailure("Permissão de localização negada.")
        }
    }

    private fun fetchWeatherForLocationResult(location: Location) {
        viewModelScope.launch {
            try {
                val result = repository.fetchWeatherByLocation(location.latitude, location.longitude)
                _uiState.value = WeatherUiState.Success(result)
                startAutoUpdateLoop(result.current.cityName)
            } catch (e: Exception) {
                _uiState.value = WeatherUiState.Error(
                    e.localizedMessage ?: "Erro de geolocalização. Carregando padrão."
                )
                fetchWeatherData("São Paulo")
            }
        }
    }

    private fun handleLocationFailure(message: String) {
        _uiState.value = WeatherUiState.Error(message)
        viewModelScope.launch {
            delay(2000)
            fetchWeatherData("São Paulo")
        }
    }

    /**
     * Automatic ticker to keep the weather up to date every 5 minutes (300,000 milisec)
     */
    private fun startAutoUpdateLoop(cityName: String) {
        autoUpdateJob?.cancel()
        autoUpdateJob = viewModelScope.launch {
            while (true) {
                delay(300_000) // 5 minutes refresh ticker interval
                try {
                    val refreshed = repository.fetchWeather(cityName)
                    _uiState.value = WeatherUiState.Success(refreshed)
                } catch (e: Exception) {
                    // Fail silently, keep showing last weather
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        autoUpdateJob?.cancel()
    }

    companion object {
        val Factory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: androidx.lifecycle.viewmodel.CreationExtras): T {
                val application = extras[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]
                return WeatherViewModel(application!!) as T
            }
        }
    }
}
