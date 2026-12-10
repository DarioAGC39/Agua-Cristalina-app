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
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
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
import com.example.model.ClosingHistoryItemDto
import com.example.model.DailyClosingSummaryDto
import com.example.model.UserRole
import com.example.ui.components.AguaCard
import com.example.ui.components.BadgeTone
import com.example.ui.components.KeyValueRow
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
fun DailyClosingScreen(
    user: AuthUser,
    summary: DailyClosingSummaryDto?,
    history: List<ClosingHistoryItemDto>,
    isBusy: Boolean,
    onConfirmClosing: (notes: String) -> Unit,
    onAuthorizeCorrection: (reason: String, reopenDay: Boolean) -> Unit
) {
    if (summary == null) return
    val isJefe = user.role == UserRole.JEFE
    val isClosed = summary.status == "cerrado"

    var closingNotes by remember(summary.businessDate, summary.notes) { mutableStateOf(summary.notes) }
    var corrReason by remember { mutableStateOf("") }
    var reopenDay by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (isJefe) {
            ReadOnlyBossBanner("El Jefe visualiza el cierre diario y puede autorizar correcciones o reaperturas justificadas.")
        }

        AguaCard {
            SectionHeader(
                title = "Cierre Diario (${summary.businessDate})",
                subtitle = summary.closedByName?.let { "Cerrado por $it" } ?: "Jornada en curso",
                icon = if (isClosed) Icons.Default.Lock else Icons.Default.CheckCircle,
                trailing = {
                    StatusBadge(
                        text = if (isClosed) "CERRADO" else "ABIERTO",
                        tone = if (isClosed) BadgeTone.WARNING else BadgeTone.SUCCESS
                    )
                }
            )
            Spacer(modifier = Modifier.height(10.dp))
            KeyValueRow("Conteos Físicos Confirmados", if (summary.physicalCountsConfirmed) "SÍ (Completo)" else "PENDIENTE", if (summary.physicalCountsConfirmed) EmeraldOk else RoseError)
            KeyValueRow("Discrepancia en Inventario", if (summary.hasInventoryDiscrepancy) "SÍ (Revisar obs.)" else "Sin diferencia")
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            summary.closingBalances.forEach { b ->
                KeyValueRow(
                    label = b.productName,
                    value = "Sist: ${b.systemStock} · Fís: ${b.physicalStock ?: "-"} (${b.countStatus})"
                )
            }
        }

        AguaCard {
            SectionHeader(title = "Resumen Financiero y Operativo del Día", icon = Icons.Default.Receipt)
            Spacer(modifier = Modifier.height(8.dp))
            KeyValueRow("Ventas Directas Planta", Formatters.formatCOP(summary.directSalesTotal))
            KeyValueRow("Domiciliarios Neto Productos", Formatters.formatCOP(summary.driversCompanyTotal))
            KeyValueRow("Convenios Empresariales (${summary.contractsCount})", Formatters.formatCOP(summary.contractsCompanyTotal))
            KeyValueRow("Comisión Dom. Convenios", Formatters.formatCOP(summary.contractsDriverCommission))
            KeyValueRow("Alquiler de Motos", Formatters.formatCOP(summary.driversMotoTotal))
            KeyValueRow("Efectivo Entregado Domiciliarios", Formatters.formatCOP(summary.driversCashDelivered), EmeraldOk, bold = true)
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            KeyValueRow("Caja Contada (Arqueo)", Formatters.formatCOP(summary.cashCounted))
            KeyValueRow("Base Próximo Día", Formatters.formatCOP(summary.cashNextBase))
            KeyValueRow("Sobrante / Entrega Empresa", Formatters.formatCOP(summary.cashSurplus), IndigoNavy, bold = true)
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            KeyValueRow("Bandas Usadas Hoy", "${summary.bandasUsed ?: 0} uds")
            KeyValueRow("Tapas Finales Hoy", "${summary.tapasFinal ?: 0} uds")
            KeyValueRow("Gastos Operativos", Formatters.formatCOP(summary.expensesTotal))
            KeyValueRow("Anticipos Registrados", Formatters.formatCOP(summary.advancesTotal))
        }

        if (!isJefe && !isClosed) {
            AguaCard {
                SectionHeader(title = "Confirmar Cierre Definitivo", icon = Icons.Default.Lock)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = closingNotes,
                    onValueChange = { closingNotes = it },
                    label = { Text("Observaciones de cierre diario") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { onConfirmClosing(closingNotes) },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("confirm_daily_closing_button")
                ) {
                    Text("Confirmar y Cerrar Jornada", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (isJefe && isClosed) {
            AguaCard {
                SectionHeader(title = "Corrección Autorizada por Jefe", icon = Icons.Default.AdminPanelSettings)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = corrReason,
                    onValueChange = { corrReason = it },
                    label = { Text("Justificación detallada (mínimo 8 caracteres)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = reopenDay, onCheckedChange = { reopenDay = it })
                    Text("Reabrir jornada para permitir correcciones", style = MaterialTheme.typography.bodySmall)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        onAuthorizeCorrection(corrReason, reopenDay)
                        corrReason = ""
                    },
                    enabled = !isBusy && corrReason.trim().length >= 8,
                    colors = ButtonDefaults.buttonColors(containerColor = IndigoNavy),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("authorize_closing_correction_button")
                ) {
                    Text("Autorizar Corrección", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (summary.corrections.isNotEmpty()) {
            AguaCard {
                SectionHeader(title = "Correcciones Autorizadas en Esta Fecha", icon = Icons.Default.History)
                Spacer(modifier = Modifier.height(6.dp))
                summary.corrections.forEach { c ->
                    Text("• ${c.correctedByName} (${Formatters.shortDateTime(c.createdAt)}): ${c.reason}", style = MaterialTheme.typography.bodySmall, color = Slate600)
                }
            }
        }

        AguaCard {
            SectionHeader(title = "Historial de Cierres Recientes", icon = Icons.Default.History)
            Spacer(modifier = Modifier.height(8.dp))
            if (history.isEmpty()) {
                Text("No hay cierres registrados aún.", style = MaterialTheme.typography.bodySmall, color = Slate600)
            } else {
                history.forEachIndexed { idx, h ->
                    if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(h.businessDate, style = MaterialTheme.typography.titleSmall, color = IndigoNavy)
                            Text("${h.closedByName ?: "-"} · ${Formatters.shortDateTime(h.closedAt)}", style = MaterialTheme.typography.bodySmall, color = Slate600)
                        }
                        StatusBadge(h.status.uppercase(), if (h.status == "cerrado") BadgeTone.WARNING else BadgeTone.INFO)
                    }
                }
            }
        }
    }
}
