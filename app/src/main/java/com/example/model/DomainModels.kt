package com.example.model

enum class UserRole(val key: String, val label: String) {
    JEFE("jefe", "Jefe / Propietario"),
    ADMIN_SEMANA("admin_semana", "Administrador Semana"),
    ADMIN_DOMINGO("admin_domingo", "Administrador Domingo"),
    OPERARIO("operario", "Operario de Planta"),
    DOMICILIARIO("domiciliario", "Domiciliario"),
    CLIENTE("cliente", "Cliente");

    companion object {
        fun fromKey(key: String): UserRole = entries.firstOrNull { it.key == key } ?: OPERARIO
    }
}

enum class PermissionKey(val key: String, val label: String) {
    VIEW_PRIVATE_FINANCE("view_private_finance", "Ver finanzas privadas y reportes"),
    MANAGE_PRICES("manage_prices", "Gestionar precios y tarifas"),
    MANAGE_PAYROLL("manage_payroll", "Gestionar salarios y nómina"),
    REGISTER_INVENTORY("register_inventory", "Registrar inventario y conteos"),
    REGISTER_SALES("register_sales", "Registrar ventas directas"),
    REGISTER_DELIVERIES("register_deliveries", "Registrar domiciliarios y convenios"),
    REGISTER_CASH("register_cash", "Registrar caja y arqueo"),
    REGISTER_EXPENSES("register_expenses", "Registrar gastos operativos"),
    REGISTER_ADVANCES("register_advances", "Registrar anticipos de salario"),
    REGISTER_MATERIALS("register_materials", "Registrar tapas, bandas y químicos"),
    MANAGE_USERS("manage_users", "Gestionar usuarios y permisos");

    companion object {
        fun fromKey(key: String): PermissionKey? = entries.firstOrNull { it.key == key }
    }
}

val ROLE_DEFAULT_PERMISSIONS: Map<UserRole, Set<PermissionKey>> = mapOf(
    UserRole.JEFE to PermissionKey.entries.toSet(),
    UserRole.ADMIN_SEMANA to setOf(
        PermissionKey.REGISTER_INVENTORY,
        PermissionKey.REGISTER_SALES,
        PermissionKey.REGISTER_DELIVERIES,
        PermissionKey.REGISTER_CASH,
        PermissionKey.REGISTER_EXPENSES,
        PermissionKey.REGISTER_ADVANCES,
        PermissionKey.REGISTER_MATERIALS
    ),
    UserRole.ADMIN_DOMINGO to setOf(
        PermissionKey.REGISTER_INVENTORY,
        PermissionKey.REGISTER_SALES,
        PermissionKey.REGISTER_DELIVERIES,
        PermissionKey.REGISTER_CASH,
        PermissionKey.REGISTER_EXPENSES,
        PermissionKey.REGISTER_ADVANCES,
        PermissionKey.REGISTER_MATERIALS
    ),
    UserRole.OPERARIO to setOf(
        PermissionKey.REGISTER_INVENTORY,
        PermissionKey.REGISTER_MATERIALS
    ),
    UserRole.DOMICILIARIO to emptySet(),
    UserRole.CLIENTE to emptySet()
)

enum class ProductCode(val code: String) {
    BOTELLON_AGUA("botellon_agua"),
    HIELO_3KG("hielo_3kg"),
    PACA_24("paca_24"),
    BOLSA_6L("bolsa_6l");

    companion object {
        fun fromCode(code: String): ProductCode = entries.firstOrNull { it.code == code } ?: BOTELLON_AGUA
    }
}

enum class ContractProductCode(val code: String, val displayName: String) {
    BOTELLON_AGUA("botellon_agua", "Botellón con Agua (Intercambio)"),
    BOTELLON_NUEVO("botellon_nuevo", "Botellón Nuevo con Agua"),
    HIELO_3KG("hielo_3kg", "Bolsa de Hielo 3 kg"),
    PACA_24("paca_24", "Paca de Agua (24 uds)"),
    BOLSA_6L("bolsa_6l", "Bolsa de Agua 6 Litros");

    companion object {
        fun fromCode(code: String): ContractProductCode = entries.firstOrNull { it.code == code } ?: BOTELLON_AGUA
    }
}

data class AuthUser(
    val id: Long,
    val username: String,
    val fullName: String,
    val role: UserRole,
    val permissions: Set<PermissionKey>,
    val active: Boolean
) {
    fun hasPermission(perm: PermissionKey): Boolean =
        role == UserRole.JEFE || perm in permissions
}

data class UserAdminDto(
    val id: Long,
    val username: String,
    val fullName: String,
    val role: UserRole,
    val permissions: Set<PermissionKey>,
    val active: Boolean,
    val createdAt: String
)

data class ProductDto(
    val code: ProductCode,
    val name: String,
    val unitLabel: String,
    val hasCommercialInventory: Boolean,
    val currentStock: Int,
    val publicPrice: Long?,
    val preferentialPrice: Long?,
    val containerPrice: Long?,
    val effectiveFrom: String?
)

data class PriceHistoryItemDto(
    val id: Long,
    val productCode: String,
    val productName: String,
    val publicPrice: Long?,
    val preferentialPrice: Long?,
    val containerPrice: Long?,
    val effectiveFrom: String,
    val createdByName: String,
    val notes: String,
    val createdAt: String
)

data class InventoryEntryDto(
    val id: Long,
    val businessDate: String,
    val productCode: String,
    val productName: String,
    val quantity: Int,
    val balanceBefore: Int,
    val balanceAfter: Int,
    val recordedByName: String,
    val notes: String,
    val createdAt: String
)

data class PhysicalCountDto(
    val id: Long,
    val businessDate: String,
    val productCode: String,
    val productName: String,
    val systemStock: Int,
    val physicalStock: Int,
    val difference: Int,
    val status: String,
    val employeesParticipating: String,
    val observations: String,
    val recordedByName: String,
    val confirmedByName: String?
)

data class InventoryMovementDto(
    val id: Long,
    val businessDate: String,
    val productCode: String,
    val productName: String,
    val movementType: String,
    val quantityDelta: Int,
    val balanceBefore: Int,
    val balanceAfter: Int,
    val userName: String,
    val notes: String,
    val createdAt: String
)

data class DirectSaleDto(
    val id: Long,
    val businessDate: String,
    val botellonExchangeQty: Int,
    val botellonExchangeUnitPrice: Long,
    val botellonNewQty: Int,
    val botellonNewWaterPrice: Long,
    val botellonNewContainerPrice: Long,
    val hieloQty: Int,
    val hieloUnitPrice: Long,
    val pacaQty: Int,
    val pacaUnitPrice: Long,
    val bolsa6lQty: Int,
    val bolsa6lUnitPrice: Long,
    val totalAmount: Long,
    val recordedBy: Long = 0L,
    val recordedByName: String,
    val notes: String,
    val createdAt: String
)

data class DriverDto(
    val id: Long,
    val fullName: String,
    val documentNumber: String,
    val phone: String,
    val vehiclePlate: String,
    val motoRentalRate: Long?,
    val active: Boolean,
    val linkedUserId: Long? = null,
    val linkedUsername: String? = null
)

data class DeliveryReturnDto(
    val id: Long,
    val dispatchId: Long,
    val businessDate: String,
    val driverId: Long,
    val returnedAt: String,
    val botellonesEmptyReturned: Int,
    val botellonesFullReturned: Int,
    val botellonesNewSold: Int,
    val botellonesExchangeSold: Int,
    val hieloReturned: Int,
    val pacasReturned: Int,
    val bolsas6lReturned: Int,
    val hieloSold: Int,
    val pacasSold: Int,
    val bolsas6lSold: Int,
    val publicTotal: Long,
    val companyTotal: Long,
    val driverMargin: Long,
    val recordedBy: Long = 0L,
    val recordedByRole: String = "",
    val createdByDriver: Boolean = false,
    val recordedByName: String,
    val notes: String
)

data class DeliveryDispatchDto(
    val id: Long,
    val businessDate: String,
    val driverId: Long,
    val driverName: String,
    val tripNumber: Int,
    val dispatchedAt: String,
    val botellonesOut: Int,
    val hieloOut: Int,
    val pacasOut: Int,
    val bolsas6lOut: Int,
    val recordedBy: Long = 0L,
    val recordedByRole: String = "",
    val createdByDriver: Boolean = false,
    val recordedByName: String,
    val notes: String,
    val returnRecord: DeliveryReturnDto?
)

data class PartnerProductPricingDto(
    val productCode: ContractProductCode,
    val productName: String,
    val preferentialUnitPrice: Long,
    val defaultPublicPrice: Long,
    val companyUnitPrice: Long,
    val driverCommissionUnit: Long,
    val driverDeductionUnit: Long
)

data class PartnerCompanyDto(
    val id: Long,
    val name: String,
    val nit: String,
    val contactName: String,
    val phone: String,
    val address: String,
    val active: Boolean,
    val notes: String,
    val tariffs: List<PartnerProductPricingDto>
)

data class DriverContractItemDto(
    val id: Long,
    val productCode: ContractProductCode,
    val productName: String,
    val quantity: Int,
    val companyUnitPrice: Long,
    val preferentialUnitPrice: Long,
    val driverCommissionUnit: Long,
    val companySubtotal: Long,
    val driverCommissionSubtotal: Long,
    val driverDeductionSubtotal: Long
)

data class DriverContractDto(
    val id: Long,
    val businessDate: String,
    val driverId: Long,
    val driverName: String,
    val companyId: Long,
    val companyName: String,
    val voucherNumber: String,
    val totalCompanyAmount: Long,
    val totalDriverCommission: Long,
    val totalDriverDeduction: Long,
    val notes: String,
    val recordedByName: String,
    val createdAt: String,
    val items: List<DriverContractItemDto>
)

data class PartnerCompanyMonthlyRowDto(
    val companyId: Long,
    val companyName: String,
    val nit: String,
    val contractsCount: Int,
    val totalUnits: Int,
    val totalCompanyAmount: Long,
    val totalDriverCommission: Long
)

data class DriverSettlementDto(
    val driverId: Long,
    val driverName: String,
    val vehiclePlate: String,
    val tripsCount: Int,
    val returnsCount: Int,
    val pendingReturnsCount: Int,
    val botellonesOut: Int,
    val botellonesExchangeSold: Int,
    val botellonesNewSold: Int,
    val botellonesEmptyReturned: Int,
    val botellonesFullReturned: Int,
    val hieloOut: Int,
    val hieloReturned: Int,
    val hieloSold: Int,
    val pacasOut: Int,
    val pacasReturned: Int,
    val pacasSold: Int,
    val bolsas6lOut: Int,
    val bolsas6lReturned: Int,
    val bolsas6lSold: Int,
    val totalPublicSales: Long,
    val regularPublicSales: Long,
    val totalCompanyProductsDue: Long,
    val regularProductsDue: Long,
    val contractsExcludedBaseTotal: Long,
    val botellonesExchangeContracted: Int,
    val botellonesNewContracted: Int,
    val hieloContracted: Int,
    val pacasContracted: Int,
    val bolsas6lContracted: Int,
    val botellonesExchangeRegular: Int,
    val botellonesNewRegular: Int,
    val hieloRegular: Int,
    val pacasRegular: Int,
    val bolsas6lRegular: Int,
    val contractsCount: Int,
    val contractsCompanyTotal: Long,
    val contractsDriverDeduction: Long,
    val contractsDriverCommission: Long,
    val netProductsDueToCompany: Long,
    val driverGrossMargin: Long,
    val motoRentalFee: Long,
    val totalDueToCompany: Long,
    val cashDelivered: Long,
    val pendingDifference: Long,
    val settled: Boolean,
    val settlementId: Long?,
    val settledByName: String?,
    val notes: String,
    val paidDeliveriesCount: Int = 0,
    val paidDeliveriesPublicTotal: Long = 0L,
    val paidDeliveriesProfit: Long = 0L,
    val uncoveredDeliveriesProfit: Long = 0L
)

data class CashMovementDto(
    val id: Long,
    val businessDate: String,
    val movementType: String,
    val concept: String,
    val amount: Long,
    val recordedBy: Long = 0L,
    val recordedByName: String,
    val notes: String,
    val createdAt: String
)

data class CashSummaryDto(
    val businessDate: String,
    val openingBase: Long,
    val directSalesCash: Long,
    val driverCashDelivered: Long,
    val manualIncome: Long,
    val expensesTotal: Long,
    val withdrawalsTotal: Long,
    val advancesTotal: Long,
    val expectedCash: Long,
    val countedCash: Long?,
    val difference: Long?,
    val nextDayBase: Long,
    val surplusToCompany: Long?,
    val status: String,
    val closedByName: String?,
    val closedAt: String?,
    val notes: String,
    val dayClosed: Boolean,
    val movements: List<CashMovementDto>
)

data class PurchaseDto(
    val id: Long,
    val businessDate: String,
    val category: String,
    val itemName: String,
    val quantity: Int,
    val unitLabel: String,
    val totalCost: Long,
    val paymentMethod: String,
    val supplier: String,
    val recordedByName: String,
    val notes: String,
    val createdAt: String
)

data class ExpenseDto(
    val id: Long,
    val businessDate: String,
    val category: String,
    val concept: String,
    val amount: Long,
    val recordedByName: String,
    val notes: String,
    val createdAt: String
)

data class EmployeeDto(
    val id: Long,
    val fullName: String,
    val position: String,
    val phone: String,
    val monthlySalary: Long?,
    val active: Boolean,
    val linkedUserId: Long?,
    val linkedUsername: String?,
    val pendingAdvances: Long,
    val confirmedAdvances: Long
)

data class SalaryAdvanceDto(
    val id: Long,
    val businessDate: String,
    val employeeId: Long,
    val employeeName: String,
    val amount: Long,
    val status: String,
    val recordedByName: String,
    val confirmedByName: String?,
    val confirmedAt: String?,
    val notes: String,
    val createdAt: String
)

data class SalaryPaymentDto(
    val id: Long,
    val periodMonth: String,
    val employeeId: Long,
    val employeeName: String,
    val baseSalary: Long,
    val advancesDeducted: Long,
    val netPaid: Long,
    val paidAt: String,
    val paidByName: String,
    val notes: String
)

data class MaterialsDailyDto(
    val id: Long,
    val businessDate: String,
    val tapasPrevious: Int,
    val tapasEntered: Int,
    val tapasUsed: Int,
    val tapasFinal: Int,
    val bandasPreviousEmployees: Int,
    val bandasReceivedFromBoss: Int,
    val bandasDeliveredToEmployees: Int,
    val bandasFinalAvailable: Int,
    val bandasUsed: Int,
    val verifiedWithEmployees: String,
    val recordedByName: String,
    val notes: String,
    val updatedAt: String
)

data class ChemicalStatusDto(
    val code: String,
    val name: String,
    val status: String,
    val updatedByName: String?,
    val notes: String,
    val updatedAt: String?
)

data class SupplyRequestDto(
    val id: Long,
    val businessDate: String,
    val category: String,
    val itemName: String,
    val quantityNote: String,
    val urgency: String,
    val status: String,
    val requestedByName: String,
    val forwardedByName: String?,
    val resolvedByName: String?,
    val notes: String,
    val createdAt: String,
    val updatedAt: String
)

data class ClosingCorrectionDto(
    val id: Long,
    val reason: String,
    val correctedByName: String,
    val createdAt: String
)

data class ClosingEntryItemDto(
    val productCode: String,
    val productName: String,
    val qty: Int
)

data class ClosingBalanceItemDto(
    val productCode: String,
    val productName: String,
    val systemStock: Int,
    val physicalStock: Int?,
    val difference: Int?,
    val countStatus: String
)

data class DailyClosingSummaryDto(
    val businessDate: String,
    val status: String,
    val closedByName: String?,
    val closedAt: String?,
    val entriesSummary: List<ClosingEntryItemDto>,
    val closingBalances: List<ClosingBalanceItemDto>,
    val directSalesTotal: Long,
    val driversPublicTotal: Long,
    val driversCompanyTotal: Long,
    val driversRegularProductsTotal: Long,
    val contractsExcludedBaseTotal: Long,
    val contractsCount: Int,
    val contractsCompanyTotal: Long,
    val contractsDriverDeduction: Long,
    val contractsDriverCommission: Long,
    val driversMarginTotal: Long,
    val driversMotoTotal: Long,
    val driversCashDelivered: Long,
    val physicalCountsConfirmed: Boolean,
    val hasInventoryDiscrepancy: Boolean,
    val cashCounted: Long?,
    val cashNextBase: Long,
    val cashSurplus: Long?,
    val bandasUsed: Int?,
    val tapasFinal: Int?,
    val expensesTotal: Long,
    val advancesTotal: Long,
    val notes: String,
    val corrections: List<ClosingCorrectionDto>
)

data class ClosingHistoryItemDto(
    val businessDate: String,
    val status: String,
    val closedByName: String?,
    val closedAt: String?,
    val notes: String
)

data class BossPrivateFinanceDto(
    val monthPrefix: String,
    val monthDirectSales: Long,
    val monthDriversCompanySales: Long,
    val monthContractsTotal: Long,
    val monthMotoRental: Long,
    val monthRevenue: Long,
    val monthPurchases: Long,
    val monthExpenses: Long,
    val monthPayroll: Long,
    val monthEstimatedProfit: Long,
    val pendingAdvancesCount: Int
)

data class OperarioSummaryDto(
    val physicalCounts: List<PhysicalCountDto>,
    val chemicals: List<ChemicalStatusDto>,
    val bandasFinalAvailable: Int?,
    val tapasFinal: Int?,
    val bandasUsed: Int?,
    val pendingSupplyRequestsCount: Int,
    val linkedEmployeeName: String?,
    val linkedEmployeePosition: String?
)

data class DriverPortalSummaryDto(
    val driver: DriverDto?,
    val dispatches: List<DeliveryDispatchDto>,
    val contracts: List<DriverContractDto>,
    val settlement: DriverSettlementDto?,
    val dayClosed: Boolean,
    val availableClientOrders: List<ClientOrderDto> = emptyList(),
    val assignedClientOrders: List<ClientOrderDto> = emptyList(),
    val inRouteBotellones: Int = 0,
    val inRouteHielo: Int = 0,
    val inRoutePacas: Int = 0,
    val inRouteBolsas6l: Int = 0,
    val inRouteCompanyEstimate: Long = 0L,
    val inRoutePublicEstimate: Long = 0L,
    val liveNetProfit: Long = 0L,
    val paidDeliveriesCount: Int = 0,
    val paidDeliveriesTotalCollected: Long = 0L,
    val paidDeliveriesProfit: Long = 0L
)

data class CustomerDto(
    val id: Long,
    val fullName: String,
    val phone: String,
    val address: String,
    val neighborhood: String,
    val notes: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val active: Boolean,
    val linkedUserId: Long? = null,
    val linkedUsername: String? = null,
    val ordersCount: Int = 0,
    val createdAt: String
)

data class ClientOrderDto(
    val id: Long,
    val customerId: Long,
    val customerName: String,
    val businessDate: String,
    val botellonExchangeQty: Int,
    val botellonNewQty: Int,
    val hieloQty: Int,
    val pacaQty: Int,
    val bolsa6lQty: Int,
    val totalAmount: Long,
    val deliveryAddress: String,
    val contactPhone: String,
    val deliveryLatitude: Double? = null,
    val deliveryLongitude: Double? = null,
    val status: String,
    val assignedDriverId: Long?,
    val assignedDriverName: String?,
    val paymentConfirmed: Boolean = false,
    val paidAmount: Long? = null,
    val driverProfit: Long = 0L,
    val notes: String,
    val createdAt: String,
    val updatedAt: String
)

data class ClientPortalSummaryDto(
    val customer: CustomerDto?,
    val orders: List<ClientOrderDto>
)

data class DashboardDto(
    val businessDate: String,
    val products: List<ProductDto>,
    val entriesToday: Map<String, Int>,
    val directSalesTotal: Long,
    val directSalesBotellones: Int,
    val directSalesHielo: Int,
    val directSalesPacas: Int,
    val directSalesBolsas6l: Int,
    val driversCompanyProductsTotal: Long,
    val driversContractsCompanyTotal: Long,
    val driversContractsDriverCommission: Long,
    val driversPublicTotal: Long,
    val driversMotoRentalTotal: Long,
    val driversMarginTotal: Long,
    val activeTripsCount: Int,
    val pendingReturnsCount: Int,
    val settlementsBreakdown: List<DriverSettlementDto>,
    val cashOpeningBase: Long,
    val cashExpected: Long,
    val cashStatus: String,
    val cashSurplus: Long?,
    val dayClosed: Boolean,
    val recentMovements: List<InventoryMovementDto>,
    val bossPrivateFinance: BossPrivateFinanceDto?,
    val operarioSummary: OperarioSummaryDto?,
    val driverPortalSummary: DriverPortalSummaryDto? = null,
    val clientPortalSummary: ClientPortalSummaryDto? = null,
    val pendingClientOrdersCount: Int = 0,
    val botellonDeliverySurcharge: Long = 1000L
)

data class ReportDayBreakdownDto(
    val date: String,
    val directSales: Long,
    val driversCompany: Long,
    val contractsTotal: Long,
    val motoRental: Long,
    val purchases: Long,
    val expenses: Long
)

data class ReportSummaryDto(
    val period: String,
    val startDate: String,
    val endDate: String,
    val directSalesTotal: Long,
    val driversProductsTotal: Long,
    val contractsTotal: Long,
    val motoRentalTotal: Long,
    val totalIncome: Long,
    val purchasesTotal: Long,
    val expensesTotal: Long,
    val payrollTotal: Long,
    val totalCosts: Long,
    val estimatedProfit: Long,
    val breakdown: List<ReportDayBreakdownDto>
)

data class ActivityLogDto(
    val id: Long,
    val userId: Long?,
    val userName: String,
    val userRole: String,
    val actionType: String,
    val entityType: String,
    val entityId: String,
    val summary: String,
    val amountCop: Long?,
    val businessDate: String,
    val createdAt: String
)

data class PasswordResetTokenDto(
    val token: String,
    val username: String,
    val fullName: String,
    val expiresAt: String
)

enum class AppScreen(val route: String) {
    DASHBOARD("dashboard"),
    INVENTORY("inventory"),
    DIRECT_SALES("sales"),
    DELIVERIES("deliveries"),
    CLIENTS("clients"),
    DAILY_CLOSING("closing"),
    PRICES("prices"),
    MATERIALS("materials"),
    CASH_REGISTER("cash"),
    FINANCE_PAYROLL("finance"),
    REPORTS_AUDIT("reports")
}
