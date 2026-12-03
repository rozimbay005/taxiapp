package uz.rozimbay.taximeter.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.rozimbay.taximeter.model.AdminTariff
import uz.rozimbay.taximeter.model.TaxiOrder
import uz.rozimbay.taximeter.model.TripStage

@Composable
fun ActiveTripScreen(
    order: TaxiOrder?,
    tariff: AdminTariff,
    tripStage: TripStage,
    isDrivingActive: Boolean,
    isWaitButtonEnabled: Boolean,
    isWaitingNow: Boolean,
    distanceKm: Double,
    totalWaitSeconds: Int,
    waitExtraSum: Long,
    currentFareSum: Long,
    onArrivedSlided: () -> Unit,
    onDriveOrPauseClicked: () -> Unit,
    onWaitClicked: () -> Unit,
    onFinishTripSlided: () -> Unit
) {
    if (order == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(TaxiPalette.BgDark)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Faol buyurtma yo'q",
                color = TaxiPalette.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Buyurtmalar bo'limidan buyurtma qabul qiling.",
                color = TaxiPalette.TextMuted,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
        return
    }

    val isArrivedOrLater = tripStage != TripStage.ACCEPTED
    val freeSecondsLeft = (tariff.freeWaitSeconds - totalWaitSeconds).coerceAtLeast(0)
    val waitStatusSubtext = if (totalWaitSeconds <= tariff.freeWaitSeconds) {
        "Bepul kutish qoldi: ${formatSecondsMmSs(freeSecondsLeft)}"
    } else {
        "Kutish vaqti: ${formatSecondsMmSs(totalWaitSeconds)} (pullik)"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TaxiPalette.BgDark)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Buyurtmachi va buyurtma summasi kartasi
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(TaxiPalette.CardBg)
                .border(1.dp, TaxiPalette.BorderSubtle, RoundedCornerShape(16.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Phone,
                        contentDescription = null,
                        tint = TaxiPalette.Sky,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = order.customerPhone,
                        color = TaxiPalette.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Text(
                    text = "Buyurtma: ${formatSum(order.baseOrderSum)}",
                    color = TaxiPalette.Amber,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace
                )
            }
            Text(
                text = "${order.pickupAddress} → ${order.dropoffAddress}",
                color = TaxiPalette.TextMuted,
                fontSize = 13.sp
            )
        }

        // Kutish ustama summasi (summa bloki ustida)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(TaxiPalette.CardElevated)
                .border(
                    1.dp,
                    if (waitExtraSum > 0L) TaxiPalette.Amber else TaxiPalette.BorderSubtle,
                    RoundedCornerShape(12.dp)
                )
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Kutish ustamasi (${formatSecondsMmSs(totalWaitSeconds)})",
                color = TaxiPalette.TextMuted,
                fontSize = 13.sp
            )
            Text(
                text = "+${formatSum(waitExtraSum)}",
                color = if (waitExtraSum > 0L) TaxiPalette.Amber else TaxiPalette.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        }

        // Summa bloki va yonida yurilgan masofa (km)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricTile(
                label = "JORIY SUMMA",
                value = formatSum(currentFareSum),
                valueColor = TaxiPalette.Emerald,
                icon = Icons.Rounded.CheckCircle,
                subText = "Minimalka: ${formatSum(tariff.minFare)}",
                modifier = Modifier.weight(1.25f)
            )
            MetricTile(
                label = "MASOFA",
                value = formatKm(distanceKm),
                valueColor = TaxiPalette.Sky,
                icon = Icons.Rounded.Route,
                subText = waitStatusSubtext,
                modifier = Modifier.weight(1f)
            )
        }

        if (!isArrivedOrLater) {
            // "Keldim" tugmasi o'ngga surilganda bajariladi
            SlideToConfirmSlider(
                title = "Keldim — o'ngga suring",
                accentColor = TaxiPalette.Emerald,
                icon = Icons.Rounded.CheckCircle,
                onConfirmed = onArrivedSlided,
                modifier = Modifier.padding(top = 4.dp)
            )
        } else {
            // Yo'lga chiqish <-> Pauza va Kutish tugmalari
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onDriveOrPauseClicked,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDrivingActive) TaxiPalette.Amber else TaxiPalette.Emerald,
                        contentColor = Color(0xFF07090E)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Icon(
                        imageVector = if (isDrivingActive) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (isDrivingActive) "Pauza" else "Yo'lga chiqish",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }

                Button(
                    onClick = onWaitClicked,
                    enabled = isWaitButtonEnabled,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isWaitingNow) TaxiPalette.Sky else TaxiPalette.CardElevated,
                        contentColor = if (isWaitingNow) Color(0xFF07090E) else TaxiPalette.TextPrimary,
                        disabledContainerColor = TaxiPalette.CardBg.copy(alpha = 0.5f),
                        disabledContentColor = TaxiPalette.TextMuted.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.HourglassTop,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isWaitingNow) "Kutish faol" else "Kutish",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Safarni yakunlash o'ngga suriladigan slayder
            SlideToConfirmSlider(
                title = "Safarni yakunlash — o'ngga suring",
                accentColor = TaxiPalette.Crimson,
                icon = Icons.Rounded.StopCircle,
                onConfirmed = onFinishTripSlided
            )
        }
    }
}