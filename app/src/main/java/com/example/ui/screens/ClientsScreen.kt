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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import com.example.model.AuthUser
import com.example.model.ClientOrderDto
import com.example.model.CustomerDto
import com.example.model.DriverDto
import com.example.model.ProductCode
import com.example.model.ProductDto
import com.example.model.UserRole
import com.example.ui.components.AguaCard
import com.example.ui.components.BadgeTone
import com.example.ui.components.DriverRouteMapCard
import com.example.ui.components.KeyValueRow
import com.example.ui.components.LocationPickerMapDialog
import com.example.ui.components.MonoMoneyText
import com.example.ui.components.NumberInputField
import com.example.ui.components.ReadOnlyBossBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.theme.BgSkySoft
import com.example.ui.theme.BorderSky
import com.example.ui.theme.CyanDark
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.IndigoNavy
import com.example.ui.theme.RoseError
import com.example.ui.theme.Slate600
import com.example.util.Formatters
import com.example.util.LocationAndRouteUtils

@Composable
fun ClientsScreen(
    user: AuthUser,
    products: List<ProductDto>,
    deliverySurcharge: Long = 1000L,
    customers: List<CustomerDto>,
    orders: List<ClientOrderDto>,
    drivers: List<DriverDto>,
    isBusy: Boolean,
    onCreateCustomer: (
        fullName: String,
        phone: String,
        address: String,
        neighborhood: String,
        notes: String,
        createAccount: Boolean,
        username: String,
        password: String,
        latitude: Double?,
        longitude: Double?
    ) -> Unit,
    onCreateAccountForCustomer: (customerId: Long, username: String, password: String) -> Unit,
    onToggleCustomerActive: (customerId: Long, active: Boolean) -> Unit,
    onUpdateCustomer: (
        customerId: Long,
        fullName: String,
        phone: String,
        address: String,
        neighborhood: String,
        notes: String,
        active: Boolean,
        username: String?,
        newPassword: String?
    ) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onDeleteCustomer: (customerId: Long) -> Unit = {},
    onCreateOrder: (
        customerId: Long?,
        botEx: Int,
        botNew: Int,
        hielo: Int,
        paca: Int,
        bolsa6l: Int,
        address: String,
        phone: String,
        notes: String,
        deliveryLat: Double?,
        deliveryLng: Double?
    ) -> Unit,
    onUpdateOrderStatus: (orderId: Long, nextStatus: String, driverId: Long?) -> Unit
) {
    val isJefe = user.role == UserRole.JEFE
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            val pendingCount = orders.count { it.status == "pendiente" || it.status == "en_camino" }
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = {
                    Text(
                        text = if (pendingCount > 0) "Pedidos ($pendingCount)" else "Pedidos",
                        fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Medium
                    )
                },
                modifier = Modifier.testTag("clients_tab_orders")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = {
                    Text(
                        text = "Clientes (${customers.size})",
                        fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Medium
                    )
                },
                modifier = Modifier.testTag("clients_tab_directory")
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (selectedTab == 0) {
                ClientOrdersTab(
                    isJefe = isJefe,
                    products = products,
                    deliverySurcharge = deliverySurcharge,
                    customers = customers,
                    orders = orders,
                    drivers = drivers,
                    isBusy = isBusy,
                    onCreateOrder = onCreateOrder,
                    onUpdateOrderStatus = onUpdateOrderStatus
                )
            } else {
                CustomersDirectoryTab(
                    isJefe = isJefe,
                    customers = customers,
                    isBusy = isBusy,
                    onCreateCustomer = onCreateCustomer,
                    onCreateAccountForCustomer = onCreateAccountForCustomer,
                    onToggleCustomerActive = onToggleCustomerActive,
                    onUpdateCustomer = onUpdateCustomer,
                    onDeleteCustomer = onDeleteCustomer
                )
            }
        }
    }
}

@Composable
private fun ClientOrdersTab(
    isJefe: Boolean,
    products: List<ProductDto>,
    deliverySurcharge: Long = 1000L,
    customers: List<CustomerDto>,
    orders: List<ClientOrderDto>,
    drivers: List<DriverDto>,
    isBusy: Boolean,
    onCreateOrder: (Long?, Int, Int, Int, Int, Int, String, String, String, Double?, Double?) -> Unit,
    onUpdateOrderStatus: (Long, String, Long?) -> Unit
) {
    var showNewOrderForm by remember { mutableStateOf(false) }
    var statusFilter by remember { mutableStateOf("activos") } // activos, pendiente, en_camino, entregado, todos
    var dispatchOrderTarget by remember { mutableStateOf<ClientOrderDto?>(null) }
    var mapPreviewOrder by remember { mutableStateOf<ClientOrderDto?>(null) }

    val activeCustomers = remember(customers) { customers.filter { it.active } }
    var selectedCustomerId by remember(activeCustomers) { mutableStateOf(activeCustomers.firstOrNull()?.id) }
    val selectedCustomer = activeCustomers.firstOrNull { it.id == selectedCustomerId }

    var botEx by remember { mutableStateOf("") }
    var botNew by remember { mutableStateOf("") }
    var hielo by remember { mutableStateOf("") }
    var paca by remember { mutableStateOf("") }
    var bolsa6l by remember { mutableStateOf("") }
    var address by remember(selectedCustomerId, selectedCustomer?.address) { mutableStateOf(selectedCustomer?.address ?: "") }
    var phone by remember(selectedCustomerId, selectedCustomer?.phone) { mutableStateOf(selectedCustomer?.phone ?: "") }
    var orderLat by remember(selectedCustomerId, selectedCustomer?.latitude) { mutableStateOf(selectedCustomer?.latitude) }
    var orderLng by remember(selectedCustomerId, selectedCustomer?.longitude) { mutableStateOf(selectedCustomer?.longitude) }
    var showOrderPicker by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf("") }

    val productsMap = remember(products) { products.associateBy { it.code } }
    val botPub = (productsMap[ProductCode.BOTELLON_AGUA]?.publicPrice ?: 5000L) + deliverySurcharge
    val botCont = productsMap[ProductCode.BOTELLON_AGUA]?.containerPrice ?: 18000L
    val hieloPub = productsMap[ProductCode.HIELO_3KG]?.publicPrice ?: 5000L
    val pacaPub = productsMap[ProductCode.PACA_24]?.publicPrice ?: 6000L
    val bolsaPub = productsMap[ProductCode.BOLSA_6L]?.publicPrice ?: 2000L

    val estimatedTotal = (botEx.toIntOrNull() ?: 0) * botPub +
        (botNew.toIntOrNull() ?: 0) * (botPub + botCont) +
        (hielo.toIntOrNull() ?: 0) * hieloPub +
        (paca.toIntOrNull() ?: 0) * pacaPub +
        (bolsa6l.toIntOrNull() ?: 0) * bolsaPub

    dispatchOrderTarget?.let { order ->
        val activeDrivers = remember(drivers) { drivers.filter { it.active } }
        var pickedDriverId by remember(order.id) { mutableStateOf<Long?>(activeDrivers.firstOrNull()?.id) }
        AlertDialog(
            onDismissRequest = { dispatchOrderTarget = null },
            title = { Text("Despachar Pedido #${order.id}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${order.customerName} · ${order.deliveryAddress}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate600
                    )
                    Text("Seleccione el domiciliario que entregará este pedido:", style = MaterialTheme.typography.labelLarge, color = IndigoNavy)
                    if (activeDrivers.isEmpty()) {
                        Text("No hay domiciliarios activos. Puede despachar sin asignar.", style = MaterialTheme.typography.bodySmall, color = Slate600)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            activeDrivers.forEach { d ->
                                FilterChip(
                                    selected = pickedDriverId == d.id,
                                    onClick = { pickedDriverId = d.id },
                                    label = { Text("${d.fullName} (${d.vehiclePlate.ifBlank { "Moto" }})") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            FilterChip(
                                selected = pickedDriverId == null,
                                onClick = { pickedDriverId = null },
                                label = { Text("Despachar sin asignar domiciliario") },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateOrderStatus(order.id, "en_camino", pickedDriverId)
                        dispatchOrderTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
                    modifier = Modifier.testTag("confirm_dispatch_order_button")
                ) {
                    Text("Enviar en Camino")
                }
            },
            dismissButton = {
                TextButton(onClick = { dispatchOrderTarget = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (showOrderPicker) {
        LocationPickerMapDialog(
            initialLat = orderLat,
            initialLng = orderLng,
            title = "Ubicación del Pedido",
            onDismiss = { showOrderPicker = false },
            onConfirm = { lat, lng ->
                orderLat = lat
                orderLng = lng
                showOrderPicker = false
            }
        )
    }

    mapPreviewOrder?.let { order ->
        AlertDialog(
            onDismissRequest = { mapPreviewOrder = null },
            title = { Text("Ubicación de ${order.customerName}") },
            text = {
                DriverRouteMapCard(
                    customerName = order.customerName,
                    address = order.deliveryAddress,
                    phone = order.contactPhone,
                    destLat = order.deliveryLatitude,
                    destLng = order.deliveryLongitude,
                    driverLat = null,
                    driverLng = null,
                    onRequestDriverGps = {}
                )
            },
            confirmButton = {
                TextButton(onClick = { mapPreviewOrder = null }) {
                    Text("Cerrar")
                }
            }
        )
    }

    if (isJefe) {
        ReadOnlyBossBanner("El Jefe solo visualiza los pedidos de clientes y su seguimiento; los pedidos nuevos y despachos los gestiona el Administrador, el domiciliario o el cliente.")
    }

    AguaCard(containerColor = BgSkySoft, borderColor = BorderSky) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Pedidos de Clientes", style = MaterialTheme.typography.titleMedium, color = IndigoNavy, fontWeight = FontWeight.Bold)
                Text(
                    if (isJefe) "Monitoreo en tiempo real de pedidos y rutas"
                    else "Gestione pedidos enviados desde la app o por teléfono",
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate600
                )
            }
            if (!isJefe) {
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { showNewOrderForm = !showNewOrderForm },
                    colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
                    modifier = Modifier.testTag("toggle_new_client_order_button")
                ) {
                    Icon(Icons.Default.AddShoppingCart, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (showNewOrderForm) "Cerrar" else "Nuevo Pedido")
                }
            }
        }
    }

    if (!isJefe && showNewOrderForm) {
        AguaCard {
            SectionHeader(title = "Registrar Pedido para Cliente", icon = Icons.Default.AddShoppingCart)
            Spacer(modifier = Modifier.height(8.dp))
            if (activeCustomers.isEmpty()) {
                Text("Registre primero un cliente en la pestaña 'Clientes'.", style = MaterialTheme.typography.bodySmall, color = RoseError)
            } else {
                Text("Cliente:", style = MaterialTheme.typography.labelLarge, color = IndigoNavy)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    activeCustomers.forEach { c ->
                        FilterChip(
                            selected = selectedCustomerId == c.id,
                            onClick = { selectedCustomerId = c.id },
                            label = { Text(c.fullName) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberInputField(botEx, { botEx = it }, "Bot. Intercambio", modifier = Modifier.weight(1f))
                    NumberInputField(botNew, { botNew = it }, "Bot. Nuevo", modifier = Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberInputField(hielo, { hielo = it }, "Hielo 3kg", modifier = Modifier.weight(1f))
                    NumberInputField(paca, { paca = it }, "Paca 24 uds", modifier = Modifier.weight(1f))
                    NumberInputField(bolsa6l, { bolsa6l = it }, "Bolsa 6L", modifier = Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(address, { address = it }, label = { Text("Dirección de entrega") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(phone, { phone = it }, label = { Text("Teléfono de contacto") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(notes, { notes = it }, label = { Text("Indicaciones (opcional)") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(onClick = { showOrderPicker = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = CyanPrimary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        if (orderLat != null && orderLng != null) {
                            "GPS: ${LocationAndRouteUtils.formatCoords(orderLat!!, orderLng!!)}"
                        } else {
                            "Fijar Ubicación en Mapa (Opcional)"
                        }
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                KeyValueRow("Total estimado pedido", Formatters.formatCOP(estimatedTotal), EmeraldOk, bold = true)
                if ((botEx.toIntOrNull() ?: 0) + (botNew.toIntOrNull() ?: 0) > 0) {
                    Text(
                        text = "Incluye ${Formatters.formatCOP(deliverySurcharge)} de domicilio por cada botellón.",
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate600
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        onCreateOrder(
                            selectedCustomerId,
                            botEx.toIntOrNull() ?: 0,
                            botNew.toIntOrNull() ?: 0,
                            hielo.toIntOrNull() ?: 0,
                            paca.toIntOrNull() ?: 0,
                            bolsa6l.toIntOrNull() ?: 0,
                            address,
                            phone,
                            notes,
                            orderLat,
                            orderLng
                        )
                        botEx = ""
                        botNew = ""
                        hielo = ""
                        paca = ""
                        bolsa6l = ""
                        notes = ""
                        showNewOrderForm = false
                    },
                    enabled = !isBusy && selectedCustomerId != null,
                    colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_create_client_order_button")
                ) {
                    Text("Registrar Pedido", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        listOf(
            "activos" to "Activos (${orders.count { it.status == "pendiente" || it.status == "en_camino" }})",
            "pendiente" to "Pendientes",
            "en_camino" to "En Camino",
            "entregado" to "Entregados",
            "todos" to "Todos"
        ).forEach { (key, lbl) ->
            FilterChip(
                selected = statusFilter == key,
                onClick = { statusFilter = key },
                label = { Text(lbl) }
            )
        }
    }

    val filteredOrders = remember(orders, statusFilter) {
        when (statusFilter) {
            "activos" -> orders.filter { it.status == "pendiente" || it.status == "en_camino" }
            "todos" -> orders
            else -> orders.filter { it.status == statusFilter }
        }
    }

    if (filteredOrders.isEmpty()) {
        AguaCard {
            Text("No hay pedidos en esta categoría.", style = MaterialTheme.typography.bodySmall, color = Slate600)
        }
    } else {
        filteredOrders.forEach { o ->
            AguaCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Pedido #${o.id} · ${o.customerName}", style = MaterialTheme.typography.titleSmall, color = IndigoNavy, fontWeight = FontWeight.Bold)
                        Text("${o.businessDate} · ${Formatters.shortTime(o.createdAt)}", style = MaterialTheme.typography.labelSmall, color = Slate600)
                    }
                    OrderStatusBadge(o.status)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(buildOrderItemsSummary(o), style = MaterialTheme.typography.bodySmall, color = IndigoNavy, fontWeight = FontWeight.Medium)
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Home, contentDescription = null, tint = CyanDark, modifier = Modifier.padding(end = 4.dp))
                    Text("${o.deliveryAddress} · Tel: ${o.contactPhone}", style = MaterialTheme.typography.bodySmall, color = Slate600)
                }
                o.assignedDriverName?.let { drv ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocalShipping, contentDescription = null, tint = EmeraldOk, modifier = Modifier.padding(end = 4.dp))
                        Text("Domiciliario: $drv", style = MaterialTheme.typography.bodySmall, color = EmeraldOk, fontWeight = FontWeight.SemiBold)
                    }
                }
                if (o.notes.isNotBlank()) {
                    Text("Nota: ${o.notes}", style = MaterialTheme.typography.bodySmall, color = Slate600)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Total a cobrar:", style = MaterialTheme.typography.labelLarge, color = Slate600)
                    MonoMoneyText(Formatters.formatCOP(o.totalAmount), IndigoNavy)
                }
                if (o.deliveryLatitude != null && o.deliveryLongitude != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = { mapPreviewOrder = o },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = CyanPrimary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ver Mapa y Ruta (${LocationAndRouteUtils.formatCoords(o.deliveryLatitude, o.deliveryLongitude)})")
                    }
                }

                if (!isJefe && (o.status == "pendiente" || o.status == "en_camino")) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (o.status == "pendiente") {
                            Button(
                                onClick = { dispatchOrderTarget = o },
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
                                modifier = Modifier.weight(1f).testTag("dispatch_order_btn_${o.id}")
                            ) {
                                Text("Despachar")
                            }
                        } else {
                            Button(
                                onClick = { onUpdateOrderStatus(o.id, "entregado", null) },
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk),
                                modifier = Modifier.weight(1f).testTag("deliver_order_btn_${o.id}")
                            ) {
                                Text("Entregado")
                            }
                        }
                        OutlinedButton(
                            onClick = { onUpdateOrderStatus(o.id, "cancelado", null) },
                            enabled = !isBusy,
                            modifier = Modifier.testTag("cancel_order_btn_${o.id}")
                        ) {
                            Text("Cancelar", color = RoseError)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomersDirectoryTab(
    isJefe: Boolean,
    customers: List<CustomerDto>,
    isBusy: Boolean,
    onCreateCustomer: (String, String, String, String, String, Boolean, String, String, Double?, Double?) -> Unit,
    onCreateAccountForCustomer: (Long, String, String) -> Unit,
    onToggleCustomerActive: (Long, Boolean) -> Unit,
    onUpdateCustomer: (Long, String, String, String, String, String, Boolean, String?, String?) -> Unit,
    onDeleteCustomer: (Long) -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var neighborhood by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var createAccount by remember(isJefe) { mutableStateOf(isJefe) }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var customerLat by remember { mutableStateOf<Double?>(null) }
    var customerLng by remember { mutableStateOf<Double?>(null) }
    var showCustomerMapPicker by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var accountDialogCustomer by remember { mutableStateOf<CustomerDto?>(null) }
    var detailDialogCustomer by remember { mutableStateOf<CustomerDto?>(null) }
    var editDialogCustomer by remember { mutableStateOf<CustomerDto?>(null) }
    var deleteDialogCustomer by remember { mutableStateOf<CustomerDto?>(null) }

    detailDialogCustomer?.let { target ->
        CustomerDetailDialog(
            customer = target,
            showAccountInfo = isJefe,
            onDismiss = { detailDialogCustomer = null }
        )
    }

    editDialogCustomer?.let { target ->
        EditCustomerDialog(
            customer = target,
            onDismiss = { editDialogCustomer = null },
            onSave = { name, ph, addr, neigh, nts, act, usr, pass ->
                onUpdateCustomer(target.id, name, ph, addr, neigh, nts, act, usr, pass)
                editDialogCustomer = null
            }
        )
    }

    deleteDialogCustomer?.let { target ->
        DeleteAccountConfirmDialog(
            title = "Eliminar Cliente",
            accountName = target.fullName + (target.linkedUsername?.let { " (@$it)" } ?: ""),
            detailText = "Se eliminará el perfil del cliente y su cuenta de acceso en la app si tiene una vinculada.",
            onDismiss = { deleteDialogCustomer = null },
            onConfirm = {
                onDeleteCustomer(target.id)
                deleteDialogCustomer = null
            }
        )
    }

    if (showCustomerMapPicker) {
        LocationPickerMapDialog(
            initialLat = customerLat,
            initialLng = customerLng,
            title = "Ubicación del Cliente",
            onDismiss = { showCustomerMapPicker = false },
            onConfirm = { lat, lng ->
                customerLat = lat
                customerLng = lng
                showCustomerMapPicker = false
            }
        )
    }

    accountDialogCustomer?.let { target ->
        var accUser by remember(target.id) {
            mutableStateOf(
                target.fullName.lowercase()
                    .replace(Regex("[^a-z0-9]"), ".")
                    .replace(Regex("\\.+"), ".")
                    .trim('.')
                    .take(20)
            )
        }
        var accPass by remember(target.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { accountDialogCustomer = null },
            title = { Text("Crear Cuenta para ${target.fullName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "El cliente podrá iniciar sesión con este usuario para realizar pedidos desde su celular.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate600
                    )
                    OutlinedTextField(
                        value = accUser,
                        onValueChange = { accUser = it },
                        label = { Text("Usuario") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = accPass,
                        onValueChange = { accPass = it },
                        label = { Text("Contraseña inicial (mín. 8 caracteres)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateAccountForCustomer(target.id, accUser, accPass)
                        accountDialogCustomer = null
                    },
                    enabled = accUser.trim().length >= 3 && accPass.length >= 8
                ) {
                    Text("Crear Cuenta")
                }
            },
            dismissButton = {
                TextButton(onClick = { accountDialogCustomer = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    AguaCard {
        SectionHeader(title = "Registrar Nuevo Cliente", icon = Icons.Default.PersonAdd)
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = fullName,
            onValueChange = { fullName = it },
            label = { Text("Nombre completo o negocio") },
            modifier = Modifier.fillMaxWidth().testTag("new_customer_name_input")
        )
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text("Teléfono / WhatsApp") },
            modifier = Modifier.fillMaxWidth().testTag("new_customer_phone_input")
        )
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = address,
            onValueChange = { address = it },
            label = { Text("Dirección de entrega") },
            modifier = Modifier.fillMaxWidth().testTag("new_customer_address_input")
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = neighborhood,
                onValueChange = { neighborhood = it },
                label = { Text("Barrio") },
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Referencia (opc.)") },
                modifier = Modifier.weight(1f)
            )
        }
        if (isJefe) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Crear cuenta de acceso en la app", style = MaterialTheme.typography.titleSmall, color = IndigoNavy)
                    Text("Permite que el cliente ingrese y haga pedidos por sí mismo", style = MaterialTheme.typography.bodySmall, color = Slate600)
                }
                Switch(
                    checked = createAccount,
                    onCheckedChange = { createAccount = it },
                    modifier = Modifier.testTag("new_customer_account_switch")
                )
            }
            if (createAccount) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("Usuario") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("new_customer_username_input")
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Contraseña (8+)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("new_customer_password_input")
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedButton(onClick = { showCustomerMapPicker = true }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.LocationOn, contentDescription = null, tint = CyanPrimary)
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                if (customerLat != null && customerLng != null) {
                    "GPS: ${LocationAndRouteUtils.formatCoords(customerLat!!, customerLng!!)}"
                } else {
                    "Fijar Ubicación en el Mapa (Opcional)"
                }
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        val effectiveCreateAccount = isJefe && createAccount
        Button(
            onClick = {
                onCreateCustomer(fullName, phone, address, neighborhood, notes, effectiveCreateAccount, username, password, customerLat, customerLng)
                fullName = ""
                phone = ""
                address = ""
                neighborhood = ""
                notes = ""
                username = ""
                password = ""
                customerLat = null
                customerLng = null
            },
            enabled = !isBusy && fullName.trim().length >= 3 && phone.trim().length >= 7 && address.trim().length >= 5 &&
                (!effectiveCreateAccount || (username.trim().length >= 3 && password.length >= 8)),
            colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("create_customer_button")
        ) {
            Text("Guardar Cliente", fontWeight = FontWeight.Bold)
        }
    }

    AguaCard {
        SectionHeader(title = "Clientes Registrados (${customers.size})", icon = Icons.Default.People)
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text("Buscar por nombre, dirección o teléfono") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        val filtered = remember(customers, searchQuery) {
            val q = searchQuery.trim().lowercase()
            if (q.isEmpty()) customers else customers.filter {
                it.fullName.lowercase().contains(q) ||
                    it.phone.lowercase().contains(q) ||
                    it.address.lowercase().contains(q) ||
                    it.neighborhood.lowercase().contains(q)
            }
        }
        if (filtered.isEmpty()) {
            Text("No hay clientes que coincidan con la búsqueda.", style = MaterialTheme.typography.bodySmall, color = Slate600)
        } else {
            filtered.forEachIndexed { idx, c ->
                if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(c.fullName, style = MaterialTheme.typography.titleSmall, color = IndigoNavy, fontWeight = FontWeight.Bold)
                            Text("Tel: ${c.phone} · ${c.ordersCount} pedidos", style = MaterialTheme.typography.bodySmall, color = Slate600)
                            Text(
                                text = c.address + if (c.neighborhood.isNotBlank()) " (${c.neighborhood})" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate600
                            )
                        }
                        if (isJefe) {
                            StatusBadge(
                                text = if (c.active) "ACTIVO" else "DESACTIVADO",
                                tone = if (c.active) BadgeTone.SUCCESS else BadgeTone.ERROR
                            )
                        }
                    }
                    if (isJefe) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (c.linkedUsername != null) {
                                StatusBadge("Cuenta app: @${c.linkedUsername}", BadgeTone.INFO)
                            } else {
                                StatusBadge("Sin cuenta app", BadgeTone.NEUTRAL)
                                OutlinedButton(onClick = { accountDialogCustomer = c }) {
                                    Text("Crear Cuenta App")
                                }
                            }
                        }
                        AccountActionButtonsRow(
                            accountActive = c.active,
                            canDeactivateOrDelete = true,
                            isBusy = isBusy,
                            testPrefix = "customer_${c.id}",
                            onView = { detailDialogCustomer = c },
                            onEdit = { editDialogCustomer = c },
                            onToggleActive = { onToggleCustomerActive(c.id, !c.active) },
                            onDelete = { deleteDialogCustomer = c }
                        )
                    } else {
                        OutlinedButton(
                            onClick = { detailDialogCustomer = c },
                            modifier = Modifier.testTag("customer_${c.id}_basic_info_btn")
                        ) {
                            Text("Ver info entrega")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OrderStatusBadge(status: String) {
    val (label, tone) = when (status) {
        "pendiente" -> "PENDIENTE" to BadgeTone.WARNING
        "en_camino" -> "EN CAMINO" to BadgeTone.INFO
        "entregado" -> "ENTREGADO" to BadgeTone.SUCCESS
        "cancelado" -> "CANCELADO" to BadgeTone.ERROR
        else -> status.uppercase() to BadgeTone.NEUTRAL
    }
    StatusBadge(label, tone)
}

fun buildOrderItemsSummary(o: ClientOrderDto): String = buildList {
    if (o.botellonExchangeQty > 0) add("${o.botellonExchangeQty}x Botellón (Intercambio)")
    if (o.botellonNewQty > 0) add("${o.botellonNewQty}x Botellón Nuevo")
    if (o.hieloQty > 0) add("${o.hieloQty}x Hielo 3kg")
    if (o.pacaQty > 0) add("${o.pacaQty}x Paca (24 uds)")
    if (o.bolsa6lQty > 0) add("${o.bolsa6lQty}x Bolsa 6L")
}.joinToString(" · ")
