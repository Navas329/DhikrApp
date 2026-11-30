package com.navaf.dhikr.ui

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.navaf.dhikr.data.Tasbih

private fun vibrate(ctx: Context, ms: Long) {
    try {
        val v: Vibrator = if (Build.VERSION.SDK_INT >= 31) {
            ctx.getSystemService(VibratorManager::class.java).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            ctx.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
    } catch (_: Exception) { }
}

@Composable
fun TasbihScreen(vm: AppViewModel) {
    val store = vm.store
    @Suppress("UNUSED_VARIABLE") val v = store.version
    val pal = LocalPalette.current
    val ctx = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val preset = Tasbih.PRESETS.firstOrNull { it.id == store.tasbihPreset } ?: Tasbih.PRESETS.first()
    val count = store.tasbihCount
    val round = if (preset.target > 0) count / preset.target else 0
    val inRound = if (preset.target > 0) count % preset.target else count

    Column(Modifier.fillMaxSize().background(pal.bg).verticalScroll(rememberScrollState())) {
        Header("Tasbih", "Tap anywhere on the circle · vibrates at ${preset.target}")

        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Tasbih.PRESETS.forEach { p ->
                FilterChip(
                    selected = p.id == preset.id,
                    onClick = { store.tasbihPreset = p.id; store.tasbihCount = 0 },
                    label = { Text(p.latin.substringBefore(","), fontSize = 12.sp) },
                )
            }
        }

        ArabicText(preset.arabic, 30, Modifier.padding(horizontal = 16.dp, vertical = 6.dp), center = true)
        Text(preset.latin, color = pal.muted, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())

        Spacer(Modifier.height(18.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(260.dp)
                    .clip(CircleShape)
                    .background(pal.card)
                    .border(3.dp, pal.soft, CircleShape)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                        val newCount = store.tasbihCount + 1
                        store.tasbihCount = newCount
                        store.addDhikr(preset.id)
                        if (preset.target > 0 && newCount % preset.target == 0) vibrate(ctx, 350)
                        else haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    progress = { if (preset.target > 0) inRound / preset.target.toFloat() else 0f },
                    modifier = Modifier.size(240.dp),
                    color = Gold,
                    strokeWidth = 8.dp,
                    trackColor = pal.soft,
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$inRound", color = pal.text, fontSize = 64.sp, fontWeight = FontWeight.Bold)
                    Text("of ${preset.target}", color = pal.muted, fontSize = 14.sp)
                    if (round > 0) Text("✓ $round round${if (round > 1) "s" else ""} done", color = Gold, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            OutlinedButton(onClick = { store.tasbihCount = 0 }) { Text("Reset") }
        }

        SoftCard {
            Text("Today: ${store.dhikrToday()} dhikr", color = pal.text, fontWeight = FontWeight.SemiBold)
            Text(
                "${preset.latin.substringBefore(",")} — ${store.lifetime(preset.id)} times in total",
                color = pal.muted, fontSize = 13.sp,
            )
        }
        Text(
            "Tip: see “Virtues of Dhikr” for the reward of each dhikr, with hadith references.",
            color = pal.muted, fontSize = 12.sp, modifier = Modifier.padding(16.dp),
        )
    }
}
