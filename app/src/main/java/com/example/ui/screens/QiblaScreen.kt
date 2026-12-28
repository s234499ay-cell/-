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
import com.example.ui.theme.yaqeenOrnament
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
        Text("القبلة", style = MaterialTheme.typography.headlineSmall)
        Text(
            when {
                !hasCompass -> "جوالك لا يحتوي حساس بوصلة"
                facing -> "✓ أنت متجه إلى القبلة"
                off > 0 -> "لف يمينًا ${off.roundToInt()}°"
                else -> "لف يسارًا ${(-off).roundToInt()}°"
            },
            color = if (facing) ring else gold, style = MaterialTheme.typography.titleLarge
        )

        Canvas(Modifier.fillMaxWidth(0.92f).aspectRatio(1f)) {
            val r = size.minDimension / 2f
            val top = center.y - r
            drawCircle(navy, r)
            drawCircle(ring, r - 3.dp.toPx(), style = Stroke(5.dp.toPx()))
            drawCircle(ring.copy(alpha = 0.4f), r * 0.72f, style = Stroke(1.dp.toPx()))
            val paint = android.graphics.Paint().apply {
                color = ivory.toArgb()
                textSize = r * 0.11f
                textAlign = android.graphics.Paint.Align.CENTER
                isAntiAlias = true
            }
            rotate(-heading) {
                for (deg in 0 until 360 step 5) rotate(deg.toFloat()) {
                    drawLine(
                        ivory.copy(alpha = if (deg % 30 == 0) 0.9f else 0.35f),
                        Offset(center.x, top + 10.dp.toPx()),
                        Offset(center.x, top + (if (deg % 30 == 0) 22.dp else 16.dp).toPx()), 2f
                    )
                }
                listOf("ش", "ق", "ج", "غ").forEachIndexed { i, letter ->
                    rotate(i * 90f) {
                        drawContext.canvas.nativeCanvas.drawText(letter, center.x, top + r * 0.28f, paint)
                    }
                }
                rotate(qibla) {
                    drawLine(ring, center, Offset(center.x, top + r * 0.4f), 6.dp.toPx())
                    val arrow = Path().apply {
                        moveTo(center.x, top + r * 0.3f)
                        lineTo(center.x - r * 0.07f, top + r * 0.44f)
                        lineTo(center.x + r * 0.07f, top + r * 0.44f)
                        close()
                    }
                    drawPath(arrow, ring)
                    // الكعبة
                    val box = r * 0.17f
                    val corner = Offset(center.x - box / 2, top + r * 0.09f)
                    drawRect(Color.Black, corner, Size(box, box))
                    drawRect(ring, Offset(corner.x, corner.y + box * 0.25f), Size(box, box * 0.14f))
                    drawRect(ring, corner, Size(box, box), style = Stroke(2f))
                }
            }
            drawCircle(ivory, 7.dp.toPx())
            // مؤشر أعلى الجوال
            val pointer = Path().apply {
                moveTo(center.x, top + 14.dp.toPx())
                lineTo(center.x - 10.dp.toPx(), top - 6.dp.toPx())
                lineTo(center.x + 10.dp.toPx(), top - 6.dp.toPx())
                close()
            }
            drawPath(pointer, gold)
        }

        if (disturbed || weak) {
            Text(
                if (disturbed) "تشويش مغناطيسي! ابتعد عن المعادن وانزع الغطاء المغناطيسي"
                else "البوصلة تحتاج معايرة: حرّك الجوال على شكل 8",
                color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center
            )
        }

        YaqeenSectionCard(modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().yaqeenOrnament(gold.copy(alpha = 0.1f)).padding(16.dp)) {
                listOf(
                    "زاوية القبلة" to String.format(Locale.US, "%.1f°", qibla),
                    "المسافة" to "${distance.roundToInt()} كم",
                    "اتجاهك" to "${((heading % 360 + 360) % 360).roundToInt()}°"
                ).forEach { (title, value) ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(value, color = gold, style = MaterialTheme.typography.titleLarge)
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
        }, Modifier.fillMaxWidth()) { Text("حدّد موقعي الآن") }
        OutlinedButton({ pickCity = true }, Modifier.fillMaxWidth()) { Text("أو اختر مدينة") }
    }

    if (pickCity) AlertDialog(
        onDismissRequest = { pickCity = false },
        confirmButton = { TextButton({ pickCity = false }) { Text("إغلاق") } },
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
