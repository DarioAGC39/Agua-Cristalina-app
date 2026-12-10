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
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.example.model.ChemicalStatusDto
import com.example.model.MaterialsDailyDto
import com.example.model.SupplyRequestDto
import com.example.model.UserRole
import com.example.ui.components.AguaCard
import com.example.ui.components.BadgeTone
import com.example.ui.components.DayClosedBanner
import com.example.ui.components.KeyValueRow
import com.example.ui.components.NumberInputField
import com.example.ui.components.ReadOnlyBossBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.IndigoNavy
import com.example.ui.theme.Slate600

@Composable
fun MaterialsScreen(
    user: AuthUser,
    businessDate: String,
    dayClosed: Boolean,
    materials: MaterialsDailyDto?,
    chemicals: List<ChemicalStatusDto>,
    supplyRequests: List<SupplyRequestDto>,
    isBusy: Boolean,
    onSaveMaterials: (bandasPrev: Int, bandasBoss: Int, bandasDelivered: Int, bandasFinal: Int, tapasPrev: Int, tapasEntered: Int, verifiedWith: String, notes: String) -> Unit,
    onUpdateChemical: (code: String, status: String, notes: String) -> Unit,
    onCreateSupplyRequest: (category: String, item: String, qty: String, urgency: String, notes: String) -> Unit,
    onAdvanceSupplyRequest: (id: Long, nextStatus: String) -> Unit
) {
    val isJefe = user.role == UserRole.JEFE
    val isOperario = user.role == UserRole.OPERARIO

    var bPrev by remember(materials) { mutableStateOf((materials?.bandasPreviousEmployees ?: 0).toString()) }
    var bBoss by remember(materials) { mutableStateOf((materials?.bandasReceivedFromBoss ?: 0).toString()) }
    var bDeliv by remember(materials) { mutableStateOf((materials?.bandasDeliveredToEmployees ?: 0).toString()) }
    var bFinal by remember(materials) { mutableStateOf((materials?.bandasFinalAvailable ?: 0).toString()) }
    var tPrev by remember(materials) { mutableStateOf((materials?.tapasPrevious ?: 0).toString()) }
    var tEnt by remember(materials) { mutableStateOf((materials?.tapasEntered ?: 0).toString()) }
    var verifiedWith by remember(materials) { mutableStateOf(materials?.verifiedWithEmployees ?: user.fullName) }
    var matNotes by remember(materials) { mutableStateOf(materials?.notes ?: "") }

    val calcBandasUsed = (bPrev.toIntOrNull() ?: 0) + (bDeliv.toIntOrNull() ?: 0) - (bFinal.toIntOrNull() ?: 0)
    val calcTapasFinal = (tPrev.toIntOrNull() ?: 0) + (tEnt.toIntOrNull() ?: 0) - maxOf(0, calcBandasUsed)

    var reqCategory by remember { mutableStateOf("empaque") }
    var reqItem by remember { mutableStateOf("") }
    var reqQty by remember { mutableStateOf("") }
    var reqUrgency by remember { mutableStateOf("normal") }
    var reqNotes by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (isJefe) {
            ReadOnlyBossBanner("El Jefe visualiza tapas, bandas y químicos; además puede marcar como 'Comprada / Atendida' las solicitudes de insumos.")
        }
        if (dayClosed) {
            DayClosedBanner(businessDate)
        }

        // Tapas & Bandas
        AguaCard {
            SectionHeader(
                title = "Control Diario de Bandas y Tapas",
                subtitle = "1 banda de seguridad usada = 1 tapa utilizada en producción",
                icon = Icons.Default.Build
            )
            Spacer(modifier = Modifier.height(8.dp))
            KeyValueRow("Bandas usadas calculadas", "$calcBandasUsed uds")
            KeyValueRow("Tapas finales estimadas", "$calcTapasFinal uds")
            Spacer(modifier = Modifier.height(8.dp))
            if (!isJefe && !dayClosed) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberInputField(bPrev, { bPrev = it }, "Bandas ant. empleados", modifier = Modifier.weight(1f))
                    NumberInputField(bDeliv, { bDeliv = it }, "Bandas entregadas hoy", modifier = Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberInputField(bFinal, { bFinal = it }, "Bandas finales disp.", modifier = Modifier.weight(1f))
                    if (!isOperario) {
                        NumberInputField(bBoss, { bBoss = it }, "Recibidas del Jefe", modifier = Modifier.weight(1f))
                    }
                }
                if (isOperario) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumberInputField(tPrev, { tPrev = it }, "Tapas día anterior", modifier = Modifier.weight(1f))
                        NumberInputField(tEnt, { tEnt = it }, "Tapas ingresadas", modifier = Modifier.weight(1f))
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(verifiedWith, { verifiedWith = it }, label = { Text("Verificado con empleados") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(matNotes, { matNotes = it }, label = { Text("Observaciones") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        onSaveMaterials(
                            bPrev.toIntOrNull() ?: 0,
                            bBoss.toIntOrNull() ?: 0,
                            bDeliv.toIntOrNull() ?: 0,
                            bFinal.toIntOrNull() ?: 0,
                            tPrev.toIntOrNull() ?: 0,
                            tEnt.toIntOrNull() ?: 0,
                            verifiedWith,
                            matNotes
                        )
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_materials_button")
                ) {
                    Text("Guardar Control de Tapas y Bandas", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Chemical Statuses
        AguaCard {
            SectionHeader(title = "Estado de Químicos de Tratamiento", icon = Icons.Default.Science)
            Spacer(modifier = Modifier.height(8.dp))
            chemicals.forEachIndexed { idx, chem ->
                if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(chem.name, style = MaterialTheme.typography.titleSmall, color = IndigoNavy)
                            chem.updatedByName?.let {
                                Text("Actualizado por $it", style = MaterialTheme.typography.bodySmall, color = Slate600)
                            }
                        }
                        val tone = when (chem.status) {
                            "disponible" -> BadgeTone.SUCCESS
                            "por_agotarse" -> BadgeTone.WARNING
                            else -> BadgeTone.ERROR
                        }
                        StatusBadge(chem.status.replace("_", " ").uppercase(), tone)
                    }
                    if (!isJefe) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("disponible" to "Disponible", "por_agotarse" to "Por agotarse", "agotado" to "Agotado").forEach { (st, lbl) ->
                                FilterChip(
                                    selected = chem.status == st,
                                    onClick = { onUpdateChemical(chem.code, st, chem.notes) },
                                    label = { Text(lbl) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Supply Requests
        if (!isJefe) {
            AguaCard {
                SectionHeader(title = "Solicitar Material de Empaque o Insumos", icon = Icons.Default.ShoppingCart)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("empaque" to "Empaque", "sellado" to "Sellado", "limpieza" to "Limpieza", "quimico" to "Químico").forEach { (cat, lbl) ->
                        FilterChip(selected = reqCategory == cat, onClick = { reqCategory = cat }, label = { Text(lbl) })
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(reqItem, { reqItem = it }, label = { Text("Insumo o material requerido") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(reqQty, { reqQty = it }, label = { Text("Cantidad estimada (ej. 5 rollos)") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = reqUrgency == "normal", onClick = { reqUrgency = "normal" }, label = { Text("Normal") })
                    FilterChip(selected = reqUrgency == "urgente", onClick = { reqUrgency = "urgente" }, label = { Text("Urgente") })
                }
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(reqNotes, { reqNotes = it }, label = { Text("Notas") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        onCreateSupplyRequest(reqCategory, reqItem, reqQty, reqUrgency, reqNotes)
                        reqItem = ""
                        reqQty = ""
                        reqNotes = ""
                    },
                    enabled = !isBusy && reqItem.trim().length >= 3,
                    colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Enviar Solicitud", fontWeight = FontWeight.Bold)
                }
            }
        }

        AguaCard {
            SectionHeader(title = "Solicitudes de Reposición (${supplyRequests.size})", icon = Icons.Default.ShoppingCart)
            Spacer(modifier = Modifier.height(8.dp))
            if (supplyRequests.isEmpty()) {
                Text("Sin solicitudes registradas.", style = MaterialTheme.typography.bodySmall, color = Slate600)
            } else {
                supplyRequests.forEachIndexed { idx, r ->
                    if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${r.itemName} (${r.category})", style = MaterialTheme.typography.titleSmall, color = IndigoNavy, modifier = Modifier.weight(1f))
                            val tone = when (r.status) {
                                "comprado_atendido" -> BadgeTone.SUCCESS
                                "solicitado_al_jefe" -> BadgeTone.INFO
                                else -> BadgeTone.WARNING
                            }
                            StatusBadge(r.status.replace("_", " ").uppercase(), tone)
                        }
                        Text("Cantidad: ${r.quantityNote.ifBlank { "-" }} · Urgencia: ${r.urgency} · Solicitó: ${r.requestedByName}", style = MaterialTheme.typography.bodySmall, color = Slate600)
                        if (!isOperario && !isJefe && r.status == "solicitado_operario") {
                            OutlinedButton(onClick = { onAdvanceSupplyRequest(r.id, "solicitado_al_jefe") }) {
                                Text("Escalar al Jefe")
                            }
                        }
                        if (isJefe && r.status != "comprado_atendido") {
                            Button(
                                onClick = { onAdvanceSupplyRequest(r.id, "comprado_atendido") },
                                colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary)
                            ) {
                                Text("Marcar Comprado / Atendido")
                            }
                        }
                    }
                }
            }
        }
    }
}
