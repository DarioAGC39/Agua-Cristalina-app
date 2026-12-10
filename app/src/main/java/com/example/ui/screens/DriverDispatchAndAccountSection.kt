package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.DeliveryDispatchDto
import com.example.model.DriverPortalSummaryDto
import com.example.model.ProductCode
import com.example.model.ProductDto
import com.example.ui.components.AguaCard
import com.example.ui.components.BadgeTone
import com.example.ui.components.KeyValueRow
import com.example.ui.components.NumberInputField
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.theme.BgSkySoft
import com.example.ui.theme.BorderSky
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.CyanDark
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldBg
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.IndigoNavy
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.Slate600
import com.example.util.Formatters

@Composable
internal fun DriverSelfDispatchCard(
    products: List<ProductDto>,
    isBusy: Boolean,
    onCreateSelfDispatch: (bot: Int, hielo: Int, paca: Int, bolsa6l: Int, notes: String) -> Unit
) {
    val productsMap = remember(products) { products.associateBy { it.code } }
    val botProd = productsMap[ProductCode.BOTELLON_AGUA]
    val hieloProd = productsMap[ProductCode.HIELO_3KG]
    val pacaProd = productsMap[ProductCode.PACA_24]
    val bolsaProd = productsMap[ProductCode.BOLSA_6L]

    var botStr by remember { mutableStateOf("") }
    var hieloStr by remember { mutableStateOf("") }
    var pacaStr by remember { mutableStateOf("") }
    var bolsaStr by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    val botQty = (botStr.toIntOrNull() ?: 0).coerceIn(0, 5)
    val hieloQty = maxOf(0, hieloStr.toIntOrNull() ?: 0)
    val pacaQty = maxOf(0, pacaStr.toIntOrNull() ?: 0)
    val bolsaQty = maxOf(0, bolsaStr.toIntOrNull() ?: 0)

    val botPref = botProd?.preferentialPrice ?: 5000L
    val botPub = botProd?.publicPrice ?: 5000L
    val hieloPref = hieloProd?.preferentialPrice ?: 4500L
    val hieloPub = hieloProd?.publicPrice ?: 5000L
    val pacaPref = pacaProd?.preferentialPrice ?: 5000L
    val pacaPub = pacaProd?.publicPrice ?: pacaPref
    val b6lPref = bolsaProd?.preferentialPrice ?: 1700L
    val b6lPub = bolsaProd?.publicPrice ?: 2000L

    val totalUnits = botQty + hieloQty + pacaQty + bolsaQty
    val estimatedCompany = botQty * botPref + hieloQty * hieloPref + pacaQty * pacaPref + bolsaQty * b6lPref
    val estimatedPublic = botQty * botPub + hieloQty * hieloPub + pacaQty * pacaPub + bolsaQty * b6lPub
    val estimatedMargin = maxOf(0L, estimatedPublic - estimatedCompany)

    AguaCard(borderColor = CyanPrimary.copy(alpha = 0.6f)) {
        SectionHeader(
            title = "Sacar Productos (Nueva Salida)",
            subtitle = "Ingresa qué cantidad vas a sacar de cada producto para llevar tu cuenta",
            icon = Icons.Default.AddShoppingCart
        )
        Spacer(modifier = Modifier.height(10.dp))

        DriverProductStepperRow(
            name = botProd?.name ?: "Botellón con Agua",
            subtitle = "Máx. 5 por viaje · Domic: ${Formatters.formatCOP(botPref)} · Púb: ${Formatters.formatCOP(botPub)}",
            valueStr = botStr,
            maxLimit = 5,
            testTagPrefix = "self_dispatch_botellon",
            onValueChange = { botStr = it }
        )
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

        DriverProductStepperRow(
            name = hieloProd?.name ?: "Bolsa de Hielo 3 kg",
            subtitle = "Stock planta: ${hieloProd?.currentStock ?: 0} · Domic: ${Formatters.formatCOP(hieloPref)} · Púb: ${Formatters.formatCOP(hieloPub)}",
            valueStr = hieloStr,
            maxLimit = null,
            testTagPrefix = "self_dispatch_hielo",
            onValueChange = { hieloStr = it }
        )
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

        DriverProductStepperRow(
            name = pacaProd?.name ?: "Paca de Agua (24 uds)",
            subtitle = "Stock planta: ${pacaProd?.currentStock ?: 0} · Domic: ${Formatters.formatCOP(pacaPref)} · Púb: ${Formatters.formatCOP(pacaPub)}",
            valueStr = pacaStr,
            maxLimit = null,
            testTagPrefix = "self_dispatch_paca",
            onValueChange = { pacaStr = it }
        )
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

        DriverProductStepperRow(
            name = bolsaProd?.name ?: "Bolsa de Agua 6 Litros",
            subtitle = "Stock planta: ${bolsaProd?.currentStock ?: 0} · Domic: ${Formatters.formatCOP(b6lPref)} · Púb: ${Formatters.formatCOP(b6lPub)}",
            valueStr = bolsaStr,
            maxLimit = null,
            testTagPrefix = "self_dispatch_bolsa6l",
            onValueChange = { bolsaStr = it }
        )

        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Zona / Observaciones (opcional)") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("self_dispatch_notes_input")
        )

        if (totalUnits > 0) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = BgSkySoft,
                border = BorderStroke(1.dp, BorderSky),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    KeyValueRow("Unidades en esta salida", "$totalUnits uds", IndigoNavy, bold = true)
                    KeyValueRow("Valor a tu cuenta (empresa)", Formatters.formatCOP(estimatedCompany), IndigoNavy, bold = true)
                    KeyValueRow("Valor estimado al público", Formatters.formatCOP(estimatedPublic), CyanDark)
                    if (estimatedMargin > 0L) {
                        KeyValueRow("Ganancia estimada", Formatters.formatCOP(estimatedMargin), EmeraldOk, bold = true)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = {
                onCreateSelfDispatch(botQty, hieloQty, pacaQty, bolsaQty, notes)
                botStr = ""
                hieloStr = ""
                pacaStr = ""
                bolsaStr = ""
                notes = ""
            },
            enabled = !isBusy && totalUnits > 0,
            colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("driver_self_dispatch_submit_btn")
        ) {
            Icon(Icons.Default.AddShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Registrar Salida y Sumar a Mi Cuenta", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun DriverProductStepperRow(
    name: String,
    subtitle: String,
    valueStr: String,
    maxLimit: Int?,
    testTagPrefix: String,
    onValueChange: (String) -> Unit
) {
    val currentVal = valueStr.toIntOrNull() ?: 0
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(name, style = MaterialTheme.typography.titleSmall, color = IndigoNavy, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = Slate600)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            OutlinedIconButton(
                onClick = {
                    val next = maxOf(0, currentVal - 1)
                    onValueChange(if (next == 0) "" else next.toString())
                },
                enabled = currentVal > 0,
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("${testTagPrefix}_minus")
            ) {
                Icon(Icons.Default.Remove, contentDescription = "Restar $name", tint = IndigoNavy)
            }

            OutlinedTextField(
                value = valueStr,
                onValueChange = { raw ->
                    val filtered = raw.filter { it.isDigit() }.take(4)
                    val n = filtered.toIntOrNull() ?: 0
                    val clamped = if (maxLimit != null && n > maxLimit) maxLimit.toString() else filtered
                    onValueChange(clamped)
                },
                placeholder = {
                    Text(
                        text = "0",
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                textStyle = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JetBrainsMonoFont,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = IndigoNavy
                ),
                modifier = Modifier
                    .width(64.dp)
                    .testTag("${testTagPrefix}_input")
            )

            OutlinedIconButton(
                onClick = {
                    val next = if (maxLimit != null) minOf(maxLimit, currentVal + 1) else currentVal + 1
                    onValueChange(next.toString())
                },
                enabled = maxLimit == null || currentVal < maxLimit,
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("${testTagPrefix}_plus")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Sumar $name", tint = CyanPrimary)
            }
        }
    }
}

@Composable
internal fun DriverRunningProductAccountCard(
    businessDate: String,
    portal: DriverPortalSummaryDto
) {
    val s = portal.settlement
    val botOut = s?.botellonesOut ?: 0
    val hieloOut = s?.hieloOut ?: 0
    val pacasOut = s?.pacasOut ?: 0
    val b6lOut = s?.bolsas6lOut ?: 0

    val totalUnitsOut = botOut + hieloOut + pacasOut + b6lOut
    val inRouteUnits = portal.inRouteBotellones + portal.inRouteHielo + portal.inRoutePacas + portal.inRouteBolsas6l
    val settledDue = s?.totalDueToCompany ?: 0L
    val grandEstimatedAccount = settledDue + portal.inRouteCompanyEstimate

    AguaCard(containerColor = Color.White, borderColor = BorderSlate) {
        SectionHeader(
            title = "Mi Cuenta de Productos ($businessDate)",
            subtitle = "Total acumulado sacado hoy, en ruta y retornado",
            icon = Icons.Default.Calculate,
            trailing = {
                StatusBadge(
                    text = if (inRouteUnits > 0) "$inRouteUnits en ruta" else "$totalUnitsOut sacados",
                    tone = if (inRouteUnits > 0) BadgeTone.INFO else BadgeTone.SUCCESS
                )
            }
        )
        Spacer(modifier = Modifier.height(10.dp))

        if (totalUnitsOut == 0) {
            Text(
                text = "Aún no has sacado productos hoy. Cuando registres una salida arriba, aquí verás la cuenta exacta de cada producto.",
                style = MaterialTheme.typography.bodySmall,
                color = Slate600
            )
        } else {
            ProductCountSummaryRow(
                label = "Botellones con Agua",
                outQty = botOut,
                inRouteQty = portal.inRouteBotellones,
                soldQty = (s?.botellonesExchangeSold ?: 0) + (s?.botellonesNewSold ?: 0)
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
            ProductCountSummaryRow(
                label = "Bolsa de Hielo 3 kg",
                outQty = hieloOut,
                inRouteQty = portal.inRouteHielo,
                soldQty = s?.hieloSold ?: 0
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
            ProductCountSummaryRow(
                label = "Paca de Agua (24 uds)",
                outQty = pacasOut,
                inRouteQty = portal.inRoutePacas,
                soldQty = s?.pacasSold ?: 0
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
            ProductCountSummaryRow(
                label = "Bolsa de Agua 6 Litros",
                outQty = b6lOut,
                inRouteQty = portal.inRouteBolsas6l,
                soldQty = s?.bolsas6lSold ?: 0
            )

            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = EmeraldBg.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, EmeraldOk.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (portal.inRouteCompanyEstimate > 0L) {
                        KeyValueRow(
                            "Productos actualmente en ruta (est.)",
                            Formatters.formatCOP(portal.inRouteCompanyEstimate),
                            CyanDark
                        )
                    }
                    KeyValueRow(
                        "Productos ya retornados (neto)",
                        Formatters.formatCOP(s?.netProductsDueToCompany ?: 0L),
                        IndigoNavy
                    )
                    KeyValueRow(
                        "(+) Alquiler moto del día",
                        Formatters.formatCOP(s?.motoRentalFee ?: 0L),
                        IndigoNavy
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    KeyValueRow(
                        "Cuenta total acumulada hoy",
                        Formatters.formatCOP(grandEstimatedAccount),
                        IndigoNavy,
                        bold = true
                    )
                    val estInRouteMargin = maxOf(0L, portal.inRoutePublicEstimate - portal.inRouteCompanyEstimate)
                    KeyValueRow(
                        "Tu ganancia estimada hoy",
                        Formatters.formatCOP((s?.driverGrossMargin ?: 0L) + estInRouteMargin),
                        EmeraldOk,
                        bold = true
                    )
                }
            }
        }
    }
}

@Composable
private fun ProductCountSummaryRow(
    label: String,
    outQty: Int,
    inRouteQty: Int,
    soldQty: Int
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.titleSmall, color = IndigoNavy)
            Text(
                text = "En ruta: $inRouteQty · Vendido/retornado: $soldQty",
                style = MaterialTheme.typography.labelSmall,
                color = Slate600
            )
        }
        StatusBadge(
            text = "Sacado: $outQty",
            tone = if (outQty > 0) BadgeTone.INFO else BadgeTone.NEUTRAL
        )
    }
}

@Composable
internal fun DriverReturnTripDialog(
    dispatch: DeliveryDispatchDto,
    onDismiss: () -> Unit,
    onConfirm: (
        botFull: Int,
        botNewSold: Int,
        botEmpty: Int,
        hieloRet: Int,
        pacaRet: Int,
        bolsaRet: Int,
        notes: String
    ) -> Unit
) {
    var botFull by remember(dispatch.id) { mutableStateOf("0") }
    var botNew by remember(dispatch.id) { mutableStateOf("0") }
    var botEmpty by remember(dispatch.id) { mutableStateOf(dispatch.botellonesOut.toString()) }
    var hieloRet by remember(dispatch.id) { mutableStateOf("0") }
    var pacaRet by remember(dispatch.id) { mutableStateOf("0") }
    var bolsaRet by remember(dispatch.id) { mutableStateOf("0") }
    var retNotes by remember(dispatch.id) { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Retorno Viaje #${dispatch.tripNumber}", color = IndigoNavy, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Sacaste: Bot=${dispatch.botellonesOut}, Hielo=${dispatch.hieloOut}, Pacas=${dispatch.pacasOut}, 6L=${dispatch.bolsas6lOut}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate600
                )
                if (dispatch.botellonesOut > 0) {
                    NumberInputField(botFull, { botFull = it }, "Botellones llenos devueltos (no vendidos)")
                    NumberInputField(botNew, { botNew = it }, "Botellones nuevos vendidos (con envase)")
                    NumberInputField(botEmpty, { botEmpty = it }, "Botellones vacíos devueltos")
                }
                if (dispatch.hieloOut > 0) {
                    NumberInputField(hieloRet, { hieloRet = it }, "Hielo devuelto (no vendido)")
                }
                if (dispatch.pacasOut > 0) {
                    NumberInputField(pacaRet, { pacaRet = it }, "Pacas devueltas (no vendidas)")
                }
                if (dispatch.bolsas6lOut > 0) {
                    NumberInputField(bolsaRet, { bolsaRet = it }, "Bolsas 6L devueltas (no vendidas)")
                }
                OutlinedTextField(
                    value = retNotes,
                    onValueChange = { retNotes = it },
                    label = { Text("Observaciones") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        botFull.toIntOrNull() ?: 0,
                        botNew.toIntOrNull() ?: 0,
                        botEmpty.toIntOrNull() ?: 0,
                        hieloRet.toIntOrNull() ?: 0,
                        pacaRet.toIntOrNull() ?: 0,
                        bolsaRet.toIntOrNull() ?: 0,
                        retNotes
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
                modifier = Modifier.testTag("driver_confirm_return_btn")
            ) {
                Text("Guardar Retorno")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
