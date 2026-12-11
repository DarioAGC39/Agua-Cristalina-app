package com.example.ui.screens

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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AppScreen
import com.example.model.AuthUser
import com.example.model.DashboardDto
import com.example.model.UserRole
import com.example.ui.components.AguaCard
import com.example.ui.components.BadgeTone
import com.example.ui.components.KeyValueRow
import com.example.ui.components.KpiCard
import com.example.ui.components.MonoMoneyText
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

@Composable
fun DashboardScreen(
    user: AuthUser,
    dashboard: DashboardDto?,
    isBusy: Boolean = false,
    onNavigate: (AppScreen) -> Unit,
    onCreateClientOrder: (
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
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _ -> },
    onCancelClientOrder: (orderId: Long) -> Unit = {},
    onAcceptClientOrder: (orderId: Long) -> Unit = {},
    onMarkClientOrderDelivered: (orderId: Long, paidAmount: Long, paymentNote: String) -> Unit = { _, _, _ -> },
    onUpdateOwnClientProfile: (phone: String, address: String, neighborhood: String, lat: Double?, lng: Double?) -> Unit = { _, _, _, _, _ -> },
    onCreateDriverSelfDispatch: (bot: Int, hielo: Int, paca: Int, bolsa6l: Int, notes: String) -> Unit = { _, _, _, _, _ -> },
    onUpdateDriverOwnDispatch: (dispatchId: Long, bot: Int, hielo: Int, paca: Int, bolsa6l: Int, notes: String) -> Unit = { _, _, _, _, _, _ -> },
    onRegisterDriverOwnReturn: (dispatchId: Long, botFull: Int, botNewSold: Int, botEmpty: Int, hieloRet: Int, pacaRet: Int, bolsaRet: Int, notes: String, customerFinalTotalOverride: Long?) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onUpdateDriverOwnReturn: (dispatchId: Long, botFull: Int, botNewSold: Int, botEmpty: Int, hieloRet: Int, pacaRet: Int, bolsaRet: Int, notes: String, customerFinalTotalOverride: Long?) -> Unit = { _, _, _, _, _, _, _, _, _ -> }
) {
    if (dashboard == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Cargando panel...", style = MaterialTheme.typography.bodyLarge, color = Slate600)
        }
        return
    }

    if (user.role == UserRole.OPERARIO && dashboard.operarioSummary != null) {
        OperarioPlantDashboard(user, dashboard, onNavigate)
        return
    }

    if (user.role == UserRole.DOMICILIARIO && dashboard.driverPortalSummary != null) {
        DomiciliarioDashboard(
            user = user,
            dashboard = dashboard,
            isBusy = isBusy,
            onAcceptClientOrder = onAcceptClientOrder,
            onMarkClientOrderDelivered = onMarkClientOrderDelivered,
            onCreateSelfDispatch = onCreateDriverSelfDispatch,
            onUpdateOwnDispatch = onUpdateDriverOwnDispatch,
            onRegisterOwnReturn = onRegisterDriverOwnReturn,
            onUpdateOwnReturn = onUpdateDriverOwnReturn
        )
        return
    }

    if (user.role == UserRole.CLIENTE && dashboard.clientPortalSummary != null) {
        ClientePortalDashboard(
            user = user,
            dashboard = dashboard,
            isBusy = isBusy,
            onCreateOrder = onCreateClientOrder,
            onCancelOrder = onCancelClientOrder,
            onUpdateProfile = onUpdateOwnClientProfile
        )
        return
    }

    val isJefe = user.role == UserRole.JEFE

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Jornada ${dashboard.businessDate}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = IndigoNavy
                )
                Text(
                    text = "Resumen operativo en tiempo real",
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate600
                )
            }
            StatusBadge(
                text = if (dashboard.dayClosed) "JORNADA CERRADA" else "JORNADA ABIERTA",
                tone = if (dashboard.dayClosed) BadgeTone.WARNING else BadgeTone.SUCCESS
            )
        }

        // Boss Private Finance Card
        dashboard.bossPrivateFinance?.let { boss ->
            AguaCard(containerColor = Color(0xFFF0F9FF), borderColor = BorderSky) {
                SectionHeader(
                    title = "Finanzas Privadas del Mes (${boss.monthPrefix})",
                    subtitle = "Visión exclusiva del Jefe / Propietario",
                    icon = Icons.Default.TrendingUp,
                    trailing = {
                        if (boss.pendingAdvancesCount > 0) {
                            StatusBadge(
                                text = "${boss.pendingAdvancesCount} anticipos pend.",
                                tone = BadgeTone.WARNING
                            )
                        }
                    }
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        label = "Ingresos del Mes",
                        value = Formatters.formatCOP(boss.monthRevenue),
                        caption = "Directa + Domic. + Convenios + Moto",
                        icon = Icons.Default.MonetizationOn,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        label = "Utilidad Estimada",
                        value = Formatters.formatCOP(boss.monthEstimatedProfit),
                        caption = "Ingresos - Compras/Gastos/Nómina",
                        accentColor = if (boss.monthEstimatedProfit >= 0) EmeraldOk else RoseError,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                KeyValueRow("Ventas Directas Mes", Formatters.formatCOP(boss.monthDirectSales))
                KeyValueRow("Domiciliarios Efectivo", Formatters.formatCOP(boss.monthDriversCompanySales))
                KeyValueRow("Facturación Convenios", Formatters.formatCOP(boss.monthContractsTotal), CyanDark)
                KeyValueRow("Alquiler Motos", Formatters.formatCOP(boss.monthMotoRental))
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                KeyValueRow("Compras Contado", "-${Formatters.formatCOP(boss.monthPurchases)}", RoseError)
                KeyValueRow("Gastos Mes", "-${Formatters.formatCOP(boss.monthExpenses)}", RoseError)
                KeyValueRow("Nómina Pagada", "-${Formatters.formatCOP(boss.monthPayroll)}", RoseError)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onNavigate(AppScreen.REPORTS_AUDIT) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_open_reports_btn")
                    ) {
                        Text("Reportes")
                    }
                    Button(
                        onClick = { onNavigate(AppScreen.FINANCE_PAYROLL) },
                        colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_open_finance_btn")
                    ) {
                        Text("Nómina y Gastos")
                    }
                }
            }
        }

        // Daily KPI Grid (2x2)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiCard(
                label = "Venta Directa Hoy",
                value = Formatters.formatCOP(dashboard.directSalesTotal),
                caption = "Bot: ${dashboard.directSalesBotellones} · Hielo: ${dashboard.directSalesHielo} · Pacas: ${dashboard.directSalesPacas}",
                icon = Icons.Default.PointOfSale,
                modifier = Modifier.weight(1f)
            )
            KpiCard(
                label = "Domiciliarios Empresa",
                value = Formatters.formatCOP(dashboard.driversCompanyProductsTotal),
                caption = "Viajes: ${dashboard.activeTripsCount} · Pend. retorno: ${dashboard.pendingReturnsCount}",
                icon = Icons.Default.LocalShipping,
                modifier = Modifier.weight(1f)
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiCard(
                label = "Efectivo Esperado Caja",
                value = Formatters.formatCOP(dashboard.cashExpected),
                caption = "Base ${Formatters.formatCOP(dashboard.cashOpeningBase)} · Estado: ${dashboard.cashStatus.uppercase()}",
                icon = Icons.Default.AccountBalanceWallet,
                modifier = Modifier.weight(1f)
            )
            KpiCard(
                label = "Convenios & Moto Hoy",
                value = Formatters.formatCOP(dashboard.driversContractsCompanyTotal),
                caption = "Alquiler moto: ${Formatters.formatCOP(dashboard.driversMotoRentalTotal)}",
                icon = Icons.Default.Business,
                modifier = Modifier.weight(1f)
            )
        }

        // Quick Action Navigation Chips
        AguaCard {
            SectionHeader(title = "Accesos Rápidos", icon = Icons.Default.CheckCircle)
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onNavigate(AppScreen.DIRECT_SALES) },
                    colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_sales_btn")
                ) {
                    Text(if (isJefe) "Ver Ventas" else "Venta Directa")
                }
                OutlinedButton(
                    onClick = { onNavigate(AppScreen.DELIVERIES) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_deliveries_btn")
                ) {
                    Text("Domiciliarios")
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onNavigate(AppScreen.INVENTORY) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_inventory_btn")
                ) {
                    Text("Inventario")
                }
                OutlinedButton(
                    onClick = { onNavigate(AppScreen.DAILY_CLOSING) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_closing_btn")
                ) {
                    Text("Cierre Diario")
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = { onNavigate(AppScreen.CLIENTS) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_clients_btn")
            ) {
                Icon(Icons.Default.People, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (dashboard.pendingClientOrdersCount > 0) {
                        "Clientes y Pedidos (${dashboard.pendingClientOrdersCount} activos)"
                    } else {
                        "Clientes y Pedidos a Domicilio"
                    }
                )
            }
        }

        // Commercial Inventory Summary
        AguaCard {
            SectionHeader(
                title = "Inventario Comercial y Tarifas",
                subtitle = "Saldo continuo acumulado en planta",
                icon = Icons.Default.Inventory2
            )
            Spacer(modifier = Modifier.height(10.dp))
            dashboard.products.forEachIndexed { idx, prod ->
                if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(prod.name, style = MaterialTheme.typography.titleSmall, color = IndigoNavy)
                        Text(
                            text = "Público: ${Formatters.formatCOP(prod.publicPrice)} · Domic.: ${Formatters.formatCOP(prod.preferentialPrice)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate600
                        )
                    }
                    if (prod.hasCommercialInventory) {
                        StatusBadge(
                            text = "${prod.currentStock} ${prod.unitLabel}s",
                            tone = if (prod.currentStock > 0) BadgeTone.INFO else BadgeTone.WARNING
                        )
                    } else {
                        StatusBadge(text = "Por viaje / Envase", tone = BadgeTone.NEUTRAL)
                    }
                }
            }
        }

        // Recent Movements
        AguaCard {
            SectionHeader(title = "Últimos Movimientos de Inventario", icon = Icons.Default.ReceiptLong)
            Spacer(modifier = Modifier.height(8.dp))
            if (dashboard.recentMovements.isEmpty()) {
                Text("Sin movimientos registrados aún.", style = MaterialTheme.typography.bodySmall, color = Slate600)
            } else {
                dashboard.recentMovements.take(8).forEachIndexed { idx, mov ->
                    if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${mov.productName} · ${mov.movementType.replace("_", " ")}",
                                style = MaterialTheme.typography.labelLarge,
                                color = IndigoNavy
                            )
                            Text(
                                text = "${mov.userName} · ${Formatters.shortDateTime(mov.createdAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate600
                            )
                        }
                        MonoMoneyText(
                            text = if (mov.quantityDelta > 0) "+${mov.quantityDelta}" else "${mov.quantityDelta}",
                            color = if (mov.quantityDelta >= 0) EmeraldOk else RoseError
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OperarioPlantDashboard(
    user: AuthUser,
    dashboard: DashboardDto,
    onNavigate: (AppScreen) -> Unit
) {
    val op = dashboard.operarioSummary!!
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        AguaCard(containerColor = BgSkySoft, borderColor = BorderSky) {
            SectionHeader(
                title = "Panel Operativo de Planta",
                subtitle = op.linkedEmployeeName?.let { "$it · ${op.linkedEmployeePosition ?: "Operario"}" } ?: user.fullName,
                icon = Icons.Default.Factory
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onNavigate(AppScreen.INVENTORY) },
                    colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Conteo Físico")
                }
                OutlinedButton(
                    onClick = { onNavigate(AppScreen.MATERIALS) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Tapas / Químicos")
                }
            }
        }

        AguaCard {
            SectionHeader(title = "Stock en Planta (Unidades)", icon = Icons.Default.Inventory2)
            Spacer(modifier = Modifier.height(8.dp))
            dashboard.products.filter { it.hasCommercialInventory }.forEachIndexed { idx, p ->
                if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(p.name, style = MaterialTheme.typography.titleSmall, color = IndigoNavy)
                    StatusBadge("${p.currentStock} ${p.unitLabel}s", BadgeTone.INFO)
                }
            }
        }

        AguaCard {
            SectionHeader(
                title = "Tapas, Bandas y Químicos",
                icon = Icons.Default.Science,
                trailing = {
                    if (op.pendingSupplyRequestsCount > 0) {
                        StatusBadge("${op.pendingSupplyRequestsCount} solicitudes", BadgeTone.WARNING)
                    }
                }
            )
            Spacer(modifier = Modifier.height(8.dp))
            KeyValueRow("Tapas finales hoy", "${op.tapasFinal ?: 0} uds")
            KeyValueRow("Bandas disponibles hoy", "${op.bandasFinalAvailable ?: 0} uds")
            KeyValueRow("Bandas usadas hoy", "${op.bandasUsed ?: 0} uds")
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            op.chemicals.forEach { chem ->
                val tone = when (chem.status) {
                    "disponible" -> BadgeTone.SUCCESS
                    "por_agotarse" -> BadgeTone.WARNING
                    else -> BadgeTone.ERROR
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(chem.name, style = MaterialTheme.typography.bodyMedium, color = IndigoNavy)
                    StatusBadge(chem.status.replace("_", " ").uppercase(), tone)
                }
            }
        }
    }
}
