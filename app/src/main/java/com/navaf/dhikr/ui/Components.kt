package com.navaf.dhikr.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.navaf.dhikr.data.Dua

/** Green page header with optional back button. */
@Composable
fun Header(title: String, subtitle: String? = null, onBack: (() -> Unit)? = null) {
    val pal = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().background(pal.header).statusBarsPadding().padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White) }
        } else Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            if (subtitle != null) Text(subtitle, color = Color(0xFFD8E8E0), fontSize = 12.sp)
        }
    }
}

@Composable
fun SoftCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    val pal = LocalPalette.current
    Card(
        modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 5.dp)
            .let { if (onClick != null) it.clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick) else it },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = pal.card),
    ) { Column(Modifier.padding(14.dp)) { content() } }
}

@Composable
fun ArabicText(text: String, size: Int, modifier: Modifier = Modifier, center: Boolean = false) {
    val pal = LocalPalette.current
    Text(
        text,
        fontFamily = ArabicFont,
        fontSize = size.sp,
        lineHeight = (size * 1.85).sp,
        color = pal.text,
        textAlign = if (center) TextAlign.Center else TextAlign.Right,
        style = TextStyle(textDirection = TextDirection.Rtl),
        modifier = modifier.fillMaxWidth(),
    )
}

/** A Hisnul Muslim dua with a tap counter when it should be repeated. */
@Composable
fun DuaCard(d: Dua, arabicSize: Int, onCount: () -> Unit) {
    val pal = LocalPalette.current
    var done by rememberSaveable(d.n, d.arabic.hashCode()) { mutableIntStateOf(0) }
    val finished = d.count > 1 && done >= d.count
    SoftCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(30.dp).clip(CircleShape).background(pal.soft),
                contentAlignment = Alignment.Center,
            ) { Text("${d.n}", color = pal.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
            Spacer(Modifier.weight(1f))
            if (d.count > 1) {
                Text("Recite ×${d.count}", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.height(6.dp))
        ArabicText(d.arabic, arabicSize)
        Spacer(Modifier.height(8.dp))
        if (d.ml.isNotBlank()) {
            Text("മലയാളം അർത്ഥം · AI translation", color = Gold, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(2.dp))
            Text(d.ml, color = pal.text, fontSize = 15.sp, lineHeight = 24.sp)
            Spacer(Modifier.height(8.dp))
            Text(d.body, color = pal.muted, fontSize = 12.sp, lineHeight = 18.sp)
        } else {
            Text(d.body, color = pal.text, fontSize = 14.sp, lineHeight = 21.sp)
        }
        if (d.ref.isNotBlank()) {
            HorizontalDivider(Modifier.padding(vertical = 8.dp), color = pal.soft)
            Text("📚 " + d.ref, color = pal.muted, fontSize = 12.sp, lineHeight = 17.sp)
        }
        Spacer(Modifier.height(8.dp))
        // counter button
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                .background(if (finished) Gold.copy(alpha = 0.25f) else pal.soft)
                .clickable {
                    if (!finished) { done++; onCount() }
                }
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (finished) {
                Icon(Icons.Default.CheckCircle, null, tint = Gold, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Done — MashaAllah", color = pal.text, fontWeight = FontWeight.SemiBold)
            } else {
                Text(
                    if (d.count > 1) "Tap to count  $done / ${d.count}" else if (done > 0) "Said ✓  ($done)" else "Tap when said",
                    color = pal.accent, fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
fun SectionTitle(text: String) {
    val pal = LocalPalette.current
    Text(
        text, color = pal.accent, fontWeight = FontWeight.Bold, fontSize = 16.sp,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 4.dp),
    )
}

@Composable
fun Pill(text: String, color: Color, textColor: Color = Color.White) {
    Text(
        text, color = textColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(color).padding(horizontal = 8.dp, vertical = 3.dp),
        textAlign = TextAlign.Center,
    )
}
