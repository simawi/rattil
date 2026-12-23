package com.noorquran.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noorquran.app.data.Ayah
import com.noorquran.app.data.Surah

fun arabicDigits(value: Int): String =
    value.toString().map { if (it.isDigit()) '٠' + (it - '0') else it }.joinToString("")

@Composable
fun ScreenHeader(title: String, onBack: (() -> Unit)? = null, subtitle: String? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.horizontalGradient(listOf(Emerald, EmeraldLight))
            )
            .statusBarsPadding()
            .padding(horizontal = 10.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = Ivory)
            }
        } else {
            Spacer(Modifier.width(12.dp))
        }
        Column {
            Text(
                title, color = Ivory, fontFamily = AmiriQuranFamily,
                fontWeight = FontWeight.Bold, fontSize = 17.sp, lineHeight = 20.sp
            )
            if (subtitle != null) {
                Text(subtitle, color = GoldSoft, fontSize = 11.sp, lineHeight = 13.sp)
            }
        }
    }
}

@Composable
fun GoldDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(2.dp)
            .background(Brush.horizontalGradient(listOf(Color.Transparent, Gold, Color.Transparent)))
    )
}

@Composable
fun AyahNumberBadge(number: Int) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .border(1.5.dp, Gold, CircleShape)
            .background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Text(
            arabicDigits(number), fontSize = 12.sp, fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSecondaryContainer
        )
    }
}

@Composable
fun SurahHeaderCard(surah: Surah, basmala: String, fontSizeSp: Float) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Emerald)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "سورة ${surah.nameAr}", color = GoldSoft, fontFamily = AmiriQuranFamily,
                fontWeight = FontWeight.Bold, fontSize = 26.sp, textAlign = TextAlign.Center
            )
            Text(
                "${surah.revelationAr ?: ""} • آياتها ${arabicDigits(surah.ayahCount)} • " +
                    "الجزء ${arabicDigits(surah.startJuz)} • صفحة ${arabicDigits(surah.startPage)}",
                color = Ivory, fontSize = 13.sp, textAlign = TextAlign.Center
            )
            if (surah.number != 1 && surah.number != 9) {
                Spacer(Modifier.height(10.dp))
                Text(
                    basmala, color = Ivory, fontFamily = AmiriQuranFamily,
                    fontSize = (fontSizeSp * 0.95f).sp, textAlign = TextAlign.Center,
                    lineHeight = (fontSizeSp * 1.7f).sp
                )
            }
        }
    }
}

@Composable
fun AyahRow(
    ayah: Ayah,
    fontSizeSp: Float,
    highlighted: Boolean = false,
    hidden: Boolean = false,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (highlighted) MaterialTheme.colorScheme.secondaryContainer
            else MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    if (hidden) "••••••••••••••••" else ayah.textUthmani,
                    fontFamily = AmiriQuranFamily,
                    fontSize = fontSizeSp.sp,
                    lineHeight = (fontSizeSp * 1.9f).sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (ayah.sajda) {
                    Text(
                        "۩ آية سجدة", color = Gold, fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            AyahNumberBadge(ayah.ayah)
        }
    }
}

@Composable
fun EmptyState(title: String, body: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(36.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(
            body, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center
        )
    }
}

/** Colourful premium gradients for category/home cards (own palette). */
val CardGradients: List<List<Color>> = listOf(
    listOf(Color(0xFF0A3A2B), Color(0xFF17877B)),
    listOf(Color(0xFF14477D), Color(0xFF2E8BC7)),
    listOf(Color(0xFF4A2A7A), Color(0xFF8E5BC7)),
    listOf(Color(0xFF8A1458), Color(0xFFD63384)),
    listOf(Color(0xFF9A4A08), Color(0xFFF08C1E)),
    listOf(Color(0xFF0B5A5E), Color(0xFF17A2A8)),
    listOf(Color(0xFF7A5A08), Color(0xFFD9A91E)),
    listOf(Color(0xFF14532D), Color(0xFF2E9E5B))
)

fun cardGradient(index: Int): Brush {
    val colors = CardGradients[((index % CardGradients.size) + CardGradients.size) %
        CardGradients.size]
    return Brush.linearGradient(colors)
}

fun formatClock(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(java.util.Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(java.util.Locale.US, "%d:%02d", minutes, seconds)
    }
}
