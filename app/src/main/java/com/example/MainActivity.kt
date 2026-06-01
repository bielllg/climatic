package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ForecastDay
import com.example.ui.components.GlassmorphicCard
import com.example.ui.components.OpenWeatherMapCard
import com.example.ui.components.TemperatureChart
import com.example.ui.components.WeatherBackground
import com.example.ui.theme.*
import com.example.viewmodel.WeatherUiState
import com.example.viewmodel.WeatherViewModel
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {

    private val viewModel: WeatherViewModel by viewModels { WeatherViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                WeatherAppContent(viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherAppContent(viewModel: WeatherViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val isSplashScreen by viewModel.isSplashScreen.collectAsStateWithLifecycle()
    val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Request permissions for location automatically
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[android.Manifest.permission.ACCESS_FINE_LOCATION] ?: false
        val coarseGranted = permissions[android.Manifest.permission.ACCESS_COARSE_LOCATION] ?: false
        if (fineGranted || coarseGranted) {
            viewModel.fetchWeatherFromLocation()
        } else {
            Toast.makeText(context, "Permissão de localização necessária para detecção automática.", Toast.LENGTH_SHORT).show()
        }
    }

    // Determine current background condition representation
    val currentCondition = when (val state = uiState) {
        is WeatherUiState.Success -> state.weather.current.condition
        else -> "Sunny"
    }

    if (isSplashScreen) {
        SplashScreenView()
    } else {
        WeatherBackground(condition = currentCondition) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent, // Transparent scaffold to reveal canvas anims
                topBar = {
                    CenterAlignedTopAppBar(
                        title = {
                            Text(
                                "CLIMA PREMIUM",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 2.sp
                                ),
                                color = Color.White
                            )
                        },
                        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                            containerColor = Color.Transparent
                        ),
                        actions = {
                            IconButton(
                                onClick = {
                                    locationPermissionLauncher.launch(
                                        arrayOf(
                                            android.Manifest.permission.ACCESS_FINE_LOCATION,
                                            android.Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                },
                                modifier = Modifier.testTag("location_button")
                            ) {
                                Icon(Icons.Filled.MyLocation, contentDescription = "Detectar Localização", tint = Color.White)
                            }
                        }
                    )
                }
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .padding(horizontal = 16.dp)
                            .verticalScroll(rememberScrollState())
                            .widthIn(max = 600.dp) // Maintain beautiful adaptive padding on tablets / horizontal screens
                    ) {
                        
                        // --- Search text bar ---
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { viewModel.onSearchQueryChange(it) },
                            placeholder = { Text("Pesquise cidades, ex: Rio, São Paulo...", color = Color.White.copy(alpha = 0.6f)) },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Icone de Pesquisa", tint = Color.White) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { viewModel.onSearchQueryChange("") }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Limpar texto", tint = Color.White)
                                    }
                                }
                            },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Color.White,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.5f),
                                focusedContainerColor = Color.White.copy(alpha = 0.12f),
                                unfocusedContainerColor = Color.White.copy(alpha = 0.06f),
                                cursorColor = Color.White
                            ),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                                .testTag("search_input")
                        )

                        // Execute query when search action clicked or city selected
                        Button(
                            onClick = { 
                                if (searchQuery.isNotEmpty()) {
                                    viewModel.searchCity(searchQuery)
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = SkyBlueDark
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                                .testTag("submit_button")
                        ) {
                            Text("Buscar Clima", fontWeight = FontWeight.SemiBold)
                        }

                        // --- History Chips View ---
                        if (searchHistory.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Outlined.History,
                                    contentDescription = "Historico",
                                    tint = Color.White.copy(alpha = 0.7f),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "Buscas Recentes:",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.7f),
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    "Limpar",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TempGold,
                                    modifier = Modifier
                                        .clickable { viewModel.clearHistory() }
                                        .padding(4.dp)
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(bottom = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                searchHistory.forEach { item ->
                                    Surface(
                                        color = GlassWhite,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .border(1.dp, GlassWhiteBorder, RoundedCornerShape(12.dp))
                                            .clickable {
                                                viewModel.onSearchQueryChange(item)
                                                viewModel.searchCity(item)
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(item, color = Color.White, fontSize = 13.sp)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Icon(
                                                Icons.Outlined.Delete,
                                                contentDescription = "Deletar item",
                                                tint = Color.White.copy(alpha = 0.5f),
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .clickable { viewModel.deleteHistoryItem(item) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // --- Weather Details Layout ---
                        AnimatedContent(
                            targetState = uiState,
                            transitionSpec = {
                                fadeIn(animationSpec = tween(500)) togetherWith fadeOut(animationSpec = tween(500))
                            },
                            label = "weather_state_transition"
                        ) { state ->
                            when (state) {
                                is WeatherUiState.Loading -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(300.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            CircularProgressIndicator(color = Color.White)
                                            Spacer(modifier = Modifier.height(16.dp))
                                            Text("Buscando dados meteorológicos...", color = Color.White)
                                        }
                                    }
                                }
                                is WeatherUiState.Error -> {
                                    GlassmorphicCard {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Icon(
                                                Icons.Filled.Warning,
                                                contentDescription = "Alerta",
                                                tint = TempGold,
                                                modifier = Modifier.size(48.dp)
                                            )
                                            Spacer(modifier = Modifier.height(12.dp))
                                            Text(
                                                text = state.message,
                                                color = Color.White,
                                                textAlign = TextAlign.Center,
                                                style = MaterialTheme.typography.bodyLarge
                                            )
                                            Spacer(modifier = Modifier.height(16.dp))
                                            Button(
                                                onClick = { viewModel.searchCity("São Paulo") },
                                                colors = ButtonDefaults.buttonColors(containerColor = Color.White)
                                            ) {
                                                Text("Experimentar São Paulo", color = SkyBlueDark)
                                            }
                                        }
                                    }
                                }
                                is WeatherUiState.CityNotFound -> {
                                    GlassmorphicCard {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Icon(
                                                Icons.Filled.SearchOff,
                                                contentDescription = "Não Encontrado",
                                                tint = Color.White.copy(alpha = 0.7f),
                                                modifier = Modifier.size(48.dp)
                                            )
                                            Spacer(modifier = Modifier.height(12.dp))
                                            Text(
                                                text = "Cidade '${state.query}' não encontrada",
                                                color = Color.White,
                                                textAlign = TextAlign.Center,
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                            
                                            if (state.suggestions.isNotEmpty()) {
                                                Spacer(modifier = Modifier.height(16.dp))
                                                Text(
                                                    text = "Você quis dizer:",
                                                    color = Color.White.copy(alpha = 0.7f),
                                                    style = MaterialTheme.typography.labelMedium
                                                )
                                                Spacer(modifier = Modifier.height(8.dp))
                                                
                                                state.suggestions.forEach { suggestion ->
                                                    val fullName = listOfNotNull(suggestion.name, suggestion.state, suggestion.country).joinToString(", ")
                                                    Button(
                                                        onClick = {
                                                            viewModel.onSearchQueryChange(fullName)
                                                            viewModel.searchCity(fullName)
                                                        },
                                                        colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.15f)),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(vertical = 4.dp)
                                                    ) {
                                                        Text(fullName, color = Color.White)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                is WeatherUiState.Success -> {
                                    WeatherDetailView(weather = state.weather, viewModel = viewModel)
                                }
                                else -> {}
                            }
                        }

                        Spacer(modifier = Modifier.height(32.dp))
                    }
                }
            }
        }
    }
}

/**
 * Beautiful full screen Landing Splash Screen view with entry animation.
 */
@Composable
fun SplashScreenView() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(SkyBluePrimary, SkyBlueDark)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp)
        ) {
            // Animated Sun Icon representation
            val infiniteTransition = rememberInfiniteTransition(label = "splash")
            val scale by infiniteTransition.animateFloat(
                initialValue = 0.9f,
                targetValue = 1.1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1500, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "scale"
            )

            Box(
                modifier = Modifier
                    .size(120.dp)
                    .scale(scale)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.15f))
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.CloudQueue,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier
                        .size(80.dp)
                        .padding(bottom = 14.dp)
                )
                Icon(
                    Icons.Filled.WbSunny,
                    contentDescription = null,
                    tint = TempGold,
                    modifier = Modifier
                        .size(44.dp)
                        .offset(x = 18.dp, y = (-22).dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
            
            Text(
                text = "CLIMA",
                fontSize = 40.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                letterSpacing = 6.sp,
                textAlign = TextAlign.Center
            )
            
            Text(
                text = "PREMIUM",
                fontSize = 18.sp,
                fontWeight = FontWeight.Light,
                color = Color.White.copy(alpha = 0.8f),
                letterSpacing = 4.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(48.dp))
            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(32.dp))
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                "Detectando condições ideais...",
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal
            )
        }
    }
}

/**
 * Render complete city details containing metrics grid, 5 days rows and graphics.
 */
@Composable
fun WeatherDetailView(weather: com.example.data.model.WeatherResult, viewModel: WeatherViewModel) {
    val current = weather.current
    val forecast = weather.forecast
    val context = LocalContext.current

    // Formatting date safely
    val formattedTime = remember(current.timestamp) {
        val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
        sdf.format(Date(current.timestamp))
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        // --- Main Big Display Card ---
        GlassmorphicCard {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Filled.LocationOn,
                        contentDescription = "Localidade",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = current.cityName,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    if (current.country.isNotEmpty()) {
                        Text(
                            text = ", ${current.country}",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Light,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }

                Text(
                    text = "Atualizado às $formattedTime",
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.65f),
                    modifier = Modifier.padding(top = 2.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Beautiful Weather Dynamic Condition Icon
                Box(
                    modifier = Modifier
                        .size(90.dp)
                        .padding(4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val weatherIcon = when (current.condition) {
                        "Sunny" -> Icons.Filled.WbSunny
                        "Rainy" -> Icons.Filled.BeachAccess
                        "Stormy" -> Icons.Filled.Thunderstorm
                        "Snowy" -> Icons.Filled.AcUnit
                        "Mist" -> Icons.Filled.FilterDrama
                        "Cloudy" -> Icons.Filled.Cloud
                        else -> Icons.Filled.WbSunny
                    }
                    val iconTint = when (current.condition) {
                        "Sunny" -> TempGold
                        "Rainy" -> HumidityBlue
                        "Stormy" -> Color.White
                        "Snowy" -> Color.Cyan
                        "Mist" -> Color.LightGray
                        else -> TempGold
                    }
                    Icon(
                        imageVector = weatherIcon,
                        contentDescription = current.conditionDescription,
                        tint = iconTint,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Text(
                    text = "${current.temperature.toInt()}°C",
                    fontSize = 68.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(vertical = 4.dp)
                )

                Text(
                    text = current.conditionDescription,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // --- Weather Metrics Grid Card ---
        Text(
            text = "Condições Atuais",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCard(
                    title = "Sensação Térmica",
                    value = "${current.feelsLike.toInt()}°C",
                    icon = Icons.Filled.Thermostat,
                    tint = ThermalCoral
                )
                MetricCard(
                    title = "Velocidade do Vento",
                    value = "${current.windSpeed.toInt()} km/h",
                    icon = Icons.Filled.Air,
                    tint = WindTeal
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCard(
                    title = "Umidade do Ar",
                    value = "${current.humidity}%",
                    icon = Icons.Filled.WaterDrop,
                    tint = HumidityBlue
                )
                MetricCard(
                    title = "Extremos do Dia",
                    value = "${current.maxTemp.toInt()}° / ${current.minTemp.toInt()}°",
                    icon = Icons.Filled.ImportExport,
                    tint = TempGold
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // --- Bezier splines chart graphic ---
        GlassmorphicCard {
            TemperatureChart(forecast = forecast)
        }

        Spacer(modifier = Modifier.height(16.dp))

        // --- OpenWeatherMap Temperature Map ---
        GlassmorphicCard {
            OpenWeatherMapCard(
                latitude = current.latitude,
                longitude = current.longitude,
                cityName = current.cityName
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // --- 5-Days Forecast items panel ---
        Text(
            text = "Previsão para 5 dias",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        )

        GlassmorphicCard {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                forecast.forEach { day ->
                    ForecastRowItem(day = day)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // --- Deep Google Maps Integration Button ---
        Button(
            onClick = {
                val geoUri = Uri.parse("geo:${current.latitude},${current.longitude}?z=11&q=${Uri.encode(current.cityName)}")
                val mapIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
                    setPackage("com.google.android.apps.maps")
                }
                if (mapIntent.resolveActivity(context.packageManager) != null) {
                    context.startActivity(mapIntent)
                } else {
                    // Open browser google maps fallback
                    val browserUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=${Uri.encode(current.cityName)}")
                    context.startActivity(Intent(Intent.ACTION_VIEW, browserUri))
                }
            },
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = SkyBluePrimary,
                contentColor = Color.White
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        ) {
            Icon(Icons.Outlined.Map, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Ver Clima no Google Maps", fontWeight = FontWeight.Bold)
        }

        // --- Live API verification advice bar / Secrets info ---
        Spacer(modifier = Modifier.height(12.dp))
        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (viewModel.isApiConfigured) Color(0x334CAF50) else Color(0x33FF9800)
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    color = if (viewModel.isApiConfigured) Color(0x664CAF50) else Color(0x66FF9800),
                    shape = RoundedCornerShape(16.dp)
                )
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Outlined.Info,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    if (viewModel.isApiConfigured) {
                        Text(
                            "Dados em Tempo Real Ativos",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 13.sp
                        )
                        Text(
                            "Conexão com a API do OpenWeather Map operacional e sincronizada com sucesso.",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 11.sp
                        )
                    } else {
                        Text(
                            "Usando modo simulação inteligente",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 13.sp
                        )
                        Text(
                            "Para visualizar dados meteorológicos mundiais reais em tempo real, configure sua OPENWEATHER_API_KEY no painel Secrets do AI Studio.",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 11.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Aviso de Segurança: Mantenha suas chaves API seguras no painel Secrets. Não inclua chaves em APKs públicos pois elas podem ser extraídas.",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Light
                        )
                    }
                }
            }
        }
    }
}

/**
 * Styled Metric block for specific weather property
 */
@Composable
fun MetricCard(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = GlassWhiteBorder,
                shape = RoundedCornerShape(18.dp)
            ),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White.copy(alpha = 0.08f)
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.6f)
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

/**
 * Simple compact display list row for forecast details
 */
@Composable
fun ForecastRowItem(day: ForecastDay) {
    Row(
        modifier = Modifier
            .fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = day.dateText,
            color = Color.White,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            modifier = Modifier.weight(1.3f)
        )

        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            val weatherIcon = when (day.condition) {
                "Sunny" -> Icons.Filled.WbSunny
                "Rainy" -> Icons.Filled.BeachAccess
                "Stormy" -> Icons.Filled.Thunderstorm
                "Snowy" -> Icons.Filled.AcUnit
                "Mist" -> Icons.Filled.FilterDrama
                "Cloudy" -> Icons.Filled.Cloud
                else -> Icons.Filled.WbSunny
            }
            val iconTint = when (day.condition) {
                "Sunny" -> TempGold
                "Rainy" -> HumidityBlue
                "Stormy" -> Color.White
                "Snowy" -> Color.Cyan
                "Mist" -> Color.LightGray
                else -> TempGold
            }
            Icon(
                imageVector = weatherIcon,
                contentDescription = day.conditionDescription,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = day.conditionDescription,
                color = Color.White.copy(alpha = 0.75f),
                fontSize = 12.sp,
                textAlign = TextAlign.Start
            )
        }

        Text(
            text = "${day.maxTemp.toInt()}°C / ${day.minTemp.toInt()}°C",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}
