package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.model.InventoryEntryDto
import com.example.model.InventoryMovementDto
import com.example.model.PhysicalCountDto
import com.example.model.ProductCode
import com.example.model.ProductDto
import com.example.model.UserRole
import com.example.ui.components.AguaCard
import com.example.ui.components.BadgeTone
import com.example.ui.components.DayClosedBanner
import com.example.ui.components.MonoMoneyText
import com.example.ui.components.NumberInputField
import com.example.ui.components.ReadOnlyBossBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.IndigoNavy
import com.example.ui.theme.RoseError
import com.example.ui.theme.Slate600
import com.example.util.Formatters

@Composable
fun InventoryScreen(
    user: AuthUser,
    businessDate: String,
    dayClosed: Boolean,
    products: List<ProductDto>,
    entries: List<InventoryEntryDto>,
    counts: List<PhysicalCountDto>,
    movements: List<InventoryMovementDto>,
    isBusy: Boolean,
    onAddEntry: (ProductCode, Int, String) -> Unit,
    onSavePhysicalCount: (ProductCode, Int, String, String, Boolean) -> Unit,
    onAuthorizedAdjustment: (ProductCode, Int, String) -> Unit
) {
    val isJefe = user.role == UserRole.JEFE
    val isOperario = user.role == UserRole.OPERARIO
    val isAdmin = user.role == UserRole.ADMIN_SEMANA || user.role == UserRole.ADMIN_DOMINGO
    val commercialProducts = products.filter { it.hasCommercialInventory }

    var entryProduct by remember { mutableStateOf(ProductCode.HIELO_3KG) }
    var entryQty by remember { mutableStateOf("") }
    var entryNotes by remember { mutableStateOf("") }

    var countProduct by remember { mutableStateOf(ProductCode.HIELO_3KG) }
    var countStock by remember { mutableStateOf("") }
    var countParticipants by remember { mutableStateOf(user.fullName) }
    var countObs by remember { mutableStateOf("") }
    var confirmCount by remember { mutableStateOf(true) }

    var adjProduct by remember { mutableStateOf(ProductCode.HIELO_3KG) }
    var adjNewStock by remember { mutableStateOf("") }
    var adjReason by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (isJefe) {
            ReadOnlyBossBanner("El Jefe visualiza el inventario y puede autorizar ajustes excepcionales; las entradas diarias y conteos los registra el Administrador / Planta.")
        }
        if (dayClosed) {
            DayClosedBanner(businessDate)
        }

        // Current Commercial Stock Cards
        AguaCard {
            SectionHeader(
                title = "Inventario Comercial Continuo",
                subtitle = "Botellón de agua potable se controla por salidas y retornos de viaje",
                icon = Icons.Default.Inventory2
            )
            Spacer(modifier = Modifier.height(10.dp))
            commercialProducts.forEachIndexed { idx, p ->
                if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(p.name, style = MaterialTheme.typography.titleSmall, color = IndigoNavy)
                        if (!isOperario) {
                            Text(
                                "Público: ${Formatters.formatCOP(p.publicPrice)} · Pref: ${Formatters.formatCOP(p.preferentialPrice)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate600
                            )
                        }
                    }
                    StatusBadge("${p.currentStock} ${p.unitLabel}s", if (p.currentStock > 0) BadgeTone.INFO else BadgeTone.WARNING)
                }
            }
        }

        // Admin-only Entry Form
        if (isAdmin && !dayClosed) {
            AguaCard {
                SectionHeader(title = "Registrar Entrada de Producción", icon = Icons.Default.AddBox)
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    commercialProducts.forEach { p ->
                        FilterChip(
                            selected = entryProduct == p.code,
                            onClick = { entryProduct = p.code },
                            label = {
                                Text(
                                    when (p.code) {
                                        ProductCode.HIELO_3KG -> "Hielo 3kg"
                                        ProductCode.PACA_24 -> "Paca 24"
                                        else -> "Bolsa 6L"
                                    }
                                )
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                NumberInputField(value = entryQty, onValueChange = { entryQty = it }, label = "Cantidad producida / ingresada")
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = entryNotes,
                    onValueChange = { entryNotes = it },
                    label = { Text("Observaciones / Lote") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        val qty = entryQty.toIntOrNull() ?: 0
                        onAddEntry(entryProduct, qty, entryNotes)
                        entryQty = ""
                        entryNotes = ""
                    },
                    enabled = !isBusy && (entryQty.toIntOrNull() ?: 0) > 0,
                    colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("add_inventory_entry_button")
                ) {
                    Text("Sumar al Inventario", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Physical Count Verification Form (Admin & Operario)
        if ((isAdmin || isOperario) && !dayClosed) {
            AguaCard {
                SectionHeader(
                    title = "Conteo Físico de Cierre ($businessDate)",
                    subtitle = if (isOperario) "Envía tu conteo conjunto a revisión del Administrador" else "Verifica y confirma el conteo físico junto con los operarios",
                    icon = Icons.Default.FactCheck
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    commercialProducts.forEach { p ->
                        FilterChip(
                            selected = countProduct == p.code,
                            onClick = { countProduct = p.code },
                            label = {
                                Text(
                                    when (p.code) {
                                        ProductCode.HIELO_3KG -> "Hielo 3kg"
                                        ProductCode.PACA_24 -> "Paca 24"
                                        else -> "Bolsa 6L"
                                    }
                                )
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                NumberInputField(value = countStock, onValueChange = { countStock = it }, label = "Stock físico contado")
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = countParticipants,
                    onValueChange = { countParticipants = it },
                    label = { Text("Empleados participantes") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = countObs,
                    onValueChange = { countObs = it },
                    label = { Text("Observaciones (obligatorio si hay diferencia)") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (isAdmin) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = confirmCount, onCheckedChange = { confirmCount = it })
                        Text("Confirmar conteo físico inmediatamente", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        val qty = countStock.toIntOrNull() ?: -1
                        onSavePhysicalCount(countProduct, qty, countParticipants, countObs, if (isAdmin) confirmCount else false)
                        countStock = ""
                        countObs = ""
                    },
                    enabled = !isBusy && countStock.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("save_physical_count_button")
                ) {
                    Text(if (isOperario) "Enviar Conteo Conjunto" else "Registrar Conteo Físico", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Physical Counts Status List
        AguaCard {
            SectionHeader(title = "Estado de Conteos Físicos ($businessDate)", icon = Icons.Default.FactCheck)
            Spacer(modifier = Modifier.height(8.dp))
            if (counts.isEmpty()) {
                Text("No hay conteos físicos registrados para esta fecha.", style = MaterialTheme.typography.bodySmall, color = Slate600)
            } else {
                counts.forEachIndexed { idx, c ->
                    if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(c.productName, style = MaterialTheme.typography.titleSmall, color = IndigoNavy)
                            Text("Sistema: ${c.systemStock} · Físico: ${c.physicalStock} · Dif: ${c.difference}", style = MaterialTheme.typography.bodySmall, color = Slate600)
                            if (c.observations.isNotBlank()) {
                                Text("Obs: ${c.observations}", style = MaterialTheme.typography.bodySmall, color = Slate600)
                            }
                        }
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StatusBadge(
                                text = c.status.replace("_", " ").uppercase(),
                                tone = if (c.status == "confirmado") BadgeTone.SUCCESS else BadgeTone.WARNING
                            )
                            if (isAdmin && !dayClosed && c.status == "en_revision") {
                                OutlinedButton(
                                    onClick = {
                                        onSavePhysicalCount(
                                            ProductCode.fromCode(c.productCode),
                                            c.physicalStock,
                                            c.employeesParticipating,
                                            c.observations,
                                            true
                                        )
                                    },
                                    enabled = !isBusy,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("confirm_physical_count_${c.productCode}")
                                ) {
                                    Text("Confirmar conteo", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Jefe Authorized Adjustment
        if (isJefe) {
            AguaCard {
                SectionHeader(title = "Ajuste Autorizado por Jefe", subtitle = "Corrige saldos reales con registro en bitácora", icon = Icons.Default.AdminPanelSettings)
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    commercialProducts.forEach { p ->
                        FilterChip(
                            selected = adjProduct == p.code,
                            onClick = { adjProduct = p.code },
                            label = {
                                Text(
                                    when (p.code) {
                                        ProductCode.HIELO_3KG -> "Hielo 3kg"
                                        ProductCode.PACA_24 -> "Paca 24"
                                        else -> "Bolsa 6L"
                                    }
                                )
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                NumberInputField(value = adjNewStock, onValueChange = { adjNewStock = it }, label = "Nuevo saldo exacto")
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = adjReason,
                    onValueChange = { adjReason = it },
                    label = { Text("Justificación del ajuste (mín. 5 caracteres)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        val stock = adjNewStock.toIntOrNull() ?: -1
                        onAuthorizedAdjustment(adjProduct, stock, adjReason)
                        adjNewStock = ""
                        adjReason = ""
                    },
                    enabled = !isBusy && adjNewStock.isNotBlank() && adjReason.trim().length >= 5,
                    colors = ButtonDefaults.buttonColors(containerColor = IndigoNavy),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("authorized_adjustment_button")
                ) {
                    Text("Aplicar Ajuste Autorizado", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Today's Entries & Kardex
        AguaCard {
            SectionHeader(title = "Entradas y Kardex del Día", icon = Icons.Default.History)
            Spacer(modifier = Modifier.height(8.dp))
            if (entries.isNotEmpty()) {
                Text("Entradas registradas (${entries.size})", style = MaterialTheme.typography.labelLarge, color = IndigoNavy)
                entries.forEach { e ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${e.productName} (${e.recordedByName})", style = MaterialTheme.typography.bodySmall, color = Slate600)
                        MonoMoneyText("+${e.quantity}", color = EmeraldOk, fontSize = 13)
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            }
            if (movements.isEmpty()) {
                Text("Sin movimientos de kardex en $businessDate.", style = MaterialTheme.typography.bodySmall, color = Slate600)
            } else {
                movements.forEachIndexed { idx, m ->
                    if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${m.productName} · ${m.movementType.replace("_", " ")}", style = MaterialTheme.typography.labelMedium, color = IndigoNavy)
                            Text("${m.userName} · Saldo: ${m.balanceBefore} -> ${m.balanceAfter}", style = MaterialTheme.typography.bodySmall, color = Slate600)
                        }
                        MonoMoneyText(
                            text = if (m.quantityDelta > 0) "+${m.quantityDelta}" else "${m.quantityDelta}",
                            color = if (m.quantityDelta >= 0) EmeraldOk else RoseError,
                            fontSize = 14
                        )
                    }
                }
            }
        }
    }
}
