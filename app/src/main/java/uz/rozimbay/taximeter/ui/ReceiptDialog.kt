package uz.rozimbay.taximeter.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import uz.rozimbay.taximeter.model.TripReceipt
import java.util.Locale

@Composable
fun ReceiptDialog(
    receipt: TripReceipt,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = TaxiPalette.CardBg,
            tonalElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Safar cheki",
                    color = TaxiPalette.Emerald,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${receipt.id} • ${receipt.createdAt}",
                    color = TaxiPalette.TextMuted,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace
                )

                HorizontalDivider(color = TaxiPalette.BorderSubtle)

                ReceiptRow("Manzil:", receipt.routeText)
                if (receipt.customerPhone.isNotBlank()) {
                    ReceiptRow("Mijoz tel:", receipt.customerPhone)
                }
                ReceiptRow("Masofa:", String.format(Locale.US, "%.2f km", receipt.distanceKm))
                ReceiptRow("Masofa summasi:", formatSum(receipt.distanceSum))
                ReceiptRow(
                    "Kutish (${formatSecondsMmSs(receipt.totalWaitSeconds)}):",
                    formatSum(receipt.waitExtraSum)
                )
                ReceiptRow(
                    "Komissiya (yechildi):",
                    "-${formatSum(receipt.commissionSum)}",
                    valueColor = TaxiPalette.Amber
                )

                HorizontalDivider(color = TaxiPalette.BorderSubtle)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Jami summa:",
                        color = TaxiPalette.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = formatSum(receipt.totalSum),
                        color = TaxiPalette.Emerald,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TaxiPalette.Emerald,
                        contentColor = Color(0xFF07090E)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .padding(top = 6.dp)
                ) {
                    Text("Yopish", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ReceiptRow(
    label: String,
    value: String,
    valueColor: Color = TaxiPalette.TextPrimary
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = TaxiPalette.TextMuted,
            fontSize = 13.sp
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace
        )
    }
}
