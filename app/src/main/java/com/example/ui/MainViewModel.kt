package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AguaCristalinaApp
import com.example.data.repository.AuthRepository
import com.example.data.repository.DomainValidationException
import com.example.data.repository.OperationsRepository
import com.example.data.repository.PlantCashFinanceRepository
import com.example.model.ActivityLogDto
import com.example.model.AppScreen
import com.example.model.AuthUser
import com.example.model.CashSummaryDto
import com.example.model.ChemicalStatusDto
import com.example.model.ClientOrderDto
import com.example.model.ClosingHistoryItemDto
import com.example.model.ContractProductCode
import com.example.model.CustomerDto
import com.example.model.DailyClosingSummaryDto
import com.example.model.DashboardDto
import com.example.model.DeliveryDispatchDto
import com.example.model.DirectSaleDto
import com.example.model.DriverContractDto
import com.example.model.DriverDto
import com.example.model.DriverSettlementDto
import com.example.model.EmployeeDto
import com.example.model.ExpenseDto
import com.example.model.InventoryEntryDto
import com.example.model.InventoryMovementDto
import com.example.model.MaterialsDailyDto
import com.example.model.PartnerCompanyDto
import com.example.model.PartnerCompanyMonthlyRowDto
import com.example.model.PasswordResetTokenDto
import com.example.model.PermissionKey
import com.example.model.PhysicalCountDto
import com.example.model.PriceHistoryItemDto
import com.example.model.ProductCode
import com.example.model.ProductDto
import com.example.model.PurchaseDto
import com.example.model.ReportSummaryDto
import com.example.model.SalaryAdvanceDto
import com.example.model.SalaryPaymentDto
import com.example.model.SupplyRequestDto
import com.example.model.UserAdminDto
import com.example.model.UserRole
import com.example.util.ColombiaTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AppUiState(
    val initializing: Boolean = true,
    val needsSetup: Boolean = false,
    val currentUser: AuthUser? = null,
    val businessDate: String = ColombiaTime.today(),
    val activeMonth: String = ColombiaTime.currentMonth(),
    val currentScreen: AppScreen = AppScreen.DASHBOARD,
    val isBusy: Boolean = false,
    val message: String? = null,
    val isError: Boolean = false,
    // Shared Domain Data
    val products: List<ProductDto> = emptyList(),
    val dashboard: DashboardDto? = null,
    val inventoryEntries: List<InventoryEntryDto> = emptyList(),
    val physicalCounts: List<PhysicalCountDto> = emptyList(),
    val inventoryMovements: List<InventoryMovementDto> = emptyList(),
    val directSales: List<DirectSaleDto> = emptyList(),
    val drivers: List<DriverDto> = emptyList(),
    val dispatches: List<DeliveryDispatchDto> = emptyList(),
    val settlements: List<DriverSettlementDto> = emptyList(),
    val partnerCompanies: List<PartnerCompanyDto> = emptyList(),
    val driverContracts: List<DriverContractDto> = emptyList(),
    val partnerMonthlyRows: List<PartnerCompanyMonthlyRowDto> = emptyList(),
    val partnerMonthlyContracts: List<DriverContractDto> = emptyList(),
    val closingSummary: DailyClosingSummaryDto? = null,
    val closingHistory: List<ClosingHistoryItemDto> = emptyList(),
    val priceHistory: List<PriceHistoryItemDto> = emptyList(),
    val motoRentalRate: Long = 3000L,
    val cashBaseAmount: Long = 50000L,
    val botellonDeliverySurcharge: Long = 1000L,
    val materialsRecord: MaterialsDailyDto? = null,
    val chemicals: List<ChemicalStatusDto> = emptyList(),
    val supplyRequests: List<SupplyRequestDto> = emptyList(),
    val cashSummary: CashSummaryDto? = null,
    val purchases: List<PurchaseDto> = emptyList(),
    val expenses: List<ExpenseDto> = emptyList(),
    val employees: List<EmployeeDto> = emptyList(),
    val advances: List<SalaryAdvanceDto> = emptyList(),
    val salaryPayments: List<SalaryPaymentDto> = emptyList(),
    val reportSummary: ReportSummaryDto? = null,
    val reportPeriod: String = "monthly",
    val auditLogs: List<ActivityLogDto> = emptyList(),
    val usersAdmin: List<UserAdminDto> = emptyList(),
    val customers: List<CustomerDto> = emptyList(),
    val clientOrders: List<ClientOrderDto> = emptyList(),
    val lastGeneratedResetToken: PasswordResetTokenDto? = null,
    val purchaseThankYouVoiceEventId: Long = 0L
)

class MainViewModel(
    private val authRepo: AuthRepository,
    private val opsRepo: OperationsRepository,
    private val pfRepo: PlantCashFinanceRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AppUiState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val hasUsers = authRepo.hasAnyUser()
            _uiState.update { it.copy(initializing = false, needsSetup = !hasUsers) }
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null, isError = false) }
    }

    fun clearPurchaseThankYouVoiceEvent() {
        _uiState.update { it.copy(purchaseThankYouVoiceEventId = 0L) }
    }

    private fun showSuccess(msg: String) {
        _uiState.update { it.copy(isBusy = false, message = msg, isError = false) }
    }

    private fun showError(msg: String) {
        _uiState.update { it.copy(isBusy = false, message = msg, isError = true) }
    }

    fun selectScreen(screen: AppScreen) {
        _uiState.update { it.copy(currentScreen = screen) }
        refreshAllData()
    }

    fun setBusinessDate(date: String) {
        if (!ColombiaTime.isValidDateStr(date)) return
        _uiState.update { it.copy(businessDate = date, activeMonth = date.substring(0, 7)) }
        refreshAllData()
    }

    fun setReportPeriod(period: String) {
        _uiState.update { it.copy(reportPeriod = period) }
        refreshAllData()
    }

    fun setupInitialJefe(fullName: String, username: String, password: String, confirm: String) {
        if (password != confirm) {
            showError("Las contraseñas no coinciden.")
            return
        }
        runAction("Cuenta de Jefe configurada e iniciada.") {
            val user = authRepo.setupInitialJefe(fullName, username, password)
            _uiState.update { it.copy(needsSetup = false, currentUser = user, currentScreen = AppScreen.DASHBOARD) }
        }
    }

    fun login(username: String, password: String) {
        runAction(null) {
            val user = authRepo.login(username, password)
            _uiState.update { it.copy(currentUser = user, currentScreen = AppScreen.DASHBOARD) }
        }
    }

    fun registerClientSelf(
        fullName: String,
        phone: String,
        address: String,
        neighborhood: String,
        username: String,
        password: String,
        confirm: String,
        latitude: Double? = null,
        longitude: Double? = null
    ) {
        if (password != confirm) {
            showError("Las contraseñas no coinciden.")
            return
        }
        runAction("¡Cuenta de cliente creada! Bienvenido a Agua Cristalina.") {
            val user = authRepo.registerClientSelf(
                fullName = fullName,
                phone = phone,
                address = address,
                neighborhood = neighborhood,
                username = username,
                password = password,
                latitude = latitude,
                longitude = longitude
            )
            _uiState.update { it.copy(needsSetup = false, currentUser = user, currentScreen = AppScreen.DASHBOARD) }
        }
    }

    fun resetPasswordWithToken(token: String, newPassword: String, confirm: String) {
        if (newPassword != confirm) {
            showError("Las contraseñas no coinciden.")
            return
        }
        runAction("Contraseña restablecida. Ya puede iniciar sesión.") {
            authRepo.resetPasswordWithToken(token, newPassword)
        }
    }

    fun logout() {
        _uiState.update {
            AppUiState(
                initializing = false,
                needsSetup = false,
                currentUser = null,
                businessDate = ColombiaTime.today(),
                activeMonth = ColombiaTime.currentMonth()
            )
        }
    }

    fun refreshAllData() {
        val user = _uiState.value.currentUser ?: return
        val date = if (user.role == UserRole.CLIENTE) ColombiaTime.today() else _uiState.value.businessDate
        val month = _uiState.value.activeMonth
        val period = _uiState.value.reportPeriod

        viewModelScope.launch {
            runCatching {
                val freshUser = authRepo.getUserById(user.id)
                if (freshUser == null || !freshUser.active) {
                    _uiState.update {
                        AppUiState(
                            initializing = false,
                            needsSetup = false,
                            currentUser = null,
                            businessDate = ColombiaTime.today(),
                            activeMonth = ColombiaTime.currentMonth(),
                            message = "Su cuenta está inactiva. Contacte al Jefe o Administrador.",
                            isError = true
                        )
                    }
                    return@runCatching
                }
                val isOperario = freshUser.role == UserRole.OPERARIO
                val isJefe = freshUser.role == UserRole.JEFE
                val isDomiciliario = freshUser.role == UserRole.DOMICILIARIO
                val isCliente = freshUser.role == UserRole.CLIENTE
                val isRestrictedPortal = isDomiciliario || isCliente
                val isStaffFull = !isOperario && !isRestrictedPortal
                val products = opsRepo.getEffectiveProductsForDate(date, maskPricesForOperario = isOperario)
                val dashboard = pfRepo.getDashboard(freshUser, date)
                val (entries, counts, movements) = if (!isRestrictedPortal) opsRepo.getInventoryDay(date, freshUser) else Triple(emptyList(), emptyList(), emptyList())
                val (matRecord, chemicals, supplyReqs) = if (!isRestrictedPortal) pfRepo.getMaterialsState(date, freshUser) else Triple(null, emptyList(), emptyList())
                val employees = if (!isRestrictedPortal) pfRepo.getEmployees(freshUser) else emptyList()
                val advances = if (!isRestrictedPortal) pfRepo.getAdvances(freshUser) else emptyList()
                val auditLogs = if (!isRestrictedPortal) pfRepo.getAuditLogs(freshUser) else emptyList()

                val directSales = if (isStaffFull) opsRepo.getDirectSalesByDate(date) else emptyList()
                val drivers = if (isStaffFull) opsRepo.getDrivers() else emptyList()
                val dispatches = if (isStaffFull) opsRepo.getDispatchesForDay(date) else emptyList()
                val settlements = if (isStaffFull) opsRepo.buildDriverSettlements(date) else emptyList()
                val partnerCompanies = if (isStaffFull) opsRepo.getPartnerCompanies(date) else emptyList()
                val driverContracts = if (isStaffFull) opsRepo.getDriverContractsByDate(date) else emptyList()
                val (closingSum, closingHist) = if (isStaffFull) pfRepo.getClosingSummary(date) else (null to emptyList())
                val cashSummary = if (isStaffFull) pfRepo.getCashSummary(date) else null
                val expenses = if (isStaffFull) pfRepo.getExpenses(freshUser, date, month) else emptyList()
                val customers = if (isStaffFull) opsRepo.getCustomers() else emptyList()
                val clientOrders = if (isStaffFull) opsRepo.getClientOrders() else emptyList()

                val priceHist = if (isJefe) opsRepo.getPriceHistory() else emptyList()
                val motoRate = opsRepo.getAppConfigLong("moto_rental_rate", 3000L)
                val cashBase = opsRepo.getAppConfigLong("cash_base_amount", 50000L)
                val deliverySurcharge = opsRepo.getAppConfigLong("botellon_delivery_surcharge", 1000L)
                val (monthlyRows, monthlyContracts) = if (isJefe) opsRepo.getMonthlyPartnerSummary(freshUser, month, null) else (emptyList<PartnerCompanyMonthlyRowDto>() to emptyList<DriverContractDto>())
                val purchases = if (isJefe) pfRepo.getPurchases(freshUser, month) else emptyList()
                val salaryPayments = if (isJefe) pfRepo.getSalaryPayments(freshUser) else emptyList()
                val reportSummary = if (isJefe) pfRepo.getReports(freshUser, period, date) else null
                val usersAdmin = if (isJefe) authRepo.listUsers(freshUser) else emptyList()

                _uiState.update {
                    it.copy(
                        currentUser = freshUser,
                        businessDate = date,
                        activeMonth = date.substring(0, 7),
                        products = products,
                        dashboard = dashboard,
                        inventoryEntries = entries,
                        physicalCounts = counts,
                        inventoryMovements = movements,
                        directSales = directSales,
                        drivers = drivers,
                        dispatches = dispatches,
                        settlements = settlements,
                        partnerCompanies = partnerCompanies,
                        driverContracts = driverContracts,
                        partnerMonthlyRows = monthlyRows,
                        partnerMonthlyContracts = monthlyContracts,
                        closingSummary = closingSum,
                        closingHistory = closingHist,
                        priceHistory = priceHist,
                        motoRentalRate = motoRate,
                        cashBaseAmount = cashBase,
                        botellonDeliverySurcharge = deliverySurcharge,
                        materialsRecord = matRecord,
                        chemicals = chemicals,
                        supplyRequests = supplyReqs,
                        cashSummary = cashSummary,
                        purchases = purchases,
                        expenses = expenses,
                        employees = employees,
                        advances = advances,
                        salaryPayments = salaryPayments,
                        reportSummary = reportSummary,
                        auditLogs = auditLogs,
                        usersAdmin = usersAdmin,
                        customers = customers,
                        clientOrders = clientOrders
                    )
                }
            }.onFailure { err ->
                showError(err.message ?: "Error al cargar datos.")
            }
        }
    }

    // ==================== ACTION WRAPPERS ====================
    private fun runAction(successMessage: String?, block: suspend () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, message = null) }
            try {
                block()
                if (_uiState.value.currentUser != null) {
                    refreshAllData()
                }
                if (successMessage != null) showSuccess(successMessage)
                else _uiState.update { it.copy(isBusy = false) }
            } catch (e: DomainValidationException) {
                showError(e.message ?: "Validación fallida.")
            } catch (e: Exception) {
                showError(e.message ?: "Error inesperado.")
            }
        }
    }

    fun addInventoryEntry(productCode: ProductCode, quantity: Int, notes: String) {
        val user = _uiState.value.currentUser ?: return
        val date = _uiState.value.businessDate
        runAction("Entrada de inventario registrada.") {
            opsRepo.addInventoryEntry(user, date, productCode, quantity, notes)
        }
    }

    fun savePhysicalCount(productCode: ProductCode, physicalStock: Int, participants: String, observations: String, confirm: Boolean) {
        val user = _uiState.value.currentUser ?: return
        val date = _uiState.value.businessDate
        runAction(if (confirm && user.role != UserRole.OPERARIO) "Conteo físico confirmado." else "Conteo guardado en revisión.") {
            opsRepo.savePhysicalCount(user, date, productCode, physicalStock, participants, observations, confirm)
        }
    }

    fun authorizedInventoryAdjustment(productCode: ProductCode, newStock: Int, reason: String) {
        val user = _uiState.value.currentUser ?: return
        val date = _uiState.value.businessDate
        runAction("Ajuste autorizado aplicado.") {
            opsRepo.authorizedInventoryAdjustment(user, date, productCode, newStock, reason)
        }
    }

    fun registerDirectSale(botEx: Int, botNew: Int, hielo: Int, paca: Int, bolsa6l: Int, notes: String) {
        val user = _uiState.value.currentUser ?: return
        val date = _uiState.value.businessDate
        runAction("Venta directa registrada.") {
            opsRepo.registerDirectSale(user, date, botEx, botNew, hielo, paca, bolsa6l, notes)
        }
    }

    fun updateDirectSale(saleId: Long, botEx: Int, botNew: Int, hielo: Int, paca: Int, bolsa6l: Int, notes: String) {
        val user = _uiState.value.currentUser ?: return
        runAction("Venta directa actualizada.") {
            opsRepo.updateDirectSale(user, saleId, botEx, botNew, hielo, paca, bolsa6l, notes)
        }
    }

    fun createDriver(
        name: String,
        doc: String,
        phone: String,
        plate: String,
        motoRate: Long?,
        createAccount: Boolean = false,
        username: String = "",
        password: String = ""
    ) {
        val user = _uiState.value.currentUser ?: return
        runAction(if (createAccount) "Domiciliario y cuenta de acceso registrados." else "Domiciliario registrado.") {
            opsRepo.createDriver(user, name, doc, phone, plate, motoRate, createAccount, username, password)
        }
    }

    fun createAccountForDriver(driverId: Long, username: String, password: String) {
        val user = _uiState.value.currentUser ?: return
        runAction("Cuenta de acceso de domiciliario creada.") {
            opsRepo.createAccountForDriver(user, driverId, username, password)
        }
    }

    fun toggleDriverActive(driverId: Long, active: Boolean) {
        val user = _uiState.value.currentUser ?: return
        runAction("Estado de domiciliario actualizado.") {
            opsRepo.toggleDriverActive(user, driverId, active)
        }
    }

    fun updateDriver(
        driverId: Long,
        fullName: String,
        documentNumber: String,
        phone: String,
        vehiclePlate: String,
        motoRentalRate: Long?,
        active: Boolean,
        username: String? = null,
        newPassword: String? = null
    ) {
        val user = _uiState.value.currentUser ?: return
        runAction("Información de domiciliario actualizada.") {
            opsRepo.updateDriver(
                actor = user,
                driverId = driverId,
                fullName = fullName,
                documentNumber = documentNumber,
                phone = phone,
                vehiclePlate = vehiclePlate,
                motoRentalRate = motoRentalRate,
                active = active,
                username = username,
                newPassword = newPassword
            )
        }
    }

    fun deleteDriver(driverId: Long) {
        val user = _uiState.value.currentUser ?: return
        runAction("Domiciliario y su cuenta procesados.") {
            opsRepo.deleteDriver(user, driverId)
        }
    }

    fun createDispatch(driverId: Long, bot: Int, hielo: Int, paca: Int, bolsa6l: Int, notes: String) {
        val user = _uiState.value.currentUser ?: return
        val date = _uiState.value.businessDate
        runAction("Salida de domiciliario registrada.") {
            opsRepo.createDispatch(user, date, driverId, bot, hielo, paca, bolsa6l, notes)
        }
    }

    fun createSelfDispatch(bot: Int, hielo: Int, paca: Int, bolsa6l: Int, notes: String) {
        val user = _uiState.value.currentUser ?: return
        val date = _uiState.value.businessDate
        runAction("Salida de productos registrada y sumada a tu cuenta.") {
            opsRepo.createSelfDispatch(user, date, bot, hielo, paca, bolsa6l, notes)
        }
    }

    fun updateDispatch(dispatchId: Long, bot: Int, hielo: Int, paca: Int, bolsa6l: Int, notes: String) {
        val user = _uiState.value.currentUser ?: return
        runAction("Salida de productos actualizada.") {
            opsRepo.updateDispatch(user, dispatchId, bot, hielo, paca, bolsa6l, notes)
        }
    }

    fun registerReturn(
        dispatchId: Long,
        botFull: Int,
        botNewSold: Int,
        botEmpty: Int,
        hieloRet: Int,
        pacaRet: Int,
        bolsaRet: Int,
        notes: String,
        customerFinalTotalOverride: Long? = null
    ) {
        val user = _uiState.value.currentUser ?: return
        runAction("Retorno registrado correctamente.") {
            opsRepo.registerReturn(
                actor = user,
                dispatchId = dispatchId,
                botellonesFullReturned = botFull,
                botellonesNewSold = botNewSold,
                botellonesEmptyReturned = botEmpty,
                hieloReturned = hieloRet,
                pacasReturned = pacaRet,
                bolsas6lReturned = bolsaRet,
                notes = notes,
                customerFinalTotalOverride = customerFinalTotalOverride
            )
        }
    }

    fun updateReturn(
        dispatchId: Long,
        botFull: Int,
        botNewSold: Int,
        botEmpty: Int,
        hieloRet: Int,
        pacaRet: Int,
        bolsaRet: Int,
        notes: String,
        customerFinalTotalOverride: Long? = null
    ) {
        val user = _uiState.value.currentUser ?: return
        runAction("Retorno actualizado correctamente.") {
            opsRepo.updateReturn(
                actor = user,
                dispatchId = dispatchId,
                botellonesFullReturned = botFull,
                botellonesNewSold = botNewSold,
                botellonesEmptyReturned = botEmpty,
                hieloReturned = hieloRet,
                pacasReturned = pacaRet,
                bolsas6lReturned = bolsaRet,
                notes = notes,
                customerFinalTotalOverride = customerFinalTotalOverride
            )
        }
    }

    fun settleDriver(driverId: Long, cashDelivered: Long, motoFeeOverride: Long?, notes: String) {
        val user = _uiState.value.currentUser ?: return
        val date = _uiState.value.businessDate
        runAction("Liquidación diaria guardada.") {
            opsRepo.settleDriver(user, date, driverId, cashDelivered, motoFeeOverride, notes)
        }
    }

    fun createPartnerCompany(name: String, nit: String, contact: String, phone: String, address: String, notes: String) {
        val user = _uiState.value.currentUser ?: return
        runAction("Empresa convenio registrada.") {
            opsRepo.createPartnerCompany(user, name, nit, contact, phone, address, notes)
        }
    }

    fun updatePartnerTariff(companyId: Long, productCode: ContractProductCode, companyPrice: Long, driverCommission: Long) {
        val user = _uiState.value.currentUser ?: return
        runAction("Tarifa de convenio actualizada.") {
            opsRepo.updatePartnerTariff(user, companyId, productCode, companyPrice, driverCommission)
        }
    }

    fun createDriverContract(driverId: Long, companyId: Long, voucher: String, quantities: Map<ContractProductCode, Int>, notes: String) {
        val user = _uiState.value.currentUser ?: return
        val date = _uiState.value.businessDate
        runAction("Entrega por convenio registrada.") {
            opsRepo.createDriverContract(user, date, driverId, companyId, voucher, quantities, notes)
        }
    }

    fun deleteDriverContract(contractId: Long) {
        val user = _uiState.value.currentUser ?: return
        runAction("Contrato anulado.") {
            opsRepo.deleteDriverContract(user, contractId)
        }
    }

    fun updateProductPrice(code: ProductCode, pub: Long?, pref: Long?, cont: Long?, effectiveFrom: String, notes: String) {
        val user = _uiState.value.currentUser ?: return
        runAction("Tarifa de producto actualizada.") {
            opsRepo.updateProductPrice(user, code, pub, pref, cont, effectiveFrom, notes)
        }
    }

    fun updateGlobalConfig(motoRate: Long, cashBase: Long, deliverySurcharge: Long = 1000L) {
        val user = _uiState.value.currentUser ?: return
        runAction("Configuración global guardada.") {
            opsRepo.updateAppConfig(user, motoRate, cashBase, deliverySurcharge)
        }
    }

    fun saveMaterials(
        bandasPrev: Int,
        bandasBoss: Int,
        bandasDelivered: Int,
        bandasFinal: Int,
        tapasPrev: Int,
        tapasEntered: Int,
        verifiedWith: String,
        notes: String
    ) {
        val user = _uiState.value.currentUser ?: return
        val date = _uiState.value.businessDate
        runAction("Control de tapas y bandas guardado.") {
            pfRepo.saveMaterials(user, date, bandasPrev, bandasBoss, bandasDelivered, bandasFinal, tapasPrev, tapasEntered, verifiedWith, notes)
        }
    }

    fun updateChemicalStatus(code: String, status: String, notes: String) {
        val user = _uiState.value.currentUser ?: return
        runAction("Estado químico actualizado.") {
            pfRepo.updateChemicalStatus(user, code, status, notes)
        }
    }

    fun createSupplyRequest(category: String, itemName: String, quantityNote: String, urgency: String, notes: String) {
        val user = _uiState.value.currentUser ?: return
        val date = _uiState.value.businessDate
        runAction("Solicitud de insumo enviada.") {
            pfRepo.createSupplyRequest(user, date, category, itemName, quantityNote, urgency, notes)
        }
    }

    fun advanceSupplyRequest(requestId: Long, nextStatus: String, notes: String? = null) {
        val user = _uiState.value.currentUser ?: return
        runAction("Solicitud actualizada.") {
            pfRepo.advanceSupplyRequest(user, requestId, nextStatus, notes)
        }
    }

    fun addCashMovement(type: String, concept: String, amount: Long, notes: String) {
        val user = _uiState.value.currentUser ?: return
        val date = _uiState.value.businessDate
        runAction("Movimiento de caja registrado.") {
            pfRepo.addCashMovement(user, date, type, concept, amount, notes)
        }
    }

    fun updateCashMovement(movementId: Long, type: String, concept: String, amount: Long, notes: String) {
        val user = _uiState.value.currentUser ?: return
        runAction("Movimiento de caja actualizado.") {
            pfRepo.updateCashMovement(user, movementId, type, concept, amount, notes)
        }
    }

    fun closeCashRegister(countedCash: Long, notes: String) {
        val user = _uiState.value.currentUser ?: return
        val date = _uiState.value.businessDate
        runAction("Arqueo y cierre de caja registrado.") {
            pfRepo.closeCashRegister(user, date, countedCash, notes)
        }
    }

    fun createPurchase(category: String, itemName: String, qty: Int, unit: String, totalCost: Long, method: String, supplier: String, notes: String) {
        val user = _uiState.value.currentUser ?: return
        val date = _uiState.value.businessDate
        runAction("Compra registrada.") {
            pfRepo.createPurchase(user, date, category, itemName, qty, unit, totalCost, method, supplier, notes)
        }
    }

    fun createExpense(category: String, concept: String, amount: Long, notes: String, deductFromCash: Boolean) {
        val user = _uiState.value.currentUser ?: return
        val date = _uiState.value.businessDate
        runAction("Gasto registrado.") {
            pfRepo.createExpense(user, date, category, concept, amount, notes, deductFromCash)
        }
    }

    fun createEmployee(fullName: String, position: String, phone: String, monthlySalary: Long, linkedUserId: Long?) {
        val user = _uiState.value.currentUser ?: return
        runAction("Empleado registrado.") {
            pfRepo.createEmployee(user, fullName, position, phone, monthlySalary, linkedUserId)
        }
    }

    fun createAdvance(employeeId: Long, amount: Long, notes: String, deductFromCash: Boolean) {
        val user = _uiState.value.currentUser ?: return
        val date = _uiState.value.businessDate
        runAction("Anticipo registrado (pendiente confirmación Jefe).") {
            pfRepo.createAdvance(user, date, employeeId, amount, notes, deductFromCash)
        }
    }

    fun confirmAdvance(advanceId: Long) {
        val user = _uiState.value.currentUser ?: return
        runAction("Anticipo confirmado.") {
            pfRepo.confirmAdvance(user, advanceId)
        }
    }

    fun paySalary(employeeId: Long, periodMonth: String, notes: String) {
        val user = _uiState.value.currentUser ?: return
        runAction("Pago de salario registrado.") {
            pfRepo.paySalary(user, employeeId, periodMonth, notes)
        }
    }

    fun confirmDailyClosing(notes: String) {
        val user = _uiState.value.currentUser ?: return
        val date = _uiState.value.businessDate
        runAction("Cierre diario confirmado.") {
            pfRepo.confirmDailyClosing(user, date, notes)
        }
    }

    fun authorizeClosingCorrection(reason: String, reopenDay: Boolean) {
        val user = _uiState.value.currentUser ?: return
        val date = _uiState.value.businessDate
        runAction("Corrección autorizada.") {
            pfRepo.authorizeClosingCorrection(user, date, reason, reopenDay)
        }
    }

    fun createUser(
        fullName: String,
        username: String,
        password: String,
        role: UserRole,
        permissions: Set<PermissionKey>,
        linkDriverId: Long? = null,
        createDriverProfile: Boolean = false,
        driverDoc: String = "",
        driverPhone: String = "",
        driverPlate: String = "",
        driverMotoRate: Long? = null,
        clientPhone: String = "",
        clientAddress: String = "",
        clientNeighborhood: String = ""
    ) {
        val user = _uiState.value.currentUser ?: return
        runAction("Usuario creado.") {
            authRepo.createUser(
                actor = user,
                fullName = fullName,
                username = username,
                password = password,
                role = role,
                permissions = permissions,
                linkDriverId = linkDriverId,
                createDriverProfile = createDriverProfile,
                driverDoc = driverDoc,
                driverPhone = driverPhone,
                driverPlate = driverPlate,
                driverMotoRate = driverMotoRate,
                clientPhone = clientPhone,
                clientAddress = clientAddress,
                clientNeighborhood = clientNeighborhood
            )
        }
    }

    fun createCustomer(
        fullName: String,
        phone: String,
        address: String,
        neighborhood: String,
        notes: String,
        createAccount: Boolean = false,
        username: String = "",
        password: String = "",
        latitude: Double? = null,
        longitude: Double? = null
    ) {
        val user = _uiState.value.currentUser ?: return
        runAction(if (createAccount) "Cliente y cuenta de acceso registrados." else "Cliente registrado.") {
            opsRepo.createCustomer(
                actor = user,
                fullName = fullName,
                phone = phone,
                address = address,
                neighborhood = neighborhood,
                notes = notes,
                createAccount = createAccount,
                username = username,
                password = password,
                latitude = latitude,
                longitude = longitude
            )
        }
    }

    fun createAccountForCustomer(customerId: Long, username: String, password: String) {
        val user = _uiState.value.currentUser ?: return
        runAction("Cuenta de cliente creada y vinculada.") {
            opsRepo.createAccountForCustomer(user, customerId, username, password)
        }
    }

    fun toggleCustomerActive(customerId: Long, active: Boolean) {
        val user = _uiState.value.currentUser ?: return
        runAction("Estado de cliente actualizado.") {
            opsRepo.toggleCustomerActive(user, customerId, active)
        }
    }

    fun updateCustomer(
        customerId: Long,
        fullName: String,
        phone: String,
        address: String,
        neighborhood: String,
        notes: String,
        active: Boolean,
        username: String? = null,
        newPassword: String? = null
    ) {
        val user = _uiState.value.currentUser ?: return
        runAction("Datos del cliente actualizados.") {
            opsRepo.updateCustomer(
                actor = user,
                customerId = customerId,
                fullName = fullName,
                phone = phone,
                address = address,
                neighborhood = neighborhood,
                notes = notes,
                active = active,
                username = username,
                newPassword = newPassword
            )
        }
    }

    fun deleteCustomer(customerId: Long) {
        val user = _uiState.value.currentUser ?: return
        runAction("Cliente y cuenta eliminados.") {
            opsRepo.deleteCustomer(user, customerId)
        }
    }

    fun updateOwnCustomerProfile(
        phone: String,
        address: String,
        neighborhood: String,
        latitude: Double? = null,
        longitude: Double? = null
    ) {
        val user = _uiState.value.currentUser ?: return
        runAction("Datos de entrega actualizados.") {
            opsRepo.updateOwnCustomerProfile(user, phone, address, neighborhood, latitude, longitude)
        }
    }

    fun createClientOrder(
        customerIdOverride: Long?,
        botEx: Int,
        botNew: Int,
        hielo: Int,
        paca: Int,
        bolsa6l: Int,
        deliveryAddress: String,
        contactPhone: String,
        notes: String,
        deliveryLatitude: Double? = null,
        deliveryLongitude: Double? = null
    ) {
        val user = _uiState.value.currentUser ?: return
        val date = if (user.role == UserRole.CLIENTE) ColombiaTime.today() else _uiState.value.businessDate
        runAction("¡Pedido enviado! Pronto será atendido.") {
            opsRepo.createClientOrder(
                actor = user,
                businessDate = date,
                customerIdOverride = customerIdOverride,
                botellonExchangeQty = botEx,
                botellonNewQty = botNew,
                hieloQty = hielo,
                pacaQty = paca,
                bolsa6lQty = bolsa6l,
                deliveryAddress = deliveryAddress,
                contactPhone = contactPhone,
                notes = notes,
                deliveryLatitude = deliveryLatitude,
                deliveryLongitude = deliveryLongitude
            )
            if (user.role == UserRole.CLIENTE) {
                _uiState.update { it.copy(purchaseThankYouVoiceEventId = it.purchaseThankYouVoiceEventId + 1L) }
            }
        }
    }

    fun acceptClientOrderByDriver(orderId: Long) {
        val user = _uiState.value.currentUser ?: return
        runAction("Pedido aceptado. Toca 'Iniciar Ruta GPS' para navegar hasta el cliente.") {
            opsRepo.acceptClientOrderByDriver(user, orderId)
        }
    }

    fun updateClientOrderStatus(
        orderId: Long,
        nextStatus: String,
        driverId: Long? = null,
        paidAmountOverride: Long? = null,
        paymentNote: String? = null
    ) {
        val user = _uiState.value.currentUser ?: return
        val msg = when (nextStatus) {
            "en_camino" -> "Pedido despachado (En Camino)."
            "entregado" -> "Entrega y pago confirmados. Tu ganancia neta ha sido actualizada."
            "cancelado" -> "Pedido cancelado."
            else -> "Pedido actualizado."
        }
        runAction(msg) {
            opsRepo.updateClientOrderStatus(
                actor = user,
                orderId = orderId,
                nextStatus = nextStatus,
                driverId = driverId,
                paidAmountOverride = paidAmountOverride,
                paymentNote = paymentNote
            )
        }
    }

    fun toggleUserActive(targetId: Long, active: Boolean) {
        val user = _uiState.value.currentUser ?: return
        runAction(if (active) "Cuenta activada." else "Cuenta desactivada.") {
            authRepo.updateUser(user, targetId, null, null, null, active, null)
        }
    }

    fun updateUserAccount(
        targetId: Long,
        fullName: String,
        username: String,
        role: UserRole,
        permissions: Set<PermissionKey>,
        active: Boolean,
        newPassword: String?,
        driverDoc: String? = null,
        driverPhone: String? = null,
        driverPlate: String? = null,
        driverMotoRate: Long? = null,
        updateDriverMotoRate: Boolean = false,
        clientPhone: String? = null,
        clientAddress: String? = null,
        clientNeighborhood: String? = null,
        clientNotes: String? = null,
        employeePosition: String? = null,
        employeePhone: String? = null,
        employeeSalary: Long? = null
    ) {
        val user = _uiState.value.currentUser ?: return
        runAction("Cuenta actualizada correctamente.") {
            authRepo.updateUser(
                actor = user,
                targetId = targetId,
                fullName = fullName,
                role = role,
                permissions = permissions,
                active = active,
                newPassword = newPassword,
                username = username,
                driverDoc = driverDoc,
                driverPhone = driverPhone,
                driverPlate = driverPlate,
                driverMotoRate = driverMotoRate,
                updateDriverMotoRate = updateDriverMotoRate,
                clientPhone = clientPhone,
                clientAddress = clientAddress,
                clientNeighborhood = clientNeighborhood,
                clientNotes = clientNotes,
                employeePosition = employeePosition,
                employeePhone = employeePhone,
                employeeSalary = employeeSalary
            )
        }
    }

    fun deleteUserAccount(targetId: Long) {
        val user = _uiState.value.currentUser ?: return
        runAction("Cuenta eliminada.") {
            authRepo.deleteUserAccount(user, targetId)
        }
    }

    fun generateRecoveryToken(targetUserId: Long) {
        val user = _uiState.value.currentUser ?: return
        runAction("Código de recuperación generado (15 min).") {
            val token = authRepo.generateRecoveryToken(user, targetUserId)
            _uiState.update { it.copy(lastGeneratedResetToken = token) }
        }
    }

    fun clearResetToken() {
        _uiState.update { it.copy(lastGeneratedResetToken = null) }
    }

    companion object {
        fun factory(app: AguaCristalinaApp): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return MainViewModel(app.authRepository, app.operationsRepository, app.plantFinanceRepository) as T
            }
        }
    }
}
