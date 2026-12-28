package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.DefaultIslamicContent
import com.example.localization.LocalAppLanguage
import com.example.localization.LocalAppStrings
import com.example.model.CityOption
import com.example.ui.components.YaqeenSectionCard
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.LocalYaqeenColors
import com.example.util.IslamicCalendarAndPrayerCalculator
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun QiblaScreen(
    selectedCity: CityOption,
    onSelectCity: (CityOption) -> Unit,
    onCustomCoordinates: (String, Double, Double) -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val yaqeenColors = LocalYaqeenColors.current
    val reduceMotion = LocalReduceMotion.current
    val context = LocalContext.current

    var azimuth by remember { mutableFloatStateOf(0f) }
    var sensorAvailable by remember { mutableStateOf(true) }
    var sensorLowAccuracy by remember { mutableStateOf(false) }
    var permissionDeniedBanner by remember { mutableStateOf(false) }
    var showCityPicker by remember { mutableStateOf(false) }
    var sensorAccuracy by remember { mutableIntStateOf(SensorManager.SENSOR_STATUS_ACCURACY_HIGH) }

    // Real device SensorManager (§16) — never fake rotation when sensors are missing
    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnetSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        val hasSensors = rotationSensor != null || (accelSensor != null && magnetSensor != null)
        sensorAvailable = hasSensors

        val gravity = FloatArray(3)
        val geomagnetic = FloatArray(3)
        var hasGravity = false
        var hasMagnet = false

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        val rotMatrix = FloatArray(9)
                        val orientation = FloatArray(3)
                        SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
                        SensorManager.getOrientation(rotMatrix, orientation)
                        val deg = ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
                        azimuth += (((deg - azimuth) % 360f + 540f) % 360f - 180f) * 0.15f
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        System.arraycopy(event.values, 0, gravity, 0, 3)
                        hasGravity = true
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                        hasMagnet = true
                    }
                }
                if (rotationSensor == null && hasGravity && hasMagnet) {
                    val rMat = FloatArray(9)
                    val iMat = FloatArray(9)
                    if (SensorManager.getRotationMatrix(rMat, iMat, gravity, geomagnetic)) {
                        val orientation = FloatArray(3)
                        SensorManager.getOrientation(rMat, orientation)
                        val deg = ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
                        azimuth += (((deg - azimuth) % 360f + 540f) % 360f - 180f) * 0.15f
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                sensorAccuracy = accuracy
                sensorLowAccuracy = accuracy == SensorManager.SENSOR_STATUS_UNRELIABLE ||
                    accuracy == SensorManager.SENSOR_STATUS_ACCURACY_LOW
            }
        }

        if (rotationSensor != null) {
            sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_GAME)
        } else if (accelSensor != null && magnetSensor != null) {
            sensorManager.registerListener(listener, accelSensor, SensorManager.SENSOR_DELAY_GAME)
            sensorManager.registerListener(listener, magnetSensor, SensorManager.SENSOR_DELAY_GAME)
        }

        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }

    fun toast(message: String) =
        android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_LONG).show()

    @SuppressLint("MissingPermission")
    fun fetchDeviceLocation() {
        val client = LocationServices.getFusedLocationProviderClient(context)
        client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .addOnSuccessListener { loc ->
                if (loc != null) {
                    val label = String.format(Locale.US, "%.4f, %.4f", loc.latitude, loc.longitude)
                    onCustomCoordinates(label, loc.latitude, loc.longitude)
                    toast("تم تحديد موقعك بدقة ±${loc.accuracy.roundToInt()} م")
                } else {
                    toast("تعذر تحديد الموقع، فعّل خدمة الموقع وحاول مرة أخرى")
                }
            }
            .addOnFailureListener { toast("تعذر تحديد الموقع") }
    }

    fun granted(permission: String) =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    LaunchedEffect(Unit) {
        if (granted(Manifest.permission.ACCESS_FINE_LOCATION)) fetchDeviceLocation()
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result.values.any { it }) {
            permissionDeniedBanner = false
            fetchDeviceLocation()
        } else {
            permissionDeniedBanner = true
        }
    }

    val qiblaBearing = remember(selectedCity) {
        IslamicCalendarAndPrayerCalculator.calculateQiblaBearing(
            selectedCity.latitude,
            selectedCity.longitude
        )
    }
    val distanceKm = remember(selectedCity) {
        IslamicCalendarAndPrayerCalculator.calculateDistanceToKaabaKm(
            selectedCity.latitude,
            selectedCity.longitude
        )
    }
    val directionLabel = remember(qiblaBearing, strings) {
        IslamicCalendarAndPrayerCalculator.getGeographicDirectionLabel(qiblaBearing, strings)
    }
    val prayerSchedule = remember(selectedCity, strings) {
        IslamicCalendarAndPrayerCalculator.calculateTodayPrayerSchedule(
            selectedCity.latitude,
            selectedCity.longitude,
            selectedCity.timezoneHours,
            strings
        )
    }

    val declination = remember(selectedCity) {
        android.hardware.GeomagneticField(
            selectedCity.latitude.toFloat(), selectedCity.longitude.toFloat(),
            0f, System.currentTimeMillis()
        ).declination
    }
    val heading = azimuth + declination
    val offQibla = (((qiblaBearing.toFloat() - heading) % 360f + 540f) % 360f) - 180f
    val facing = sensorAvailable && kotlin.math.abs(offQibla) <= 3f
    val view = androidx.compose.ui.platform.LocalView.current
    LaunchedEffect(facing) {
        if (facing) view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
    }

    val compassRotation by animateFloatAsState(
        targetValue = if (sensorAvailable) -heading else 0f,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 180),
        label = "compassDial"
    )
    val qiblaNeedleAngle = qiblaBearing.toFloat()

    val primaryColor = MaterialTheme.colorScheme.primary
    val goldColor = yaqeenColors.gold
    val borderColor = yaqeenColors.border
    val secondaryText = yaqeenColors.secondaryText

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Honest Warnings (§16)
            if (!sensorAvailable) {
                WarningBanner(strings.sensorUnavailableWarning)
            } else if (sensorLowAccuracy || sensorAccuracy == SensorManager.SENSOR_STATUS_UNRELIABLE) {
                WarningBanner(strings.calibrationGuideWarning)
            }
            if (permissionDeniedBanner) {
                WarningBanner(strings.locationPermissionDenied)
            }

            // Location Action Row: «موقعي» + «أو اختر مدينة»
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        if (granted(Manifest.permission.ACCESS_FINE_LOCATION)) {
                            permissionDeniedBanner = false
                            fetchDeviceLocation()
                        } else {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("qibla_my_location_button")
                ) {
                    Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.myLocationBtn)
                }

                OutlinedButton(
                    onClick = { showCityPicker = true },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("qibla_choose_city_button")
                ) {
                    Icon(Icons.Rounded.LocationCity, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.orChooseCityBtn)
                }
            }

            if (sensorAvailable) {
                Text(
                    text = when {
                        facing -> "✓ أنت متجه إلى القبلة"
                        offQibla > 0 -> "لف يمينًا ${offQibla.roundToInt()}°"
                        else -> "لف يسارًا ${(-offQibla).roundToInt()}°"
                    },
                    color = if (facing) yaqeenColors.gold else MaterialTheme.colorScheme.onBackground,
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    "ضع الجوال مسطحًا وأبعده عن المعادن والمغناطيس",
                    color = yaqeenColors.secondaryText,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            // Circular Qibla Compass
            YaqeenSectionCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.72f)
                            .widthIn(max = 260.dp)
                            .aspectRatio(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val radius = size.minDimension / 2f - 16f

                            // Outer circle
                            drawCircle(
                                color = borderColor,
                                radius = radius,
                                center = center,
                                style = Stroke(width = 4f)
                            )
                            drawCircle(
                                color = primaryColor.copy(alpha = 0.06f),
                                radius = radius - 10f,
                                center = center
                            )

                            rotate(degrees = compassRotation, pivot = center) {
                                // Degree ticks
                                for (deg in 0 until 360 step 15) {
                                    val isMajor = deg % 90 == 0
                                    val tickLen = if (isMajor) 18f else 9f
                                    rotate(degrees = deg.toFloat(), pivot = center) {
                                        drawLine(
                                            color = if (deg == 0) primaryColor else secondaryText.copy(alpha = 0.55f),
                                            start = Offset(center.x, center.y - radius),
                                            end = Offset(center.x, center.y - radius + tickLen),
                                            strokeWidth = if (isMajor) 5f else 2.5f,
                                            cap = StrokeCap.Round
                                        )
                                    }
                                }

                                // Qibla Needle & Kaaba marker
                                rotate(degrees = qiblaNeedleAngle, pivot = center) {
                                    drawLine(
                                        color = goldColor,
                                        start = center,
                                        end = Offset(center.x, center.y - radius + 34f),
                                        strokeWidth = 8f,
                                        cap = StrokeCap.Round
                                    )
                                    val arrowPath = Path().apply {
                                        moveTo(center.x, center.y - radius + 16f)
                                        lineTo(center.x - 14f, center.y - radius + 44f)
                                        lineTo(center.x + 14f, center.y - radius + 44f)
                                        close()
                                    }
                                    drawPath(arrowPath, color = goldColor)
                                }
                            }

                            // Center dot
                            drawCircle(color = primaryColor, radius = 12f, center = center)
                        }

                        // Kaaba icon badge centered
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = yaqeenColors.cardSurface,
                            border = BorderStroke(1.dp, goldColor),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_kaaba),
                                    contentDescription = strings.navQibla,
                                    tint = primaryColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "${qiblaBearing.roundToInt()}° $directionLabel",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = primaryColor
                    )
                    Text(
                        text = "${strings.currentLocationLabel}: ${selectedCity.nameAr.ifBlank { selectedCity.nameEn }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = yaqeenColors.secondaryText
                    )
                }
            }

            // Metrics Row: Angle, Direction, Distance to Kaaba
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QiblaStatCard(
                    title = strings.qiblaAngleLabel,
                    value = String.format(Locale.US, "%.1f°", qiblaBearing),
                    modifier = Modifier.weight(1f)
                )
                QiblaStatCard(
                    title = strings.directionLabel,
                    value = directionLabel,
                    modifier = Modifier.weight(1f)
                )
                QiblaStatCard(
                    title = strings.distanceToKaabaLabel,
                    value = "${distanceKm.roundToInt()} ${strings.kmUnit}",
                    modifier = Modifier.weight(1f)
                )
            }

            // Today's Prayer Times Card for current location
            YaqeenSectionCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "${strings.nextPrayerLabel}: ${prayerSchedule.nextPrayer.label} (${prayerSchedule.nextPrayer.formatted()})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = primaryColor
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        prayerSchedule.slots.forEach { slot ->
                            val isNext = slot.id == prayerSchedule.nextPrayer.id
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = slot.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isNext) goldColor else yaqeenColors.secondaryText,
                                    fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal
                                )
                                Text(
                                    text = slot.formatted(),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isNext) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (isNext) primaryColor else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCityPicker) {
        var query by remember { mutableStateOf("") }
        val filteredCities = remember(query) {
            if (query.isBlank()) DefaultIslamicContent.cities
            else DefaultIslamicContent.cities.filter {
                it.nameAr.contains(query, ignoreCase = true) ||
                    it.nameEn.contains(query, ignoreCase = true) ||
                    it.countryAr.contains(query, ignoreCase = true) ||
                    it.countryEn.contains(query, ignoreCase = true)
            }
        }
        AlertDialog(
            onDismissRequest = { showCityPicker = false },
            title = { Text(strings.orChooseCityBtn) },
            text = {
                Column {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text(strings.searchCityHint) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("city_search_input")
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                        items(filteredCities, key = { it.id }) { city ->
                            TextButton(
                                onClick = {
                                    onSelectCity(city)
                                    showCityPicker = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = city.localizedName(lang),
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Start
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCityPicker = false }) { Text(strings.cancelAction) }
            }
        )
    }
}

@Composable
private fun QiblaStatCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val yaqeenColors = LocalYaqeenColors.current
    YaqeenSectionCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = yaqeenColors.secondaryText,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun WarningBanner(message: String) {
    val yaqeenColors = LocalYaqeenColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = yaqeenColors.goldContainer,
        border = BorderStroke(1.dp, yaqeenColors.gold.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = yaqeenColors.gold,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
