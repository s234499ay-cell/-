package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.*
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.DefaultIslamicContent
import com.example.model.CityOption
import com.example.ui.components.YaqeenSectionCard
import com.example.ui.theme.LocalYaqeenColors
import com.example.util.IslamicCalendarAndPrayerCalculator
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

private fun wrap(deg: Float) = ((deg % 360f) + 540f) % 360f - 180f

@Composable
fun QiblaScreen(
    selectedCity: CityOption,
    onSelectCity: (CityOption) -> Unit,
    onCustomCoordinates: (String, Double, Double) -> Unit
) {
    val context = LocalContext.current
    val manager = remember { context.getSystemService(Context.LOCATION_SERVICE) as LocationManager }
    var status by remember { mutableStateOf("") }
    var best by remember { mutableStateOf<Location?>(null) }
    var request by remember { mutableIntStateOf(0) }
    var pickCity by remember { mutableStateOf(false) }

    fun granted() = listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        .any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (granted()) request++ else status = "لم يُسمح بالموقع. فعّله من إعدادات التطبيق"
    }
    LaunchedEffect(Unit) {
        if (granted()) request++
        else permission.launch(
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        )
    }

    // موقع الجوال مباشرة (GPS والشبكة) دون خدمات Google
    @SuppressLint("MissingPermission")
    DisposableEffect(request) {
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                val old = best
                if (old != null && location.accuracy > old.accuracy &&
                    location.time - old.time < 30_000
                ) return
                best = location
                status = "دقة موقعك ±${location.accuracy.roundToInt()} م"
                if (old == null || location.distanceTo(old) > 50) {
                    onCustomCoordinates(
                        String.format(Locale.US, "%.4f, %.4f", location.latitude, location.longitude),
                        location.latitude, location.longitude
                    )
                }
            }
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, state: Int, extras: Bundle?) {}
        }
        if (request > 0 && granted()) {
            val providers = manager.getProviders(true).filter { it != LocationManager.PASSIVE_PROVIDER }
            if (providers.isEmpty()) status = "خدمة الموقع مغلقة، شغّلها من الزر بالأسفل"
            else status = "جارٍ تحديد موقعك… اقترب من نافذة أو مكان مفتوح"
            providers.forEach {
                runCatching {
                    manager.requestLocationUpdates(it, 1000L, 0f, listener, Looper.getMainLooper())
                    manager.getLastKnownLocation(it)?.let { last ->
                        if (System.currentTimeMillis() - last.time < 600_000) listener.onLocationChanged(last)
                    }
                }
            }
        }
        onDispose { manager.removeUpdates(listener) }
    }

    var azimuth by remember { mutableFloatStateOf(0f) }
    var hasCompass by remember { mutableStateOf(true) }
    var weak by remember { mutableStateOf(false) }
    var disturbed by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        val sensors = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val rotation = sensors.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val magnet = sensors.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        val accel = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        hasCompass = magnet != null && (rotation != null || accel != null)
        val gravity = FloatArray(3)
        val field = FloatArray(3)
        val matrix = FloatArray(9)
        fun publish() {
            val out = FloatArray(3)
            SensorManager.getOrientation(matrix, out)
            val deg = Math.toDegrees(out[0].toDouble()).toFloat()
            azimuth += wrap(deg - azimuth) * 0.12f
        }
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val v = event.values
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(matrix, v)
                        publish()
                    }
                    Sensor.TYPE_ACCELEROMETER -> v.copyInto(gravity, 0, 0, 3)
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        v.copyInto(field, 0, 0, 3)
                        val strength = sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2])
                        disturbed = strength < 25f || strength > 65f
                        if (rotation == null && SensorManager.getRotationMatrix(matrix, null, gravity, field)) publish()
                    }
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                if (sensor?.type == Sensor.TYPE_MAGNETIC_FIELD) {
                    weak = accuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW
                }
            }
        }
        listOfNotNull(rotation, magnet, if (rotation == null) accel else null).forEach {
            sensors.registerListener(listener, it, SensorManager.SENSOR_DELAY_GAME)
        }
        onDispose { sensors.unregisterListener(listener) }
    }

    val lat = selectedCity.latitude
    val lon = selectedCity.longitude
    val qibla = IslamicCalendarAndPrayerCalculator.calculateQiblaBearing(lat, lon).toFloat()
    val distance = IslamicCalendarAndPrayerCalculator.calculateDistanceToKaabaKm(lat, lon)
    val declination = remember(lat, lon) {
        GeomagneticField(lat.toFloat(), lon.toFloat(), 0f, System.currentTimeMillis()).declination
    }
    val heading = azimuth + declination
    val off = wrap(qibla - heading)
    val facing = hasCompass && abs(off) <= 3f
    val view = LocalView.current
    LaunchedEffect(facing) {
        if (facing) view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
    }

    val gold = LocalYaqeenColors.current.gold
    val navy = Color(0xFF263044)
    val ivory = Color(0xFFF4F0E9)
    val ring = if (facing) Color(0xFF4CAF7A) else Color(0xFFB49A78)

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(com.example.localization.tr("القبلة"), style = MaterialTheme.typography.headlineMedium)
        // شريط الإرشاد
        Text(
            when {
                !hasCompass -> "جوالك لا يحتوي حساس بوصلة"
                facing -> "✓ أنت متجه إلى القبلة"
                off > 0 -> "لف يمينًا ${off.roundToInt()}° ↻"
                else -> "↺ لف يسارًا ${(-off).roundToInt()}°"
            },
            Modifier.fillMaxWidth()
                .background(if (facing) Color(0xFF2E7D57) else navy, RoundedCornerShape(50))
                .padding(vertical = 14.dp),
            color = if (facing) Color.White else Color(0xFFD9C29A),
            style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center
        )

        Canvas(Modifier.fillMaxWidth(0.95f).aspectRatio(1f)) {
            val r = size.minDimension / 2f
            val top = center.y - r
            val sand = Color(0xFFD9C29A)
            // الهالة والإطار
            drawCircle(ring.copy(alpha = if (facing) 0.35f else 0.18f), r)
            drawCircle(Brush.radialGradient(listOf(Color(0xFF3A4766), Color(0xFF111827)), center, r), r * 0.94f)
            drawCircle(ring, r * 0.94f, style = Stroke(4.dp.toPx()))
            drawCircle(ring.copy(alpha = 0.5f), r * 0.89f, style = Stroke(1.dp.toPx()))
            val paint = android.graphics.Paint().apply {
                textSize = r * 0.12f
                textAlign = android.graphics.Paint.Align.CENTER
                isFakeBoldText = true
                isAntiAlias = true
            }
            rotate(-heading) {
                for (deg in 0 until 360 step 6) rotate(deg.toFloat()) {
                    val major = deg % 30 == 0
                    drawLine(
                        sand.copy(alpha = if (major) 0.95f else 0.35f),
                        Offset(center.x, top + r * 0.13f),
                        Offset(center.x, top + r * if (major) 0.21f else 0.17f),
                        (if (major) 2.5.dp else 1.dp).toPx()
                    )
                }
                // وردة الاتجاهات
                for (k in 0 until 8) rotate(k * 45f) {
                    val long = if (k % 2 == 0) 0.5f else 0.3f
                    val petal = Path().apply {
                        moveTo(center.x, center.y - r * long)
                        lineTo(center.x + r * 0.07f, center.y - r * 0.09f)
                        lineTo(center.x, center.y)
                        lineTo(center.x - r * 0.07f, center.y - r * 0.09f)
                        close()
                    }
                    drawPath(petal, sand.copy(alpha = if (k % 2 == 0) 0.28f else 0.15f))
                }
                listOf("ش", "ق", "ج", "غ").forEachIndexed { i, letter ->
                    rotate(i * 90f) {
                        paint.color = (if (i == 0) Color(0xFFE5765F) else ivory).toArgb()
                        drawContext.canvas.nativeCanvas.drawText(letter, center.x, top + r * 0.34f, paint)
                    }
                }
                rotate(qibla) {
                    val needle = Path().apply {
                        moveTo(center.x, top + r * 0.3f)
                        lineTo(center.x + r * 0.065f, center.y)
                        lineTo(center.x - r * 0.065f, center.y)
                        close()
                    }
                    drawPath(needle, Brush.verticalGradient(listOf(ring, ring.copy(alpha = 0.5f)), top, center.y))
                    // الكعبة على محيط البوصلة
                    val box = r * 0.2f
                    val corner = Offset(center.x - box / 2, top + r * 0.01f)
                    drawCircle(ring, box * 0.95f, Offset(center.x, corner.y + box / 2))
                    drawRect(Color(0xFF0B0B0B), corner, Size(box, box))
                    drawRect(Color(0xFFE2C46E), Offset(corner.x, corner.y + box * 0.22f), Size(box, box * 0.13f))
                }
            }
            drawCircle(sand, r * 0.065f)
            drawCircle(navy, r * 0.03f)
            // مؤشر أعلى الجوال
            val pointer = Path().apply {
                moveTo(center.x, top + r * 0.03f)
                lineTo(center.x - r * 0.05f, top - r * 0.07f)
                lineTo(center.x + r * 0.05f, top - r * 0.07f)
                close()
            }
            drawPath(pointer, gold.copy(alpha = 0.85f))
        }

        if (disturbed || weak) {
            Text(
                if (disturbed) "تشويش مغناطيسي! ابتعد عن المعادن وانزع الغطاء المغناطيسي"
                else "البوصلة تحتاج معايرة: حرّك الجوال على شكل 8",
                color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center
            )
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                "زاوية القبلة" to String.format(Locale.US, "%.1f°", qibla),
                "المسافة" to "${distance.roundToInt()} كم",
                "اتجاهك" to "${((heading % 360 + 360) % 360).roundToInt()}°"
            ).forEach { (title, value) ->
                YaqeenSectionCard(modifier = Modifier.weight(1f)) {
                    Column(
                        Modifier.fillMaxWidth().padding(vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(value, color = gold, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                        Text(title, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        Text("الموقع: ${selectedCity.nameAr}", style = MaterialTheme.typography.bodySmall)
        Text(status, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
        Button({
            if (!granted()) {
                context.startActivity(
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        android.net.Uri.parse("package:${context.packageName}")
                    )
                )
            } else if (!manager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
            } else {
                best = null
                request++
            }
        }, Modifier.fillMaxWidth()) { Text(com.example.localization.tr("حدّد موقعي الآن")) }
        OutlinedButton({ pickCity = true }, Modifier.fillMaxWidth()) { Text(com.example.localization.tr("أو اختر مدينة")) }
    }

    if (pickCity) AlertDialog(
        onDismissRequest = { pickCity = false },
        confirmButton = { TextButton({ pickCity = false }) { Text(com.example.localization.tr("إغلاق")) } },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                DefaultIslamicContent.cities.forEach { city ->
                    Text(
                        city.nameAr,
                        Modifier.fillMaxWidth().clickable {
                            request = 0
                            status = ""
                            onSelectCity(city)
                            pickCity = false
                        }.padding(12.dp)
                    )
                }
            }
        }
    )
}
