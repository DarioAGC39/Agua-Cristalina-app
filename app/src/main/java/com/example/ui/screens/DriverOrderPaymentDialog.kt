package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ClientOrderDto
import com.example.model.ProductCode
import com.example.model.ProductDto
import com.example.ui.components.KeyValueRow
import com.example.ui.components.NumberInputField
import com.example.ui.theme.BgSkySoft
import com.example.ui.theme.BorderSky
import com.example.ui.theme.CyanDark
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.IndigoNavy
import com.example.ui.theme.RoseError
import com.example.ui.theme.Slate600
import com.example.util.Formatters

@Composable
internal fun ConfirmOrderDeliveryPaymentDialog(
    order: ClientOrderDto,
    products: List<ProductDto>,
    onDismiss: () -> Unit,
    onConfirm: (paidAmount: Long, paymentNote: String) -> Unit
) {
    val prodMap = remember(products) { products.associateBy { it.code } }
    val botPref = prodMap[ProductCode.BOTELLON_AGUA]?.preferentialPrice ?: 4000L
    val botContainer = prodMap[ProductCode.BOTELLON_AGUA]?.containerPrice ?: 18000L
    val hieloPref = prodMap[ProductCode.HIELO_3KG]?.preferentialPrice ?: 4500L
    val pacaPref = prodMap[ProductCode.PACA_24]?.preferentialPrice ?: 5000L
    val bolsa6lPref = prodMap[ProductCode.BOLSA_6L]?.preferentialPrice ?: 1700L

    val companyCost = remember(order, prodMap) {
        order.botellonExchangeQty * botPref +
            order.botellonNewQty * (botPref + botContainer) +
            order.hieloQty * hieloPref +
            order.pacaQty * pacaPref +
            order.bolsa6lQty * bolsa6lPref
    }

    var paidAmountStr by remember(order.id) { mutableStateOf(order.totalAmount.toString()) }
    var paymentNote by remember(order.id) { mutableStateOf("") }

    val parsedPaid = paidAmountStr.toLongOrNull()
    val validPaid = parsedPaid != null && parsedPaid >= 0L
    val effectivePaid = parsedPaid ?: order.totalAmount
    val driverProfit = effectivePaid - companyCost

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Confirmar Entrega y Pago",
                color = IndigoNavy,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Pedido #${order.id} · ${order.customerName}",
                    style = MaterialTheme.typography.titleSmall,
                    color = IndigoNavy,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = buildOrderItemsSummary(order),
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate600
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                NumberInputField(
                    value = paidAmountStr,
                    onValueChange = { paidAmountStr = it },
                    label = "Valor pagado por el cliente (COP)",
                    modifier = Modifier.testTag("driver_order_paid_amount_input")
                )
                if (parsedPaid != order.totalAmount) {
                    TextButton(
                        onClick = { paidAmountStr = order.totalAmount.toString() }
                    ) {
                        Text("Usar valor del pedido (${Formatters.formatCOP(order.totalAmount)})")
                    }
                }
                OutlinedTextField(
                    value = paymentNote,
                    onValueChange = { paymentNote = it },
                    label = { Text("Nota de pago (opcional)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("driver_order_payment_note_input")
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = BgSkySoft,
                    border = BorderStroke(1.dp, BorderSky),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        KeyValueRow("Cobro cliente", Formatters.formatCOP(effectivePaid), CyanDark)
                        KeyValueRow("Costo empresa", Formatters.formatCOP(companyCost), IndigoNavy)
                        KeyValueRow(
                            "Tu ganancia en esta entrega",
                            Formatters.formatCOP(driverProfit),
                            if (driverProfit >= 0L) EmeraldOk else RoseError,
                            bold = true
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(effectivePaid, paymentNote) },
                enabled = validPaid,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk),
                modifier = Modifier.testTag("driver_confirm_delivery_payment_btn")
            ) {
                Text("Confirmar Pago", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
