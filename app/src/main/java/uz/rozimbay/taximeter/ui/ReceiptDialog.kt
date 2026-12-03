package uz.rozimbay.taximeter.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.rozimbay.taximeter.model.TripReceipt

@Composable
fun ReceiptDialog(
    receipt: TripReceipt,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TaxiPalette.CardBg,
        title = {
            Text(
                text = "Safar cheki • ${receipt.id}",
                color = TaxiPalette.Emerald,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = receipt.routeText,
                    color = TaxiPalette.TextMuted,
                    fontSize = 13.sp
                )
                ReceiptRow("Yurilgan masofa", formatKm(receipt.distanceKm), TaxiPalette.Sky)
                ReceiptRow("Kutilgan vaqt", formatSecondsMmSs(receipt.totalWaitSeconds), TaxiPalette.Amber)
                ReceiptRow("Kutish ustamasi", formatSum(receipt.waitExtraSum), TaxiPalette.TextPrimary)
                ReceiptRow("Jami summa", formatSum(receipt.totalSum), TaxiPalette.Emerald)
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = TaxiPalette.Emerald,
                    contentColor = Color(0xFF07090E)
                ),
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
            ) {
                Text("Yopish", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun ReceiptRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = TaxiPalette.TextMuted, fontSize = 13.sp)
        Text(
            text = value,
            color = valueColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}