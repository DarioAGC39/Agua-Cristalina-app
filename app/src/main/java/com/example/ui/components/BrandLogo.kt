package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CaveatFont
import com.example.ui.theme.CyanDark
import com.example.ui.theme.CyanLight
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.IndigoNavy
import com.example.ui.theme.PlusJakartaSansFont

@Composable
fun BrandWaveEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    lightMode: Boolean = false
) {
    val waveColor = if (lightMode) Color.White else IndigoNavy
    val domeBrush = if (lightMode) {
        Brush.linearGradient(listOf(Color.White.copy(alpha = 0.95f), CyanLight))
    } else {
        Brush.linearGradient(listOf(CyanLight, CyanDark))
    }
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Cyan sun/water dome behind waves
        val domePath = Path().apply {
            moveTo(w * 0.18f, h * 0.62f)
            cubicTo(w * 0.22f, h * 0.20f, w * 0.78f, h * 0.20f, w * 0.82f, h * 0.62f)
            close()
        }
        drawPath(path = domePath, brush = domeBrush)

        // Sparkling bubbles
        drawCircle(
            color = if (lightMode) Color.White else CyanPrimary,
            radius = w * 0.045f,
            center = Offset(w * 0.76f, h * 0.20f)
        )
        drawCircle(
            color = if (lightMode) Color.White.copy(alpha = 0.8f) else CyanLight,
            radius = w * 0.028f,
            center = Offset(w * 0.86f, h * 0.28f)
        )

        // Three dynamic ocean waves
        val strokeWidth = w * 0.085f
        for (i in 0..2) {
            val yOff = h * (0.52f + i * 0.14f)
            val wave = Path().apply {
                moveTo(w * 0.08f, yOff)
                cubicTo(
                    w * 0.34f, yOff - h * 0.12f,
                    w * 0.62f, yOff + h * 0.12f,
                    w * 0.92f, yOff - h * 0.04f
                )
            }
            drawPath(
                path = wave,
                color = waveColor,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
fun BrandLogo(
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    lightMode: Boolean = false
) {
    val titleColor = if (lightMode) Color.White else IndigoNavy
    val sloganColor = if (lightMode) Color(0xFFBAE6FD) else CyanDark
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start
    ) {
        BrandWaveEmblem(
            size = if (compact) 42.dp else 56.dp,
            lightMode = lightMode
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(
                text = "Agua Cristalina",
                fontFamily = PlusJakartaSansFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = if (compact) 18.sp else 24.sp,
                color = titleColor,
                lineHeight = if (compact) 20.sp else 26.sp
            )
            if (!compact) {
                Spacer(modifier = Modifier.height(1.dp))
            }
            Text(
                text = "¡ Su Agua de Confianza !",
                fontFamily = CaveatFont,
                fontWeight = FontWeight.Bold,
                fontSize = if (compact) 14.sp else 18.sp,
                color = sloganColor
            )
        }
    }
}
