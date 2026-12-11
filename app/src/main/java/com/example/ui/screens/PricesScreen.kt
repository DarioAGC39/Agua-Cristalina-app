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
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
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
import com.example.model.PriceHistoryItemDto
import com.example.model.ProductCode
import com.example.model.ProductDto
import com.example.ui.components.AguaCard
import com.example.ui.components.KeyValueRow
import com.example.ui.components.NumberInputField
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.IndigoNavy
import com.example.ui.theme.Slate600
import com.example.util.ColombiaTime
import com.example.util.Formatters

@Composable
fun PricesScreen(
    products: List<ProductDto>,
    priceHistory: List<PriceHistoryItemDto>,
    motoRentalRate: Long,
    cashBaseAmount: Long,
    botellonDeliverySurcharge: Long = 1000L,
    isBusy: Boolean,
    onUpdateProductPrice: (ProductCode, Long?, Long?, Long?, String, String) -> Unit,
    onUpdateGlobalConfig: (motoRate: Long, cashBase: Long, deliverySurcharge: Long) -> Unit
) {
    var selectedCode by remember { mutableStateOf(ProductCode.BOTELLON_AGUA) }
    val selectedProd = products.firstOrNull { it.code == selectedCode }

    var pubStr by remember(selectedCode, selectedProd?.publicPrice) {
        mutableStateOf(selectedProd?.publicPrice?.toString() ?: "")
    }
    var prefStr by remember(selectedCode, selectedProd?.preferentialPrice) {
        mutableStateOf(selectedProd?.preferentialPrice?.toString() ?: "")
    }
    var contStr by remember(selectedCode, selectedProd?.containerPrice) {
        mutableStateOf(selectedProd?.containerPrice?.toString() ?: "")
    }
    var effectiveDate by remember { mutableStateOf(ColombiaTime.today()) }
    var notes by remember { mutableStateOf("") }

    var motoStr by remember(motoRentalRate) { mutableStateOf(motoRentalRate.toString()) }
    var baseStr by remember(cashBaseAmount) { mutableStateOf(cashBaseAmount.toString()) }
    var surchargeStr by remember(botellonDeliverySurcharge) { mutableStateOf(botellonDeliverySurcharge.toString()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        AguaCard {
            SectionHeader(title = "Tarifas Vigentes de Productos", subtitle = "Control exclusivo del Jefe / Propietario", icon = Icons.Default.AttachMoney)
            Spacer(modifier = Modifier.height(8.dp))
            products.forEachIndexed { idx, p ->
                if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                Text(p.name, style = MaterialTheme.typography.titleSmall, color = IndigoNavy)
                if (p.code == ProductCode.BOTELLON_AGUA) {
                    KeyValueRow("Precio Público Planta", Formatters.formatCOP(p.publicPrice))
                    KeyValueRow(
                        "Precio Cliente c/Domicilio (+${Formatters.formatCOP(botellonDeliverySurcharge)})",
                        Formatters.formatCOP((p.publicPrice ?: 5000L) + botellonDeliverySurcharge)
                    )
                    KeyValueRow("Precio Empresa a Domiciliario", Formatters.formatCOP(p.preferentialPrice))
                    KeyValueRow("Precio Envase Nuevo", Formatters.formatCOP(p.containerPrice))
                } else {
                    KeyValueRow("Precio Público (Cliente)", Formatters.formatCOP(p.publicPrice))
                    KeyValueRow("Precio Empresa a Domiciliario", Formatters.formatCOP(p.preferentialPrice))
                }
            }
        }

        AguaCard {
            SectionHeader(title = "Actualizar o Programar Tarifa", icon = Icons.Default.AttachMoney)
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                products.forEach { p ->
                    FilterChip(
                        selected = selectedCode == p.code,
                        onClick = { selectedCode = p.code },
                        label = {
                            Text(
                                when (p.code) {
                                    ProductCode.BOTELLON_AGUA -> "Botellón"
                                    ProductCode.HIELO_3KG -> "Hielo"
                                    ProductCode.PACA_24 -> "Paca 24"
                                    ProductCode.BOLSA_6L -> "Bolsa 6L"
                                }
                            )
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            NumberInputField(pubStr, { pubStr = it }, "Precio público (COP)")
            Spacer(modifier = Modifier.height(8.dp))
            NumberInputField(prefStr, { prefStr = it }, "Precio preferencial domiciliario (COP)")
            if (selectedCode == ProductCode.BOTELLON_AGUA) {
                Spacer(modifier = Modifier.height(8.dp))
                NumberInputField(contStr, { contStr = it }, "Precio envase nuevo (COP)")
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(effectiveDate, { effectiveDate = it }, label = { Text("Vigente desde (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(notes, { notes = it }, label = { Text("Motivo / Notas") }, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = {
                    onUpdateProductPrice(
                        selectedCode,
                        pubStr.toLongOrNull(),
                        prefStr.toLongOrNull(),
                        if (selectedCode == ProductCode.BOTELLON_AGUA) contStr.toLongOrNull() else null,
                        effectiveDate,
                        notes
                    )
                    notes = ""
                },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("save_price_button")
            ) {
                Text("Guardar Tarifa", fontWeight = FontWeight.Bold)
            }
        }

        AguaCard {
            SectionHeader(title = "Parámetros Globales de Operación", icon = Icons.Default.Settings)
            Spacer(modifier = Modifier.height(8.dp))
            NumberInputField(motoStr, { motoStr = it }, "Alquiler diario de moto por defecto (COP)")
            Spacer(modifier = Modifier.height(8.dp))
            NumberInputField(baseStr, { baseStr = it }, "Base fija de caja diaria (COP)")
            Spacer(modifier = Modifier.height(8.dp))
            NumberInputField(surchargeStr, { surchargeStr = it }, "Valor domicilio por botellón (COP)")
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = {
                    onUpdateGlobalConfig(
                        motoStr.toLongOrNull() ?: 3000L,
                        baseStr.toLongOrNull() ?: 50000L,
                        surchargeStr.toLongOrNull() ?: 1000L
                    )
                },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = IndigoNavy),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Actualizar Parámetros Globales", fontWeight = FontWeight.Bold)
            }
        }

        AguaCard {
            SectionHeader(title = "Historial de Cambios de Precios", icon = Icons.Default.History)
            Spacer(modifier = Modifier.height(8.dp))
            priceHistory.take(15).forEachIndexed { idx, h ->
                if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                Text("${h.productName} · Desde ${h.effectiveFrom}", style = MaterialTheme.typography.titleSmall, color = IndigoNavy)
                Text("Público: ${Formatters.formatCOP(h.publicPrice)} · Pref: ${Formatters.formatCOP(h.preferentialPrice)} · ${h.createdByName}", style = MaterialTheme.typography.bodySmall, color = Slate600)
            }
        }
    }
}
