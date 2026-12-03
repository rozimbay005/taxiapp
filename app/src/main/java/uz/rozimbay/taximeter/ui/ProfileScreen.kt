package uz.rozimbay.taximeter.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.rozimbay.taximeter.model.DriverProfile
import uz.rozimbay.taximeter.model.EarningsSummary
import uz.rozimbay.taximeter.model.TripReceipt
import java.util.Locale

@Composable
fun ProfileScreen(
    driver: DriverProfile,
    earnings: EarningsSummary,
    completedOrders: List<TripReceipt>,
    showMyOrdersScreen: Boolean,
    showPasswordDialog: Boolean,
    notificationsEnabled: Boolean,
    onOpenMyOrders: (Boolean) -> Unit,
    onOpenPasswordDialog: (Boolean) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onChangePassword: (String, String) -> Unit,
    onLogout: () -> Unit
) {
    if (showMyOrdersScreen) {
        CompletedOrdersHistoryScreen(
            completedOrders = completedOrders,
            onBack = { onOpenMyOrders(false) }
        )
        return
    }

    if (showPasswordDialog) {
        ChangePasswordDialog(
            onDismiss = { onOpenPasswordDialog(false) },
            onConfirm = onChangePassword
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TaxiPalette.BgDark)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Haydovchi Profili",
            color = TaxiPalette.TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(TaxiPalette.CardBg)
                .border(1.dp, TaxiPalette.BorderSubtle, RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = driver.fullName.ifBlank { "Haydovchi" },
                color = TaxiPalette.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DirectionsCar,
                    contentDescription = null,
                    tint = TaxiPalette.Sky,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "${driver.carModel} • ${driver.plateNumber}",
                    color = TaxiPalette.TextMuted,
                    fontSize = 14.sp
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccountBalanceWallet,
                    contentDescription = null,
                    tint = TaxiPalette.Emerald,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Buyurtmalar balansi: ${formatSum(driver.balance)}",
                    color = TaxiPalette.Emerald,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        // Kunlik, Haftalik va Oylik tushumlar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(TaxiPalette.CardBg)
                .border(1.dp, TaxiPalette.BorderSubtle, RoundedCornerShape(16.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Tushumlar statistikasi",
                color = TaxiPalette.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EarningsStatCard(
                    label = "Kunlik (${earnings.dailyCount})",
                    amount = earnings.dailySum,
                    accent = TaxiPalette.Emerald,
                    modifier = Modifier.weight(1f)
                )
                EarningsStatCard(
                    label = "Haftalik",
                    amount = earnings.weeklySum,
                    accent = TaxiPalette.Sky,
                    modifier = Modifier.weight(1f)
                )
                EarningsStatCard(
                    label = "Oylik",
                    amount = earnings.monthlySum,
                    accent = TaxiPalette.Amber,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        ProfileActionRow(
            icon = Icons.Rounded.History,
            title = "Mening buyurtmalarim",
            subtitle = "${completedOrders.size} ta yakunlangan safar",
            onClick = { onOpenMyOrders(true) }
        )

        ProfileActionRow(
            icon = Icons.Rounded.Lock,
            title = "Parolni o'zgartirish",
            subtitle = "Kabinet parolini yangilash",
            onClick = { onOpenPasswordDialog(true) }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(TaxiPalette.CardBg)
                .border(1.dp, TaxiPalette.BorderSubtle, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = TaxiPalette.Amber,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Bildirishnoma va signal",
                    color = TaxiPalette.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Switch(
                checked = notificationsEnabled,
                onCheckedChange = onToggleNotifications,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color(0xFF07090E),
                    checkedTrackColor = TaxiPalette.Emerald
                )
            )
        }

        Button(
            onClick = onLogout,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = TaxiPalette.Crimson.copy(alpha = 0.18f),
                contentColor = TaxiPalette.Crimson
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Logout,
                contentDescription = null,
                modifier = Modifier.padding(end = 8.dp)
            )
            Text("Hisobdan chiqish", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun EarningsStatCard(
    label: String,
    amount: Long,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(TaxiPalette.CardElevated)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            color = TaxiPalette.TextMuted,
            fontSize = 11.sp
        )
        Text(
            text = formatSum(amount),
            color = accent,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
private fun ProfileActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(TaxiPalette.CardBg)
            .border(1.dp, TaxiPalette.BorderSubtle, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = TaxiPalette.Sky,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(
                    text = title,
                    color = TaxiPalette.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    color = TaxiPalette.TextMuted,
                    fontSize = 12.sp
                )
            }
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = TaxiPalette.TextMuted
        )
    }
}

@Composable
private fun CompletedOrdersHistoryScreen(
    completedOrders: List<TripReceipt>,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TaxiPalette.BgDark)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.Rounded.ArrowBack,
                    contentDescription = "Orqaga",
                    tint = TaxiPalette.TextPrimary
                )
            }
            Text(
                text = "Mening buyurtmalarim",
                color = TaxiPalette.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }

        if (completedOrders.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(TaxiPalette.CardBg)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Hali yakunlangan buyurtmalar yo'q",
                    color = TaxiPalette.TextMuted,
                    fontSize = 14.sp
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(completedOrders, key = { it.id }) { item ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(TaxiPalette.CardBg)
                            .border(1.dp, TaxiPalette.BorderSubtle, RoundedCornerShape(14.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = item.id,
                                color = TaxiPalette.TextMuted,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = item.createdAt,
                                color = TaxiPalette.TextMuted,
                                fontSize = 12.sp
                            )
                        }
                        Text(
                            text = item.routeText,
                            color = TaxiPalette.TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Masofa: ${String.format(Locale.US, "%.2f km", item.distanceKm)} • Kutish: ${formatSecondsMmSs(item.totalWaitSeconds)}",
                            color = TaxiPalette.TextMuted,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "Jami summa: ${formatSum(item.totalSum)}",
                            color = TaxiPalette.Emerald,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChangePasswordDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var oldPass by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TaxiPalette.CardBg,
        titleContentColor = TaxiPalette.TextPrimary,
        textContentColor = TaxiPalette.TextPrimary,
        title = { Text("Parolni o'zgartirish", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = oldPass,
                    onValueChange = { oldPass = it },
                    label = { Text("Eski parol") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = newPass,
                    onValueChange = { newPass = it },
                    label = { Text("Yangi parol") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(oldPass, newPass) }) {
                Text("Saqlash", color = TaxiPalette.Emerald, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Bekor qilish", color = TaxiPalette.TextMuted)
            }
        }
    )
}
