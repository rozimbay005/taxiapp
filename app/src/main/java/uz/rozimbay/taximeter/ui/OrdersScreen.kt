package uz.rozimbay.taximeter.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import uz.rozimbay.taximeter.model.DriverProfile
import uz.rozimbay.taximeter.model.TaxiOrder
import java.util.Locale

@Composable
fun OrdersScreen(
    driver: DriverProfile,
    orders: List<TaxiOrder>,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onAcceptOrder: (TaxiOrder) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TaxiPalette.BgDark)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(TaxiPalette.CardBg)
                .border(1.dp, TaxiPalette.BorderSubtle, RoundedCornerShape(16.dp))
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccountBalanceWallet,
                    contentDescription = null,
                    tint = TaxiPalette.Emerald,
                    modifier = Modifier.size(24.dp)
                )
                Column {
                    Text(
                        text = "Buyurtmalar balansi • ${driver.plateNumber}",
                        color = TaxiPalette.TextMuted,
                        fontSize = 12.sp
                    )
                    Text(
                        text = formatSum(driver.balance),
                        color = TaxiPalette.Emerald,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            IconButton(onClick = onRefresh, enabled = !isLoading) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Yangilash",
                    tint = TaxiPalette.TextPrimary
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Live Buyurtmalar",
                color = TaxiPalette.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${orders.size} ta faol",
                color = TaxiPalette.Sky,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (orders.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(TaxiPalette.CardBg)
                    .border(1.dp, TaxiPalette.BorderSubtle, RoundedCornerShape(16.dp))
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Hozircha yangi buyurtma yo'q",
                    color = TaxiPalette.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Yangi buyurtma tushganda ovozli signal va bildirishnoma keladi.",
                    color = TaxiPalette.TextMuted,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(orders, key = { it.id }) { order ->
                    OrderItemCard(order = order, onAccept = { onAcceptOrder(order) })
                }
            }
        }
    }
}

@Composable
private fun OrderItemCard(
    order: TaxiOrder,
    onAccept: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(TaxiPalette.CardBg)
            .border(1.dp, TaxiPalette.BorderSubtle, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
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
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = TaxiPalette.Amber,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = order.pickupAddress,
                    color = TaxiPalette.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = formatSum(order.baseOrderSum),
                color = TaxiPalette.Emerald,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        }

        if (order.dropoffAddress.isNotBlank()) {
            Text(
                text = "Manzil: ${order.dropoffAddress}",
                color = TaxiPalette.TextMuted,
                fontSize = 13.sp
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.NearMe,
                contentDescription = null,
                tint = TaxiPalette.Sky,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Sizdan taxminiy masofa: ${String.format(Locale.US, "%.1f km", order.approxDistanceKm)}",
                color = TaxiPalette.Sky,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Monospace
            )
        }

        Button(
            onClick = onAccept,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = TaxiPalette.Emerald,
                contentColor = Color(0xFF07090E)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
        ) {
            Text(
                text = "Buyurtmani qabul qilish",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
        }
    }
}
