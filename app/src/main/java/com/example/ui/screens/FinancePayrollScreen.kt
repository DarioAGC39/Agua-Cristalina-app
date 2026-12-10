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
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AuthUser
import com.example.model.EmployeeDto
import com.example.model.ExpenseDto
import com.example.model.PurchaseDto
import com.example.model.SalaryAdvanceDto
import com.example.model.SalaryPaymentDto
import com.example.model.UserAdminDto
import com.example.model.UserRole
import com.example.ui.components.AguaCard
import com.example.ui.components.BadgeTone
import com.example.ui.components.MonoMoneyText
import com.example.ui.components.NumberInputField
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.IndigoNavy
import com.example.ui.theme.RoseError
import com.example.ui.theme.Slate600
import com.example.util.Formatters

@Composable
fun FinancePayrollScreen(
    user: AuthUser,
    activeMonth: String,
    purchases: List<PurchaseDto>,
    expenses: List<ExpenseDto>,
    employees: List<EmployeeDto>,
    advances: List<SalaryAdvanceDto>,
    salaryPayments: List<SalaryPaymentDto>,
    usersAdmin: List<UserAdminDto>,
    isBusy: Boolean,
    onCreatePurchase: (category: String, item: String, qty: Int, unit: String, totalCost: Long, method: String, supplier: String, notes: String) -> Unit,
    onCreateExpense: (category: String, concept: String, amount: Long, notes: String, deductFromCash: Boolean) -> Unit,
    onCreateEmployee: (fullName: String, position: String, phone: String, monthlySalary: Long, linkedUserId: Long?) -> Unit,
    onCreateAdvance: (employeeId: Long, amount: Long, notes: String, deductFromCash: Boolean) -> Unit,
    onConfirmAdvance: (advanceId: Long) -> Unit,
    onPaySalary: (employeeId: Long, periodMonth: String, notes: String) -> Unit
) {
    val isJefe = user.role == UserRole.JEFE
    val isOperario = user.role == UserRole.OPERARIO

    if (isOperario) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AguaCard {
                SectionHeader(title = "Mis Anticipos de Salario", subtitle = "Historial de anticipos registrados y confirmados", icon = Icons.Default.Payments)
                Spacer(modifier = Modifier.height(8.dp))
                if (advances.isEmpty()) {
                    Text("No tienes anticipos registrados.", style = MaterialTheme.typography.bodySmall, color = Slate600)
                } else {
                    advances.forEachIndexed { idx, a ->
                        if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${a.businessDate} · ${Formatters.formatCOP(a.amount)}", style = MaterialTheme.typography.titleSmall, color = IndigoNavy)
                                Text("Registró: ${a.recordedByName}", style = MaterialTheme.typography.bodySmall, color = Slate600)
                            }
                            StatusBadge(
                                text = a.status.replace("_", " ").uppercase(),
                                tone = when (a.status) {
                                    "confirmado" -> BadgeTone.SUCCESS
                                    "descontado" -> BadgeTone.INFO
                                    else -> BadgeTone.WARNING
                                }
                            )
                        }
                    }
                }
            }
        }
        return
    }

    val tabs = if (isJefe) listOf("Gastos", "Anticipos", "Compras Contado", "Nómina y Empleados") else listOf("Gastos Operativos", "Anticipos")
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title, fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium) }
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (selectedTab) {
                0 -> ExpensesTab(isJefe, expenses, isBusy, onCreateExpense)
                1 -> AdvancesTab(isJefe, employees, advances, isBusy, onCreateAdvance, onConfirmAdvance)
                2 -> if (isJefe) PurchasesTab(activeMonth, purchases, isBusy, onCreatePurchase)
                3 -> if (isJefe) PayrollTab(activeMonth, employees, salaryPayments, usersAdmin, isBusy, onCreateEmployee, onPaySalary)
            }
        }
    }
}

@Composable
private fun ExpensesTab(
    isJefe: Boolean,
    expenses: List<ExpenseDto>,
    isBusy: Boolean,
    onCreateExpense: (String, String, Long, String, Boolean) -> Unit
) {
    var category by remember { mutableStateOf("operacion_otros") }
    var concept by remember { mutableStateOf("") }
    var amountStr by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var deductFromCash by remember { mutableStateOf(!isJefe) }

    AguaCard {
        SectionHeader(title = "Registrar Gasto", icon = Icons.Default.Receipt)
        Spacer(modifier = Modifier.height(8.dp))
        if (isJefe) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("operacion_otros" to "Operativo", "servicios_publicos" to "Servicios", "arriendo" to "Arriendo", "impuestos" to "Impuestos").forEach { (cat, lbl) ->
                    FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(lbl) })
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
        OutlinedTextField(concept, { concept = it }, label = { Text("Concepto del gasto") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))
        NumberInputField(amountStr, { amountStr = it }, "Valor (COP)")
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(notes, { notes = it }, label = { Text("Notas / Soporte") }, modifier = Modifier.fillMaxWidth())
        if (!isJefe) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = deductFromCash, onCheckedChange = { deductFromCash = it })
                Text("Descontar automáticamente de Caja Diaria", style = MaterialTheme.typography.bodySmall)
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = {
                onCreateExpense(category, concept, amountStr.toLongOrNull() ?: 0L, notes, deductFromCash)
                concept = ""
                amountStr = ""
                notes = ""
            },
            enabled = !isBusy && concept.trim().length >= 3 && (amountStr.toLongOrNull() ?: 0L) > 0,
            colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("create_expense_button")
        ) {
            Text("Registrar Gasto", fontWeight = FontWeight.Bold)
        }
    }

    AguaCard {
        SectionHeader(title = "Gastos Registrados (${expenses.size})", icon = Icons.Default.Receipt)
        Spacer(modifier = Modifier.height(8.dp))
        if (expenses.isEmpty()) {
            Text("Sin gastos registrados en este período.", style = MaterialTheme.typography.bodySmall, color = Slate600)
        } else {
            expenses.forEachIndexed { idx, e ->
                if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${e.concept} (${e.category.replace("_", " ")})", style = MaterialTheme.typography.titleSmall, color = IndigoNavy)
                        Text("${e.businessDate} · ${e.recordedByName}", style = MaterialTheme.typography.bodySmall, color = Slate600)
                    }
                    MonoMoneyText(Formatters.formatCOP(e.amount), color = RoseError)
                }
            }
        }
    }
}

@Composable
private fun AdvancesTab(
    isJefe: Boolean,
    employees: List<EmployeeDto>,
    advances: List<SalaryAdvanceDto>,
    isBusy: Boolean,
    onCreateAdvance: (Long, Long, String, Boolean) -> Unit,
    onConfirmAdvance: (Long) -> Unit
) {
    val activeEmps = employees.filter { it.active }
    var selectedEmpId by remember(activeEmps) { mutableStateOf(activeEmps.firstOrNull()?.id) }
    var amountStr by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var deductFromCash by remember { mutableStateOf(true) }

    if (!isJefe) {
        AguaCard {
            SectionHeader(title = "Registrar Anticipo a Empleado", subtitle = "Queda pendiente de confirmación del Jefe", icon = Icons.Default.Payments)
            Spacer(modifier = Modifier.height(8.dp))
            if (activeEmps.isEmpty()) {
                Text("No hay empleados activos registrados (el Jefe los crea en Nómina).", style = MaterialTheme.typography.bodySmall, color = Slate600)
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    activeEmps.forEach { e ->
                        FilterChip(selected = selectedEmpId == e.id, onClick = { selectedEmpId = e.id }, label = { Text(e.fullName.split(" ").first()) })
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                NumberInputField(amountStr, { amountStr = it }, "Valor del anticipo (COP)")
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(notes, { notes = it }, label = { Text("Observaciones") }, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = deductFromCash, onCheckedChange = { deductFromCash = it })
                    Text("Descontar de Caja Diaria", style = MaterialTheme.typography.bodySmall)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        selectedEmpId?.let { id ->
                            onCreateAdvance(id, amountStr.toLongOrNull() ?: 0L, notes, deductFromCash)
                            amountStr = ""
                            notes = ""
                        }
                    },
                    enabled = !isBusy && selectedEmpId != null && (amountStr.toLongOrNull() ?: 0L) > 0,
                    colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Registrar Anticipo", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    AguaCard {
        SectionHeader(title = "Historial de Anticipos (${advances.size})", icon = Icons.Default.Payments)
        Spacer(modifier = Modifier.height(8.dp))
        if (advances.isEmpty()) {
            Text("Sin anticipos registrados.", style = MaterialTheme.typography.bodySmall, color = Slate600)
        } else {
            advances.forEachIndexed { idx, a ->
                if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${a.employeeName} · ${Formatters.formatCOP(a.amount)}", style = MaterialTheme.typography.titleSmall, color = IndigoNavy)
                            Text("${a.businessDate} · Registró: ${a.recordedByName}", style = MaterialTheme.typography.bodySmall, color = Slate600)
                        }
                        StatusBadge(
                            text = a.status.replace("_", " ").uppercase(),
                            tone = when (a.status) {
                                "confirmado" -> BadgeTone.SUCCESS
                                "descontado" -> BadgeTone.INFO
                                else -> BadgeTone.WARNING
                            }
                        )
                    }
                    if (isJefe && a.status == "pendiente_confirmacion") {
                        Button(
                            onClick = { onConfirmAdvance(a.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Confirmar Anticipo")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PurchasesTab(
    activeMonth: String,
    purchases: List<PurchaseDto>,
    isBusy: Boolean,
    onCreatePurchase: (String, String, Int, String, Long, String, String, String) -> Unit
) {
    var category by remember { mutableStateOf("empaque") }
    var itemName by remember { mutableStateOf("") }
    var qtyStr by remember { mutableStateOf("1") }
    var unitLabel by remember { mutableStateOf("unidad") }
    var costStr by remember { mutableStateOf("") }
    var supplier by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AguaCard {
        SectionHeader(title = "Registrar Compra de Contado", subtitle = "Exclusivo Jefe / Propietario", icon = Icons.Default.ShoppingBag)
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("empaque" to "Empaque", "botellones" to "Botellones", "quimicos" to "Químicos", "mantenimiento" to "Mant.").forEach { (cat, lbl) ->
                FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(lbl) })
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(itemName, { itemName = it }, label = { Text("Producto o insumo comprado") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumberInputField(qtyStr, { qtyStr = it }, "Cantidad", modifier = Modifier.weight(1f))
            OutlinedTextField(unitLabel, { unitLabel = it }, label = { Text("Unidad") }, modifier = Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(8.dp))
        NumberInputField(costStr, { costStr = it }, "Costo total (COP)")
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(supplier, { supplier = it }, label = { Text("Proveedor") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(notes, { notes = it }, label = { Text("Notas / Factura") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = {
                onCreatePurchase(category, itemName, qtyStr.toIntOrNull() ?: 1, unitLabel, costStr.toLongOrNull() ?: 0L, "Contado / Efectivo", supplier, notes)
                itemName = ""
                costStr = ""
                supplier = ""
                notes = ""
            },
            enabled = !isBusy && itemName.trim().length >= 2 && (costStr.toLongOrNull() ?: 0L) > 0,
            colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text("Registrar Compra", fontWeight = FontWeight.Bold)
        }
    }

    AguaCard {
        SectionHeader(title = "Compras del Mes ($activeMonth)", icon = Icons.Default.ShoppingBag)
        Spacer(modifier = Modifier.height(8.dp))
        if (purchases.isEmpty()) {
            Text("Sin compras registradas en $activeMonth.", style = MaterialTheme.typography.bodySmall, color = Slate600)
        } else {
            purchases.forEachIndexed { idx, p ->
                if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${p.itemName} (${p.quantity} ${p.unitLabel})", style = MaterialTheme.typography.titleSmall, color = IndigoNavy)
                        Text("${p.businessDate} · ${p.supplier.ifBlank { "Sin proveedor" }}", style = MaterialTheme.typography.bodySmall, color = Slate600)
                    }
                    MonoMoneyText(Formatters.formatCOP(p.totalCost), color = RoseError)
                }
            }
        }
    }
}

@Composable
private fun PayrollTab(
    activeMonth: String,
    employees: List<EmployeeDto>,
    payments: List<SalaryPaymentDto>,
    usersAdmin: List<UserAdminDto>,
    isBusy: Boolean,
    onCreateEmployee: (String, String, String, Long, Long?) -> Unit,
    onPaySalary: (Long, String, String) -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var position by remember { mutableStateOf("Operario de Planta") }
    var phone by remember { mutableStateOf("") }
    var salaryStr by remember { mutableStateOf("") }
    var linkedUserId by remember { mutableStateOf<Long?>(null) }

    var payEmpId by remember(employees) { mutableStateOf(employees.firstOrNull()?.id) }
    var payMonth by remember(activeMonth) { mutableStateOf(activeMonth) }
    var payNotes by remember { mutableStateOf("") }

    AguaCard {
        SectionHeader(title = "Registrar Empleado (Nómina Privada)", icon = Icons.Default.Badge)
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(fullName, { fullName = it }, label = { Text("Nombre completo") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(position, { position = it }, label = { Text("Cargo") }, modifier = Modifier.weight(1f))
            OutlinedTextField(phone, { phone = it }, label = { Text("Teléfono") }, modifier = Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(6.dp))
        NumberInputField(salaryStr, { salaryStr = it }, "Salario base mensual (COP)")
        val operarioUsers = usersAdmin.filter { it.role == UserRole.OPERARIO }
        if (operarioUsers.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text("Vincular usuario operario (para ver sus anticipos):", style = MaterialTheme.typography.labelMedium, color = Slate600)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = linkedUserId == null, onClick = { linkedUserId = null }, label = { Text("Sin vínculo") })
                operarioUsers.forEach { u ->
                    FilterChip(selected = linkedUserId == u.id, onClick = { linkedUserId = u.id }, label = { Text(u.username) })
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = {
                onCreateEmployee(fullName, position, phone, salaryStr.toLongOrNull() ?: 0L, linkedUserId)
                fullName = ""
                phone = ""
                salaryStr = ""
            },
            enabled = !isBusy && fullName.trim().length >= 3 && (salaryStr.toLongOrNull() ?: 0L) > 0,
            colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text("Guardar Empleado", fontWeight = FontWeight.Bold)
        }
    }

    if (employees.isNotEmpty()) {
        AguaCard {
            SectionHeader(title = "Liquidar y Pagar Salario", subtitle = "Descuenta automáticamente los anticipos confirmados", icon = Icons.Default.Payments)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                employees.filter { it.active }.forEach { e ->
                    FilterChip(selected = payEmpId == e.id, onClick = { payEmpId = e.id }, label = { Text(e.fullName.split(" ").first()) })
                }
            }
            val selectedEmp = employees.firstOrNull { it.id == payEmpId }
            selectedEmp?.let { emp ->
                val base = emp.monthlySalary ?: 0L
                val net = maxOf(0L, base - emp.confirmedAdvances)
                Text(
                    "Base: ${Formatters.formatCOP(base)} · Anticipos conf.: ${Formatters.formatCOP(emp.confirmedAdvances)} · Neto a pagar: ${Formatters.formatCOP(net)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = IndigoNavy,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            }
            OutlinedTextField(payMonth, { payMonth = it }, label = { Text("Período mensual (YYYY-MM)") }, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(payNotes, { payNotes = it }, label = { Text("Notas del pago") }, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = {
                    payEmpId?.let { id ->
                        onPaySalary(id, payMonth, payNotes)
                        payNotes = ""
                    }
                },
                enabled = !isBusy && payEmpId != null,
                colors = ButtonDefaults.buttonColors(containerColor = IndigoNavy),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Registrar Pago de Salario", fontWeight = FontWeight.Bold)
            }
        }
    }

    AguaCard {
        SectionHeader(title = "Historial de Pagos de Nómina (${payments.size})", icon = Icons.Default.Payments)
        Spacer(modifier = Modifier.height(8.dp))
        if (payments.isEmpty()) {
            Text("Sin pagos de salarios registrados.", style = MaterialTheme.typography.bodySmall, color = Slate600)
        } else {
            payments.forEachIndexed { idx, p ->
                if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${p.employeeName} · ${p.periodMonth}", style = MaterialTheme.typography.titleSmall, color = IndigoNavy)
                        Text("Base: ${Formatters.formatCOP(p.baseSalary)} · Desc. anticipos: ${Formatters.formatCOP(p.advancesDeducted)}", style = MaterialTheme.typography.bodySmall, color = Slate600)
                    }
                    MonoMoneyText(Formatters.formatCOP(p.netPaid), color = EmeraldOk)
                }
            }
        }
    }
}
