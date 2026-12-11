package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AuthUser
import com.example.model.DashboardDto
import com.example.model.ProductCode
import com.example.ui.components.AguaCard
import com.example.ui.components.BadgeTone
import com.example.ui.components.InfoBanner
import com.example.ui.components.KeyValueRow
import com.example.ui.components.LocationPickerMapDialog
import com.example.ui.components.MonoMoneyText
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AmberBg
import com.example.ui.theme.AmberWarn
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
import kotlinx.coroutines.launch

@Composable
internal fun ClientePortalDashboard(
    user: AuthUser,
    dashboard: DashboardDto,
    isBusy: Boolean,
    onCreateOrder: (Int, Int, Int, Int, Int, String, String, String, Double?, Double?) -> Unit,
    onCancelOrder: (Long) -> Unit,
    onUpdateProfile: (String, String, String, Double?, Double?) -> Unit
) {
    val portal = dashboard.clientPortalSummary!!
    val customer = portal.customer
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showOrderMapPicker by remember { mutableStateOf(false) }

    var botEx by remember { mutableIntStateOf(0) }
    var botNew by remember { mutableIntStateOf(0) }
    var hielo by remember { mutableIntStateOf(0) }
    var paca by remember { mutableIntStateOf(0) }
    var bolsa6l by remember { mutableIntStateOf(0) }
    var deliveryAddress by remember(customer?.address) { mutableStateOf(customer?.address ?: "") }
    var contactPhone by remember(customer?.phone) { mutableStateOf(customer?.phone ?: "") }
    var orderLat by remember(customer?.latitude) { mutableStateOf(customer?.latitude) }
    var orderLng by remember(customer?.longitude) { mutableStateOf(customer?.longitude) }
    var notes by remember { mutableStateOf("") }
    var gpsBannerMsg by remember { mutableStateOf<String?>(null) }

    val productsMap = remember(dashboard.products) { dashboard.products.associateBy { it.code } }
    val deliverySurcharge = dashboard.botellonDeliverySurcharge
    val botPub = (productsMap[ProductCode.BOTELLON_AGUA]?.publicPrice ?: 5000L) + deliverySurcharge
    val botCont = productsMap[ProductCode.BOTELLON_AGUA]?.containerPrice ?: 18000L
    val hieloPub = productsMap[ProductCode.HIELO_3KG]?.publicPrice ?: 5000L
    val pacaPub = productsMap[ProductCode.PACA_24]?.publicPrice ?: 6000L
    val bolsaPub = productsMap[ProductCode.BOLSA_6L]?.publicPrice ?: 2000L

    val totalAmount = botEx * botPub +
        botNew * (botPub + botCont) +
        hielo * hieloPub +
        paca * pacaPub +
        bolsa6l * bolsaPub

    fun captureCurrentGpsForOrder() {
        scope.launch {
            val coords = LocationAndRouteUtils.getCurrentDeviceLocation(context)
            if (coords != null) {
                orderLat = coords.first
                orderLng = coords.second
                gpsBannerMsg = "Ubicación GPS capturada (${LocationAndRouteUtils.formatCoords(coords.first, coords.second)})"
            } else {
                gpsBannerMsg = "No se obtuvo señal GPS; puede marcar su punto tocando 'Fijar en Mapa'."
                showOrderMapPicker = true
            }
        }
    }

    val orderGpsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            captureCurrentGpsForOrder()
        } else {
            showOrderMapPicker = true
        }
    }

    if (showOrderMapPicker) {
        LocationPickerMapDialog(
            initialLat = orderLat,
            initialLng = orderLng,
            title = "Ubicación de Entrega del Pedido",
            onDismiss = { showOrderMapPicker = false },
            onConfirm = { lat, lng ->
                orderLat = lat
                orderLng = lng
                gpsBannerMsg = "Ubicación fijada en mapa (${LocationAndRouteUtils.formatCoords(lat, lng)})"
                showOrderMapPicker = false
            }
        )
    }

    if (showEditProfileDialog) {
        var editPhone by remember { mutableStateOf(customer?.phone ?: contactPhone) }
        var editAddress by remember { mutableStateOf(customer?.address ?: deliveryAddress) }
        var editNeighborhood by remember { mutableStateOf(customer?.neighborhood ?: "") }
        var editLat by remember { mutableStateOf(customer?.latitude ?: orderLat) }
        var editLng by remember { mutableStateOf(customer?.longitude ?: orderLng) }
        var showProfileMapPicker by remember { mutableStateOf(false) }

        if (showProfileMapPicker) {
            LocationPickerMapDialog(
                initialLat = editLat,
                initialLng = editLng,
                title = "Mi Ubicación Guardada",
                onDismiss = { showProfileMapPicker = false },
                onConfirm = { lat, lng ->
                    editLat = lat
                    editLng = lng
                    showProfileMapPicker = false
                }
            )
        }

        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            title = { Text("Mis Datos de Entrega") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editPhone,
                        onValueChange = { editPhone = it },
                        label = { Text("Teléfono / WhatsApp") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editAddress,
                        onValueChange = { editAddress = it },
                        label = { Text("Dirección de entrega") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editNeighborhood,
                        onValueChange = { editNeighborhood = it },
                        label = { Text("Barrio / Sector") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = { showProfileMapPicker = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = CyanPrimary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (editLat != null && editLng != null) {
                                "GPS: ${LocationAndRouteUtils.formatCoords(editLat!!, editLng!!)}"
                            } else {
                                "Fijar Ubicación en Mapa"
                            }
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateProfile(editPhone, editAddress, editNeighborhood, editLat, editLng)
                        deliveryAddress = editAddress
                        contactPhone = editPhone
                        orderLat = editLat
                        orderLng = editLng
                        showEditProfileDialog = false
                    }
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) {
                    Text("Cancelar")
                }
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
        AguaCard(containerColor = BgSkySoft, borderColor = BorderSky) {
            SectionHeader(
                title = "¡Hola, ${customer?.fullName ?: user.fullName}!",
                subtitle = if (customer != null) {
                    "${customer.address}${if (customer.neighborhood.isNotBlank()) " (${customer.neighborhood})" else ""} · ${customer.phone}"
                } else {
                    "@${user.username} · Complete su dirección para pedir"
                },
                icon = Icons.Default.ShoppingCart,
                trailing = {
                    OutlinedButton(
                        onClick = { showEditProfileDialog = true },
                        modifier = Modifier.testTag("client_edit_profile_button")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Editar datos")
                    }
                }
            )
            if (customer != null && !customer.active) {
                Spacer(modifier = Modifier.height(10.dp))
                InfoBanner(
                    text = "Su cuenta de cliente está temporalmente inactiva. Comuníquese al ${stringResource(R.string.company_phone)}.",
                    icon = Icons.Default.Info,
                    bgColor = AmberBg,
                    fgColor = AmberWarn
                )
            }
        }

        AguaCard {
            SectionHeader(
                title = "Hacer Pedido a Domicilio",
                subtitle = "Seleccione las cantidades que desea recibir",
                icon = Icons.Default.LocalShipping
            )
            Spacer(modifier = Modifier.height(10.dp))
            ClientQuantityStepper(
                label = "Botellón con Agua (Intercambio)",
                priceLabel = "${Formatters.formatCOP(botPub)} c/u (incl. ${Formatters.formatCOP(deliverySurcharge)} domic.)",
                qty = botEx,
                onChange = { botEx = it },
                tagPrefix = "qty_bot_ex"
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
            ClientQuantityStepper(
                label = "Botellón Nuevo con Agua (Envase)",
                priceLabel = "${Formatters.formatCOP(botPub + botCont)} c/u (incl. ${Formatters.formatCOP(deliverySurcharge)} domic.)",
                qty = botNew,
                onChange = { botNew = it },
                tagPrefix = "qty_bot_new"
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
            ClientQuantityStepper(
                label = "Bolsa de Hielo 3 kg",
                priceLabel = "${Formatters.formatCOP(hieloPub)} c/u",
                qty = hielo,
                onChange = { hielo = it },
                tagPrefix = "qty_hielo"
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
            ClientQuantityStepper(
                label = "Paca de Agua (24 uds)",
                priceLabel = "${Formatters.formatCOP(pacaPub)} c/u",
                qty = paca,
                onChange = { paca = it },
                enabled = true,
                tagPrefix = "qty_paca"
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
            ClientQuantityStepper(
                label = "Bolsa de Agua 6 Litros",
                priceLabel = "${Formatters.formatCOP(bolsaPub)} c/u",
                qty = bolsa6l,
                onChange = { bolsa6l = it },
                tagPrefix = "qty_bolsa6l"
            )

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = deliveryAddress,
                onValueChange = { deliveryAddress = it },
                label = { Text("Dirección de entrega") },
                leadingIcon = { Icon(Icons.Default.Home, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("client_order_address_input")
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = contactPhone,
                onValueChange = { contactPhone = it },
                label = { Text("Teléfono de contacto") },
                leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("client_order_phone_input")
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Indicaciones (ej: casa esquinera, timbre)") },
                modifier = Modifier.fillMaxWidth().testTag("client_order_notes_input")
            )

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Ubicación GPS para el domiciliario:",
                style = MaterialTheme.typography.labelLarge,
                color = IndigoNavy
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        if (LocationAndRouteUtils.hasLocationPermission(context)) {
                            captureCurrentGpsForOrder()
                        } else {
                            orderGpsLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("client_order_gps_button")
                ) {
                    Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Mi GPS")
                }
                OutlinedButton(
                    onClick = { showOrderMapPicker = true },
                    modifier = Modifier.weight(1.2f).testTag("client_order_map_button")
                ) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (orderLat != null) "Cambiar en Mapa" else "Fijar en Mapa")
                }
            }
            if (orderLat != null && orderLng != null) {
                Spacer(modifier = Modifier.height(4.dp))
                StatusBadge(
                    text = gpsBannerMsg ?: "Ubicación lista: ${LocationAndRouteUtils.formatCoords(orderLat!!, orderLng!!)}",
                    tone = BadgeTone.SUCCESS
                )
            } else if (gpsBannerMsg != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(gpsBannerMsg!!, style = MaterialTheme.typography.labelSmall, color = Slate600)
            }

            Spacer(modifier = Modifier.height(10.dp))
            KeyValueRow("Total del Pedido", Formatters.formatCOP(totalAmount), EmeraldOk, bold = true)
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = {
                    onCreateOrder(
                        botEx,
                        botNew,
                        hielo,
                        paca,
                        bolsa6l,
                        deliveryAddress,
                        contactPhone,
                        notes,
                        orderLat,
                        orderLng
                    )
                    botEx = 0
                    botNew = 0
                    hielo = 0
                    paca = 0
                    bolsa6l = 0
                    notes = ""
                },
                enabled = !isBusy && (botEx + botNew + hielo + paca + bolsa6l) > 0 && deliveryAddress.trim().length >= 5 && contactPhone.trim().length >= 7,
                colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("client_submit_order_button")
            ) {
                Text("Enviar Pedido a Domicilio", fontWeight = FontWeight.Bold)
            }
        }

        AguaCard {
            SectionHeader(title = "Mis Pedidos (${portal.orders.size})", icon = Icons.Default.ReceiptLong)
            Spacer(modifier = Modifier.height(8.dp))
            if (portal.orders.isEmpty()) {
                Text("Aún no has realizado pedidos.", style = MaterialTheme.typography.bodySmall, color = Slate600)
            } else {
                portal.orders.forEachIndexed { idx, o ->
                    if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Pedido #${o.id} · ${o.businessDate}", style = MaterialTheme.typography.titleSmall, color = IndigoNavy)
                            OrderStatusBadge(o.status)
                        }
                        Text(buildOrderItemsSummary(o), style = MaterialTheme.typography.bodySmall, color = IndigoNavy)
                        Text("Entrega: ${o.deliveryAddress}", style = MaterialTheme.typography.bodySmall, color = Slate600)
                        if (o.deliveryLatitude != null && o.deliveryLongitude != null) {
                            Text(
                                text = "Ubicación GPS adjunta (${LocationAndRouteUtils.formatCoords(o.deliveryLatitude, o.deliveryLongitude)})",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanDark
                            )
                        }
                        o.assignedDriverName?.let { drv ->
                            Text("Domiciliario asignado: $drv", style = MaterialTheme.typography.bodySmall, color = EmeraldOk, fontWeight = FontWeight.SemiBold)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MonoMoneyText(Formatters.formatCOP(o.totalAmount), IndigoNavy)
                            if (o.status == "pendiente") {
                                OutlinedButton(
                                    onClick = { onCancelOrder(o.id) },
                                    enabled = !isBusy,
                                    modifier = Modifier.testTag("client_cancel_order_${o.id}")
                                ) {
                                    Text("Cancelar Pedido", color = RoseError)
                                }
                            }
                        }
                    }
                }
            }
        }

        AguaCard {
            SectionHeader(title = "Contacto Agua Cristalina", icon = Icons.Default.Info)
            Spacer(modifier = Modifier.height(6.dp))
            KeyValueRow("Teléfono / WhatsApp", stringResource(R.string.company_phone), CyanDark)
            KeyValueRow("Planta", stringResource(R.string.company_address))
        }
    }
}

@Composable
private fun ClientQuantityStepper(
    label: String,
    priceLabel: String,
    qty: Int,
    onChange: (Int) -> Unit,
    enabled: Boolean = true,
    tagPrefix: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.titleSmall, color = if (enabled) IndigoNavy else Slate600)
            Text(priceLabel, style = MaterialTheme.typography.bodySmall, color = CyanDark)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { if (qty > 0) onChange(qty - 1) },
                enabled = enabled && qty > 0,
                modifier = Modifier.testTag("${tagPrefix}_minus")
            ) {
                Icon(Icons.Default.Remove, contentDescription = "Disminuir $label")
            }
            Surface(
                shape = MaterialTheme.shapes.small,
                color = BgSkySoft
            ) {
                Text(
                    text = qty.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    color = IndigoNavy,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
            IconButton(
                onClick = { onChange(qty + 1) },
                enabled = enabled,
                modifier = Modifier.testTag("${tagPrefix}_plus")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Aumentar $label")
            }
        }
    }
}
