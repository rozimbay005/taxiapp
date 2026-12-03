package uz.rozimbay.taximeter.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

object TaxiPalette {
    val BgDark = Color(0xFF07090E)
    val CardBg = Color(0xFF101522)
    val CardElevated = Color(0xFF161D2E)
    val BorderSubtle = Color(0xFF1E293B)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextMuted = Color(0xFF94A3B8)
    val Emerald = Color(0xFF10B981)
    val Amber = Color(0xFFF59E0B)
    val Crimson = Color(0xFFEF4444)
    val Sky = Color(0xFF38BDF8)
}

fun formatSum(amount: Long): String {
    val formatter = NumberFormat.getNumberInstance(Locale.US)
    val formatted = formatter.format(amount).replace(",", " ")
    return "$formatted so'm"
}

fun formatKm(km: Double): String {
    return String.format(Locale.US, "%.2f km", km)
}

fun formatSecondsMmSs(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}

@Composable
fun MetricTile(
    label: String,
    value: String,
    valueColor: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    subText: String? = null
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(TaxiPalette.CardBg)
            .border(1.dp, TaxiPalette.BorderSubtle, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = valueColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                color = TaxiPalette.TextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
        Text(
            text = value,
            color = valueColor,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
        if (subText != null) {
            Text(
                text = subText,
                color = TaxiPalette.TextMuted,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
fun SlideToConfirmSlider(
    title: String,
    accentColor: Color,
    icon: ImageVector,
    onConfirmed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    var dragPx by remember(title) { mutableFloatStateOf(0f) }
    var triggered by remember(title) { mutableFloatStateOf(0f) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(TaxiPalette.CardElevated)
            .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .padding(4.dp)
    ) {
        val trackWidthPx = with(density) { maxWidth.toPx() }
        val thumbSizePx = with(density) { 48.dp.toPx() }
        val maxTravelPx = (trackWidthPx - thumbSizePx).coerceAtLeast(1f)
        val progress = (dragPx / maxTravelPx).coerceIn(0f, 1f)

        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(with(density) { (thumbSizePx + dragPx).coerceIn(thumbSizePx, trackWidthPx).toDp() })
                .clip(RoundedCornerShape(12.dp))
                .background(accentColor.copy(alpha = 0.22f))
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (progress > 0.75f) "Bo'shating..." else title,
                color = TaxiPalette.TextPrimary.copy(alpha = (1f - progress * 0.45f).coerceIn(0.3f, 1f)),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Box(
            modifier = Modifier
                .offset { IntOffset(dragPx.roundToInt(), 0) }
                .size(48.dp)
                .clip(CircleShape)
                .background(accentColor)
                .pointerInput(title) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (dragPx >= maxTravelPx * 0.78f && triggered == 0f) {
                                triggered = 1f
                                dragPx = maxTravelPx
                                onConfirmed()
                                dragPx = 0f
                                triggered = 0f
                            } else {
                                dragPx = 0f
                            }
                        },
                        onDragCancel = {
                            dragPx = 0f
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            dragPx = (dragPx + dragAmount).coerceIn(0f, maxTravelPx)
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color(0xFF07090E),
                    modifier = Modifier.size(18.dp)
                )
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = Color(0xFF07090E),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}