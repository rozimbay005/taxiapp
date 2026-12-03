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
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.rozimbay.taximeter.model.DriverProfile
import uz.rozimbay.taximeter.model.TripReceipt

@Composable
fun ProfileScreen(
    driver: DriverProfile,
    completedOrders: List<TripReceipt>,
    showMyOrdersScreen: Boolean,
    showPasswordDialog: Boolean,
    notificationsEnabled: Boolean,
    onOpenMyOrders: (Boolean) -> Unit,
    onOpenPasswordDialog: (Boolean) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onChangePassword: (oldPass: String, newPass: String) -> Unit,
    onLogout: () -> Unit
) {
    if (showMyOrdersScreen) {
        MyCompletedOrdersView(
            orders = completedOrders,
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
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Balans kartasi
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(TaxiPalette.CardBg)
                .border(1.dp, TaxiPalette.BorderSubtle, RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccountBalanceWallet,
                    contentDescription = null,
                    tint = TaxiPalette.Emerald
                )
                Text(
                    text = "Buyurtmalar balansi",
                    color = TaxiPalette.TextMuted,
                    fontSize = 13.sp
                )
            }
            Text(
                text = formatSum(driver.balance),
                color = TaxiPalette.Emerald,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        }

        // Haydovchi haqida ma'lumotlar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(TaxiPalette.CardBg)
                .border(1.dp, TaxiPalette.BorderSubtle, RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = null,
                    tint = TaxiPalette.Sky
                )
                Text(
                    text = "Haydovchi haqida ma'lumotlar",
                    color = TaxiPalette.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "Ism: ${driver.fullName.ifBlank { "Haydovchi" }}",
                color = TaxiPalette.TextMuted,
                fontSize = 13.sp
            )
            Text(
                text = "Mashina raqami: ${driver.plateNumber} (${driver.carModel})",
                color = TaxiPalette.TextMuted,
                fontSize = 13.sp
            )
            Text(
                text = "Telefon: ${driver.phone}",
                color = TaxiPalette.TextMuted,
                fontSize = 13.sp
            )
        }

        // Mening buyurtmalarim tugmasi (bosilganda ro'yxat ochiladi)
        ProfileMenuTile(
            icon = Icons.Rounded.History,
            title = "Mening buyurtmalarim",
            subtitle = "${completedOrders.size} ta bajarilgan buyurtma",
            accent = TaxiPalette.Amber,
            onClick = { onOpenMyOrders(true) }
        )

        // Bildirishnoma tugmasi
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(TaxiPalette.CardBg)
                .border(1.dp, TaxiPalette.BorderSubtle, RoundedCornerShape(16.dp))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Notifications,
                    contentDescription = null,
                    tint = TaxiPalette.Sky
                )
                Text(
                    text = "Bildirishnoma",
                    color = TaxiPalette.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Switch(
                checked = notificationsEnabled,
                onCheckedChange = onToggleNotifications,
                colors = SwitchDefaults.colors(checkedTrackColor = TaxiPalette.Emerald)
            )
        }

        // Sozlamalar (faqat parolni o'zgartirish)
        ProfileMenuTile(
            icon = Icons.Rounded.Key,
            title = "Sozlamalar",
            subtitle = "Faqat parolni o'zgartirish",
            accent = TaxiPalette.Emerald,
            onClick = { onOpenPasswordDialog(true) }
        )

        OutlinedButton(
            onClick = onLogout,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Logout,
                contentDescription = null,
                tint = TaxiPalette.Crimson,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "Hisobdan chiqish",
                color = TaxiPalette.Crimson,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 6.dp)
            )
        }
    }
}

@Composable
private fun ProfileMenuTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(TaxiPalette.CardBg)
            .border(1.dp, TaxiPalette.BorderSubtle, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent
            )
            Column {
                Text(
                    text = title,
                    color = TaxiPalette.TextPrimary,
                    fontSize = 15.sp,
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
private fun MyCompletedOrdersView(
    orders: List<TripReceipt>,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TaxiPalette.BgDark)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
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

        if (orders.isEmpty()) {
            Text(
                text = "Hali bajarilgan buyurtmalar yo'q.",
                color = TaxiPalette.TextMuted,
                fontSize = 14.sp,
                modifier = Modifier.padding(16.dp)
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(orders, key = { it.id }) { item ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(TaxiPalette.CardBg)
                            .border(1.dp, TaxiPalette.BorderSubtle, RoundedCornerShape(14.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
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
                            text = "Masofa: ${formatKm(item.distanceKm)} • Kutish: ${formatSecondsMmSs(item.totalWaitSeconds)}",
                            color = TaxiPalette.Sky,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "Summa: ${formatSum(item.totalSum)}",
                            color = TaxiPalette.Emerald,
                            fontSize = 15.sp,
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
    onConfirm: (oldPass: String, newPass: String) -> Unit
) {
    var oldPass by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TaxiPalette.CardBg,
        title = {
            Text(
                text = "Parolni o'zgartirish",
                color = TaxiPalette.TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = oldPass,
                    onValueChange = { oldPass = it },
                    label = { Text("Joriy parol") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TaxiPalette.TextPrimary,
                        unfocusedTextColor = TaxiPalette.TextPrimary,
                        focusedBorderColor = TaxiPalette.Emerald,
                        unfocusedBorderColor = TaxiPalette.BorderSubtle
                    )
                )
                OutlinedTextField(
                    value = newPass,
                    onValueChange = { newPass = it },
                    label = { Text("Yangi parol") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TaxiPalette.TextPrimary,
                        unfocusedTextColor = TaxiPalette.TextPrimary,
                        focusedBorderColor = TaxiPalette.Emerald,
                        unfocusedBorderColor = TaxiPalette.BorderSubtle
                    )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(oldPass, newPass) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = TaxiPalette.Emerald,
                    contentColor = Color(0xFF07090E)
                )
            ) {
                Text("Saqlash", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Bekor qilish", color = TaxiPalette.TextMuted)
            }
        }
    )
}