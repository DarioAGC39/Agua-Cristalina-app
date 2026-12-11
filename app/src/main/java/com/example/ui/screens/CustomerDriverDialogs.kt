package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.example.model.ClientOrderDto
import com.example.model.CustomerDto
import com.example.model.DriverDto
import com.example.ui.components.BadgeTone
import com.example.ui.components.KeyValueRow
import com.example.ui.components.NumberInputField
import com.example.ui.components.StatusBadge
import com.example.ui.theme.BgSkySoft
import com.example.ui.theme.BorderSky
import com.example.ui.theme.CyanDark
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.IndigoNavy
import com.example.ui.theme.Slate600
import com.example.util.Formatters
import com.example.util.LocationAndRouteUtils

@Composable
internal fun CustomerDetailDialog(
    customer: CustomerDto,
    showAccountInfo: Boolean = true,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (showAccountInfo) "Información del Cliente" else "Información Básica de Entrega",
                color = IndigoNavy,
                fontWeight = FontWeight.Bold
            )
        },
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
                        Text(customer.fullName, style = MaterialTheme.typography.titleMedium, color = IndigoNavy, fontWeight = FontWeight.Bold)
                        if (showAccountInfo) {
                            Text(
                                text = customer.linkedUsername?.let { "Cuenta app: @$it" } ?: "Sin cuenta de acceso en la app",
                                style = MaterialTheme.typography.bodySmall,
                                color = CyanDark
                            )
                            StatusBadge(
                                text = if (customer.active) "ACTIVO" else "DESACTIVADO",
                                tone = if (customer.active) BadgeTone.SUCCESS else BadgeTone.ERROR
                            )
                        }
                    }
                }
                KeyValueRow("Teléfono", customer.phone.ifBlank { "-" })
                KeyValueRow("Dirección", customer.address.ifBlank { "-" })
                KeyValueRow("Barrio", customer.neighborhood.ifBlank { "-" })
                KeyValueRow("Pedidos realizados", customer.ordersCount.toString(), CyanDark)
                if (customer.latitude != null && customer.longitude != null) {
                    KeyValueRow("GPS", LocationAndRouteUtils.formatCoords(customer.latitude, customer.longitude))
                }
                if (customer.notes.isNotBlank()) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                    Text("Notas: ${customer.notes}", style = MaterialTheme.typography.bodySmall, color = Slate600)
                }
                KeyValueRow("Registrado", Formatters.shortDateTime(customer.createdAt))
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
internal fun EditCustomerDialog(
    customer: CustomerDto,
    onDismiss: () -> Unit,
    onSave: (
        fullName: String,
        phone: String,
        address: String,
        neighborhood: String,
        notes: String,
        active: Boolean,
        username: String?,
        newPassword: String?
    ) -> Unit
) {
    var fullName by remember(customer.id) { mutableStateOf(customer.fullName) }
    var phone by remember(customer.id) { mutableStateOf(customer.phone) }
    var address by remember(customer.id) { mutableStateOf(customer.address) }
    var neighborhood by remember(customer.id) { mutableStateOf(customer.neighborhood) }
    var notes by remember(customer.id) { mutableStateOf(customer.notes) }
    var active by remember(customer.id) { mutableStateOf(customer.active) }
    var username by remember(customer.id) { mutableStateOf(customer.linkedUsername ?: "") }
    var newPassword by remember(customer.id) { mutableStateOf("") }
    var showPass by remember(customer.id) { mutableStateOf(false) }

    val hasLinkedAccount = customer.linkedUserId != null
    val accountValid = !hasLinkedAccount || (username.trim().length >= 3 && (newPassword.isBlank() || newPassword.length >= 8))

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Modificar Cliente", color = IndigoNavy, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(fullName, { fullName = it }, label = { Text("Nombre completo") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(phone, { phone = it }, label = { Text("Teléfono / WhatsApp") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(address, { address = it }, label = { Text("Dirección de entrega") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(neighborhood, { neighborhood = it }, label = { Text("Barrio") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(notes, { notes = it }, label = { Text("Notas / Referencia") }, modifier = Modifier.fillMaxWidth())
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Cuenta / Cliente activo", style = MaterialTheme.typography.titleSmall, color = IndigoNavy)
                    Switch(checked = active, onCheckedChange = { active = it })
                }
                if (hasLinkedAccount) {
                    HorizontalDivider()
                    Text("Cuenta de Acceso App", style = MaterialTheme.typography.labelLarge, color = IndigoNavy)
                    OutlinedTextField(username, { username = it }, label = { Text("Usuario") }, singleLine = true, modifier = Modifier.fillMaxWidth())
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
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        fullName,
                        phone,
                        address,
                        neighborhood,
                        notes,
                        active,
                        if (hasLinkedAccount) username else null,
                        if (hasLinkedAccount) newPassword.ifBlank { null } else null
                    )
                },
                enabled = fullName.trim().length >= 3 && phone.trim().length >= 7 && address.trim().length >= 5 && accountValid,
                colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
                modifier = Modifier.testTag("save_edit_customer_btn")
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
internal fun DriverDetailDialog(
    driver: DriverDto,
    showAccountInfo: Boolean = true,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (showAccountInfo) "Información del Domiciliario" else "Información Básica del Domiciliario",
                color = IndigoNavy,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = BgSkySoft,
                    border = BorderStroke(1.dp, BorderSky),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(driver.fullName, style = MaterialTheme.typography.titleMedium, color = IndigoNavy, fontWeight = FontWeight.Bold)
                        if (showAccountInfo) {
                            Text(
                                text = driver.linkedUsername?.let { "Cuenta app: @$it" } ?: "Sin cuenta de acceso",
                                style = MaterialTheme.typography.bodySmall,
                                color = CyanDark
                            )
                        }
                        StatusBadge(
                            text = if (driver.active) "ACTIVO" else "DESACTIVADO",
                            tone = if (driver.active) BadgeTone.SUCCESS else BadgeTone.ERROR
                        )
                    }
                }
                KeyValueRow("Cédula / Documento", driver.documentNumber.ifBlank { "-" })
                KeyValueRow("Teléfono", driver.phone.ifBlank { "-" })
                KeyValueRow("Placa Moto", driver.vehiclePlate.ifBlank { "N/A" })
                if (showAccountInfo) {
                    KeyValueRow("Alquiler Moto", driver.motoRentalRate?.let { Formatters.formatCOP(it) } ?: "Tarifa global")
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
internal fun OrderDeliveryInfoDialog(
    order: ClientOrderDto,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Datos Básicos de Entrega", color = IndigoNavy, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = BgSkySoft,
                    border = BorderStroke(1.dp, BorderSky),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Pedido #${order.id} · ${order.customerName}", style = MaterialTheme.typography.titleSmall, color = IndigoNavy, fontWeight = FontWeight.Bold)
                        Text(buildOrderItemsSummary(order), style = MaterialTheme.typography.bodySmall, color = CyanDark)
                    }
                }
                KeyValueRow("Teléfono contacto", order.contactPhone.ifBlank { "-" })
                KeyValueRow("Dirección", order.deliveryAddress.ifBlank { "-" })
                if (order.deliveryLatitude != null && order.deliveryLongitude != null) {
                    KeyValueRow("Coordenadas GPS", LocationAndRouteUtils.formatCoords(order.deliveryLatitude, order.deliveryLongitude), CyanDark)
                }
                KeyValueRow("Total a cobrar", Formatters.formatCOP(order.totalAmount), EmeraldOk, bold = true)
                if (order.notes.isNotBlank()) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                    Text("Indicaciones: ${order.notes}", style = MaterialTheme.typography.bodySmall, color = Slate600)
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary)) {
                Text("Entendido")
            }
        }
    )
}

@Composable
internal fun EditDriverDialog(
    driver: DriverDto,
    onDismiss: () -> Unit,
    onSave: (
        fullName: String,
        documentNumber: String,
        phone: String,
        vehiclePlate: String,
        motoRentalRate: Long?,
        active: Boolean,
        username: String?,
        newPassword: String?
    ) -> Unit
) {
    var fullName by remember(driver.id) { mutableStateOf(driver.fullName) }
    var doc by remember(driver.id) { mutableStateOf(driver.documentNumber) }
    var phone by remember(driver.id) { mutableStateOf(driver.phone) }
    var plate by remember(driver.id) { mutableStateOf(driver.vehiclePlate) }
    var motoRate by remember(driver.id) { mutableStateOf(driver.motoRentalRate?.toString() ?: "") }
    var active by remember(driver.id) { mutableStateOf(driver.active) }
    var username by remember(driver.id) { mutableStateOf(driver.linkedUsername ?: "") }
    var newPassword by remember(driver.id) { mutableStateOf("") }
    var showPass by remember(driver.id) { mutableStateOf(false) }

    val hasAccount = driver.linkedUserId != null
    val accountValid = !hasAccount || (username.trim().length >= 3 && (newPassword.isBlank() || newPassword.length >= 8))

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Modificar Domiciliario", color = IndigoNavy, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(fullName, { fullName = it }, label = { Text("Nombre completo") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(doc, { doc = it }, label = { Text("Cédula") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(phone, { phone = it }, label = { Text("Teléfono") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(plate, { plate = it }, label = { Text("Placa Moto") }, modifier = Modifier.fillMaxWidth())
                NumberInputField(motoRate, { motoRate = it }, "Alquiler moto (vacío = tarifa global)")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Domiciliario / Cuenta activa", style = MaterialTheme.typography.titleSmall, color = IndigoNavy)
                    Switch(checked = active, onCheckedChange = { active = it })
                }
                if (hasAccount) {
                    HorizontalDivider()
                    Text("Cuenta de Acceso App", style = MaterialTheme.typography.labelLarge, color = IndigoNavy)
                    OutlinedTextField(username, { username = it }, label = { Text("Usuario") }, singleLine = true, modifier = Modifier.fillMaxWidth())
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
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        fullName,
                        doc,
                        phone,
                        plate,
                        motoRate.toLongOrNull(),
                        active,
                        if (hasAccount) username else null,
                        if (hasAccount) newPassword.ifBlank { null } else null
                    )
                },
                enabled = fullName.trim().length >= 3 && accountValid,
                colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
                modifier = Modifier.testTag("save_edit_driver_btn")
            ) {
                Text("Guardar Cambios", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
