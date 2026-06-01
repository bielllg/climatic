package com.example.ui.components

import android.annotation.SuppressLint
import android.view.MotionEvent
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.model.ForecastDay
import com.example.ui.theme.*
import java.util.*
import kotlin.math.sin

/**
 * Animated dynamic background gradient and particles suited for the selected weather condition.
 */
@Composable
fun WeatherBackground(
    condition: String,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    // Determine gradient brush based on weather condition
    val gradientBrush = remember(condition) {
        val colors = when (condition) {
            "Sunny" -> listOf(SunnyDayStart, SunnyDayEnd)
            "Rainy" -> listOf(RainyDayStart, RainyDayEnd)
            "Stormy" -> listOf(StormStart, StormEnd)
            "Snowy" -> listOf(SnowyStart, SnowyEnd)
            "Mist" -> listOf(MistStart, MistEnd)
            "Cloudy" -> listOf(RainyDayStart, SunnyDayStart)
            else -> listOf(NightStart, NightEnd) // Default night style
        }
        Brush.verticalGradient(colors)
    }

    // Floating animation tracker
    val infiniteTransition = rememberInfiniteTransition(label = "weather_bg")
    
    // Animate a phase offset to animate dynamic elements (drops/clouds)
    val floatPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * Math.PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(gradientBrush)
    ) {
        // Draw responsive meteorological overlay elements directly on background canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (size.width <= 0f || size.height <= 0f) return@Canvas
            
            val width = size.width
            val height = size.height

            when (condition) {
                "Sunny" -> {
                    // Draw dynamic expanding solar waves
                    val radiusScale = 120.dp.toPx() + sin(floatPhase) * 15.dp.toPx()
                    drawCircle(
                        color = Color.White.copy(alpha = 0.08f),
                        radius = radiusScale,
                        center = Offset(width * 0.85f, height * 0.15f)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.04f),
                        radius = radiusScale + 50.dp.toPx(),
                        center = Offset(width * 0.85f, height * 0.15f)
                    )
                }
                "Rainy", "Stormy" -> {
                    // Render falling stylized translucent raindrops
                    val numDrops = 35
                    val random = Random(42) // Keep consistent positions
                    for (i in 0 until numDrops) {
                        val startX = random.nextFloat() * width
                        val speedY = random.nextFloat() * 400.dp.toPx() + 600.dp.toPx()
                        val len = random.nextFloat() * 12.dp.toPx() + 10.dp.toPx()
                        
                        // Calculate Y Y-offset with speed and floatPhase
                        val timeOffset = (floatPhase / (2 * Math.PI.toFloat()))
                        val startY = ((random.nextFloat() * height + timeOffset * speedY) % height)

                        drawLine(
                            color = Color.White.copy(alpha = 0.25f),
                            start = Offset(startX, startY),
                            end = Offset(startX - len * 0.2f, startY + len),
                            strokeWidth = 1.5f.dp.toPx()
                        )
                    }
                }
                "Snowy" -> {
                    // Render falling custom soft snowflakes
                    val numFlakes = 25
                    val random = Random(123)
                    for (i in 0 until numFlakes) {
                        val startX = random.nextFloat() * width
                        val speedY = random.nextFloat() * 100.dp.toPx() + 120.dp.toPx()
                        val radius = random.nextFloat() * 4.dp.toPx() + 2.dp.toPx()
                        
                        val timeOffset = (floatPhase / (2 * Math.PI.toFloat()))
                        val startY = ((random.nextFloat() * height + timeOffset * speedY) % height)
                        val swayX = sin(floatPhase + i) * 10.dp.toPx()

                        drawCircle(
                            color = Color.White.copy(alpha = 0.5f),
                            radius = radius,
                            center = Offset(startX + swayX, startY)
                        )
                    }
                }
                "Cloudy", "Mist" -> {
                    // Draw soft atmospheric fog banks
                    val fogY = height * 0.35f
                    val fogHeight = 200.dp.toPx()
                    val swayX = sin(floatPhase) * 30.dp.toPx()
                    
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.06f),
                        topLeft = Offset(swayX - 100.dp.toPx(), fogY),
                        size = Size(width + 200.dp.toPx(), fogHeight),
                        cornerRadius = CornerRadius(100.dp.toPx())
                    )
                }
            }
        }

        // Host remaining components on top
        content()
    }
}

/**
 * Premium frosted card using transparency and subtle white border stroke.
 */
@Composable
fun GlassmorphicCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = GlassWhiteBorder,
                shape = RoundedCornerShape(24.dp)
            ),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = GlassWhite
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 0.dp
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            content()
        }
    }
}

/**
 * Canvas Temperature Bezier Spline Chart. Show smooth line linking high and low values.
 */
@Composable
fun TemperatureChart(
    forecast: List<ForecastDay>,
    modifier: Modifier = Modifier
) {
    if (forecast.isEmpty()) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        Text(
            text = "Variação de Temperatura (Próximos Dias)",
            style = MaterialTheme.typography.titleSmall,
            color = Color.White.copy(alpha = 0.85f),
            modifier = Modifier.padding(bottom = 12.dp)
        )

        val temps = forecast.map { it.averageTemp }
        val maxTemp = temps.maxOrNull() ?: 30.0
        val minTemp = temps.minOrNull() ?: 15.0
        val tempRange = if (maxTemp == minTemp) 1.0 else (maxTemp - minTemp)

        val textMeasurer = rememberTextMeasurer()
        val textStyleValue = MaterialTheme.typography.labelSmall.copy(
            color = Color.White, fontWeight = FontWeight.Bold, fontSize = 10.sp, textAlign = TextAlign.Center
        )
        val textStyleLabel = MaterialTheme.typography.labelSmall.copy(
            color = Color.White.copy(alpha = 0.7f), fontSize = 10.sp, textAlign = TextAlign.Center
        )

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
        ) {
            if (size.width <= 0f || size.height <= 0f) return@Canvas
            
            val width = size.width
            val height = size.height
            val spacing = if (forecast.size > 1) width / (forecast.size - 1).toFloat() else 0f

            val points = forecast.mapIndexed { idx, day ->
                val x = idx * spacing
                // Map Temp to Y coordinate (invert since 0 is top)
                val normalizedY = (day.averageTemp - minTemp) / tempRange
                val y = height - (normalizedY * (height - 40.dp.toPx()) + 20.dp.toPx()).toFloat()
                Offset(x, y)
            }

            // Draw line curve
            val curvePath = Path().apply {
                if (points.isNotEmpty()) {
                    moveTo(points.first().x, points.first().y)
                    for (i in 1 until points.size) {
                        val prev = points[i - 1]
                        val curr = points[i]
                        // Control points for cubic bezier spline curve
                        val cp1X = prev.x + (curr.x - prev.x) / 2f
                        cubicTo(cp1X, prev.y, cp1X, curr.y, curr.x, curr.y)
                    }
                }
            }

            // Draw smooth gradient shader fill beneath the curve path
            val fillPath = Path().apply {
                addPath(curvePath)
                lineTo(width, height)
                lineTo(0f, height)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.25f), Color.Transparent),
                    startY = (points.map { it.y }.minOrNull() ?: 0f).coerceAtMost(height - 1f),
                    endY = height.coerceAtLeast(1f)
                )
            )

            // Draw principal line curve
            drawPath(
                path = curvePath,
                color = Color.White,
                style = Stroke(
                    width = 3.dp.toPx(),
                    pathEffect = PathEffect.cornerPathEffect(15.dp.toPx())
                )
            )

            // Draw dots and temperatures text annotation labels
            points.forEachIndexed { idx, point ->
                // Draw filled golden point
                drawCircle(
                    color = TempGold,
                    radius = 5.dp.toPx(),
                    center = point
                )
                // Outer circle glow border
                drawCircle(
                    color = Color.White,
                    radius = 7.dp.toPx(),
                    center = point,
                    style = Stroke(width = 1.5f.dp.toPx())
                )

                val textValue = "${forecast[idx].averageTemp.toInt()}°C"
                val measureValue = textMeasurer.measure(textValue, textStyleValue)
                drawText(
                    textLayoutResult = measureValue,
                    topLeft = Offset(point.x - measureValue.size.width / 2f, point.y - 10.dp.toPx() - measureValue.size.height)
                )

                // Day index label
                val textLabel = forecast[idx].dateText.take(3)
                val measureLabel = textMeasurer.measure(textLabel, textStyleLabel)
                drawText(
                    textLayoutResult = measureLabel,
                    topLeft = Offset(point.x - measureLabel.size.width / 2f, height - measureLabel.size.height)
                )
            }
        }
    }
}

/**
 * Radar Simulated Container representing weather scans.
 */
@Composable
fun RadarSimulationContainer(
    cityName: String,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "radar")
    
    // Sweeper radar angle rotation
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "angle"
    )

    // Pulsing echo target size
    val pulseSize by infiniteTransition.animateFloat(
        initialValue = 4f,
        targetValue = 12f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Radar Meteorológico ao Vivo: $cityName",
            style = MaterialTheme.typography.titleSmall,
            color = Color.White.copy(alpha = 0.85f),
            modifier = Modifier.padding(bottom = 12.dp)
        )

        Box(
            modifier = Modifier
                .size(160.dp)
                .clip(RoundedCornerShape(80.dp))
                .border(2.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(80.dp))
                .background(Color.Black.copy(alpha = 0.25f)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (size.width <= 0f || size.height <= 0f) return@Canvas
                
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxRadius = size.width / 2f

                // Draw radar grids
                drawCircle(Color.White.copy(alpha = 0.15f), radius = maxRadius * 0.35f, center = center, style = Stroke(1.dp.toPx()))
                drawCircle(Color.White.copy(alpha = 0.1f), radius = maxRadius * 0.7f, center = center, style = Stroke(1.dp.toPx()))
                drawLine(Color.White.copy(alpha = 0.1f), Offset(0f, center.y), Offset(size.width, center.y))
                drawLine(Color.White.copy(alpha = 0.1f), Offset(center.x, 0f), Offset(center.x, size.height))

                // Draw radar scanning wedge (sweeping gradient block)
                val brush = Brush.sweepGradient(
                    colors = listOf(Color.Transparent, Color.Cyan.copy(alpha = 0.4f), Color.Transparent),
                    center = center
                )
                
                // Rotate canvas around center by angle to sweep scanning gradient
                rotate(angle, center) {
                    drawCircle(brush = brush, radius = maxRadius, center = center)
                }

                // Simulated cloud precipitation masses (targets)
                drawCircle(
                    color = Color.Green.copy(alpha = 0.45f),
                    radius = pulseSize,
                    center = Offset(center.x + maxRadius * 0.4f, center.y - maxRadius * 0.35f)
                )

                drawCircle(
                    color = Color.Yellow.copy(alpha = 0.35f),
                    radius = pulseSize * 0.7f,
                    center = Offset(center.x - maxRadius * 0.5f, center.y + maxRadius * 0.2f)
                )
            }

            // Concentric target element
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color.Cyan)
            )
        }
    }
}

/**
 * Real-time Temperature Map using OpenWeatherMap API with Leaflet.js.
 * Displays temperature tiles overlaid on a dark-themed OpenStreetMap,
 * centered on the given city coordinates.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun OpenWeatherMapCard(
    latitude: Double,
    longitude: Double,
    cityName: String,
    modifier: Modifier = Modifier
) {
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Mapa de Temperatura: $cityName",
            style = MaterialTheme.typography.titleSmall,
            color = Color.White.copy(alpha = 0.85f),
            modifier = Modifier.padding(bottom = 12.dp)
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                .background(Color.Black.copy(alpha = 0.3f))
        ) {
            val apiKey = com.example.BuildConfig.OPENWEATHER_API_KEY
            val htmlContent = remember(latitude, longitude) {
                buildOpenWeatherMapHtml(latitude, longitude, apiKey)
            }

            AndroidView(
                factory = { context ->
                    WebView(context).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.loadWithOverviewMode = true
                        settings.useWideViewPort = true
                        webViewClient = WebViewClient()
                        setBackgroundColor(android.graphics.Color.TRANSPARENT)
                        isVerticalScrollBarEnabled = false
                        isHorizontalScrollBarEnabled = false

                        // Disable touch interception so the overlay click works
                        setOnTouchListener { _, _ -> true }

                        loadDataWithBaseURL(
                            "https://openweathermap.org",
                            htmlContent,
                            "text/html",
                            "UTF-8",
                            null
                        )
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            // Transparent overlay to catch clicks and open weather.com
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable {
                        uriHandler.openUri("https://weather.com/pt-BR/weather/radar/interactive/l/${latitude},${longitude}")
                    }
            )
        }

        // Attribution
        Text(
            text = "Mapas de temperatura por OpenWeatherMap",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.45f),
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}

/**
 * Builds the complete HTML page for the OpenWeatherMap temperature map.
 * Uses Leaflet.js with CartoDB dark tiles + OpenWeatherMap temperature overlay.
 */
private fun buildOpenWeatherMapHtml(lat: Double, lon: Double, apiKey: String): String {
    return """
<!DOCTYPE html>
<html>
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1.0,maximum-scale=1.0,user-scalable=no">
<link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css"/>
<script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
<style>
*{margin:0;padding:0;box-sizing:border-box}
html,body,#map{width:100%;height:100%;overflow:hidden;background:#1a1a2e}
.badge{position:absolute;top:8px;left:8px;z-index:1000;background:rgba(0,0,0,0.65);color:#fff;padding:5px 12px;border-radius:20px;font-size:11px;font-family:-apple-system,sans-serif;border:1px solid rgba(255,255,255,0.15)}
.badge span{color:#FFB300}
.attr{position:absolute;bottom:4px;right:6px;z-index:1000;background:rgba(0,0,0,0.55);color:rgba(255,255,255,0.6);padding:3px 8px;border-radius:10px;font-size:9px;font-family:sans-serif}
.attr a{color:#FFB300;text-decoration:none}
</style>
</head>
<body>
<div id="map"></div>
<div class="badge">&#127777;&#65039; Temperatura <span>ao vivo</span></div>
<div class="attr">By <a href="https://openweathermap.org">OpenWeather</a></div>
<script>
var map=L.map('map',{zoomControl:false,attributionControl:false,dragging:false,scrollWheelZoom:false}).setView([$lat,$lon],6);
L.tileLayer('https://{s}.basemaps.cartocdn.com/dark_all/{z}/{x}/{y}{r}.png',{
  maxZoom:19,subdomains:'abcd'
}).addTo(map);
L.circleMarker([$lat,$lon],{
  radius:7,color:'#FFB300',fillColor:'#FFB300',fillOpacity:0.85,weight:2
}).addTo(map);

// Add OpenWeatherMap Temperature tile layer
L.tileLayer('https://tile.openweathermap.org/map/temp_new/{z}/{x}/{y}.png?appid=$apiKey',{
  maxZoom:19,opacity:0.65,zIndex:10
}).addTo(map);
</script>
</body>
</html>
    """.trimIndent()
}

