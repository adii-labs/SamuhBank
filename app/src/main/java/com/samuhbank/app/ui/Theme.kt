package com.samuhbank.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samuhbank.app.data.MonthUtil

object SamuhColors {
    val BgDark = Color(0xFF0B1120)
    val CardDark = Color(0xFF131C31)
    val CardElevated = Color(0xFF1B2640)
    val BorderDark = Color(0xFF263450)
    val TextPrimary = Color(0xFFF1F5F9)
    val TextSecondary = Color(0xFF94A3B8)
    val Emerald = Color(0xFF10B981)
    val EmeraldBg = Color(0xFF064E3B)
    val Amber = Color(0xFFF59E0B)
    val AmberBg = Color(0xFF451A03)
    val Red = Color(0xFFEF4444)
    val RedBg = Color(0xFF450A0A)
    val Indigo = Color(0xFF6366F1)
    val Sky = Color(0xFF38BDF8)
    val SkyBg = Color(0xFF0C4A6E)
}

private val SamuhDarkColorScheme = darkColorScheme(
    primary = SamuhColors.Emerald,
    onPrimary = Color(0xFF022C22),
    secondary = SamuhColors.Sky,
    onSecondary = Color(0xFF082F49),
    background = SamuhColors.BgDark,
    onBackground = SamuhColors.TextPrimary,
    surface = SamuhColors.CardDark,
    onSurface = SamuhColors.TextPrimary,
    surfaceVariant = SamuhColors.CardElevated,
    onSurfaceVariant = SamuhColors.TextSecondary,
    outline = SamuhColors.BorderDark,
    error = SamuhColors.Red
)

@Composable
fun SamuhBankTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SamuhDarkColorScheme,
        content = content
    )
}

@Composable
fun MemberAvatar(
    name: String,
    photoBase64: String,
    size: Dp = 46.dp
) {
    val bitmap = remember(photoBase64) { MonthUtil.decodeBase64ToBitmap(photoBase64) }
    val initials = remember(name) {
        val parts = name.trim().split(" ").filter { it.isNotBlank() }
        when {
            parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> "?"
        }
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .border(1.5.dp, SamuhColors.Emerald.copy(alpha = 0.6f), CircleShape)
        )
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(SamuhColors.CardElevated)
                .border(1.5.dp, SamuhColors.BorderDark, CircleShape)
        ) {
            Text(
                text = initials,
                color = SamuhColors.Sky,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.36f).sp
            )
        }
    }
}
