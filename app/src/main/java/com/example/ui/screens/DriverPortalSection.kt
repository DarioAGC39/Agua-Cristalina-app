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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AuthUser
import com.example.model.ClientOrderDto
import com.example.model.DashboardDto
import com.example.ui.components.AguaCard
import com.example.ui.components.BadgeTone
import com.example.ui.components.DriverRouteMapCard
import com.example.ui.components.InfoBanner
import com.example.ui.components.KeyValueRow
import com.example.ui.components.KpiCard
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
internal fun DomiciliarioDashboard(
    user: AuthUser,
    dashboard: DashboardDto,
    isBusy: Boolean,
    onAcceptClientOrder: (orderId: Long) -> Unit,
    onMarkClientOrderDelivered: (orderId: Long, paidAmount: Long, paymentNote: String) -> Unit,
    onCreateSelfDispatch: (bot: Int, hielo: Int, paca: Int, bolsa6l: Int, notes: String) -> Unit = { _, _, _, _, _ -> },
    onUpdateOwnDispatch: (dispatchId: Long, bot: Int, hielo: Int, paca: Int, bolsa6l: Int, notes: String) -> Unit = { _, _, _, _, _, _ -> },
    onRegisterOwnReturn: (dispatchId: Long, botFull: Int, botNewSold: Int, botEmpty: Int, hieloRet: Int, pacaRet: Int, bolsaRet: Int, notes: String, customerFinalTotalOverride: Long?) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onUpdateOwnReturn: (dispatchId: Long, botFull: Int, botNewSold: Int, botEmpty: Int, hieloRet: Int, pacaRet: Int, bolsaRet: Int, notes: String, customerFinalTotalOverride: Long?) -> Unit = { _, _, _, _, _, _, _, _, _ -> }
) {
    val portal = dashboard.driverPortalSummary!!
    val driver = portal.driver
    val settlement = portal.settlement

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var driverLat by remember { mutableStateOf<Double?>(null) }
    var driverLng by remember { mutableStateOf<Double?>(null) }
    var returnTargetDispatch by remember { mutableStateOf<com.example.model.DeliveryDispatchDto?>(null) }
    var editOwnDispatchTarget by remember { mutableStateOf<com.example.model.DeliveryDispatchDto?>(null) }
    var editOwnReturnTarget by remember { mutableStateOf<com.example.model.DeliveryDispatchDto?>(null) }
    var deliverPaymentTarget by remember { mutableStateOf<ClientOrderDto?>(null) }
    var deliveryInfoOrderTarget by remember { mutableStateOf<ClientOrderDto?>(null) }

    deliveryInfoOrderTarget?.let { order ->
        OrderDeliveryInfoDialog(
            order = order,
            onDismiss = { deliveryInfoOrderTarget = null }
        )
    }

    deliverPaymentTarget?.let { order ->
        ConfirmOrderDeliveryPaymentDialog(
            order = order,
            products = dashboard.products,
            onDismiss = { deliverPaymentTarget = null },
            onConfirm = { paidAmount, paymentNote ->
                onMarkClientOrderDelivered(order.id, paidAmount, paymentNote)
                deliverPaymentTarget = null
            }
        )
    }

    returnTargetDispatch?.let { d ->
        DriverReturnTripDialog(
            dispatch = d,
            products = dashboard.products,
            deliverySurcharge = dashboard.botellonDeliverySurcharge,
            onDismiss = { returnTargetDispatch = null },
            onConfirm = { botFull, botNewSold, botEmpty, hieloRet, pacaRet, bolsaRet, notes, customerFinalTotal ->
                onRegisterOwnReturn(d.id, botFull, botNewSold, botEmpty, hieloRet, pacaRet, bolsaRet, notes, customerFinalTotal)
                returnTargetDispatch = null
            }
        )
    }

    editOwnDispatchTarget?.let { d ->
        EditDispatchDialog(
            dispatch = d,
            onDismiss = { editOwnDispatchTarget = null },
            onConfirm = { bot, hielo, paca, bolsa6l, notes ->
                onUpdateOwnDispatch(d.id, bot, hielo, paca, bolsa6l, notes)
                editOwnDispatchTarget = null
            }
        )
    }

    editOwnReturnTarget?.let { d ->
        d.returnRecord?.let { existingRet ->
            DriverReturnTripDialog(
                dispatch = d,
                products = dashboard.products,
                deliverySurcharge = dashboard.botellonDeliverySurcharge,
                existingReturn = existingRet,
                onDismiss = { editOwnReturnTarget = null },
                onConfirm = { botFull, botNewSold, botEmpty, hieloRet, pacaRet, bolsaRet, notes, customerFinalTotal ->
                    onUpdateOwnReturn(d.id, botFull, botNewSold, botEmpty, hieloRet, pacaRet, bolsaRet, notes, customerFinalTotal)
                    editOwnReturnTarget = null
                }
            )
        }
    }

    fun refreshDriverGps() {
        scope.launch {
            val coords = LocationAndRouteUtils.getCurrentDeviceLocation(context)
            if (coords != null) {
                driverLat = coords.first
                driverLng = coords.second
            }
        }
    }

    val gpsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) refreshDriverGps()
    }

    fun requestDriverGpsOrAskPermission() {
        if (LocationAndRouteUtils.hasLocationPermission(context)) {
            refreshDriverGps()
        } else {
            gpsPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    LaunchedEffect(Unit) {
        if (LocationAndRouteUtils.hasLocationPermission(context)) {
            refreshDriverGps()
        }
    }

    val activeAssignedOrders = remember(portal.assignedClientOrders) {
        portal.assignedClientOrders.filter { it.status == "en_camino" }
    }
    val completedAssignedOrders = remember(portal.assignedClientOrders) {
        portal.assignedClientOrders.filter { it.status == "entregado" }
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
                title = driver?.fullName ?: user.fullName,
                subtitle = if (driver != null) {
                    "Placa: ${driver.vehiclePlate.ifBlank { "N/A" }} · Tel: ${driver.phone.ifBlank { "-" }}"
                } else {
                    "@${user.username} · Domiciliario"
                },
                icon = Icons.Default.LocalShipping,
                trailing = {
                    StatusBadge(
                        text = if (portal.dayClosed) "JORNADA CERRADA" else "JORNADA ABIERTA",
                        tone = if (portal.dayClosed) BadgeTone.WARNING else BadgeTone.SUCCESS
                    )
                }
            )
            if (driver == null) {
                Spacer(modifier = Modifier.height(10.dp))
                InfoBanner(
                    text = "Su cuenta aún no está vinculada a un perfil de domiciliario. Solicite al Jefe o Administrador vincular su usuario en el módulo de Domiciliarios.",
                    icon = Icons.Default.Info,
                    bgColor = AmberBg,
                    fgColor = AmberWarn
                )
            } else if (!driver.active) {
                Spacer(modifier = Modifier.height(10.dp))
                InfoBanner(
                    text = "Su perfil de domiciliario figura como INACTIVO. No puede aceptar pedidos ni registrar nuevas salidas hasta que el Jefe o Administrador lo reactive.",
                    icon = Icons.Default.Info,
                    bgColor = AmberBg,
                    fgColor = AmberWarn
                )
            }
        }

        if (driver != null) {
            // 1. Pedidos aceptados con mapa interactivo y ruta GPS (prioritario cuando hay entregas en camino)
            if (activeAssignedOrders.isNotEmpty()) {
                AguaCard(borderColor = CyanPrimary) {
                    SectionHeader(
                        title = "Mis Pedidos en Camino (${activeAssignedOrders.size})",
                        subtitle = "Mapa del cliente y ruta GPS para entrega",
                        icon = Icons.Default.Navigation,
                        trailing = {
                            StatusBadge("${activeAssignedOrders.size} por entregar", BadgeTone.INFO)
                        }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    activeAssignedOrders.forEachIndexed { idx, o ->
                        if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Pedido #${o.id} · ${o.customerName}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = IndigoNavy,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${o.businessDate} · ${Formatters.shortTime(o.createdAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Slate600
                                    )
                                }
                                MonoMoneyText(Formatters.formatCOP(o.totalAmount), EmeraldOk)
                            }

                            Text(
                                text = buildOrderItemsSummary(o),
                                style = MaterialTheme.typography.bodySmall,
                                color = IndigoNavy,
                                fontWeight = FontWeight.SemiBold
                            )

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Home, contentDescription = null, tint = CyanDark, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(o.deliveryAddress, style = MaterialTheme.typography.bodySmall, color = Slate600)
                            }

                            if (o.notes.isNotBlank()) {
                                Text("Indicaciones: ${o.notes}", style = MaterialTheme.typography.bodySmall, color = CyanDark)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { LocationAndRouteUtils.launchDialCustomer(context, o.contactPhone) },
                                    modifier = Modifier.weight(1f).testTag("driver_call_customer_${o.id}")
                                ) {
                                    Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Llamar ${o.contactPhone}")
                                }
                                Button(
                                    onClick = { deliverPaymentTarget = o },
                                    enabled = !isBusy,
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk),
                                    modifier = Modifier.weight(1f).testTag("driver_deliver_order_btn_${o.id}")
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Entregar y Cobrar", fontWeight = FontWeight.Bold)
                                }
                            }

                            OutlinedButton(
                                onClick = { deliveryInfoOrderTarget = o },
                                modifier = Modifier.fillMaxWidth().testTag("driver_order_info_btn_${o.id}")
                            ) {
                                Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Ver info básica de entrega")
                            }

                            DriverRouteMapCard(
                                customerName = o.customerName,
                                address = o.deliveryAddress,
                                phone = o.contactPhone,
                                destLat = o.deliveryLatitude,
                                destLng = o.deliveryLongitude,
                                driverLat = driverLat,
                                driverLng = driverLng,
                                onRequestDriverGps = { requestDriverGpsOrAskPermission() }
                            )
                        }
                    }
                }
            }

            // 2. Ingresar productos a sacar y llevar la cuenta del día
            if (!portal.dayClosed && driver.active) {
                DriverSelfDispatchCard(
                    products = dashboard.products,
                    deliverySurcharge = dashboard.botellonDeliverySurcharge,
                    isBusy = isBusy,
                    onCreateSelfDispatch = onCreateSelfDispatch
                )
            }

            DriverRunningProductAccountCard(
                businessDate = dashboard.businessDate,
                portal = portal
            )

            // 3. Pedidos disponibles para aceptar por el vendedor a domicilio
            if (driver.active) {
                AguaCard {
                    SectionHeader(
                        title = "Pedidos Nuevos por Aceptar (${portal.availableClientOrders.size})",
                        subtitle = "Toca 'Aceptar Pedido' para tomarlo y abrir la ruta",
                        icon = Icons.Default.ShoppingBag
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (portal.availableClientOrders.isEmpty()) {
                        Text(
                            text = "No hay pedidos pendientes por aceptar en este momento.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate600
                        )
                    } else {
                        portal.availableClientOrders.forEachIndexed { idx, o ->
                            if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Pedido #${o.id} · ${o.customerName}", style = MaterialTheme.typography.titleSmall, color = IndigoNavy, fontWeight = FontWeight.Bold)
                                        Text("${o.deliveryAddress} · Tel: ${o.contactPhone}", style = MaterialTheme.typography.bodySmall, color = Slate600)
                                    }
                                    StatusBadge(
                                        text = if (o.deliveryLatitude != null && o.deliveryLongitude != null) "CON MAPA GPS" else "DIRECCIÓN",
                                        tone = if (o.deliveryLatitude != null && o.deliveryLongitude != null) BadgeTone.SUCCESS else BadgeTone.WARNING
                                    )
                                }
                                Text(buildOrderItemsSummary(o), style = MaterialTheme.typography.bodySmall, color = IndigoNavy)
                                if (o.notes.isNotBlank()) {
                                    Text("Nota: ${o.notes}", style = MaterialTheme.typography.bodySmall, color = Slate600)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    MonoMoneyText("Cobrar: ${Formatters.formatCOP(o.totalAmount)}", IndigoNavy)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(
                                            onClick = { deliveryInfoOrderTarget = o },
                                            modifier = Modifier.testTag("driver_available_order_info_btn_${o.id}")
                                        ) {
                                            Text("Info")
                                        }
                                        Button(
                                            onClick = { onAcceptClientOrder(o.id) },
                                            enabled = !isBusy,
                                            colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
                                            modifier = Modifier.testTag("accept_client_order_btn_${o.id}")
                                        ) {
                                            Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Aceptar Pedido", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (completedAssignedOrders.isNotEmpty()) {
                AguaCard {
                    SectionHeader(title = "Entregas Completadas (${completedAssignedOrders.size})", icon = Icons.Default.CheckCircle)
                    Spacer(modifier = Modifier.height(6.dp))
                    completedAssignedOrders.take(5).forEachIndexed { idx, o ->
                        if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("#${o.id} · ${o.customerName}", style = MaterialTheme.typography.titleSmall, color = IndigoNavy)
                                Text(o.deliveryAddress, style = MaterialTheme.typography.bodySmall, color = Slate600)
                                Text(
                                    text = "Pagado: ${Formatters.formatCOP(o.paidAmount ?: o.totalAmount)} · Ganancia: +${Formatters.formatCOP(o.driverProfit)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldOk,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                MonoMoneyText(Formatters.formatCOP(o.paidAmount ?: o.totalAmount), IndigoNavy)
                                Text(
                                    text = "+${Formatters.formatCOP(o.driverProfit)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldOk,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiCard(
                    label = "Total Liquidado Hoy",
                    value = Formatters.formatCOP(settlement?.totalDueToCompany ?: 0L),
                    caption = "Retornado + Moto ${Formatters.formatCOP(settlement?.motoRentalFee ?: 0L)}",
                    icon = Icons.Default.AccountBalanceWallet,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    label = "Mi Ganancia Neta",
                    value = Formatters.formatCOP(portal.liveNetProfit),
                    caption = if (portal.paidDeliveriesCount > 0) {
                        "${portal.paidDeliveriesCount} ent. pagadas (${Formatters.formatCOP(portal.paidDeliveriesProfit)}) + viajes"
                    } else {
                        "Entregas pagadas + viajes y comisiones"
                    },
                    accentColor = EmeraldOk,
                    icon = Icons.Default.TrendingUp,
                    modifier = Modifier.weight(1f)
                )
            }

            AguaCard {
                SectionHeader(
                    title = "Mi Liquidación (${dashboard.businessDate})",
                    icon = Icons.Default.ReceiptLong,
                    trailing = {
                        StatusBadge(
                            text = if (settlement?.settled == true) "LIQUIDADO" else "PENDIENTE",
                            tone = if (settlement?.settled == true) BadgeTone.SUCCESS else BadgeTone.WARNING
                        )
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (settlement == null || (settlement.tripsCount == 0 && settlement.paidDeliveriesCount == 0)) {
                    Text("No tiene salidas, entregas pagadas ni liquidación registradas para esta fecha.", style = MaterialTheme.typography.bodySmall, color = Slate600)
                } else {
                    if (settlement.paidDeliveriesCount > 0) {
                        KeyValueRow(
                            "Entregas pagadas hoy (${settlement.paidDeliveriesCount})",
                            Formatters.formatCOP(settlement.paidDeliveriesPublicTotal),
                            CyanDark
                        )
                        KeyValueRow(
                            "Ganancia entregas pagadas",
                            Formatters.formatCOP(settlement.paidDeliveriesProfit),
                            EmeraldOk
                        )
                    }
                    KeyValueRow("Viajes realizados / Pendientes", "${settlement.tripsCount} / ${settlement.pendingReturnsCount}")
                    KeyValueRow("Productos regulares empresa", Formatters.formatCOP(settlement.regularProductsDue))
                    if (settlement.contractsCount > 0) {
                        KeyValueRow("(-) Comisión por convenios", "-${Formatters.formatCOP(settlement.contractsDriverCommission)}", CyanDark)
                    }
                    KeyValueRow("Neto productos empresa", Formatters.formatCOP(settlement.netProductsDueToCompany))
                    KeyValueRow("(+) Alquiler moto", Formatters.formatCOP(settlement.motoRentalFee))
                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    KeyValueRow("Total a entregar hoy", Formatters.formatCOP(settlement.totalDueToCompany), IndigoNavy, bold = true)
                    KeyValueRow("Mi ganancia neta", Formatters.formatCOP(portal.liveNetProfit), EmeraldOk, bold = true)
                    if (settlement.settled) {
                        KeyValueRow("Efectivo entregado", Formatters.formatCOP(settlement.cashDelivered), EmeraldOk)
                        KeyValueRow("Diferencia pendiente", Formatters.formatCOP(settlement.pendingDifference), if (settlement.pendingDifference == 0L) EmeraldOk else RoseError)
                    }
                }
            }

            AguaCard {
                SectionHeader(title = "Mis Viajes de la Jornada (${portal.dispatches.size})", icon = Icons.Default.LocalShipping)
                Spacer(modifier = Modifier.height(8.dp))
                if (portal.dispatches.isEmpty()) {
                    Text("Sin viajes registrados hoy.", style = MaterialTheme.typography.bodySmall, color = Slate600)
                } else {
                    portal.dispatches.forEachIndexed { idx, d ->
                        if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Viaje #${d.tripNumber} · ${Formatters.shortTime(d.dispatchedAt)}", style = MaterialTheme.typography.titleSmall, color = IndigoNavy)
                                StatusBadge(
                                    text = if (d.returnRecord != null) "RETORNADO" else "EN RUTA",
                                    tone = if (d.returnRecord != null) BadgeTone.SUCCESS else BadgeTone.WARNING
                                )
                            }
                            Text(
                                "Salida: Bot=${d.botellonesOut}, Hielo=${d.hieloOut}, Pacas=${d.pacasOut}, 6L=${d.bolsas6lOut}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate600
                            )
                            if (d.notes.isNotBlank()) {
                                Text("Nota: ${d.notes}", style = MaterialTheme.typography.labelSmall, color = Slate600)
                            }
                            if (d.returnRecord != null) {
                                val r = d.returnRecord
                                Text(
                                    "Vendido: Bot.Int=${r.botellonesExchangeSold}, Bot.Nvo=${r.botellonesNewSold}, Hielo=${r.hieloSold}, Pacas=${r.pacasSold}, 6L=${r.bolsas6lSold}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EmeraldOk
                                )
                                KeyValueRow("Cobrado al cliente", Formatters.formatCOP(r.publicTotal), CyanDark)
                                KeyValueRow("Empresa a cobrar", Formatters.formatCOP(r.companyTotal), IndigoNavy)
                                KeyValueRow("Mi ganancia viaje", Formatters.formatCOP(r.driverMargin), EmeraldOk, bold = true)
                                if (!portal.dayClosed && settlement?.settled != true && r.recordedBy == user.id) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    OutlinedButton(
                                        onClick = { editOwnReturnTarget = d },
                                        enabled = !isBusy,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("driver_edit_return_btn_${d.id}")
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Editar Retorno Viaje #${d.tripNumber}")
                                    }
                                }
                            } else if (!portal.dayClosed) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (d.recordedBy == user.id) {
                                        OutlinedButton(
                                            onClick = { editOwnDispatchTarget = d },
                                            enabled = !isBusy,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("driver_edit_dispatch_btn_${d.id}")
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Editar Salida")
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { returnTargetDispatch = d },
                                        enabled = !isBusy,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("driver_return_trip_btn_${d.id}")
                                    ) {
                                        Text("Retorno #${d.tripNumber}")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (portal.contracts.isNotEmpty()) {
                AguaCard {
                    SectionHeader(title = "Mis Entregas por Convenio (${portal.contracts.size})", icon = Icons.Default.Description)
                    Spacer(modifier = Modifier.height(8.dp))
                    portal.contracts.forEachIndexed { idx, c ->
                        if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("${c.companyName} · Vale ${c.voucherNumber.ifBlank { "S/N" }}", style = MaterialTheme.typography.titleSmall, color = IndigoNavy)
                            c.items.forEach { item ->
                                Text("  • ${item.quantity}x ${item.productName}", style = MaterialTheme.typography.bodySmall, color = Slate600)
                            }
                            KeyValueRow("Mi comisión convenio", Formatters.formatCOP(c.totalDriverCommission), EmeraldOk)
                        }
                    }
                }
            }
        }

        AguaCard {
            SectionHeader(title = "Tarifas Vigentes de Productos", icon = Icons.Default.Inventory2)
            Spacer(modifier = Modifier.height(8.dp))
            dashboard.products.forEachIndexed { idx, prod ->
                if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(prod.name, style = MaterialTheme.typography.titleSmall, color = IndigoNavy)
                        val customerText = if (prod.code == com.example.model.ProductCode.BOTELLON_AGUA) {
                            val totalWithDelivery = (prod.publicPrice ?: 5000L) + dashboard.botellonDeliverySurcharge
                            "Cliente: ${Formatters.formatCOP(totalWithDelivery)} (incl. ${Formatters.formatCOP(dashboard.botellonDeliverySurcharge)} domic.)"
                        } else {
                            "Cliente: ${Formatters.formatCOP(prod.publicPrice)}"
                        }
                        Text(
                            text = "$customerText · Empresa: ${Formatters.formatCOP(prod.preferentialPrice)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate600
                        )
                    }
                }
            }
        }
    }
}
