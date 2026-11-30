package com.navaf.dhikr.ui

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.navaf.dhikr.prayer.PrayerTimes
import kotlin.math.abs

@Composable
fun QiblaScreen(vm: AppViewModel) {
    val store = vm.store
    val pal = LocalPalette.current
    val ctx = LocalContext.current
    val qibla = remember(store.latitude, store.longitude) { PrayerTimes.qibla(store.latitude, store.longitude) }
    var azimuth by remember { mutableFloatStateOf(0f) }
    var hasSensor by remember { mutableStateOf(true) }

    DisposableEffect(Unit) {
        val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        if (sensor == null) {
            hasSensor = false
            onDispose { }
        } else {
            val rot = FloatArray(9)
            val orient = FloatArray(3)
            val listener = object : SensorEventListener {
                override fun onSensorChanged(e: SensorEvent) {
                    SensorManager.getRotationMatrixFromVector(rot, e.values)
                    SensorManager.getOrientation(rot, orient)
                    val deg = ((Math.toDegrees(orient[0].toDouble()) + 360) % 360).toFloat()
                    // smooth a little, handling the 359° → 0° wrap
                    var diff = deg - azimuth
                    if (diff > 180) diff -= 360
                    if (diff < -180) diff += 360
                    azimuth = (azimuth + diff * 0.2f + 360) % 360
                }
                override fun onAccuracyChanged(s: Sensor?, a: Int) {}
            }
            sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
            onDispose { sm.unregisterListener(listener) }
        }
    }

    val arrow = ((qibla - azimuth) % 360 + 360) % 360
    val facing = abs(((arrow + 180) % 360) - 180) < 5

    Column(Modifier.fillMaxSize().background(pal.bg)) {
        Header("Qibla", "From ${store.placeName}: ${"%.0f".format(qibla)}° from North")
        Spacer(Modifier.height(30.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            val ring = pal.soft
            val needle = if (facing) Gold else pal.accent
            val text = pal.muted
            Canvas(Modifier.size(280.dp)) {
                val c = Offset(size.width / 2, size.height / 2)
                val r = size.minDimension / 2 - 8
                drawCircle(ring, r, c, style = Stroke(width = 10f))
                // compass card rotates opposite to the phone, so N points north
                rotate(-azimuth.toFloat(), c) {
                    for (i in 0 until 72) {
                        val a = Math.toRadians(i * 5.0)
                        val len = if (i % 18 == 0) 26f else if (i % 6 == 0) 16f else 8f
                        val sx = c.x + (r - len) * kotlin.math.sin(a).toFloat()
                        val sy = c.y - (r - len) * kotlin.math.cos(a).toFloat()
                        val ex = c.x + r * kotlin.math.sin(a).toFloat()
                        val ey = c.y - r * kotlin.math.cos(a).toFloat()
                        drawLine(text, Offset(sx, sy), Offset(ex, ey), strokeWidth = if (i % 18 == 0) 5f else 2f)
                    }
                }
                // qibla needle
                rotate(arrow.toFloat(), c) {
                    val p = Path().apply {
                        moveTo(c.x, c.y - r + 34)
                        lineTo(c.x - 22, c.y + 10)
                        lineTo(c.x, c.y - 6)
                        lineTo(c.x + 22, c.y + 10)
                        close()
                    }
                    drawPath(p, needle)
                }
                drawCircle(needle, 10f, c)
            }
            Text("🕋", fontSize = 26.sp, modifier = Modifier.padding(bottom = 230.dp))
        }
        Spacer(Modifier.height(20.dp))
        Text(
            if (!hasSensor) "This phone has no compass sensor. Qibla is ${"%.0f".format(qibla)}° clockwise from North."
            else if (facing) "✅ You are facing the Qibla" else "Turn until the arrow points straight up",
            color = if (facing) Gold else pal.text,
            fontWeight = FontWeight.SemiBold, fontSize = 16.sp,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
        )
        Text(
            "Hold the phone flat, away from metal and magnets. If it seems wrong, move the phone in a figure-8 to calibrate.",
            color = pal.muted, fontSize = 12.sp, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(20.dp),
        )
    }
}
