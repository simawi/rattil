@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.noorquran.app.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.LocationManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.noorquran.app.prayer.CITY_PRESETS
import com.noorquran.app.prayer.PRAYER_METHODS
import com.noorquran.app.prayer.PrayerCalc
import com.noorquran.app.prayer.zoneOrDefault
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

private fun formatTime12(time: LocalTime): String {
    val suffix = if (time.hour < 12) "ص" else "م"
    val h = when {
        time.hour == 0 -> 12
        time.hour > 12 -> time.hour - 12
        else -> time.hour
    }
    val minute = time.minute.toString().padStart(2, '0')
    return "${arabicDigits(h)}:${minute.map { if (it.isDigit()) '٠' + (it - '0') else it }.joinToString("")} $suffix"
}

@Composable
fun PrayerScreen(vm: AppViewModel) {
    val settings by vm.settings.collectAsState()
    val context = LocalContext.current
    val lat = settings["prayer_lat"]?.toDoubleOrNull()
    val lon = settings["prayer_lon"]?.toDoubleOrNull()
    val place = settings["prayer_place"] ?: ""
    val zoneId = settings["prayer_zone"] ?: ZoneId.systemDefault().id
    val method = PRAYER_METHODS.firstOrNull { it.id == settings["prayer_method"] }
        ?: PRAYER_METHODS.first()
    val asrFactor = if (settings["prayer_asr"] == "hanafi") 2.0 else 1.0
    var showCities by remember { mutableStateOf(false) }
    var showManual by remember { mutableStateOf(false) }
    var locating by remember { mutableStateOf(false) }

    fun saveLocation(newLat: Double, newLon: Double, name: String, zone: String) {
        vm.putSetting("prayer_lat", newLat.toString())
        vm.putSetting("prayer_lon", newLon.toString())
        vm.putSetting("prayer_place", name)
        vm.putSetting("prayer_zone", zone)
    }

    fun useDeviceLocation() {
        locating = true
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val providers = listOf(
            LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        var best: android.location.Location? = null
        for (provider in providers) {
            try {
                val loc = lm.getLastKnownLocation(provider)
                if (loc != null && (best == null || loc.time > best.time)) best = loc
            } catch (e: SecurityException) {
                // permission not granted yet
            } catch (e: IllegalArgumentException) {
                // provider unavailable
            }
        }
        val found = best
        if (found != null) {
            saveLocation(
                found.latitude, found.longitude, "موقعي الحالي",
                ZoneId.systemDefault().id
            )
            locating = false
        } else {
            // Ask the system for one fresh fix (only after the user's tap).
            try {
                val provider = providers.firstOrNull { lm.isProviderEnabled(it) }
                if (provider == null) {
                    locating = false
                    Toast.makeText(
                        context, "فعّل خدمة الموقع في الهاتف أو اختر مدينة",
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    lm.requestSingleUpdate(
                        provider,
                        object : android.location.LocationListener {
                            override fun onLocationChanged(loc: android.location.Location) {
                                saveLocation(
                                    loc.latitude, loc.longitude, "موقعي الحالي",
                                    ZoneId.systemDefault().id
                                )
                                locating = false
                            }
                            @Deprecated("deprecated")
                            override fun onStatusChanged(p: String?, s: Int, e: android.os.Bundle?) {}
                            override fun onProviderEnabled(p: String) {}
                            override fun onProviderDisabled(p: String) { locating = false }
                        },
                        android.os.Looper.getMainLooper()
                    )
                }
            } catch (e: SecurityException) {
                locating = false
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result.values.any { it }) useDeviceLocation()
        else Toast.makeText(
            context, "بدون إذن الموقع اختر مدينة أو أدخل الإحداثيات يدويًا",
            Toast.LENGTH_LONG
        ).show()
    }

    // Refresh the countdown even when no other UI state changes.
    var clockMinute by remember(zoneId) {
        mutableLongStateOf(System.currentTimeMillis() / 60_000L)
    }
    LaunchedEffect(zoneId) {
        while (true) {
            delay(15_000L)
            clockMinute = System.currentTimeMillis() / 60_000L
        }
    }

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            ScreenHeader(
                "مواقيت الصلاة",
                onBack = if (vm.stack.value.size > 1) ({ vm.back() }) else null,
                subtitle = if (place.isNotEmpty()) place else "حساب محلي دون إنترنت"
            )
        }

        if (lat == null || lon == null) {
            item {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        Modifier.size(150.dp).clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.Mosque, contentDescription = null,
                            tint = EmeraldLight, modifier = Modifier.size(84.dp)
                        )
                        Icon(
                            Icons.Filled.LocationOn, contentDescription = null,
                            tint = Gold, modifier = Modifier.size(40.dp)
                                .align(Alignment.BottomEnd).padding(10.dp)
                        )
                    }
                    Spacer(Modifier.height(22.dp))
                    Text(
                        "تحديد الموقع", fontWeight = FontWeight.Bold, fontSize = 22.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "حدّد موقعك مرة واحدة لعرض مواقيت الصلاة واتجاه القبلة " +
                            "في مدينتك. الحساب يتم على هاتفك دون إنترنت، " +
                            "ولا يُطلب الموقع إلا عند ضغطك الزر.",
                        textAlign = TextAlign.Center, fontSize = 15.sp,
                        lineHeight = 25.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(22.dp))
                    Button(
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.ACCESS_COARSE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) useDeviceLocation()
                            else permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_COARSE_LOCATION,
                                    Manifest.permission.ACCESS_FINE_LOCATION
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.MyLocation, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (locating) "جارٍ تحديد الموقع…" else "تحديد الموقع",
                            fontWeight = FontWeight.Bold, fontSize = 17.sp
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { showCities = true },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) { Text("اختيار مدينة جاهزة", fontWeight = FontWeight.Bold) }
                    Spacer(Modifier.height(10.dp))
                    TextButton(onClick = { showManual = true }) {
                        Text("إدخال الإحداثيات يدويًا")
                    }
                }
            }
        } else {
            val zone = zoneOrDefault(zoneId)
            val today = remember(clockMinute, zoneId) { LocalDate.now(zone) }
            val prayers = PrayerCalc.compute(today, lat, lon, method, asrFactor, zone)
            val now = remember(clockMinute, zoneId) { LocalTime.now(zone) }
            val list = prayers.asList()
            val next = list.firstOrNull { it.second.isAfter(now) }
            val nextName: String
            val nextAt: LocalDateTime
            if (next != null) {
                nextName = next.first
                nextAt = LocalDateTime.of(today, next.second)
            } else {
                val tomorrow = PrayerCalc.compute(
                    today.plusDays(1), lat, lon, method, asrFactor, zone
                )
                nextName = "الفجر (غدًا)"
                nextAt = LocalDateTime.of(today.plusDays(1), tomorrow.fajr)
            }
            val remaining = Duration.between(LocalDateTime.of(today, now), nextAt)
            val remH = remaining.toHours()
            val remM = remaining.toMinutes() % 60

            item {
                Card(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Emerald)
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "الصلاة القادمة: $nextName", color = GoldSoft,
                            fontFamily = AmiriQuranFamily, fontWeight = FontWeight.Bold,
                            fontSize = 17.sp, lineHeight = 21.sp
                        )
                        Text(
                            formatTime12(nextAt.toLocalTime()), color = Ivory,
                            fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 28.sp
                        )
                        Text(
                            "متبقٍ ${arabicDigits(remH.toInt())} ساعة و" +
                                "${arabicDigits(remM.toInt())} دقيقة • " +
                                hijriTodayText(),
                            color = Ivory.copy(alpha = 0.9f), fontSize = 13.sp
                        )
                    }
                }
            }
            items(list) { (name, time) ->
                val isNext = name == nextName && next != null
                Row(
                    Modifier.fillMaxWidth()
                        .background(
                            if (isNext) MaterialTheme.colorScheme.secondaryContainer
                            else Color.Transparent
                        )
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.Mosque, contentDescription = null,
                        tint = if (isNext) Gold else EmeraldLight,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(14.dp))
                    Text(
                        name, fontWeight = FontWeight.Bold, fontSize = 18.sp,
                        modifier = Modifier.weight(1f)
                    )
                    if (isNext) {
                        Text(
                            "القادمة", color = Gold, fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        Spacer(Modifier.width(10.dp))
                    }
                    Text(
                        formatTime12(time), fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = if (isNext) Gold else MaterialTheme.colorScheme.onSurface
                    )
                }
                HorizontalDivider(
                    Modifier.padding(horizontal = 20.dp),
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                )
            }

            // ---- Qibla ----
            item {
                QiblaCard(lat, lon)
            }

            // ---- Method / Asr / location settings ----
            item {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Text(
                        "طريقة الحساب", fontWeight = FontWeight.Bold, fontSize = 17.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (row in PRAYER_METHODS.chunked(2)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                for (m in row) {
                                    FilterChip(
                                        selected = method.id == m.id,
                                        onClick = { vm.putSetting("prayer_method", m.id) },
                                        label = { Text(m.nameAr, maxLines = 2, fontSize = 12.sp) },
                                        modifier = Modifier.weight(1f),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = Emerald,
                                            selectedLabelColor = Ivory
                                        )
                                    )
                                }
                                if (row.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "حساب العصر", fontWeight = FontWeight.Bold, fontSize = 17.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = asrFactor == 1.0,
                            onClick = { vm.putSetting("prayer_asr", "jumhur") },
                            label = { Text("الجمهور (شافعي/مالكي/حنبلي)") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Emerald,
                                selectedLabelColor = Ivory
                            )
                        )
                        FilterChip(
                            selected = asrFactor == 2.0,
                            onClick = { vm.putSetting("prayer_asr", "hanafi") },
                            label = { Text("حنفي") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Emerald,
                                selectedLabelColor = Ivory
                            )
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { showCities = true },
                            modifier = Modifier.weight(1f).height(50.dp)
                        ) { Text("تغيير المدينة") }
                        OutlinedButton(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.ACCESS_COARSE_LOCATION
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) useDeviceLocation()
                                else permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_COARSE_LOCATION,
                                        Manifest.permission.ACCESS_FINE_LOCATION
                                    )
                                )
                            },
                            modifier = Modifier.weight(1f).height(50.dp)
                        ) { Text(if (locating) "جارٍ التحديد…" else "موقعي الحالي") }
                    }
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { showManual = true }) {
                        Text("إدخال الإحداثيات يدويًا")
                    }
                    Text(
                        "قد تختلف المواقيت دقائق عن تقويم مسجدك المحلي — " +
                            "اعتمد تقويم مدينتك عند الاختلاف.",
                        fontSize = 12.sp, lineHeight = 19.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(20.dp))
                }
            }
        }
    }

    if (showCities) {
        AlertDialog(
            onDismissRequest = { showCities = false },
            title = { Text("اختيار مدينة") },
            text = {
                LazyColumn {
                    items(CITY_PRESETS) { city ->
                        Text(
                            city.nameAr,
                            modifier = Modifier.fillMaxWidth()
                                .clickable {
                                    saveLocation(city.lat, city.lon, city.nameAr, city.zone)
                                    showCities = false
                                }
                                .padding(vertical = 13.dp),
                            fontSize = 16.sp, fontWeight = FontWeight.SemiBold
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCities = false }) { Text("إلغاء") }
            }
        )
    }

    if (showManual) {
        var latText by remember { mutableStateOf(lat?.toString() ?: "") }
        var lonText by remember { mutableStateOf(lon?.toString() ?: "") }
        var error by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showManual = false },
            title = { Text("الإحداثيات يدويًا") },
            text = {
                Column {
                    OutlinedTextField(
                        value = latText, onValueChange = { latText = it },
                        label = { Text("خط العرض (مثال 15.5007)") }, singleLine = true
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = lonText, onValueChange = { lonText = it },
                        label = { Text("خط الطول (مثال 32.5599)") }, singleLine = true
                    )
                    if (error.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(error, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val la = latText.toDoubleOrNull()
                    val lo = lonText.toDoubleOrNull()
                    if (la == null || lo == null || la !in -90.0..90.0 || lo !in -180.0..180.0) {
                        error = "أدخل إحداثيات صحيحة"
                    } else {
                        saveLocation(la, lo, "موقع يدوي", ZoneId.systemDefault().id)
                        showManual = false
                    }
                }) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showManual = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun QiblaCard(lat: Double, lon: Double) {
    val context = LocalContext.current
    val bearing = remember(lat, lon) { PrayerCalc.qiblaBearing(lat, lon) }
    val distance = remember(lat, lon) { PrayerCalc.distanceToKaabaKm(lat, lon) }
    var azimuth by remember { mutableDoubleStateOf(Double.NaN) }

    DisposableEffect(Unit) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val rotation = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accel = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnet = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        var gravity: FloatArray? = null
        var geomagnetic: FloatArray? = null
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        val matrix = FloatArray(9)
                        SensorManager.getRotationMatrixFromVector(matrix, event.values)
                        val orientation = FloatArray(3)
                        SensorManager.getOrientation(matrix, orientation)
                        azimuth = (Math.toDegrees(orientation[0].toDouble()) + 360) % 360
                    }
                    Sensor.TYPE_ACCELEROMETER -> gravity = event.values.clone()
                    Sensor.TYPE_MAGNETIC_FIELD -> geomagnetic = event.values.clone()
                }
                val g = gravity
                val m = geomagnetic
                if (rotation == null && g != null && m != null) {
                    val matrix = FloatArray(9)
                    if (SensorManager.getRotationMatrix(matrix, null, g, m)) {
                        val orientation = FloatArray(3)
                        SensorManager.getOrientation(matrix, orientation)
                        azimuth = (Math.toDegrees(orientation[0].toDouble()) + 360) % 360
                    }
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        val registered = listOfNotNull(rotation ?: accel, if (rotation == null) magnet else null)
        registered.forEach {
            sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose { sm.unregisterListener(listener) }
    }

    Card(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Explore, contentDescription = null, tint = Gold)
                Spacer(Modifier.width(8.dp))
                Text(
                    "اتجاه القبلة", fontFamily = AmiriQuranFamily,
                    fontWeight = FontWeight.Bold, fontSize = 23.sp
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "القبلة على ${arabicDigits(bearing.toInt())}° من الشمال • " +
                    "المسافة إلى الكعبة نحو ${arabicDigits(distance.toInt())} كم",
                fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))
            val heading = if (azimuth.isNaN()) 0.0 else azimuth
            Box(Modifier.size(220.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val r = size.minDimension / 2 - 8.dp.toPx()
                    drawCircle(
                        color = Emerald, radius = r,
                        style = Stroke(width = 3.dp.toPx())
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0xFFFFFDF4), Color(0xFFF3E8CC))
                        ),
                        radius = r - 3.dp.toPx()
                    )
                    for (deg in 0 until 360 step 15) {
                        val a = Math.toRadians((deg - heading - 90))
                        val inner = if (deg % 90 == 0) r - 18.dp.toPx() else r - 10.dp.toPx()
                        drawLine(
                            color = if (deg == 0) Gold else EmeraldLight,
                            start = Offset(
                                center.x + (inner * cos(a)).toFloat(),
                                center.y + (inner * sin(a)).toFloat()
                            ),
                            end = Offset(
                                center.x + (r * cos(a)).toFloat(),
                                center.y + (r * sin(a)).toFloat()
                            ),
                            strokeWidth = if (deg % 90 == 0) 3.dp.toPx() else 1.5.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
                // North label rotates with the compass rose.
                Text(
                    "ش", fontWeight = FontWeight.Bold, color = Gold, fontSize = 17.sp,
                    modifier = Modifier.align(Alignment.TopCenter)
                        .padding(top = 14.dp)
                        .rotate((-heading).toFloat())
                )
                // Kaaba direction arrow (relative to current heading).
                Icon(
                    Icons.Filled.Mosque, contentDescription = "اتجاه القبلة",
                    tint = Emerald, modifier = Modifier.size(52.dp)
                        .rotate((bearing - heading).toFloat())
                )
            }
            Spacer(Modifier.height(10.dp))
            val diff = ((bearing - heading + 540) % 360) - 180
            Text(
                when {
                    azimuth.isNaN() ->
                        "بوصلة الهاتف غير متاحة — القبلة ${arabicDigits(bearing.toInt())}° من الشمال الحقيقي"
                    kotlin.math.abs(diff) <= 5 ->
                        "أنت متجه إلى القبلة الآن ✓"
                    diff > 0 ->
                        "أدر الهاتف يمينًا ${arabicDigits(diff.toInt())}° نحو القبلة"
                    else ->
                        "أدر الهاتف يسارًا ${arabicDigits((-diff).toInt())}° نحو القبلة"
                },
                fontWeight = FontWeight.Bold, fontSize = 15.sp,
                color = if (!azimuth.isNaN() && kotlin.math.abs(diff) <= 5) EmeraldLight
                else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                "ضع الهاتف أفقيًا بعيدًا عن المعادن، وعايِر البوصلة بحركة " +
                    "على شكل ٨ إن اضطربت.",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Support / share (no fake payment route)
// ---------------------------------------------------------------------------

@Composable
fun SupportScreen(vm: AppViewModel) {
    val context = LocalContext.current
    fun shareApp() {
        val text = "رَتِّل RATTIL — مصحف مدني كامل (٦٠٤ صفحات) بالرسم العثماني، " +
            "تفسير ميسّر، ورد يومي وختمة، أذكار حصن المسلم، مواقيت صلاة وقبلة، " +
            "وتلاوات للتنزيل والاستماع. القراءة والأذكار تعمل دون إنترنت، " +
            "وبلا إعلانات.\n\n" +
            "https://github.com/simawi/rattil/releases"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "رَتِّل RATTIL")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "مشاركة رَتِّل"))
    }

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            ScreenHeader(
                "دعم التطبيق", onBack = { vm.back() },
                subtitle = "رَتِّل — RATTIL"
            )
        }
        item {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    Modifier.size(120.dp).clip(CircleShape)
                        .background(Brush.verticalGradient(listOf(Emerald, EmeraldLight))),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Filled.Favorite, contentDescription = null,
                            tint = Color(0xFFE5484D), modifier = Modifier.size(34.dp)
                        )
                        Icon(
                            Icons.Filled.Mosque, contentDescription = null,
                            tint = GoldSoft, modifier = Modifier.size(44.dp)
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
                Text(
                    "ادعم رَتِّل بنشره", fontFamily = AmiriQuranFamily,
                    fontWeight = FontWeight.Bold, fontSize = 27.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "رَتِّل مجاني وبلا إعلانات، ولا توجد فيه أي مدفوعات. " +
                        "أفضل دعم له أن يصل إلى من يقرأ به: شاركه مع أهلك " +
                        "وأصدقائك، ولك أجر كل حرف يُتلى به بإذن الله.",
                    textAlign = TextAlign.Center, fontSize = 15.sp, lineHeight = 26.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = { shareApp() },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Emerald, contentColor = Ivory
                    )
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("مشاركة التطبيق", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                }
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.CheckCircle, contentDescription = null,
                        tint = EmeraldLight, modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "لا حسابات • لا إعلانات • لا تتبّع • بياناتك على هاتفك",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
