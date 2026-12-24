package com.mamadtaha.moviespy.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mamadtaha.moviespy.R

val BgDeep = Color(0xFF070B1A)
val BgNavy = Color(0xFF101736)
val Accent = Color(0xFF7C5CFF)
val AccentBlue = Color(0xFF3E8BFF)
val TextMain = Color(0xFFF4F6FF)
val TextMuted = Color(0xFF9AA3C7)
val GlassFill = Color.White.copy(alpha = 0.06f)
val GlassBorder = Color.White.copy(alpha = 0.14f)
val NavGlassFill = Color(0xFF141B3D).copy(alpha = 0.78f)
val NavGlassBorder = Color.White.copy(alpha = 0.22f)
val StarGold = Color(0xFFFFC94D)

val Vazir = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_bold, FontWeight.Bold)
)

@Composable
fun MoviesPyTheme(content: @Composable () -> Unit) {
    val typography = Typography(
        headlineMedium = TextStyle(fontFamily = Vazir, fontWeight = FontWeight.Bold, fontSize = 25.sp, color = TextMain),
        titleLarge = TextStyle(fontFamily = Vazir, fontWeight = FontWeight.Bold, fontSize = 19.sp, color = TextMain),
        titleMedium = TextStyle(fontFamily = Vazir, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextMain),
        bodyLarge = TextStyle(fontFamily = Vazir, fontWeight = FontWeight.Medium, fontSize = 14.5.sp, color = TextMain),
        bodyMedium = TextStyle(fontFamily = Vazir, fontSize = 13.sp, color = TextMuted),
        labelMedium = TextStyle(fontFamily = Vazir, fontSize = 12.sp, color = TextMuted)
    )
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Accent, background = BgDeep, surface = BgNavy,
            onBackground = TextMain, onSurface = TextMain
        ),
        typography = typography,
        content = content
    )
}

/** Dark background with soft color glows, like the glass mockup. */
@Composable
fun GlassBackground(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier.fillMaxSize().background(
            Brush.linearGradient(listOf(BgNavy, BgDeep, Color(0xFF0A0F2B)))
        )
    ) {
        Box(
            Modifier.fillMaxSize().background(
                Brush.radialGradient(
                    listOf(Accent.copy(alpha = 0.35f), Color.Transparent),
                    center = Offset(900f, 100f), radius = 700f
                )
            ).blur(60.dp)
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.radialGradient(
                    listOf(AccentBlue.copy(alpha = 0.25f), Color.Transparent),
                    center = Offset(0f, 1600f), radius = 800f
                )
            ).blur(60.dp)
        )
        content()
    }
}

fun Modifier.glass(shape: RoundedCornerShape = RoundedCornerShape(20.dp)): Modifier =
    this.clip(shape).background(GlassFill, shape).border(1.dp, GlassBorder, shape)
