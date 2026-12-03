package uz.rozimbay.taximeter.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.roundToInt

object TaxiPalette {
    val BgDark = Color(0xFF07090E)
    val CardBg = Color(0xFF101522)
    val CardElevated = Color(0xFF182032)
    val BorderSubtle = Color(0xFF1E293B)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextMuted = Color(0xFF94A3B8)
    val Emerald = Color(0xFF10B981)
    val Amber = Color(0xFFF59E0B)
    val Sky = Color(0xFF38BDF8)
    val Crimson = Color(0xFFEF4444)
}

fun formatSum(amount: Long): String {
    val neg = amount < 0
    val absVal = kotlin.math.abs(amount).toString()
    val grouped = absVal.reversed().chunked(3).joinToString(" ").reversed()
    return if (neg) "-$grouped so'm" else "$grouped so'm"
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
fun SlideToConfirmBar(
    text: String,
    accentColor: Color,
    onConfirmed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val trackHeight = 56.dp
    val thumbSize = 46.dp
    val horizontalPad = 5.dp

    var dragPx by remember { mutableFloatStateOf(0f) }
    var triggered by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(trackHeight)
            .clip(RoundedCornerShape(16.dp))
            .background(TaxiPalette.CardBg)
            .border(1.dp, accentColor.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
            .padding(horizontal = horizontalPad)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = thumbSize + 8.dp, end = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                color = TaxiPalette.TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(triggered) {
                    val maxSlidePx = (size.width - with(density) { (thumbSize + horizontalPad * 2).toPx() })
                        .coerceAtLeast(1f)
                    detectHorizontalDragGestures(
                        onDragStart = {
                            if (triggered > 0.5f) triggered = 0f
                        },
                        onDragEnd = {
                            if (dragPx >= maxSlidePx * 0.72f && triggered < 0.5f) {
                                triggered = 1f
                                dragPx = maxSlidePx
                                onConfirmed()
                            }
                            dragPx = 0f
                            triggered = 0f
                        },
                        onDragCancel = {
                            dragPx = 0f
                            triggered = 0f
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            dragPx = (dragPx + dragAmount).coerceIn(0f, maxSlidePx)
                        }
                    )
                }
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset { IntOffset(dragPx.roundToInt(), 0) }
                    .size(thumbSize)
                    .clip(CircleShape)
                    .background(accentColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = Color(0xFF07090E),
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}
