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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AssignmentReturn
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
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
import com.example.model.ContractProductCode
import com.example.model.DeliveryDispatchDto
import com.example.model.DriverContractDto
import com.example.model.DriverDto
import com.example.model.DriverSettlementDto
import com.example.model.PartnerCompanyDto
import com.example.model.PartnerCompanyMonthlyRowDto
import com.example.model.ProductDto
import com.example.model.UserRole
import com.example.ui.components.AguaCard
import com.example.ui.components.BadgeTone
import com.example.ui.components.DayClosedBanner
import com.example.ui.components.KeyValueRow
import com.example.ui.components.MonoMoneyText
import com.example.ui.components.NumberInputField
import com.example.ui.components.ReadOnlyBossBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.theme.CyanDark
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.IndigoNavy
import com.example.ui.theme.RoseError
import com.example.ui.theme.Slate600
import com.example.util.Formatters

@Composable
fun DeliveriesScreen(
    user: AuthUser,
    businessDate: String,
    activeMonth: String,
    dayClosed: Boolean,
    products: List<ProductDto> = emptyList(),
    deliverySurcharge: Long = 1000L,
    drivers: List<DriverDto>,
    dispatches: List<DeliveryDispatchDto>,
    settlements: List<DriverSettlementDto>,
    partnerCompanies: List<PartnerCompanyDto>,
    driverContracts: List<DriverContractDto>,
    partnerMonthlyRows: List<PartnerCompanyMonthlyRowDto>,
    partnerMonthlyContracts: List<DriverContractDto>,
    isBusy: Boolean,
    onCreateDispatch: (driverId: Long, bot: Int, hielo: Int, paca: Int, bolsa6l: Int, notes: String) -> Unit,
    onUpdateDispatch: (dispatchId: Long, bot: Int, hielo: Int, paca: Int, bolsa6l: Int, notes: String) -> Unit = { _, _, _, _, _, _ -> },
    onRegisterReturn: (dispatchId: Long, botFull: Int, botNewSold: Int, botEmpty: Int, hieloRet: Int, pacaRet: Int, bolsaRet: Int, notes: String, customerFinalTotalOverride: Long?) -> Unit,
    onUpdateReturn: (dispatchId: Long, botFull: Int, botNewSold: Int, botEmpty: Int, hieloRet: Int, pacaRet: Int, bolsaRet: Int, notes: String, customerFinalTotalOverride: Long?) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onSettleDriver: (driverId: Long, cashDelivered: Long, motoFeeOverride: Long?, notes: String) -> Unit,
    onCreateDriver: (name: String, doc: String, phone: String, plate: String, motoRate: Long?, createAccount: Boolean, username: String, password: String) -> Unit,
    onCreateAccountForDriver: (driverId: Long, username: String, password: String) -> Unit,
    onToggleDriverActive: (driverId: Long, active: Boolean) -> Unit,
    onUpdateDriver: (
        driverId: Long,
        fullName: String,
        documentNumber: String,
        phone: String,
        vehiclePlate: String,
        motoRentalRate: Long?,
        active: Boolean,
        username: String?,
        newPassword: String?
    ) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onDeleteDriver: (driverId: Long) -> Unit = {},
    onCreateContract: (driverId: Long, companyId: Long, voucher: String, quantities: Map<ContractProductCode, Int>, notes: String) -> Unit,
    onDeleteContract: (contractId: Long) -> Unit,
    onCreatePartnerCompany: (name: String, nit: String, contact: String, phone: String, address: String, notes: String) -> Unit,
    onUpdatePartnerTariff: (companyId: Long, code: ContractProductCode, companyPrice: Long, driverCommission: Long) -> Unit
) {
    val isJefe = user.role == UserRole.JEFE
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Salidas y Retornos", "Convenios", "Liquidación", "Empresas", "Domiciliarios")

    var returnTargetDispatch by remember { mutableStateOf<DeliveryDispatchDto?>(null) }
    var editDispatchTarget by remember { mutableStateOf<DeliveryDispatchDto?>(null) }
    var editReturnTarget by remember { mutableStateOf<DeliveryDispatchDto?>(null) }

    // Return Dialog
    returnTargetDispatch?.let { d ->
        DriverReturnTripDialog(
            dispatch = d,
            products = products,
            deliverySurcharge = deliverySurcharge,
            titleText = "Retorno Viaje #${d.tripNumber} · ${d.driverName}",
            onDismiss = { returnTargetDispatch = null },
            onConfirm = { botFull, botNewSold, botEmpty, hieloRet, pacaRet, bolsaRet, notes, customTotal ->
                onRegisterReturn(d.id, botFull, botNewSold, botEmpty, hieloRet, pacaRet, bolsaRet, notes, customTotal)
                returnTargetDispatch = null
            }
        )
    }

    // Edit Own Dispatch Dialog
    editDispatchTarget?.let { d ->
        EditDispatchDialog(
            dispatch = d,
            onDismiss = { editDispatchTarget = null },
            onConfirm = { bot, hielo, paca, bolsa6l, notes ->
                onUpdateDispatch(d.id, bot, hielo, paca, bolsa6l, notes)
                editDispatchTarget = null
            }
        )
    }

    // Edit Own Return Dialog
    editReturnTarget?.let { d ->
        d.returnRecord?.let { existingRet ->
            DriverReturnTripDialog(
                dispatch = d,
                products = products,
                deliverySurcharge = deliverySurcharge,
                existingReturn = existingRet,
                titleText = "Editar Retorno Viaje #${d.tripNumber} · ${d.driverName}",
                onDismiss = { editReturnTarget = null },
                onConfirm = { botFull, botNewSold, botEmpty, hieloRet, pacaRet, bolsaRet, notes, customTotal ->
                    onUpdateReturn(d.id, botFull, botNewSold, botEmpty, hieloRet, pacaRet, bolsaRet, notes, customTotal)
                    editReturnTarget = null
                }
            )
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            edgePadding = 12.dp
        ) {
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
            if (isJefe && selectedTab !in listOf(3, 4)) {
                ReadOnlyBossBanner("El Jefe consulta entregas, contratos y liquidaciones; las salidas y retornos los registra el Administrador.")
            }
            if (dayClosed && selectedTab in listOf(0, 1, 2)) {
                DayClosedBanner(businessDate)
            }

            when (selectedTab) {
                0 -> DispatchesAndReturnsTab(
                    currentUserId = user.id,
                    isJefe = isJefe,
                    dayClosed = dayClosed,
                    drivers = drivers.filter { it.active },
                    dispatches = dispatches,
                    settlements = settlements,
                    isBusy = isBusy,
                    onCreateDispatch = onCreateDispatch,
                    onEditDispatch = { editDispatchTarget = it },
                    onOpenReturn = { returnTargetDispatch = it },
                    onEditReturn = { editReturnTarget = it }
                )
                1 -> DriverContractsTab(
                    isJefe = isJefe,
                    dayClosed = dayClosed,
                    settlements = settlements,
                    companies = partnerCompanies.filter { it.active },
                    contracts = driverContracts,
                    isBusy = isBusy,
                    onCreateContract = onCreateContract,
                    onDeleteContract = onDeleteContract
                )
                2 -> DriverSettlementsTab(
                    isJefe = isJefe,
                    dayClosed = dayClosed,
                    settlements = settlements,
                    isBusy = isBusy,
                    onSettleDriver = onSettleDriver
                )
                3 -> PartnerAgreementsSubTab(
                    isJefe = isJefe,
                    activeMonth = activeMonth,
                    companies = partnerCompanies,
                    monthlyRows = partnerMonthlyRows,
                    monthlyContracts = partnerMonthlyContracts,
                    isBusy = isBusy,
                    onCreateCompany = onCreatePartnerCompany,
                    onUpdateTariff = onUpdatePartnerTariff
                )
                4 -> DriversManagementTab(
                    isJefe = isJefe,
                    drivers = drivers,
                    isBusy = isBusy,
                    onCreateDriver = onCreateDriver,
                    onCreateAccountForDriver = onCreateAccountForDriver,
                    onToggleDriverActive = onToggleDriverActive,
                    onUpdateDriver = onUpdateDriver,
                    onDeleteDriver = onDeleteDriver
                )
            }
        }
    }
}

@Composable
private fun DispatchesAndReturnsTab(
    currentUserId: Long,
    isJefe: Boolean,
    dayClosed: Boolean,
    drivers: List<DriverDto>,
    dispatches: List<DeliveryDispatchDto>,
    settlements: List<DriverSettlementDto>,
    isBusy: Boolean,
    onCreateDispatch: (Long, Int, Int, Int, Int, String) -> Unit,
    onEditDispatch: (DeliveryDispatchDto) -> Unit,
    onOpenReturn: (DeliveryDispatchDto) -> Unit,
    onEditReturn: (DeliveryDispatchDto) -> Unit
) {
    var selectedDriverId by remember(drivers) { mutableStateOf(drivers.firstOrNull()?.id) }
    var botStr by remember { mutableStateOf("") }
    var hieloStr by remember { mutableStateOf("") }
    var pacaStr by remember { mutableStateOf("") }
    var bolsaStr by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    if (!isJefe && !dayClosed) {
        AguaCard {
            SectionHeader(
                title = "Registrar Salida de Domiciliario",
                subtitle = "Máximo 5 botellones por viaje · Descuenta inventario comercial",
                icon = Icons.Default.LocalShipping
            )
            Spacer(modifier = Modifier.height(10.dp))
            if (drivers.isEmpty()) {
                Text("Registre al menos un domiciliario activo en la pestaña 'Domiciliarios'.", style = MaterialTheme.typography.bodySmall, color = RoseError)
            } else {
                Text("Domiciliario:", style = MaterialTheme.typography.labelLarge, color = IndigoNavy)
                Spacer(modifier = Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    drivers.forEach { d ->
                        FilterChip(
                            selected = selectedDriverId == d.id,
                            onClick = { selectedDriverId = d.id },
                            label = { Text(d.fullName.split(" ").first()) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberInputField(botStr, { botStr = it }, "Botellones (máx 5)", modifier = Modifier.weight(1f))
                    NumberInputField(hieloStr, { hieloStr = it }, "Hielo 3kg", modifier = Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberInputField(pacaStr, { pacaStr = it }, "Pacas 24", modifier = Modifier.weight(1f))
                    NumberInputField(bolsaStr, { bolsaStr = it }, "Bolsas 6L", modifier = Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(notes, { notes = it }, label = { Text("Ruta / Observaciones") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        selectedDriverId?.let { id ->
                            onCreateDispatch(
                                id,
                                botStr.toIntOrNull() ?: 0,
                                hieloStr.toIntOrNull() ?: 0,
                                pacaStr.toIntOrNull() ?: 0,
                                bolsaStr.toIntOrNull() ?: 0,
                                notes
                            )
                            botStr = ""
                            hieloStr = ""
                            pacaStr = ""
                            bolsaStr = ""
                            notes = ""
                        }
                    },
                    enabled = !isBusy && selectedDriverId != null,
                    colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("register_dispatch_button")
                ) {
                    Text("Registrar Salida de Viaje", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    AguaCard {
        SectionHeader(title = "Viajes de la Jornada (${dispatches.size})", icon = Icons.Default.AssignmentReturn)
        Spacer(modifier = Modifier.height(8.dp))
        if (dispatches.isEmpty()) {
            Text("No hay viajes registrados para esta fecha.", style = MaterialTheme.typography.bodySmall, color = Slate600)
        } else {
            val settledDriverIds = settlements.filter { it.settled }.map { it.driverId }.toSet()
            dispatches.forEachIndexed { idx, d ->
                if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                val isOwnRecord = d.recordedBy == currentUserId && !d.createdByDriver
                val isDriverSettled = d.driverId in settledDriverIds
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${d.driverName} · Viaje #${d.tripNumber}", style = MaterialTheme.typography.titleSmall, color = IndigoNavy)
                            Text(
                                text = when {
                                    d.createdByDriver -> "Registrado por domiciliario (${d.recordedByName}) · Protegido"
                                    isOwnRecord -> "Registrado por mi cuenta (${d.recordedByName})"
                                    else -> "Registrado por ${d.recordedByName}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (d.createdByDriver) CyanDark else Slate600
                            )
                        }
                        StatusBadge(
                            text = if (d.returnRecord != null) "RETORNADO" else "EN RUTA",
                            tone = if (d.returnRecord != null) BadgeTone.SUCCESS else BadgeTone.WARNING
                        )
                    }
                    Text(
                        "Salida (${Formatters.shortTime(d.dispatchedAt)}): Bot=${d.botellonesOut}, Hielo=${d.hieloOut}, Pacas=${d.pacasOut}, 6L=${d.bolsas6lOut}",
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
                        KeyValueRow("Valor final al cliente", Formatters.formatCOP(r.publicTotal), CyanDark)
                        KeyValueRow("Empresa a cobrar (tarifa pref.)", Formatters.formatCOP(r.companyTotal), IndigoNavy)
                        KeyValueRow("Ganancia domiciliario", Formatters.formatCOP(r.driverMargin), EmeraldOk, bold = true)
                        if (!isJefe && !dayClosed && !d.createdByDriver && !r.createdByDriver && r.recordedBy == currentUserId && !isDriverSettled) {
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedButton(
                                onClick = { onEditReturn(d) },
                                enabled = !isBusy,
                                modifier = Modifier.fillMaxWidth().testTag("admin_edit_return_btn_${d.id}")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Editar Retorno Viaje #${d.tripNumber}")
                            }
                        }
                    } else if (!isJefe && !dayClosed) {
                        if (d.createdByDriver) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                Icon(Icons.Default.Lock, contentDescription = "Registro protegido", tint = Slate600, modifier = Modifier.size(15.dp))
                                Text(
                                    "Salida creada por el domiciliario: el Administrador no puede modificar ni cerrar este viaje.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Slate600
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (isOwnRecord) {
                                    OutlinedButton(
                                        onClick = { onEditDispatch(d) },
                                        enabled = !isBusy,
                                        modifier = Modifier.weight(1f).testTag("admin_edit_dispatch_btn_${d.id}")
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Editar Salida")
                                    }
                                }
                                OutlinedButton(
                                    onClick = { onOpenReturn(d) },
                                    enabled = !isBusy,
                                    modifier = Modifier.weight(1f).testTag("admin_register_return_btn_${d.id}")
                                ) {
                                    Text("Retorno #${d.tripNumber}")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DriverContractsTab(
    isJefe: Boolean,
    dayClosed: Boolean,
    settlements: List<DriverSettlementDto>,
    companies: List<PartnerCompanyDto>,
    contracts: List<DriverContractDto>,
    isBusy: Boolean,
    onCreateContract: (Long, Long, String, Map<ContractProductCode, Int>, String) -> Unit,
    onDeleteContract: (Long) -> Unit
) {
    var selectedDriverId by remember(settlements) { mutableStateOf(settlements.firstOrNull()?.driverId) }
    var selectedCompanyId by remember(companies) { mutableStateOf(companies.firstOrNull()?.id) }
    var voucher by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    val qtyMap = remember { mutableStateMapOf<ContractProductCode, String>() }

    if (!isJefe && !dayClosed) {
        AguaCard {
            SectionHeader(
                title = "Asignar Entrega por Convenio",
                subtitle = "Se descuenta de las unidades cobradas al domiciliario y suma comisión al cierre",
                icon = Icons.Default.Description
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (settlements.isEmpty() || companies.isEmpty()) {
                Text("Se requiere al menos un domiciliario con retorno registrado y una empresa convenio activa.", style = MaterialTheme.typography.bodySmall, color = Slate600)
            } else {
                Text("Domiciliario:", style = MaterialTheme.typography.labelLarge, color = IndigoNavy)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    settlements.forEach { s ->
                        FilterChip(
                            selected = selectedDriverId == s.driverId,
                            onClick = { selectedDriverId = s.driverId },
                            label = { Text(s.driverName.split(" ").first()) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text("Empresa Convenio:", style = MaterialTheme.typography.labelLarge, color = IndigoNavy)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    companies.forEach { c ->
                        FilterChip(
                            selected = selectedCompanyId == c.id,
                            onClick = { selectedCompanyId = c.id },
                            label = { Text(c.name) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(voucher, { voucher = it }, label = { Text("No. Vale / Remisión") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                ContractProductCode.entries.forEach { code ->
                    NumberInputField(
                        value = qtyMap[code] ?: "",
                        onValueChange = { qtyMap[code] = it },
                        label = code.displayName
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }
                OutlinedTextField(notes, { notes = it }, label = { Text("Observaciones") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        val dId = selectedDriverId ?: return@Button
                        val cId = selectedCompanyId ?: return@Button
                        val parsed = ContractProductCode.entries.associateWith { (qtyMap[it]?.toIntOrNull() ?: 0) }
                        onCreateContract(dId, cId, voucher, parsed, notes)
                        voucher = ""
                        notes = ""
                        qtyMap.clear()
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Registrar Entrega por Convenio", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    AguaCard {
        SectionHeader(title = "Contratos de la Jornada (${contracts.size})", icon = Icons.Default.Description)
        Spacer(modifier = Modifier.height(8.dp))
        if (contracts.isEmpty()) {
            Text("Sin entregas por convenio registradas hoy.", style = MaterialTheme.typography.bodySmall, color = Slate600)
        } else {
            contracts.forEachIndexed { idx, c ->
                if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${c.companyName} · ${c.driverName}", style = MaterialTheme.typography.titleSmall, color = IndigoNavy)
                        Text("Vale: ${c.voucherNumber.ifBlank { "S/N" }} · Factura: ${Formatters.formatCOP(c.totalCompanyAmount)} · Comisión Dom.: ${Formatters.formatCOP(c.totalDriverCommission)}", style = MaterialTheme.typography.bodySmall, color = Slate600)
                        c.items.forEach { item ->
                            Text("  • ${item.quantity}x ${item.productName}", style = MaterialTheme.typography.bodySmall, color = Slate600)
                        }
                    }
                    if (!isJefe && !dayClosed) {
                        IconButton(onClick = { onDeleteContract(c.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Anular contrato", tint = RoseError)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DriverSettlementsTab(
    isJefe: Boolean,
    dayClosed: Boolean,
    settlements: List<DriverSettlementDto>,
    isBusy: Boolean,
    onSettleDriver: (Long, Long, Long?, String) -> Unit
) {
    if (settlements.isEmpty()) {
        AguaCard {
            Text("No hay domiciliarios activos para liquidar.", style = MaterialTheme.typography.bodyMedium, color = Slate600)
        }
        return
    }
    settlements.forEach { s ->
        var cashInput by remember(s.driverId, s.cashDelivered, s.totalDueToCompany) {
            mutableStateOf((if (s.settled) s.cashDelivered else maxOf(0L, s.totalDueToCompany)).toString())
        }
        var motoInput by remember(s.driverId, s.motoRentalFee) {
            mutableStateOf(s.motoRentalFee.toString())
        }
        var notes by remember(s.driverId, s.notes) { mutableStateOf(s.notes) }

        AguaCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(s.driverName, style = MaterialTheme.typography.titleMedium, color = IndigoNavy)
                    Text("Placa: ${s.vehiclePlate.ifBlank { "N/A" }} · Viajes: ${s.tripsCount} (Pend: ${s.pendingReturnsCount})", style = MaterialTheme.typography.bodySmall, color = Slate600)
                }
                StatusBadge(
                    text = if (s.settled) "LIQUIDADO" else "PENDIENTE",
                    tone = if (s.settled) BadgeTone.SUCCESS else BadgeTone.WARNING
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            KeyValueRow("Productos regulares empresa", Formatters.formatCOP(s.regularProductsDue))
            if (s.contractsCount > 0) {
                KeyValueRow("(-) Comisión contratos convenio", "-${Formatters.formatCOP(s.contractsDriverCommission)}", CyanDark)
            }
            KeyValueRow("Neto productos a entregar", Formatters.formatCOP(s.netProductsDueToCompany))
            KeyValueRow("(+) Alquiler moto", Formatters.formatCOP(s.motoRentalFee))
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            KeyValueRow("Total a entregar hoy", Formatters.formatCOP(s.totalDueToCompany), IndigoNavy, bold = true)
            KeyValueRow("Ganancia neta domiciliario", Formatters.formatCOP(s.driverGrossMargin), EmeraldOk)
            if (s.settled) {
                KeyValueRow("Efectivo entregado", Formatters.formatCOP(s.cashDelivered), EmeraldOk, bold = true)
                KeyValueRow("Diferencia pendiente", Formatters.formatCOP(s.pendingDifference), if (s.pendingDifference == 0L) EmeraldOk else RoseError)
            }

            if (!isJefe && !dayClosed && s.pendingReturnsCount == 0 && s.tripsCount > 0) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberInputField(cashInput, { cashInput = it }, "Efectivo entregado", modifier = Modifier.weight(1f))
                    NumberInputField(motoInput, { motoInput = it }, "Alquiler moto", modifier = Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(notes, { notes = it }, label = { Text("Notas de liquidación") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        onSettleDriver(
                            s.driverId,
                            cashInput.toLongOrNull() ?: 0L,
                            motoInput.toLongOrNull(),
                            notes
                        )
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(if (s.settled) "Actualizar Liquidación" else "Registrar Liquidación", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun DriversManagementTab(
    isJefe: Boolean,
    drivers: List<DriverDto>,
    isBusy: Boolean,
    onCreateDriver: (String, String, String, String, Long?, Boolean, String, String) -> Unit,
    onCreateAccountForDriver: (Long, String, String) -> Unit,
    onToggleDriverActive: (Long, Boolean) -> Unit,
    onUpdateDriver: (Long, String, String, String, String, Long?, Boolean, String?, String?) -> Unit,
    onDeleteDriver: (Long) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var doc by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var plate by remember { mutableStateOf("") }
    var motoRate by remember { mutableStateOf("") }
    var createAccount by remember(isJefe) { mutableStateOf(isJefe) }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    var accountDialogDriver by remember { mutableStateOf<DriverDto?>(null) }
    var detailDialogDriver by remember { mutableStateOf<DriverDto?>(null) }
    var editDialogDriver by remember { mutableStateOf<DriverDto?>(null) }
    var deleteDialogDriver by remember { mutableStateOf<DriverDto?>(null) }

    detailDialogDriver?.let { target ->
        DriverDetailDialog(
            driver = target,
            showAccountInfo = isJefe,
            onDismiss = { detailDialogDriver = null }
        )
    }

    editDialogDriver?.let { target ->
        EditDriverDialog(
            driver = target,
            onDismiss = { editDialogDriver = null },
            onSave = { fName, dDoc, ph, pl, mRate, act, usr, pass ->
                onUpdateDriver(target.id, fName, dDoc, ph, pl, mRate, act, usr, pass)
                editDialogDriver = null
            }
        )
    }

    deleteDialogDriver?.let { target ->
        DeleteAccountConfirmDialog(
            title = "Eliminar Domiciliario",
            accountName = target.fullName + (target.linkedUsername?.let { " (@$it)" } ?: ""),
            detailText = "Se eliminará la cuenta de acceso del domiciliario. Si ya tiene viajes registrados, su historial operativo quedará archivado sin acceso.",
            onDismiss = { deleteDialogDriver = null },
            onConfirm = {
                onDeleteDriver(target.id)
                deleteDialogDriver = null
            }
        )
    }

    accountDialogDriver?.let { target ->
        val suggested = remember(target.id) {
            target.fullName.trim().lowercase()
                .replace(Regex("[^a-z0-9]+"), ".")
                .trim('.')
                .take(24)
        }
        var dlgUser by remember(target.id) { mutableStateOf(suggested) }
        var dlgPass by remember(target.id) { mutableStateOf("") }
        var dlgShowPass by remember(target.id) { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { accountDialogDriver = null },
            title = { Text("Crear Cuenta · ${target.fullName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "El domiciliario podrá iniciar sesión en la app para consultar sus viajes, convenios y liquidación diaria.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate600
                    )
                    OutlinedTextField(
                        value = dlgUser,
                        onValueChange = { dlgUser = it },
                        label = { Text("Usuario (ej: carlos.moto)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dialog_driver_username_input")
                    )
                    OutlinedTextField(
                        value = dlgPass,
                        onValueChange = { dlgPass = it },
                        label = { Text("Contraseña inicial (mín. 8 caracteres)") },
                        visualTransformation = if (dlgShowPass) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { dlgShowPass = !dlgShowPass }) {
                                Icon(
                                    imageVector = if (dlgShowPass) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = "Mostrar contraseña"
                                )
                            }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dialog_driver_password_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateAccountForDriver(target.id, dlgUser, dlgPass)
                        accountDialogDriver = null
                    },
                    enabled = !isBusy && dlgUser.trim().length >= 3 && dlgPass.length >= 8,
                    colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
                    modifier = Modifier.testTag("dialog_driver_create_account_confirm")
                ) {
                    Text("Crear Cuenta")
                }
            },
            dismissButton = {
                TextButton(onClick = { accountDialogDriver = null }) { Text("Cancelar") }
            }
        )
    }

    AguaCard {
        SectionHeader(
            title = "Registrar Nuevo Domiciliario",
            subtitle = "Incluye opción para crear su cuenta de acceso a la app",
            icon = Icons.Default.Add
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(name, { name = it }, label = { Text("Nombre completo") }, modifier = Modifier.fillMaxWidth().testTag("driver_name_input"))
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(doc, { doc = it }, label = { Text("Cédula") }, modifier = Modifier.weight(1f))
            OutlinedTextField(phone, { phone = it }, label = { Text("Teléfono") }, modifier = Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(plate, { plate = it }, label = { Text("Placa Moto") }, modifier = Modifier.weight(1f))
            NumberInputField(motoRate, { motoRate = it }, "Alquiler moto (opcional)", modifier = Modifier.weight(1f))
        }
        if (isJefe) {
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Crear cuenta de acceso", style = MaterialTheme.typography.titleSmall, color = IndigoNavy)
                    Text("Permite iniciar sesión con rol Domiciliario", style = MaterialTheme.typography.bodySmall, color = Slate600)
                }
                Switch(
                    checked = createAccount,
                    onCheckedChange = { createAccount = it },
                    modifier = Modifier.testTag("driver_create_account_switch")
                )
            }
            if (createAccount) {
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("Usuario de acceso (ej: carlos.moto)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("driver_username_input")
                )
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("driver_password_input")
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        val effectiveCreateAccount = isJefe && createAccount
        val accountInputsValid = !effectiveCreateAccount || (username.trim().length >= 3 && password.length >= 8)
        Button(
            onClick = {
                onCreateDriver(name, doc, phone, plate, motoRate.toLongOrNull(), effectiveCreateAccount, username, password)
                name = ""
                doc = ""
                phone = ""
                plate = ""
                motoRate = ""
                username = ""
                password = ""
            },
            enabled = !isBusy && name.trim().length >= 3 && accountInputsValid,
            colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_driver_button")
        ) {
            Text(if (effectiveCreateAccount) "Guardar Domiciliario y Cuenta" else "Guardar Domiciliario", fontWeight = FontWeight.Bold)
        }
    }

    AguaCard {
        SectionHeader(title = "Listado de Domiciliarios (${drivers.size})", icon = Icons.Default.Badge)
        Spacer(modifier = Modifier.height(8.dp))
        if (drivers.isEmpty()) {
            Text("No hay domiciliarios registrados.", style = MaterialTheme.typography.bodySmall, color = Slate600)
        } else {
            drivers.forEachIndexed { idx, d ->
                if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(d.fullName, style = MaterialTheme.typography.titleSmall, color = IndigoNavy)
                            Text("Placa: ${d.vehiclePlate.ifBlank { "N/A" }} · Tel: ${d.phone.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall, color = Slate600)
                        }
                        StatusBadge(
                            text = if (d.active) "ACTIVO" else "DESACTIVADO",
                            tone = if (d.active) BadgeTone.SUCCESS else BadgeTone.ERROR
                        )
                    }
                    if (isJefe) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (d.linkedUsername != null) {
                                StatusBadge(text = "Cuenta: @${d.linkedUsername}", tone = BadgeTone.SUCCESS)
                            } else {
                                StatusBadge(text = "Sin cuenta de acceso", tone = BadgeTone.NEUTRAL)
                                OutlinedButton(
                                    onClick = { accountDialogDriver = d },
                                    enabled = !isBusy,
                                    modifier = Modifier.testTag("create_driver_account_btn_${d.id}")
                                ) {
                                    Icon(Icons.Default.PersonAdd, contentDescription = null)
                                    Spacer(modifier = Modifier.padding(horizontal = 3.dp))
                                    Text("Crear Cuenta")
                                }
                            }
                        }
                        AccountActionButtonsRow(
                            accountActive = d.active,
                            canDeactivateOrDelete = true,
                            isBusy = isBusy,
                            testPrefix = "driver_${d.id}",
                            onView = { detailDialogDriver = d },
                            onEdit = { editDialogDriver = d },
                            onToggleActive = { onToggleDriverActive(d.id, !d.active) },
                            onDelete = { deleteDialogDriver = d }
                        )
                    } else {
                        OutlinedButton(
                            onClick = { detailDialogDriver = d },
                            modifier = Modifier.testTag("driver_${d.id}_basic_info_btn")
                        ) {
                            Text("Ver info básica")
                        }
                    }
                }
            }
        }
    }
}
