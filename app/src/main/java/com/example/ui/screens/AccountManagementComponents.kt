package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.model.AuthUser
import com.example.model.CustomerDto
import com.example.model.DriverDto
import com.example.model.EmployeeDto
import com.example.model.PasswordResetTokenDto
import com.example.model.PermissionKey
import com.example.model.ROLE_DEFAULT_PERMISSIONS
import com.example.model.UserAdminDto
import com.example.model.UserRole
import com.example.ui.components.AguaCard
import com.example.ui.components.BadgeTone
import com.example.ui.components.InfoBanner
import com.example.ui.components.KeyValueRow
import com.example.ui.components.NumberInputField
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.theme.BgSkySoft
import com.example.ui.theme.BorderSky
import com.example.ui.theme.CyanDark
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldBg
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.IndigoNavy
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.RoseError
import com.example.ui.theme.Slate600
import com.example.util.Formatters

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AccountActionButtonsRow(
    accountActive: Boolean,
    canDeactivateOrDelete: Boolean,
    isBusy: Boolean,
    testPrefix: String,
    onView: () -> Unit,
    onEdit: () -> Unit,
    onToggleActive: () -> Unit,
    onDelete: () -> Unit
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        OutlinedButton(
            onClick = onView,
            enabled = !isBusy,
            modifier = Modifier.testTag("${testPrefix}_view_btn")
        ) {
            Icon(Icons.Default.Visibility, contentDescription = "Ver información", modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Ver")
        }
        OutlinedButton(
            onClick = onEdit,
            enabled = !isBusy,
            modifier = Modifier.testTag("${testPrefix}_edit_btn")
        ) {
            Icon(Icons.Default.Edit, contentDescription = "Modificar cuenta", modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Modificar")
        }
        if (canDeactivateOrDelete) {
            OutlinedButton(
                onClick = onToggleActive,
                enabled = !isBusy,
                modifier = Modifier.testTag("${testPrefix}_toggle_active_btn")
            ) {
                Icon(
                    imageVector = if (accountActive) Icons.Default.Block else Icons.Default.CheckCircle,
                    contentDescription = if (accountActive) "Desactivar cuenta" else "Activar cuenta",
                    tint = if (accountActive) RoseError else EmeraldOk,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (accountActive) "Desactivar" else "Activar",
                    color = if (accountActive) RoseError else EmeraldOk
                )
            }
            OutlinedButton(
                onClick = onDelete,
                enabled = !isBusy,
                modifier = Modifier.testTag("${testPrefix}_delete_btn")
            ) {
                Icon(Icons.Default.Delete, contentDescription = "Eliminar cuenta", tint = RoseError, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Eliminar", color = RoseError)
            }
        }
    }
}

@Composable
internal fun AccountDetailDialog(
    user: UserAdminDto,
    linkedDriver: DriverDto?,
    linkedCustomer: CustomerDto?,
    linkedEmployee: EmployeeDto?,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Información de Cuenta", color = IndigoNavy, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = BgSkySoft,
                    border = BorderStroke(1.dp, BorderSky),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(user.fullName, style = MaterialTheme.typography.titleMedium, color = IndigoNavy, fontWeight = FontWeight.Bold)
                        Text("@${user.username} · ${user.role.label}", style = MaterialTheme.typography.bodySmall, color = CyanDark)
                        StatusBadge(
                            text = if (user.active) "CUENTA ACTIVA" else "CUENTA DESACTIVADA",
                            tone = if (user.active) BadgeTone.SUCCESS else BadgeTone.ERROR
                        )
                    }
                }
                KeyValueRow("ID de cuenta", "#${user.id}")
                KeyValueRow("Creada el", Formatters.shortDateTime(user.createdAt))

                linkedDriver?.let { d ->
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text("Perfil Domiciliario", style = MaterialTheme.typography.labelLarge, color = IndigoNavy)
                    KeyValueRow("Documento", d.documentNumber.ifBlank { "No registrado" })
                    KeyValueRow("Teléfono", d.phone.ifBlank { "No registrado" })
                    KeyValueRow("Placa moto", d.vehiclePlate.ifBlank { "N/A" })
                    KeyValueRow("Alquiler moto", d.motoRentalRate?.let { Formatters.formatCOP(it) } ?: "Tarifa global")
                }

                linkedCustomer?.let { c ->
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text("Perfil de Cliente", style = MaterialTheme.typography.labelLarge, color = IndigoNavy)
                    KeyValueRow("Teléfono", c.phone.ifBlank { "No registrado" })
                    KeyValueRow("Dirección", c.address.ifBlank { "No registrada" })
                    KeyValueRow("Barrio", c.neighborhood.ifBlank { "-" })
                    KeyValueRow("Pedidos realizados", c.ordersCount.toString(), CyanDark)
                    if (c.notes.isNotBlank()) {
                        Text("Notas: ${c.notes}", style = MaterialTheme.typography.bodySmall, color = Slate600)
                    }
                }

                linkedEmployee?.let { e ->
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text("Perfil de Empleado (Nómina)", style = MaterialTheme.typography.labelLarge, color = IndigoNavy)
                    KeyValueRow("Cargo", e.position)
                    KeyValueRow("Teléfono", e.phone.ifBlank { "-" })
                    e.monthlySalary?.let { KeyValueRow("Salario mensual", Formatters.formatCOP(it), IndigoNavy) }
                    KeyValueRow("Anticipos confirmados", Formatters.formatCOP(e.confirmedAdvances), Slate600)
                }

                if (user.role != UserRole.CLIENTE && user.role != UserRole.DOMICILIARIO) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text("Permisos (${user.permissions.size})", style = MaterialTheme.typography.labelLarge, color = IndigoNavy)
                    if (user.permissions.isEmpty()) {
                        Text("Sin permisos adicionales asignados.", style = MaterialTheme.typography.bodySmall, color = Slate600)
                    } else {
                        user.permissions.forEach { p ->
                            Text("• ${p.label}", style = MaterialTheme.typography.bodySmall, color = Slate600)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary)) {
                Text("Cerrar")
            }
        }
    )
}

@Composable
internal fun EditAccountDialog(
    currentUserId: Long,
    user: UserAdminDto,
    linkedDriver: DriverDto?,
    linkedCustomer: CustomerDto?,
    linkedEmployee: EmployeeDto?,
    onDismiss: () -> Unit,
    onSave: (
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
    ) -> Unit
) {
    val isSelf = user.id == currentUserId
    var fullName by remember(user.id) { mutableStateOf(user.fullName) }
    var username by remember(user.id) { mutableStateOf(user.username) }
    var newPassword by remember(user.id) { mutableStateOf("") }
    var showPass by remember(user.id) { mutableStateOf(false) }
    var selectedRole by remember(user.id) { mutableStateOf(user.role) }
    var selectedPerms by remember(user.id) { mutableStateOf(user.permissions) }
    var active by remember(user.id) { mutableStateOf(user.active) }

    var driverDoc by remember(user.id) { mutableStateOf(linkedDriver?.documentNumber ?: "") }
    var driverPhone by remember(user.id) { mutableStateOf(linkedDriver?.phone ?: "") }
    var driverPlate by remember(user.id) { mutableStateOf(linkedDriver?.vehiclePlate ?: "") }
    var driverMotoRate by remember(user.id) { mutableStateOf(linkedDriver?.motoRentalRate?.toString() ?: "") }

    var clientPhone by remember(user.id) { mutableStateOf(linkedCustomer?.phone ?: "") }
    var clientAddress by remember(user.id) { mutableStateOf(linkedCustomer?.address ?: "") }
    var clientNeighborhood by remember(user.id) { mutableStateOf(linkedCustomer?.neighborhood ?: "") }
    var clientNotes by remember(user.id) { mutableStateOf(linkedCustomer?.notes ?: "") }

    var empPosition by remember(user.id) { mutableStateOf(linkedEmployee?.position ?: "") }
    var empPhone by remember(user.id) { mutableStateOf(linkedEmployee?.phone ?: "") }
    var empSalary by remember(user.id) { mutableStateOf(linkedEmployee?.monthlySalary?.toString() ?: "") }

    val passwordValid = newPassword.isBlank() || newPassword.length >= 8

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Modificar Cuenta @${user.username}", color = IndigoNavy, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Nombre completo") },
                    modifier = Modifier.fillMaxWidth().testTag("edit_account_fullname_input")
                )
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("Usuario de acceso") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_account_username_input")
                )
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    label = { Text("Nueva contraseña (opcional, mín. 8)") },
                    visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPass = !showPass }) {
                            Icon(
                                imageVector = if (showPass) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Mostrar contraseña"
                            )
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_account_password_input")
                )

                if (!isSelf) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Cuenta activa", style = MaterialTheme.typography.titleSmall, color = IndigoNavy)
                        Switch(checked = active, onCheckedChange = { active = it })
                    }
                }

                if (!isSelf && user.role != UserRole.CLIENTE) {
                    Text("Rol:", style = MaterialTheme.typography.labelLarge, color = IndigoNavy)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(UserRole.JEFE, UserRole.ADMIN_SEMANA, UserRole.ADMIN_DOMINGO, UserRole.OPERARIO, UserRole.DOMICILIARIO).forEach { r ->
                            FilterChip(
                                selected = selectedRole == r,
                                onClick = {
                                    selectedRole = r
                                    selectedPerms = ROLE_DEFAULT_PERMISSIONS[r].orEmpty()
                                },
                                label = { Text(r.label.split(" ").first()) }
                            )
                        }
                    }
                }

                if (selectedRole == UserRole.DOMICILIARIO && linkedDriver != null) {
                    HorizontalDivider()
                    Text("Datos del Domiciliario", style = MaterialTheme.typography.labelLarge, color = IndigoNavy)
                    OutlinedTextField(driverDoc, { driverDoc = it }, label = { Text("Cédula") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(driverPhone, { driverPhone = it }, label = { Text("Teléfono") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(driverPlate, { driverPlate = it }, label = { Text("Placa moto") }, modifier = Modifier.fillMaxWidth())
                    NumberInputField(driverMotoRate, { driverMotoRate = it }, "Alquiler moto (vacío = tarifa global)")
                }

                if (selectedRole == UserRole.CLIENTE && linkedCustomer != null) {
                    HorizontalDivider()
                    Text("Datos del Cliente", style = MaterialTheme.typography.labelLarge, color = IndigoNavy)
                    OutlinedTextField(clientPhone, { clientPhone = it }, label = { Text("Teléfono / WhatsApp") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(clientAddress, { clientAddress = it }, label = { Text("Dirección de entrega") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(clientNeighborhood, { clientNeighborhood = it }, label = { Text("Barrio") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(clientNotes, { clientNotes = it }, label = { Text("Referencia / Notas") }, modifier = Modifier.fillMaxWidth())
                }

                if (linkedEmployee != null) {
                    HorizontalDivider()
                    Text("Datos Laborales (Nómina)", style = MaterialTheme.typography.labelLarge, color = IndigoNavy)
                    OutlinedTextField(empPosition, { empPosition = it }, label = { Text("Cargo") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(empPhone, { empPhone = it }, label = { Text("Teléfono") }, modifier = Modifier.fillMaxWidth())
                    NumberInputField(empSalary, { empSalary = it }, "Salario mensual (COP)")
                }

                if (!isSelf && selectedRole != UserRole.CLIENTE && selectedRole != UserRole.DOMICILIARIO) {
                    HorizontalDivider()
                    Text("Permisos:", style = MaterialTheme.typography.labelLarge, color = IndigoNavy)
                    PermissionKey.entries.forEach { perm ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = perm in selectedPerms,
                                onCheckedChange = { checked ->
                                    selectedPerms = if (checked) selectedPerms + perm else selectedPerms - perm
                                }
                            )
                            Text(perm.label, style = MaterialTheme.typography.bodySmall, color = Slate600)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        fullName,
                        username,
                        selectedRole,
                        selectedPerms,
                        active,
                        newPassword.ifBlank { null },
                        if (linkedDriver != null) driverDoc else null,
                        if (linkedDriver != null) driverPhone else null,
                        if (linkedDriver != null) driverPlate else null,
                        driverMotoRate.toLongOrNull(),
                        linkedDriver != null,
                        if (linkedCustomer != null) clientPhone else null,
                        if (linkedCustomer != null) clientAddress else null,
                        if (linkedCustomer != null) clientNeighborhood else null,
                        if (linkedCustomer != null) clientNotes else null,
                        if (linkedEmployee != null) empPosition else null,
                        if (linkedEmployee != null) empPhone else null,
                        empSalary.toLongOrNull()
                    )
                },
                enabled = fullName.trim().length >= 3 && username.trim().length >= 3 && passwordValid,
                colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
                modifier = Modifier.testTag("save_edit_account_btn")
            ) {
                Text("Guardar Cambios", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
internal fun DeleteAccountConfirmDialog(
    title: String,
    accountName: String,
    detailText: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, color = RoseError, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "¿Seguro que deseas eliminar la cuenta de $accountName?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = IndigoNavy,
                    fontWeight = FontWeight.SemiBold
                )
                Text(detailText, style = MaterialTheme.typography.bodySmall, color = Slate600)
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = RoseError),
                modifier = Modifier.testTag("confirm_delete_account_btn")
            ) {
                Text("Eliminar Cuenta", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
internal fun ClientAccountsManagementSection(
    clientUsers: List<UserAdminDto>,
    customers: List<CustomerDto>,
    lastToken: PasswordResetTokenDto?,
    isBusy: Boolean,
    onCreateClientAccount: (
        fullName: String,
        username: String,
        password: String,
        clientPhone: String,
        clientAddress: String,
        clientNeighborhood: String
    ) -> Unit,
    onViewUser: (UserAdminDto) -> Unit,
    onEditUser: (UserAdminDto) -> Unit,
    onToggleUserActive: (Long, Boolean) -> Unit,
    onDeleteUser: (UserAdminDto) -> Unit,
    onGenerateToken: (Long) -> Unit,
    onClearToken: () -> Unit
) {
    var showCreateForm by remember { mutableStateOf(false) }
    var fullName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var clientPhone by remember { mutableStateOf("") }
    var clientAddress by remember { mutableStateOf("") }
    var clientNeighborhood by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }

    val customerByUserId = remember(customers) {
        customers.filter { it.linkedUserId != null }.associateBy { it.linkedUserId!! }
    }

    lastToken?.let { tok ->
        InfoBanner(
            text = "Código de recuperación para @${tok.username}: ${tok.token} (vigencia 15 min). Compártalo con el cliente para restablecer su contraseña.",
            icon = Icons.Default.Key,
            bgColor = EmeraldBg,
            fgColor = EmeraldOk
        )
        OutlinedButton(onClick = onClearToken, modifier = Modifier.fillMaxWidth()) {
            Text("Ocultar Código Generado")
        }
    }

    InfoBanner(
        text = "Apartado exclusivo para cuentas de clientes. Los empleados, administradores y Jefe se gestionan por separado en 'Equipo y Permisos'.",
        icon = Icons.Default.Info,
        bgColor = BgSkySoft,
        fgColor = CyanDark
    )

    AguaCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Nueva Cuenta de Cliente", style = MaterialTheme.typography.titleMedium, color = IndigoNavy, fontWeight = FontWeight.Bold)
                Text("Crea acceso para que un cliente haga pedidos en la app", style = MaterialTheme.typography.bodySmall, color = Slate600)
            }
            OutlinedButton(onClick = { showCreateForm = !showCreateForm }) {
                Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (showCreateForm) "Cerrar" else "Crear")
            }
        }
        if (showCreateForm) {
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(fullName, { fullName = it }, label = { Text("Nombre completo del cliente") }, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(username, { username = it }, label = { Text("Usuario (ej: maria.perez)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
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
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(clientPhone, { clientPhone = it }, label = { Text("Teléfono") }, modifier = Modifier.weight(1f))
                OutlinedTextField(clientNeighborhood, { clientNeighborhood = it }, label = { Text("Barrio") }, modifier = Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(clientAddress, { clientAddress = it }, label = { Text("Dirección de entrega") }, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = {
                    onCreateClientAccount(fullName, username, password, clientPhone, clientAddress, clientNeighborhood)
                    fullName = ""
                    username = ""
                    password = ""
                    clientPhone = ""
                    clientAddress = ""
                    clientNeighborhood = ""
                    showCreateForm = false
                },
                enabled = !isBusy && fullName.trim().length >= 3 && username.trim().length >= 3 && password.length >= 8,
                colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("create_client_account_btn")
            ) {
                Text("Crear Cuenta de Cliente", fontWeight = FontWeight.Bold)
            }
        }
    }

    AguaCard {
        SectionHeader(
            title = "Cuentas de Clientes (${clientUsers.size})",
            subtitle = "Visualizar, modificar, desactivar o eliminar cuentas de clientes",
            icon = Icons.Default.People
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text("Buscar cliente por nombre, usuario o teléfono") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("search_client_accounts_input")
        )
        Spacer(modifier = Modifier.height(8.dp))

        val filtered = remember(clientUsers, customerByUserId, searchQuery) {
            val q = searchQuery.trim().lowercase()
            if (q.isEmpty()) clientUsers else clientUsers.filter { u ->
                val cust = customerByUserId[u.id]
                u.fullName.lowercase().contains(q) ||
                    u.username.lowercase().contains(q) ||
                    (cust?.phone?.lowercase()?.contains(q) == true) ||
                    (cust?.address?.lowercase()?.contains(q) == true)
            }
        }

        if (filtered.isEmpty()) {
            Text(
                text = if (clientUsers.isEmpty()) "No hay cuentas de clientes registradas." else "Sin resultados para '$searchQuery'.",
                style = MaterialTheme.typography.bodySmall,
                color = Slate600
            )
        } else {
            filtered.forEachIndexed { idx, u ->
                if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                val cust = customerByUserId[u.id]
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${u.fullName} (@${u.username})", style = MaterialTheme.typography.titleSmall, color = IndigoNavy, fontWeight = FontWeight.Bold)
                            if (cust != null) {
                                Text("Tel: ${cust.phone.ifBlank { "-" }} · ${cust.address.ifBlank { "Sin dirección" }}", style = MaterialTheme.typography.bodySmall, color = Slate600)
                                Text("${cust.ordersCount} pedidos realizados", style = MaterialTheme.typography.labelSmall, color = CyanDark)
                            } else {
                                Text("Cuenta Cliente", style = MaterialTheme.typography.bodySmall, color = Slate600)
                            }
                        }
                        StatusBadge(
                            text = if (u.active) "ACTIVA" else "INACTIVA",
                            tone = if (u.active) BadgeTone.SUCCESS else BadgeTone.ERROR
                        )
                    }

                    AccountActionButtonsRow(
                        accountActive = u.active,
                        canDeactivateOrDelete = true,
                        isBusy = isBusy,
                        testPrefix = "client_user_${u.id}",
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
}
