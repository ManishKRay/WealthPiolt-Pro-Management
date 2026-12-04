package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.IndianBanks

/**
 * Renders a crisp official-style bank emblem badge above Indian bank account cards and FD/Bond cards.
 */
@Composable
fun BankLogoBadge(
    bankCode: String,
    bankName: String? = null,
    size: Dp = 40.dp,
    showNameChip: Boolean = false,
    modifier: Modifier = Modifier
) {
    val preset = IndianBanks.findByCode(bankCode)
    val primary = Color(preset.primaryHex)
    val secondary = Color(preset.secondaryHex)

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.linearGradient(
                        listOf(primary, primary.copy(alpha = 0.82f))
                    )
                )
                .border(1.dp, secondary.copy(alpha = 0.55f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(size * 0.68f)) {
                val w = this.size.width
                val h = this.size.height
                val cx = w / 2f
                val cy = h / 2f
                when (preset.code) {
                    "SBI" -> {
                        // Iconic keyhole circle emblem
                        drawCircle(color = secondary, radius = w * 0.44f, center = Offset(cx, cy))
                        drawCircle(color = primary, radius = w * 0.14f, center = Offset(cx, cy * 0.94f))
                        drawRect(
                            color = primary,
                            topLeft = Offset(cx - w * 0.06f, cy),
                            size = Size(w * 0.12f, h * 0.48f)
                        )
                    }
                    "HDFC" -> {
                        // Red frame with inner blue square and white cross cuts
                        drawRect(color = secondary, topLeft = Offset(w * 0.1f, h * 0.1f), size = Size(w * 0.8f, h * 0.8f))
                        drawRect(color = Color.White, topLeft = Offset(w * 0.28f, h * 0.28f), size = Size(w * 0.44f, h * 0.44f))
                        drawRect(color = primary, topLeft = Offset(w * 0.36f, h * 0.36f), size = Size(w * 0.28f, h * 0.28f))
                        drawLine(Color.White, Offset(cx, 0f), Offset(cx, h), strokeWidth = w * 0.1f)
                        drawLine(Color.White, Offset(0f, cy), Offset(w, cy), strokeWidth = h * 0.1f)
                    }
                    "ICICI" -> {
                        // Warm rising arc + pillar
                        drawCircle(color = secondary, radius = w * 0.38f, center = Offset(cx, cy), style = Stroke(width = w * 0.13f))
                        drawCircle(color = Color.White, radius = w * 0.11f, center = Offset(cx, h * 0.27f))
                        drawRoundRect(
                            color = Color.White,
                            topLeft = Offset(cx - w * 0.09f, h * 0.44f),
                            size = Size(w * 0.18f, h * 0.36f),
                            cornerRadius = CornerRadius(4f, 4f)
                        )
                    }
                    "AXIS" -> {
                        // Bold burgundy geometric A ribbon
                        val p = Path().apply {
                            moveTo(cx, h * 0.12f)
                            lineTo(w * 0.86f, h * 0.86f)
                            lineTo(w * 0.64f, h * 0.86f)
                            lineTo(cx, h * 0.42f)
                            lineTo(w * 0.36f, h * 0.86f)
                            lineTo(w * 0.14f, h * 0.86f)
                            close()
                        }
                        drawPath(p, Color.White)
                    }
                    "KOTAK" -> {
                        // Twin infinity rings
                        drawCircle(Color.White, radius = w * 0.22f, center = Offset(w * 0.34f, cy), style = Stroke(width = w * 0.11f))
                        drawCircle(Color.White, radius = w * 0.22f, center = Offset(w * 0.66f, cy), style = Stroke(width = w * 0.11f))
                    }
                    "SURYODAY" -> {
                        // Rising sun rays over horizon
                        drawCircle(Color(0xFFFFD166), radius = w * 0.28f, center = Offset(cx, h * 0.62f))
                        drawRect(primary, topLeft = Offset(0f, h * 0.68f), size = Size(w, h * 0.32f))
                        drawLine(Color.White, Offset(w * 0.12f, h * 0.72f), Offset(w * 0.88f, h * 0.72f), strokeWidth = h * 0.08f)
                    }
                    "IDFC" -> {
                        // Crisp layered bars
                        drawRoundRect(Color.White, Offset(w * 0.16f, h * 0.2f), Size(w * 0.68f, h * 0.15f), CornerRadius(4f, 4f))
                        drawRoundRect(secondary, Offset(w * 0.16f, h * 0.44f), Size(w * 0.52f, h * 0.15f), CornerRadius(4f, 4f))
                        drawRoundRect(Color.White, Offset(w * 0.16f, h * 0.68f), Size(w * 0.36f, h * 0.15f), CornerRadius(4f, 4f))
                    }
                    "PAYTM", "AMAZON_PAY", "PHONEPE", "UPI_LITE", "FASTAG", "APP_WALLET" -> {
                        // Sleek digital app wallet icon with card slot & clasp
                        drawRoundRect(
                            color = Color.White,
                            topLeft = Offset(w * 0.14f, h * 0.24f),
                            size = Size(w * 0.72f, h * 0.54f),
                            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
                        )
                        drawRoundRect(
                            color = secondary,
                            topLeft = Offset(w * 0.54f, h * 0.40f),
                            size = Size(w * 0.34f, h * 0.22f),
                            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
                        )
                        drawCircle(color = primary, radius = w * 0.055f, center = Offset(w * 0.68f, h * 0.51f))
                    }
                    else -> {
                        // Classic vault pillars emblem
                        drawRoundRect(Color.White, Offset(w * 0.14f, h * 0.22f), Size(w * 0.72f, h * 0.12f), CornerRadius(3f, 3f))
                        drawRect(Color.White, Offset(w * 0.22f, h * 0.38f), Size(w * 0.12f, h * 0.34f))
                        drawRect(secondary, Offset(w * 0.44f, h * 0.38f), Size(w * 0.12f, h * 0.34f))
                        drawRect(Color.White, Offset(w * 0.66f, h * 0.38f), Size(w * 0.12f, h * 0.34f))
                        drawRoundRect(Color.White, Offset(w * 0.12f, h * 0.76f), Size(w * 0.76f, h * 0.12f), CornerRadius(3f, 3f))
                    }
                }
            }
        }

        if (showNameChip) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(primary.copy(alpha = 0.14f))
                    .border(1.dp, primary.copy(alpha = 0.35f), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = bankName?.ifBlank { preset.shortLabel } ?: preset.shortLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 11.sp
                )
            }
        }
    }
}
