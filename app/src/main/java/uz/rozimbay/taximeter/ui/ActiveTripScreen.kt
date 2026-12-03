package uz.rozimbay.taximeter.ui

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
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
        if (
            tripStage == TripStage.ARRIVED_IDLE ||
            tripStage == TripStage.WAITING ||
            tripStage == TripStage.DRIVING
        ) {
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
            setBackgroundColor(AndroidColor.parseColor("#0F172A"))
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.databaseEnabled = true
            settings.allowContentAccess = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            settings.userAgentString = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/124.0.0.0 Mobile Safari/537.36"

            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    view?.evaluateJavascript(
                        "if(window.refreshSize){window.refreshSize();}if(window.updateMapState){window.updateMapState($driverLat,$driverLng,$pickupLat,$pickupLng,$hasArrived,$drivenPointsJson);}",
                        null
                    )
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?
                ) {
                    view?.evaluateJavascript("if(window.forceCanvas){window.forceCanvas();}", null)
                }

                override fun onReceivedHttpError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    errorResponse: WebResourceResponse?
                ) {
                    view?.evaluateJavascript("if(window.forceCanvas){window.forceCanvas();}", null)
                }
            }

            val html = """
                <!doctype html>
                <html>
                <head>
                  <meta charset="utf-8">
                  <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
                  <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css"/>
                  <style>
                    * { box-sizing: border-box; }
                    html, body { margin:0; padding:0; width:100%; height:100%; background:#0F172A; overflow:hidden; }
                    #map { position:fixed; inset:0; width:100%; height:100%; z-index:1; background:#0F172A; }
                    #fallbackCanvas { position:fixed; inset:0; width:100%; height:100%; z-index:2; display:none; }
                    .hud {
                      position:fixed; left:8px; right:8px; bottom:8px; z-index:10;
                      display:flex; justify-content:space-between; align-items:center; gap:8px;
                      background:rgba(15,23,42,0.92); color:#F8FAFC;
                      padding:6px 10px; border-radius:10px; border:1px solid #334155;
                      font-family:monospace; font-size:11px;
                    }
                    .legend { display:flex; align-items:center; gap:10px; }
                    .dot { width:8px; height:8px; border-radius:50%; display:inline-block; margin-right:4px; }
                  </style>
                </head>
                <body>
                  <div id="map"></div>
                  <canvas id="fallbackCanvas"></canvas>
                  <div class="hud">
                    <span id="statusText">Xarita faol</span>
                    <div class="legend">
                      <span><i class="dot" style="background:#38BDF8;"></i>GPS</span>
                      <span><i class="dot" style="background:#F59E0B;"></i>Mijoz</span>
                      <span><i class="dot" style="background:#10B981;"></i>Yo'l</span>
                    </div>
                  </div>

                  <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
                  <script>
                    let curState = {
                      dLat: $driverLat,
                      dLng: $driverLng,
                      pLat: $pickupLat,
                      pLng: $pickupLng,
                      arrived: $hasArrived,
                      driven: $drivenPointsJson
                    };

                    let leafletMap = null;
                    let driverMarker = null;
                    let pickupMarker = null;
                    let approachLine = null;
                    let drivenLine = null;
                    let useCanvasFallback = false;

                    function renderCanvas() {
                      const canvas = document.getElementById('fallbackCanvas');
                      const mapEl = document.getElementById('map');
                      if (!canvas) return;
                      canvas.style.display = 'block';
                      if (mapEl) mapEl.style.display = 'none';

                      const w = canvas.width = window.innerWidth || 360;
                      const h = canvas.height = window.innerHeight || 240;
                      const ctx = canvas.getContext('2d');
                      if (!ctx) return;

                      ctx.fillStyle = '#0F172A';
                      ctx.fillRect(0, 0, w, h);

                      ctx.strokeStyle = '#1E293B';
                      ctx.lineWidth = 1;
                      for (let x = 0; x < w; x += 28) {
                        ctx.beginPath(); ctx.moveTo(x, 0); ctx.lineTo(x, h); ctx.stroke();
                      }
                      for (let y = 0; y < h; y += 28) {
                        ctx.beginPath(); ctx.moveTo(0, y); ctx.lineTo(w, y); ctx.stroke();
                      }

                      const toPt = (lat, lng) => {
                        const dx = (lng - curState.dLng) * 95000;
                        const dy = (curState.dLat - lat) * 111000;
                        return { x: w / 2 + dx, y: h / 2 + dy };
                      };

                      const dPt = toPt(curState.dLat, curState.dLng);
                      const pPt = toPt(curState.pLat, curState.pLng);

                      if (!curState.arrived) {
                        ctx.save();
                        ctx.setLineDash([6, 6]);
                        ctx.strokeStyle = '#38BDF8';
                        ctx.lineWidth = 3;
                        ctx.beginPath();
                        ctx.moveTo(dPt.x, dPt.y);
                        ctx.lineTo(pPt.x, pPt.y);
                        ctx.stroke();
                        ctx.restore();
                      } else if (Array.isArray(curState.driven) && curState.driven.length > 1) {
                        ctx.strokeStyle = '#10B981';
                        ctx.lineWidth = 4;
                        ctx.beginPath();
                        curState.driven.forEach((pt, idx) => {
                          const c = toPt(pt[0], pt[1]);
                          if (idx === 0) ctx.moveTo(c.x, c.y);
                          else ctx.lineTo(c.x, c.y);
                        });
                        ctx.stroke();
                      }

                      ctx.fillStyle = '#F59E0B';
                      ctx.beginPath();
                      ctx.arc(pPt.x, pPt.y, 7, 0, Math.PI * 2);
                      ctx.fill();

                      ctx.fillStyle = '#38BDF8';
                      ctx.beginPath();
                      ctx.arc(dPt.x, dPt.y, 8, 0, Math.PI * 2);
                      ctx.fill();
                    }

                    window.forceCanvas = function() {
                      useCanvasFallback = true;
                      renderCanvas();
                    };

                    function initLeaflet() {
                      if (typeof L === 'undefined') {
                        useCanvasFallback = true;
                        renderCanvas();
                        return;
                      }
                      try {
                        leafletMap = L.map('map', { zoomControl: false, attributionControl: false })
                          .setView([curState.dLat, curState.dLng], 15);
                        const layer = L.tileLayer('https://{s}.basemaps.cartocdn.com/dark_all/{z}/{x}/{y}{r}.png', {
                          maxZoom: 19
                        }).addTo(leafletMap);

                        let tileErrors = 0;
                        layer.on('tileerror', function() {
                          tileErrors++;
                          if (tileErrors >= 2 && !useCanvasFallback) {
                            useCanvasFallback = true;
                            renderCanvas();
                          }
                        });

                        driverMarker = L.circleMarker([curState.dLat, curState.dLng], {
                          radius: 8, color: '#0F172A', weight: 2, fillColor: '#38BDF8', fillOpacity: 1
                        }).addTo(leafletMap);

                        pickupMarker = L.circleMarker([curState.pLat, curState.pLng], {
                          radius: 8, color: '#0F172A', weight: 2, fillColor: '#F59E0B', fillOpacity: 1
                        }).addTo(leafletMap);

                        approachLine = L.polyline([], { color: '#38BDF8', weight: 4, dashArray: '6,6' }).addTo(leafletMap);
                        drivenLine = L.polyline([], { color: '#10B981', weight: 5 }).addTo(leafletMap);
                      } catch (e) {
                        useCanvasFallback = true;
                        renderCanvas();
                      }
                    }

                    window.refreshSize = function() {
                      if (leafletMap && !useCanvasFallback) {
                        leafletMap.invalidateSize();
                      } else if (useCanvasFallback) {
                        renderCanvas();
                      }
                    };

                    window.updateMapState = function(dLat, dLng, pLat, pLng, arrived, drivenArr) {
                      curState = { dLat, dLng, pLat, pLng, arrived, driven: drivenArr };
                      const hud = document.getElementById('statusText');
                      if (hud) {
                        hud.textContent = arrived
                          ? ('Yurish chizigi • ' + Number(dLat).toFixed(4) + ', ' + Number(dLng).toFixed(4))
                          : ('Borish yoli • ' + Number(dLat).toFixed(4) + ', ' + Number(dLng).toFixed(4));
                      }

                      if (useCanvasFallback || !leafletMap) {
                        renderCanvas();
                        return;
                      }

                      leafletMap.invalidateSize();
                      driverMarker.setLatLng([dLat, dLng]);
                      pickupMarker.setLatLng([pLat, pLng]);

                      if (!arrived) {
                        approachLine.setLatLngs([[dLat, dLng], [pLat, pLng]]);
                        drivenLine.setLatLngs([]);
                      } else {
                        approachLine.setLatLngs([]);
                        drivenLine.setLatLngs(Array.isArray(drivenArr) ? drivenArr : []);
                      }
                      leafletMap.panTo([dLat, dLng]);
                    };

                    initLeaflet();
                    setTimeout(() => {
                      if (!leafletMap) {
                        useCanvasFallback = true;
                        renderCanvas();
                      } else {
                        leafletMap.invalidateSize();
                      }
                    }, 1200);
                  </script>
                </body>
                </html>
            """.trimIndent()

            loadDataWithBaseURL("https://cartodb.com/", html, "text/html", "UTF-8", null)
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
            .height(240.dp)
            .clip(RoundedCornerShape(12.dp))
    )
}
