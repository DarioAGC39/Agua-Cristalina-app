package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ContractProductCode
import com.example.model.DriverContractDto
import com.example.model.PartnerCompanyDto
import com.example.model.PartnerCompanyMonthlyRowDto
import com.example.ui.components.AguaCard
import com.example.ui.components.BadgeTone
import com.example.ui.components.KeyValueRow
import com.example.ui.components.NumberInputField
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.theme.CyanDark
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.IndigoNavy
import com.example.ui.theme.Slate600
import com.example.util.Formatters

@Composable
fun PartnerAgreementsSubTab(
    isJefe: Boolean,
    activeMonth: String,
    companies: List<PartnerCompanyDto>,
    monthlyRows: List<PartnerCompanyMonthlyRowDto>,
    monthlyContracts: List<DriverContractDto>,
    isBusy: Boolean,
    onCreateCompany: (name: String, nit: String, contact: String, phone: String, address: String, notes: String) -> Unit,
    onUpdateTariff: (companyId: Long, code: ContractProductCode, companyPrice: Long, driverCommission: Long) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var nit by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    var editingCompany by remember { mutableStateOf<PartnerCompanyDto?>(null) }

    editingCompany?.let { comp ->
        var selectedCode by remember { mutableStateOf(ContractProductCode.BOTELLON_AGUA) }
        val currentTariff = comp.tariffs.firstOrNull { it.productCode == selectedCode }
        var compPrice by remember(comp.id, selectedCode) { mutableStateOf((currentTariff?.companyUnitPrice ?: 5000L).toString()) }
        var commPrice by remember(comp.id, selectedCode) { mutableStateOf((currentTariff?.driverCommissionUnit ?: 0L).toString()) }

        AlertDialog(
            onDismissRequest = { editingCompany = null },
            title = { Text("Tarifas Convenio: ${comp.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    comp.tariffs.forEach { t ->
                        TextButton(
                            onClick = {
                                selectedCode = t.productCode
                                compPrice = t.companyUnitPrice.toString()
                                commPrice = t.driverCommissionUnit.toString()
                            }
                        ) {
                            Text(
                                "${if (selectedCode == t.productCode) "▶ " else ""}${t.productName}: Emp ${Formatters.formatCOP(t.companyUnitPrice)} / Com ${Formatters.formatCOP(t.driverCommissionUnit)}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    NumberInputField(compPrice, { compPrice = it }, "Tarifa facturada a empresa (COP)")
                    NumberInputField(commPrice, { commPrice = it }, "Comisión pagada al domiciliario (COP)")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateTariff(
                            comp.id,
                            selectedCode,
                            compPrice.toLongOrNull() ?: 0L,
                            commPrice.toLongOrNull() ?: 0L
                        )
                        editingCompany = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary)
                ) {
                    Text("Guardar Tarifa")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingCompany = null }) { Text("Cerrar") }
            }
        )
    }

    if (isJefe) {
        AguaCard {
            SectionHeader(title = "Registrar Empresa con Convenio", icon = Icons.Default.AddBusiness)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(name, { name = it }, label = { Text("Nombre / Razón social") }, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(nit, { nit = it }, label = { Text("NIT") }, modifier = Modifier.weight(1f))
                OutlinedTextField(phone, { phone = it }, label = { Text("Teléfono") }, modifier = Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(contact, { contact = it }, label = { Text("Contacto") }, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(address, { address = it }, label = { Text("Dirección") }, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(notes, { notes = it }, label = { Text("Notas / Condiciones") }, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = {
                    onCreateCompany(name, nit, contact, phone, address, notes)
                    name = ""
                    nit = ""
                    contact = ""
                    phone = ""
                    address = ""
                    notes = ""
                },
                enabled = !isBusy && name.trim().length >= 2,
                colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Crear Empresa Convenio", fontWeight = FontWeight.Bold)
            }
        }
    }

    AguaCard {
        SectionHeader(title = "Empresas Convenio (${companies.size})", icon = Icons.Default.Business)
        Spacer(modifier = Modifier.height(8.dp))
        if (companies.isEmpty()) {
            Text("No hay empresas con convenio registradas.", style = MaterialTheme.typography.bodySmall, color = Slate600)
        } else {
            companies.forEachIndexed { idx, c ->
                if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(c.name, style = MaterialTheme.typography.titleSmall, color = IndigoNavy)
                            Text("NIT: ${c.nit.ifBlank { "-" }} · Tel: ${c.phone.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall, color = Slate600)
                        }
                        StatusBadge(if (c.active) "ACTIVA" else "INACTIVA", if (c.active) BadgeTone.SUCCESS else BadgeTone.NEUTRAL)
                    }
                    c.tariffs.forEach { t ->
                        KeyValueRow(t.productName, "Emp ${Formatters.formatCOP(t.companyUnitPrice)} · Com ${Formatters.formatCOP(t.driverCommissionUnit)}")
                    }
                    if (isJefe) {
                        OutlinedButton(
                            onClick = { editingCompany = c },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Configurar Tarifas de Convenio")
                        }
                    }
                }
            }
        }
    }

    if (isJefe) {
        AguaCard {
            SectionHeader(title = "Facturación Mensual Convenios ($activeMonth)", icon = Icons.Default.Receipt)
            Spacer(modifier = Modifier.height(8.dp))
            if (monthlyRows.isEmpty()) {
                Text("Sin facturación de convenios en $activeMonth.", style = MaterialTheme.typography.bodySmall, color = Slate600)
            } else {
                monthlyRows.forEachIndexed { idx, r ->
                    if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    KeyValueRow(
                        label = "${r.companyName} (${r.contractsCount} vales · ${r.totalUnits} uds)",
                        value = Formatters.formatCOP(r.totalCompanyAmount),
                        valueColor = CyanDark,
                        bold = true
                    )
                }
            }
            if (monthlyContracts.isNotEmpty()) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Text("Detalle de Vales ($activeMonth): ${monthlyContracts.size}", style = MaterialTheme.typography.labelLarge, color = IndigoNavy)
            }
        }
    }
}
