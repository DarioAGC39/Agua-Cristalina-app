package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.model.ActivityLogDto
import com.example.model.AuthUser
import com.example.model.CustomerDto
import com.example.model.DriverDto
import com.example.model.EmployeeDto
import com.example.model.PasswordResetTokenDto
import com.example.model.PermissionKey
import com.example.model.ROLE_DEFAULT_PERMISSIONS
import com.example.model.ReportSummaryDto
import com.example.model.UserAdminDto
import com.example.model.UserRole
import com.example.ui.components.AguaCard
import com.example.ui.components.BadgeTone
import com.example.ui.components.InfoBanner
import com.example.ui.components.KeyValueRow
import com.example.ui.components.KpiCard
import com.example.ui.components.NumberInputField
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.theme.CyanDark
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldBg
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.IndigoNavy
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.RoseError
import com.example.ui.theme.Slate600
import com.example.util.Formatters

@Composable
fun ReportsAuditScreen(
    user: AuthUser,
    reportPeriod: String,
    reportSummary: ReportSummaryDto?,
    auditLogs: List<ActivityLogDto>,
    usersAdmin: List<UserAdminDto>,
    drivers: List<DriverDto>,
    customers: List<CustomerDto> = emptyList(),
    employees: List<EmployeeDto> = emptyList(),
    lastResetToken: PasswordResetTokenDto?,
    isBusy: Boolean,
    onSelectReportPeriod: (String) -> Unit,
    onCreateUser: (
        fullName: String,
        username: String,
        password: String,
        role: UserRole,
        permissions: Set<PermissionKey>,
        linkDriverId: Long?,
        createDriverProfile: Boolean,
        driverDoc: String,
        driverPhone: String,
        driverPlate: String,
        driverMotoRate: Long?,
        clientPhone: String,
        clientAddress: String,
        clientNeighborhood: String
    ) -> Unit,
    onUpdateUserAccount: (
        targetId: Long,
        fullName: String,
        username: String,
        role: UserRole,
        permissions: Set<PermissionKey>,
        active: Boolean,
        newPassword: String?,
        driverDoc: String?,
        driverPhone: String?,
        driverPlate: String?,
        driverMotoRate: Long?,
        updateDriverMotoRate: Boolean,
        clientPhone: String?,
        clientAddress: String?,
        clientNeighborhood: String?,
        clientNotes: String?,
        employeePosition: String?,
        employeePhone: String?,
        employeeSalary: Long?
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
    onDeleteUserAccount: (targetId: Long) -> Unit = {},
    onToggleUserActive: (targetId: Long, active: Boolean) -> Unit,
    onGenerateRecoveryToken: (targetUserId: Long) -> Unit,
    onClearResetToken: () -> Unit
) {
    val isJefe = user.role == UserRole.JEFE
    val tabs = if (isJefe) {
        listOf("Reportes Financieros", "Bitácora de Auditoría", "Equipo y Permisos", "Cuentas de Clientes")
    } else {
        listOf("Bitácora de Actividad")
    }
    var selectedTab by remember { mutableIntStateOf(0) }

    var detailTargetUser by remember { mutableStateOf<UserAdminDto?>(null) }
    var editTargetUser by remember { mutableStateOf<UserAdminDto?>(null) }
    var deleteTargetUser by remember { mutableStateOf<UserAdminDto?>(null) }

    val driverByUserId = remember(drivers) { drivers.filter { it.linkedUserId != null }.associateBy { it.linkedUserId!! } }
    val customerByUserId = remember(customers) { customers.filter { it.linkedUserId != null }.associateBy { it.linkedUserId!! } }
    val employeeByUserId = remember(employees) { employees.filter { it.linkedUserId != null }.associateBy { it.linkedUserId!! } }

    val staffUsers = remember(usersAdmin) { usersAdmin.filter { it.role != UserRole.CLIENTE } }
    val clientUsers = remember(usersAdmin) { usersAdmin.filter { it.role == UserRole.CLIENTE } }

    detailTargetUser?.let { target ->
        AccountDetailDialog(
            user = target,
            linkedDriver = driverByUserId[target.id],
            linkedCustomer = customerByUserId[target.id],
            linkedEmployee = employeeByUserId[target.id],
            onDismiss = { detailTargetUser = null }
        )
    }

    editTargetUser?.let { target ->
        EditAccountDialog(
            currentUserId = user.id,
            user = target,
            linkedDriver = driverByUserId[target.id],
            linkedCustomer = customerByUserId[target.id],
            linkedEmployee = employeeByUserId[target.id],
            onDismiss = { editTargetUser = null },
            onSave = { fullName, username, role, permissions, active, newPassword, dDoc, dPhone, dPlate, dRate, updateDRate, cPhone, cAddr, cNeigh, cNotes, ePos, ePhone, eSal ->
                onUpdateUserAccount(
                    target.id,
                    fullName,
                    username,
                    role,
                    permissions,
                    active,
                    newPassword,
                    dDoc,
                    dPhone,
                    dPlate,
                    dRate,
                    updateDRate,
                    cPhone,
                    cAddr,
                    cNeigh,
                    cNotes,
                    ePos,
                    ePhone,
                    eSal
                )
                editTargetUser = null
            }
        )
    }

    deleteTargetUser?.let { target ->
        DeleteAccountConfirmDialog(
            title = "Eliminar Cuenta",
            accountName = "${target.fullName} (@${target.username} · ${target.role.label})",
            detailText = "Se revocará permanentemente el acceso de esta cuenta al sistema. Los registros históricos de ventas o viajes se mantendrán intactos.",
            onDismiss = { deleteTargetUser = null },
            onConfirm = {
                onDeleteUserAccount(target.id)
                deleteTargetUser = null
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (tabs.size > 1) {
            ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(title, fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium) },
                        modifier = Modifier.testTag("reports_tab_$idx")
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!isJefe) {
                AuditLogSection(auditLogs)
            } else {
                when (selectedTab) {
                    0 -> ReportsSection(reportPeriod, reportSummary, onSelectReportPeriod)
                    1 -> AuditLogSection(auditLogs)
                    2 -> UsersManagementSection(
                        currentUser = user,
                        users = staffUsers,
                        drivers = drivers,
                        lastToken = lastResetToken,
                        isBusy = isBusy,
                        onCreateUser = onCreateUser,
                        onViewUser = { detailTargetUser = it },
                        onEditUser = { editTargetUser = it },
                        onToggleUserActive = onToggleUserActive,
                        onDeleteUser = { deleteTargetUser = it },
                        onGenerateToken = onGenerateRecoveryToken,
                        onClearToken = onClearResetToken
                    )
                    3 -> ClientAccountsManagementSection(
                        clientUsers = clientUsers,
                        customers = customers,
                        lastToken = lastResetToken,
                        isBusy = isBusy,
                        onCreateClientAccount = { name, uname, pass, phone, addr, neigh ->
                            onCreateUser(
                                name,
                                uname,
                                pass,
                                UserRole.CLIENTE,
                                emptySet(),
                                null,
                                false,
                                "",
                                "",
                                "",
                                null,
                                phone,
                                addr,
                                neigh
                            )
                        },
                        onViewUser = { detailTargetUser = it },
                        onEditUser = { editTargetUser = it },
                        onToggleUserActive = onToggleUserActive,
                        onDeleteUser = { deleteTargetUser = it },
                        onGenerateToken = onGenerateRecoveryToken,
                        onClearToken = onClearResetToken
                    )
                }
            }
        }
    }
}

@Composable
private fun ReportsSection(
    period: String,
    summary: ReportSummaryDto?,
    onSelectPeriod: (String) -> Unit
) {
    AguaCard {
        SectionHeader(title = "Reportes Financieros Consolidados", subtitle = "Visión exclusiva del Jefe", icon = Icons.Default.Assessment)
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("daily" to "Diario", "weekly" to "Semanal", "monthly" to "Mensual", "annual" to "Anual").forEach { (p, lbl) ->
                FilterChip(selected = period == p, onClick = { onSelectPeriod(p) }, label = { Text(lbl) })
            }
        }
        summary?.let { s ->
            Spacer(modifier = Modifier.height(10.dp))
            Text("Rango: ${s.startDate} al ${s.endDate}", style = MaterialTheme.typography.bodySmall, color = Slate600)
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiCard("Ingresos Totales", Formatters.formatCOP(s.totalIncome), modifier = Modifier.weight(1f))
                KpiCard(
                    label = "Utilidad Estimada",
                    value = Formatters.formatCOP(s.estimatedProfit),
                    accentColor = if (s.estimatedProfit >= 0) EmeraldOk else RoseError,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            KeyValueRow("Ventas Directas", Formatters.formatCOP(s.directSalesTotal))
            KeyValueRow("Domiciliarios Efectivo", Formatters.formatCOP(s.driversProductsTotal))
            KeyValueRow("Convenios Empresariales", Formatters.formatCOP(s.contractsTotal), CyanDark)
            KeyValueRow("Alquiler de Motos", Formatters.formatCOP(s.motoRentalTotal))
            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
            KeyValueRow("Compras Contado", "-${Formatters.formatCOP(s.purchasesTotal)}", RoseError)
            KeyValueRow("Gastos", "-${Formatters.formatCOP(s.expensesTotal)}", RoseError)
            KeyValueRow("Nómina", "-${Formatters.formatCOP(s.payrollTotal)}", RoseError)
        }
    }

    summary?.let { s ->
        if (s.breakdown.isNotEmpty()) {
            AguaCard {
                SectionHeader(title = "Desglose por Fecha", icon = Icons.Default.History)
                Spacer(modifier = Modifier.height(8.dp))
                s.breakdown.forEachIndexed { idx, row ->
                    if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    Text(row.date, style = MaterialTheme.typography.titleSmall, color = IndigoNavy)
                    KeyValueRow("Ingresos día", Formatters.formatCOP(row.directSales + row.driversCompany + row.contractsTotal + row.motoRental), EmeraldOk)
                    KeyValueRow("Egresos día", Formatters.formatCOP(row.purchases + row.expenses), RoseError)
                }
            }
        }
    }
}

@Composable
private fun AuditLogSection(logs: List<ActivityLogDto>) {
    AguaCard {
        SectionHeader(title = "Bitácora de Auditoría (${logs.size})", icon = Icons.Default.History)
        Spacer(modifier = Modifier.height(8.dp))
        if (logs.isEmpty()) {
            Text("Sin eventos registrados en la bitácora.", style = MaterialTheme.typography.bodySmall, color = Slate600)
        } else {
            logs.forEachIndexed { idx, l ->
                if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(l.actionType.replace("_", " ").uppercase(), style = MaterialTheme.typography.labelSmall, color = CyanDark, fontWeight = FontWeight.Bold)
                        Text(Formatters.shortDateTime(l.createdAt), style = MaterialTheme.typography.labelSmall, color = Slate600)
                    }
                    Text(l.summary, style = MaterialTheme.typography.bodySmall, color = IndigoNavy)
                    Text("${l.userName} (${l.userRole}) · Jornada ${l.businessDate}", style = MaterialTheme.typography.labelSmall, color = Slate600)
                }
            }
        }
    }
}

@Composable
private fun UsersManagementSection(
    currentUser: AuthUser,
    users: List<UserAdminDto>,
    drivers: List<DriverDto>,
    lastToken: PasswordResetTokenDto?,
    isBusy: Boolean,
    onCreateUser: (String, String, String, UserRole, Set<PermissionKey>, Long?, Boolean, String, String, String, Long?, String, String, String) -> Unit,
    onViewUser: (UserAdminDto) -> Unit,
    onEditUser: (UserAdminDto) -> Unit,
    onToggleUserActive: (Long, Boolean) -> Unit,
    onDeleteUser: (UserAdminDto) -> Unit,
    onGenerateToken: (Long) -> Unit,
    onClearToken: () -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var selectedRole by remember { mutableStateOf(UserRole.ADMIN_SEMANA) }

    val unlinkedDrivers = remember(drivers) { drivers.filter { it.linkedUserId == null } }
    var driverMode by remember { mutableStateOf("new") } // "new", "link"
    val effectiveDriverMode = if (driverMode == "link" && unlinkedDrivers.isNotEmpty()) "link" else "new"
    var linkDriverId by remember(unlinkedDrivers) { mutableStateOf(unlinkedDrivers.firstOrNull()?.id) }
    var driverDoc by remember { mutableStateOf("") }
    var driverPhone by remember { mutableStateOf("") }
    var driverPlate by remember { mutableStateOf("") }
    var driverMotoRate by remember { mutableStateOf("") }

    var clientPhone by remember { mutableStateOf("") }
    var clientAddress by remember { mutableStateOf("") }
    var clientNeighborhood by remember { mutableStateOf("") }

    lastToken?.let { tok ->
        InfoBanner(
            text = "Código de recuperación para @${tok.username}: ${tok.token} (vigencia 15 min). Compártalo con el usuario para restablecer su contraseña en la pantalla de Login.",
            icon = Icons.Default.Key,
            bgColor = EmeraldBg,
            fgColor = EmeraldOk
        )
        OutlinedButton(onClick = onClearToken, modifier = Modifier.fillMaxWidth()) {
            Text("Ocultar Código Generado")
        }
    }

    AguaCard {
        SectionHeader(title = "Crear Nuevo Usuario del Sistema", icon = Icons.Default.PersonAdd)
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(fullName, { fullName = it }, label = { Text("Nombre completo") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(username, { username = it }, label = { Text("Usuario (ej: admin1)") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Contraseña inicial (mín. 8 caracteres)") },
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { showPassword = !showPassword }) {
                    Icon(
                        imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = "Mostrar contraseña"
                    )
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text("Rol asignado:", style = MaterialTheme.typography.labelLarge, color = IndigoNavy)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(UserRole.ADMIN_SEMANA, UserRole.ADMIN_DOMINGO, UserRole.OPERARIO, UserRole.DOMICILIARIO).forEach { r ->
                FilterChip(
                    selected = selectedRole == r,
                    onClick = { selectedRole = r },
                    label = {
                        Text(
                            when (r) {
                                UserRole.ADMIN_SEMANA -> "Admin Sem."
                                UserRole.ADMIN_DOMINGO -> "Admin Dom."
                                UserRole.OPERARIO -> "Operario"
                                else -> "Domic."
                            }
                        )
                    }
                )
            }
        }

        if (selectedRole == UserRole.DOMICILIARIO) {
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))
            Text("Perfil de Domiciliario:", style = MaterialTheme.typography.labelLarge, color = IndigoNavy)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = effectiveDriverMode == "new",
                    onClick = { driverMode = "new" },
                    label = { Text("Crear perfil nuevo") }
                )
                if (unlinkedDrivers.isNotEmpty()) {
                    FilterChip(
                        selected = effectiveDriverMode == "link",
                        onClick = { driverMode = "link" },
                        label = { Text("Vincular existente") }
                    )
                }
            }
            if (effectiveDriverMode == "new") {
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(driverDoc, { driverDoc = it }, label = { Text("Cédula") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(driverPhone, { driverPhone = it }, label = { Text("Teléfono") }, modifier = Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(driverPlate, { driverPlate = it }, label = { Text("Placa Moto") }, modifier = Modifier.weight(1f))
                    NumberInputField(driverMotoRate, { driverMotoRate = it }, "Alquiler moto (opc.)", modifier = Modifier.weight(1f))
                }
            } else if (effectiveDriverMode == "link" && unlinkedDrivers.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    unlinkedDrivers.forEach { d ->
                        FilterChip(
                            selected = linkDriverId == d.id,
                            onClick = {
                                linkDriverId = d.id
                                if (fullName.isBlank()) fullName = d.fullName
                            },
                            label = { Text(d.fullName.split(" ").first()) }
                        )
                    }
                }
            }
        } else if (selectedRole == UserRole.CLIENTE) {
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))
            Text("Datos del Cliente (opcional):", style = MaterialTheme.typography.labelLarge, color = IndigoNavy)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(clientPhone, { clientPhone = it }, label = { Text("Teléfono") }, modifier = Modifier.weight(1f))
                OutlinedTextField(clientNeighborhood, { clientNeighborhood = it }, label = { Text("Barrio") }, modifier = Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(clientAddress, { clientAddress = it }, label = { Text("Dirección de entrega") }, modifier = Modifier.fillMaxWidth())
        }

        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = {
                val isDriverRole = selectedRole == UserRole.DOMICILIARIO
                onCreateUser(
                    fullName,
                    username,
                    password,
                    selectedRole,
                    ROLE_DEFAULT_PERMISSIONS[selectedRole].orEmpty(),
                    if (isDriverRole && effectiveDriverMode == "link") linkDriverId else null,
                    isDriverRole && effectiveDriverMode == "new",
                    driverDoc,
                    driverPhone,
                    driverPlate,
                    driverMotoRate.toLongOrNull(),
                    clientPhone,
                    clientAddress,
                    clientNeighborhood
                )
                fullName = ""
                username = ""
                password = ""
                driverDoc = ""
                driverPhone = ""
                driverPlate = ""
                driverMotoRate = ""
                clientPhone = ""
                clientAddress = ""
                clientNeighborhood = ""
            },
            enabled = !isBusy && fullName.trim().length >= 3 && username.trim().length >= 3 && password.length >= 8,
            colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("create_user_button")
        ) {
            Text("Crear Usuario", fontWeight = FontWeight.Bold)
        }
    }

    AguaCard {
        SectionHeader(
            title = "Equipo, Administradores y Jefe (${users.size})",
            subtitle = "Los clientes se visualizan en el apartado 'Cuentas de Clientes'",
            icon = Icons.Default.ManageAccounts
        )
        Spacer(modifier = Modifier.height(8.dp))
        val driverByUserId = remember(drivers) { drivers.filter { it.linkedUserId != null }.associateBy { it.linkedUserId!! } }
        users.forEachIndexed { idx, u ->
            if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${u.fullName} (@${u.username})", style = MaterialTheme.typography.titleSmall, color = IndigoNavy, fontWeight = FontWeight.Bold)
                        Text(u.role.label, style = MaterialTheme.typography.bodySmall, color = Slate600)
                        if (u.role == UserRole.DOMICILIARIO) {
                            val linked = driverByUserId[u.id]
                            Text(
                                text = if (linked != null) {
                                    "Perfil moto: Placa ${linked.vehiclePlate.ifBlank { "N/A" }} · ${if (linked.active) "Activo" else "Inactivo"}"
                                } else {
                                    "Sin perfil de domiciliario vinculado"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (linked != null) CyanDark else RoseError
                            )
                        }
                    }
                    StatusBadge(
                        text = if (u.active) "ACTIVA" else "INACTIVA",
                        tone = if (u.active) BadgeTone.SUCCESS else BadgeTone.ERROR
                    )
                }

                AccountActionButtonsRow(
                    accountActive = u.active,
                    canDeactivateOrDelete = u.id != currentUser.id,
                    isBusy = isBusy,
                    testPrefix = "staff_user_${u.id}",
                    onView = { onViewUser(u) },
                    onEdit = { onEditUser(u) },
                    onToggleActive = { onToggleUserActive(u.id, !u.active) },
                    onDelete = { onDeleteUser(u) }
                )

                OutlinedButton(
                    onClick = { onGenerateToken(u.id) },
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Generar Código de Recuperación (15 min)", fontFamily = JetBrainsMonoFont)
                }
            }
        }
    }
}
