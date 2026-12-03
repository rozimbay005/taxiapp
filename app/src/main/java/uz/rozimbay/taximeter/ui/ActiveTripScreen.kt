package uz.rozimbay.taximeter.ui

import android.annotation.SuppressLint
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import uz.rozimbay.taximeter.model.AdminTariff
import uz.rozimbay.taximeter.model.TaxiOrder
import uz.rozimbay.taximeter.model.TripStage
import java.util.Locale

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
    driverLat: Double? = null,
    driverLng: Double? = null,
    onArrivedSlided: () -> Unit,
    onDriveOrPauseClicked: () -> Unit,
    onWaitClicked: () -> Unit,
    onFinishTripSlided: () -> Unit
) {
    if (order == null) return

    val isArrivedOrLater = tripStage != TripStage.ACCEPTED
    val freeSecondsLeft = (tariff.freeWaitSeconds - totalWaitSeconds).coerceAtLeast(0)
    val drivenPath = remember(order.id) { mutableStateListOf<Pair<Double, Double>>() }

    LaunchedEffect(tripStage, driverLat, driverLng) {
        if (tripStage == TripStage.ARRIVED_IDLE || tripStage == TripStage.WAITING || tripStage == TripStage.DRIVING) {
            val lat = driverLat ?: order.pickupLat
            val lng = driverLng ?: order.pickupLng
            val last = drivenPath.lastOrNull()
            if (last == null || last.first != lat || last.second != lng) {
                drivenPath.add(lat to lng)
            }
        }
    }

    val drivenPointsJson = remember(drivenPath.size, driverLat, driverLng) {
        drivenPath.joinToString(prefix = "[", postfix = "]") { (la, ln) -> "[$la,$ln]" }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TaxiPalette.BgDark)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Buyurtma #${order.id}",
                    color = TaxiPalette.TextMuted,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = order.pickupAddress,
                    color = TaxiPalette.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            if (order.customerPhone.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(TaxiPalette.CardBg)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Phone,
                        contentDescription = null,
                        tint = TaxiPalette.Sky,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = order.customerPhone,
                        color = TaxiPalette.Sky,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(TaxiPalette.CardBg)
                .border(1.dp, TaxiPalette.BorderSubtle, RoundedCornerShape(20.dp))
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = when (tripStage) {
                    TripStage.ACCEPTED -> "Mijozga borilmoqda"
                    TripStage.ARRIVED_IDLE -> "Yetib kelindi • Tayyor"
                    TripStage.WAITING -> if (freeSecondsLeft > 0) {
                        "Bepul kutish: ${formatSecondsMmSs(freeSecondsLeft)}"
                    } else {
                        "Pullik kutish faol"
                    }
                    TripStage.DRIVING -> "Safar davom etmoqda"
                },
                color = when (tripStage) {
                    TripStage.DRIVING -> TaxiPalette.Emerald
                    TripStage.WAITING -> TaxiPalette.Amber
                    else -> TaxiPalette.Sky
                },
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                text = formatSum(currentFareSum),
                color = TaxiPalette.Emerald,
                fontSize = 34.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Monospace
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                MetricMiniBox(label = "Masofa", value = formatKm(distanceKm))
                MetricMiniBox(label = "Kutish", value = formatSecondsMmSs(totalWaitSeconds))
                MetricMiniBox(label = "Kutish haqi", value = formatSum(waitExtraSum))
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onDriveOrPauseClicked,
                enabled = isArrivedOrLater && !isWaitingNow,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDrivingActive) TaxiPalette.Amber else TaxiPalette.Emerald,
                    contentColor = Color(0xFF07090E)
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
            ) {
                Icon(
                    imageVector = if (isDrivingActive) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 6.dp)
                )
                Text(
                    text = if (isDrivingActive) "To'xtatish" else "Yurish",
                    fontWeight = FontWeight.Bold
                )
            }

            Button(
                onClick = onWaitClicked,
                enabled = isArrivedOrLater && isWaitButtonEnabled && !isDrivingActive,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isWaitingNow) TaxiPalette.Amber else TaxiPalette.CardElevated,
                    contentColor = if (isWaitingNow) Color(0xFF07090E) else TaxiPalette.TextPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.HourglassTop,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 6.dp)
                )
                Text(
                    text = if (isWaitingNow) "Kutishni yopish" else "Kutish",
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (!isArrivedOrLater) {
            SlideToConfirmBar(
                text = "Yetib keldim (surib tasdiqlang)",
                accentColor = TaxiPalette.Sky,
                onConfirmed = onArrivedSlided
            )
        } else {
            SlideToConfirmBar(
                text = "Safarni yakunlash (surib tasdiqlang)",
                accentColor = TaxiPalette.Emerald,
                onConfirmed = onFinishTripSlided
            )
        }

        // Pastda ochiq turadigan bepul Leaflet xarita: borish yo'li va yurgan masofa chizig'i
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(TaxiPalette.CardBg)
                .border(1.dp, TaxiPalette.BorderSubtle, RoundedCornerShape(16.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = if (!isArrivedOrLater) {
                    "Mijozgacha borish yo'li"
                } else {
                    "Yetib kelingandan keyingi yurilgan yo'l chizig'i"
                },
                color = TaxiPalette.TextMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )

            LiveTripLeafletMap(
                driverLat = driverLat ?: order.pickupLat,
                driverLng = driverLng ?: order.pickupLng,
                pickupLat = order.pickupLat,
                pickupLng = order.pickupLng,
                hasArrived = isArrivedOrLater,
                drivenPointsJson = drivenPointsJson
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun MetricMiniBox(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, color = TaxiPalette.TextMuted, fontSize = 11.sp)
        Text(
            text = value,
            color = TaxiPalette.TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun LiveTripLeafletMap(
    driverLat: Double,
    driverLng: Double,
    pickupLat: Double,
    pickupLng: Double,
    hasArrived: Boolean,
    drivenPointsJson: String
) {
    val context = LocalContext.current
    val webView = remember {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.cacheMode = WebSettings.LOAD_DEFAULT
            webViewClient = WebViewClient()
            loadDataWithBaseURL(
                "https://rozimbay.uz/",
                """
                <!doctype html>
                <html>
                <head>
                  <meta name="viewport" content="width=device-width, initial-scale=1.0">
                  <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css"/>
                  <style>
                    html, body, #map { margin:0; padding:0; width:100%; height:100%; background:#0B0F19; }
                  </style>
                </head>
                <body>
                  <div id="map"></div>
                  <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
                  <script>
                    const map = L.map('map').setView([$driverLat, $driverLng], 15);
                    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
                      maxZoom: 19
                    }).addTo(map);
                    const driverMarker = L.circleMarker([$driverLat, $driverLng], { radius: 7, color: '#38BDF8', fillColor: '#38BDF8', fillOpacity: 1 }).addTo(map);
                    const pickupMarker = L.circleMarker([$pickupLat, $pickupLng], { radius: 7, color: '#F59E0B', fillColor: '#F59E0B', fillOpacity: 1 }).addTo(map);
                    const approachLine = L.polyline([], { color: '#38BDF8', weight: 4, dashArray: '6,6' }).addTo(map);
                    const drivenLine = L.polyline([], { color: '#10B981', weight: 5 }).addTo(map);

                    window.updateMapState = function(dLat, dLng, pLat, pLng, arrived, drivenArr) {
                      driverMarker.setLatLng([dLat, dLng]);
                      pickupMarker.setLatLng([pLat, pLng]);
                      if (!arrived) {
                        approachLine.setLatLngs([[dLat, dLng], [pLat, pLng]]);
                        drivenLine.setLatLngs([]);
                      } else {
                        approachLine.setLatLngs([]);
                        drivenLine.setLatLngs(drivenArr);
                      }
                      map.panTo([dLat, dLng]);
                    };
                  </script>
                </body>
                </html>
                """.trimIndent(),
                "text/html",
                "UTF-8",
                null
            )
        }
    }

    LaunchedEffect(driverLat, driverLng, pickupLat, pickupLng, hasArrived, drivenPointsJson) {
        webView.evaluateJavascript(
            "if(window.updateMapState){window.updateMapState($driverLat,$driverLng,$pickupLat,$pickupLng,$hasArrived,$drivenPointsJson);}",
            null
        )
    }

    DisposableEffect(Unit) {
        onDispose { webView.destroy() }
    }

    AndroidView(
        factory = { webView },
        modifier = Modifier
            .fillMaxWidth()
            .height(230.dp)
            .clip(RoundedCornerShape(12.dp))
    )
}
