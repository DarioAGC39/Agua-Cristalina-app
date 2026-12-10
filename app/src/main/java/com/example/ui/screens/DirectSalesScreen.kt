package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AuthUser
import com.example.model.DirectSaleDto
import com.example.model.ProductCode
import com.example.model.ProductDto
import com.example.model.UserRole
import com.example.ui.components.AguaCard
import com.example.ui.components.DayClosedBanner
import com.example.ui.components.InfoBanner
import com.example.ui.components.KeyValueRow
import com.example.ui.components.MonoMoneyText
import com.example.ui.components.NumberInputField
import com.example.ui.components.ReadOnlyBossBanner
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AmberBg
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.BgSkySoft
import com.example.ui.theme.BorderSky
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.IndigoNavy
import com.example.ui.theme.Slate600
import com.example.util.Formatters

@Composable
fun DirectSalesScreen(
    user: AuthUser,
    businessDate: String,
    dayClosed: Boolean,
    products: List<ProductDto>,
    sales: List<DirectSaleDto>,
    isBusy: Boolean,
    onRegisterSale: (botEx: Int, botNew: Int, hielo: Int, paca: Int, bolsa6l: Int, notes: String) -> Unit
) {
    val isJefe = user.role == UserRole.JEFE
    val prodMap = products.associateBy { it.code }
    val botProd = prodMap[ProductCode.BOTELLON_AGUA]
    val hieloProd = prodMap[ProductCode.HIELO_3KG]
    val pacaProd = prodMap[ProductCode.PACA_24]
    val bolsaProd = prodMap[ProductCode.BOLSA_6L]

    var botExStr by remember { mutableStateOf("") }
    var botNewStr by remember { mutableStateOf("") }
    var hieloStr by remember { mutableStateOf("") }
    var pacaStr by remember { mutableStateOf("") }
    var bolsaStr by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    val botEx = botExStr.toIntOrNull() ?: 0
    val botNew = botNewStr.toIntOrNull() ?: 0
    val hielo = hieloStr.toIntOrNull() ?: 0
    val paca = pacaStr.toIntOrNull() ?: 0
    val bolsa = bolsaStr.toIntOrNull() ?: 0

    val botPrice = botProd?.publicPrice ?: 5000L
    val containerPrice = botProd?.containerPrice ?: 18000L
    val hieloPrice = hieloProd?.publicPrice ?: 5000L
    val pacaPrice = pacaProd?.publicPrice
    val bolsaPrice = bolsaProd?.publicPrice ?: 2000L

    val previewTotal = botEx * botPrice +
        botNew * (botPrice + containerPrice) +
        hielo * hieloPrice +
        paca * (pacaPrice ?: 0L) +
        bolsa * bolsaPrice

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (isJefe) {
            ReadOnlyBossBanner("El Jefe solo consulta las ventas directas en planta; el registro en punto de venta lo realiza el Administrador.")
        }
        if (dayClosed) {
            DayClosedBanner(businessDate)
        }
        if (pacaPrice == null) {
            InfoBanner(
                text = "El precio público de la Paca de Agua (24 uds) está PENDIENTE por definir por el Jefe en Precios y Tarifas.",
                icon = Icons.Default.Warning,
                bgColor = AmberBg,
                fgColor = AmberWarn
            )
        }

        if (!isJefe && !dayClosed) {
            AguaCard(borderColor = BorderSky) {
                SectionHeader(
                    title = "Registrar Venta Directa",
                    subtitle = "Descuento automático del inventario comercial y suma directa a Caja",
                    icon = Icons.Default.PointOfSale
                )
                Spacer(modifier = Modifier.height(10.dp))
                NumberInputField(
                    value = botExStr,
                    onValueChange = { botExStr = it },
                    label = "Botellón con Agua (Intercambio) · ${Formatters.formatCOP(botPrice)}"
                )
                Spacer(modifier = Modifier.height(8.dp))
                NumberInputField(
                    value = botNewStr,
                    onValueChange = { botNewStr = it },
                    label = "Botellón Nuevo (Agua + Envase) · ${Formatters.formatCOP(botPrice + containerPrice)}"
                )
                Spacer(modifier = Modifier.height(8.dp))
                NumberInputField(
                    value = hieloStr,
                    onValueChange = { hieloStr = it },
                    label = "Bolsa de Hielo 3 kg · ${Formatters.formatCOP(hieloPrice)} (Disp: ${hieloProd?.currentStock ?: 0})"
                )
                Spacer(modifier = Modifier.height(8.dp))
                NumberInputField(
                    value = pacaStr,
                    onValueChange = { pacaStr = it },
                    label = "Paca 24 uds · ${Formatters.formatCOP(pacaPrice)} (Disp: ${pacaProd?.currentStock ?: 0})",
                    enabled = pacaPrice != null
                )
                Spacer(modifier = Modifier.height(8.dp))
                NumberInputField(
                    value = bolsaStr,
                    onValueChange = { bolsaStr = it },
                    label = "Bolsa 6 Litros · ${Formatters.formatCOP(bolsaPrice)} (Disp: ${bolsaProd?.currentStock ?: 0})"
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Observaciones / Cliente") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                AguaCard(containerColor = BgSkySoft, borderColor = BorderSky) {
                    KeyValueRow("Total Venta Directa", Formatters.formatCOP(previewTotal), IndigoNavy, bold = true)
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        onRegisterSale(botEx, botNew, hielo, paca, bolsa, notes)
                        botExStr = ""
                        botNewStr = ""
                        hieloStr = ""
                        pacaStr = ""
                        bolsaStr = ""
                        notes = ""
                    },
                    enabled = !isBusy && (botEx + botNew + hielo + paca + bolsa) > 0,
                    colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("register_direct_sale_button")
                ) {
                    Text("Registrar Venta (${Formatters.formatCOP(previewTotal)})", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Daily Sales History
        AguaCard {
            val totalDay = sales.sumOf { it.totalAmount }
            SectionHeader(
                title = "Ventas Directas de la Jornada ($businessDate)",
                subtitle = "${sales.size} ventas registradas · Total: ${Formatters.formatCOP(totalDay)}",
                icon = Icons.Default.ReceiptLong
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (sales.isEmpty()) {
                Text("Sin ventas directas registradas en esta jornada.", style = MaterialTheme.typography.bodySmall, color = Slate600)
            } else {
                sales.forEachIndexed { idx, s ->
                    if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            val parts = buildList {
                                if (s.botellonExchangeQty > 0) add("Bot.Int: ${s.botellonExchangeQty}")
                                if (s.botellonNewQty > 0) add("Bot.Nvo: ${s.botellonNewQty}")
                                if (s.hieloQty > 0) add("Hielo: ${s.hieloQty}")
                                if (s.pacaQty > 0) add("Pacas: ${s.pacaQty}")
                                if (s.bolsa6lQty > 0) add("6L: ${s.bolsa6lQty}")
                            }.joinToString(" · ")
                            Text(parts, style = MaterialTheme.typography.titleSmall, color = IndigoNavy)
                            Text(
                                "${s.recordedByName} · ${Formatters.shortTime(s.createdAt)}${if (s.notes.isNotBlank()) " · ${s.notes}" else ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate600
                            )
                        }
                        MonoMoneyText(Formatters.formatCOP(s.totalAmount), color = EmeraldOk)
                    }
                }
            }
        }
    }
}
