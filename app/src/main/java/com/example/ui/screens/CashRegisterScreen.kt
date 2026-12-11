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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCard
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.model.CashMovementDto
import com.example.model.CashSummaryDto
import com.example.model.UserRole
import com.example.ui.components.AguaCard
import com.example.ui.components.BadgeTone
import com.example.ui.components.DayClosedBanner
import com.example.ui.components.KeyValueRow
import com.example.ui.components.KpiCard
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
fun CashRegisterScreen(
    user: AuthUser,
    cashSummary: CashSummaryDto?,
    isBusy: Boolean,
    onAddMovement: (type: String, concept: String, amount: Long, notes: String) -> Unit,
    onUpdateMovement: (movementId: Long, type: String, concept: String, amount: Long, notes: String) -> Unit = { _, _, _, _, _ -> },
    onCloseCash: (countedCash: Long, notes: String) -> Unit
) {
    if (cashSummary == null) return
    val isJefe = user.role == UserRole.JEFE
    val locked = cashSummary.dayClosed
    var editTargetMovement by remember { mutableStateOf<CashMovementDto?>(null) }

    var movType by remember { mutableStateOf("gasto") }
    var concept by remember { mutableStateOf("") }
    var amountStr by remember { mutableStateOf("") }
    var movNotes by remember { mutableStateOf("") }

    var countedStr by remember(
        cashSummary.businessDate,
        cashSummary.countedCash,
        if (cashSummary.countedCash == null) cashSummary.expectedCash else 0L
    ) {
        mutableStateOf((cashSummary.countedCash ?: cashSummary.expectedCash).toString())
    }
    var closeNotes by remember(cashSummary.businessDate, cashSummary.notes) { mutableStateOf(cashSummary.notes) }

    val countedPreview = countedStr.toLongOrNull() ?: 0L
    val diffPreview = countedPreview - cashSummary.expectedCash
    val surplusPreview = countedPreview - cashSummary.nextDayBase

    editTargetMovement?.let { mov ->
        EditCashMovementDialog(
            movement = mov,
            onDismiss = { editTargetMovement = null },
            onConfirm = { type, conceptVal, amt, notesVal ->
                onUpdateMovement(mov.id, type, conceptVal, amt, notesVal)
                editTargetMovement = null
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (isJefe) {
            ReadOnlyBossBanner("El Jefe visualiza la caja diaria y el arqueo; los movimientos y cierre de caja los realiza el Administrador.")
        }
        if (locked) {
            DayClosedBanner(cashSummary.businessDate)
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiCard(
                label = "Efectivo Esperado",
                value = Formatters.formatCOP(cashSummary.expectedCash),
                caption = "Estado caja: ${cashSummary.status.uppercase()}",
                icon = Icons.Default.AccountBalanceWallet,
                modifier = Modifier.weight(1f)
            )
            KpiCard(
                label = "Sobrante Empresa",
                value = Formatters.formatCOP(cashSummary.surplusToCompany),
                caption = "Base sig. día: ${Formatters.formatCOP(cashSummary.nextDayBase)}",
                accentColor = EmeraldOk,
                modifier = Modifier.weight(1f)
            )
        }

        AguaCard {
            SectionHeader(title = "Desglose de Caja (${cashSummary.businessDate})", icon = Icons.Default.AccountBalanceWallet)
            Spacer(modifier = Modifier.height(8.dp))
            KeyValueRow("(+) Base Inicial", Formatters.formatCOP(cashSummary.openingBase))
            KeyValueRow("(+) Venta Directa en Planta", Formatters.formatCOP(cashSummary.directSalesCash), EmeraldOk)
            KeyValueRow("(+) Efectivo Domiciliarios", Formatters.formatCOP(cashSummary.driverCashDelivered), EmeraldOk)
            KeyValueRow("(+) Ingresos Manuales", Formatters.formatCOP(cashSummary.manualIncome), EmeraldOk)
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            KeyValueRow("(-) Gastos", "-${Formatters.formatCOP(cashSummary.expensesTotal)}", RoseError)
            KeyValueRow("(-) Retiros", "-${Formatters.formatCOP(cashSummary.withdrawalsTotal)}", RoseError)
            KeyValueRow("(-) Anticipos desde Caja", "-${Formatters.formatCOP(cashSummary.advancesTotal)}", RoseError)
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            KeyValueRow("(=) Efectivo Esperado", Formatters.formatCOP(cashSummary.expectedCash), IndigoNavy, bold = true)
            if (cashSummary.countedCash != null) {
                KeyValueRow("Efectivo Contado (Arqueo)", Formatters.formatCOP(cashSummary.countedCash), IndigoNavy)
                KeyValueRow("Diferencia", Formatters.formatCOP(cashSummary.difference), if ((cashSummary.difference ?: 0L) == 0L) EmeraldOk else RoseError)
            }
        }

        if (!isJefe && !locked) {
            AguaCard {
                SectionHeader(title = "Registrar Movimiento de Caja", icon = Icons.Default.AddCard)
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ingreso" to "Ingreso", "gasto" to "Gasto", "retiro" to "Retiro", "anticipo" to "Anticipo").forEach { (t, lbl) ->
                        FilterChip(selected = movType == t, onClick = { movType = t }, label = { Text(lbl) })
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(concept, { concept = it }, label = { Text("Concepto") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                NumberInputField(amountStr, { amountStr = it }, "Valor (COP)")
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(movNotes, { movNotes = it }, label = { Text("Notas") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        onAddMovement(movType, concept, amountStr.toLongOrNull() ?: 0L, movNotes)
                        concept = ""
                        amountStr = ""
                        movNotes = ""
                    },
                    enabled = !isBusy && concept.trim().length >= 3 && (amountStr.toLongOrNull() ?: 0L) > 0,
                    colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_cash_movement_button")
                ) {
                    Text("Guardar Movimiento", fontWeight = FontWeight.Bold)
                }
            }

            AguaCard {
                SectionHeader(title = "Arqueo y Cierre de Caja", subtitle = "Se reserva base de ${Formatters.formatCOP(cashSummary.nextDayBase)} para el día siguiente", icon = Icons.Default.LockClock)
                Spacer(modifier = Modifier.height(8.dp))
                NumberInputField(countedStr, { countedStr = it }, "Efectivo físico contado (COP)")
                Spacer(modifier = Modifier.height(6.dp))
                KeyValueRow("Diferencia vs esperado", Formatters.formatCOP(diffPreview), if (diffPreview == 0L) EmeraldOk else RoseError)
                KeyValueRow("Sobrante a entregar a empresa", Formatters.formatCOP(surplusPreview), IndigoNavy, bold = true)
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(closeNotes, { closeNotes = it }, label = { Text("Notas del arqueo") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { onCloseCash(countedPreview, closeNotes) },
                    enabled = !isBusy && countedStr.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = IndigoNavy),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("close_cash_button")
                ) {
                    Text("Cerrar Caja del Día", fontWeight = FontWeight.Bold)
                }
            }
        }

        AguaCard {
            SectionHeader(title = "Movimientos de la Jornada (${cashSummary.movements.size})", icon = Icons.Default.History)
            Spacer(modifier = Modifier.height(8.dp))
            if (cashSummary.movements.isEmpty()) {
                Text("Sin movimientos registrados en caja hoy.", style = MaterialTheme.typography.bodySmall, color = Slate600)
            } else {
                cashSummary.movements.forEachIndexed { idx, m ->
                    if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                StatusBadge(m.movementType.uppercase(), if (m.movementType == "ingreso") BadgeTone.SUCCESS else BadgeTone.WARNING)
                                Text(m.concept, style = MaterialTheme.typography.titleSmall, color = IndigoNavy)
                            }
                            Text("${m.recordedByName} · ${Formatters.shortTime(m.createdAt)}", style = MaterialTheme.typography.bodySmall, color = Slate600)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            MonoMoneyText(
                                text = if (m.movementType == "ingreso") "+${Formatters.formatCOP(m.amount)}" else "-${Formatters.formatCOP(m.amount)}",
                                color = if (m.movementType == "ingreso") EmeraldOk else RoseError
                            )
                            if (!isJefe && !locked && m.recordedBy == user.id) {
                                IconButton(
                                    onClick = { editTargetMovement = m },
                                    modifier = Modifier.testTag("edit_cash_movement_btn_${m.id}")
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Editar movimiento #${m.id}", tint = CyanPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditCashMovementDialog(
    movement: CashMovementDto,
    onDismiss: () -> Unit,
    onConfirm: (type: String, concept: String, amount: Long, notes: String) -> Unit
) {
    var movType by remember(movement.id) { mutableStateOf(movement.movementType) }
    var concept by remember(movement.id) { mutableStateOf(movement.concept) }
    var amountStr by remember(movement.id) { mutableStateOf(movement.amount.toString()) }
    var notes by remember(movement.id) { mutableStateOf(movement.notes) }

    val amount = amountStr.toLongOrNull() ?: 0L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar Movimiento #${movement.id}", color = IndigoNavy, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ingreso" to "Ingreso", "gasto" to "Gasto", "retiro" to "Retiro", "anticipo" to "Anticipo").forEach { (t, lbl) ->
                        FilterChip(selected = movType == t, onClick = { movType = t }, label = { Text(lbl) })
                    }
                }
                OutlinedTextField(concept, { concept = it }, label = { Text("Concepto") }, modifier = Modifier.fillMaxWidth())
                NumberInputField(amountStr, { amountStr = it }, "Valor (COP)")
                OutlinedTextField(notes, { notes = it }, label = { Text("Notas") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(movType, concept, amount, notes) },
                enabled = concept.trim().length >= 3 && amount > 0L,
                colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
                modifier = Modifier.testTag("confirm_edit_cash_movement_btn")
            ) {
                Text("Guardar Cambios")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
