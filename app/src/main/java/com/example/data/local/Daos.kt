package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface CoreDao {
    // Config
    @Query("SELECT value FROM app_config WHERE key = :key LIMIT 1")
    suspend fun getConfigValue(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConfig(config: AppConfigEntity)

    // Users & Recovery
    @Query("SELECT COUNT(*) FROM users")
    suspend fun countUsers(): Int

    @Query("SELECT * FROM users WHERE username = :username LIMIT 1")
    suspend fun getUserByUsername(username: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: Long): UserEntity?

    @Query("SELECT * FROM users ORDER BY CASE role WHEN 'jefe' THEN 0 WHEN 'admin_semana' THEN 1 WHEN 'admin_domingo' THEN 2 WHEN 'operario' THEN 3 ELSE 4 END, id ASC")
    suspend fun getAllUsers(): List<UserEntity>

    @Insert
    suspend fun insertUser(user: UserEntity): Long

    @Update
    suspend fun updateUser(user: UserEntity)

    @Query("INSERT INTO password_reset_tokens (user_id, token_hash, expires_at, created_by, created_at) VALUES (:userId, :tokenHash, :expiresAt, :createdBy, :createdAt)")
    suspend fun insertResetToken(userId: Long, tokenHash: String, expiresAt: String, createdBy: Long?, createdAt: String)

    @Query("SELECT * FROM password_reset_tokens WHERE token_hash = :tokenHash LIMIT 1")
    suspend fun getResetTokenByHash(tokenHash: String): PasswordResetTokenEntity?

    @Query("UPDATE password_reset_tokens SET used_at = :usedAt WHERE id = :id")
    suspend fun markResetTokenUsed(id: Long, usedAt: String)

    @Query("DELETE FROM password_reset_tokens WHERE user_id = :userId")
    suspend fun deleteResetTokensForUser(userId: Long)

    @Query("DELETE FROM users WHERE id = :id")
    suspend fun deleteUserById(id: Long)

    // Products & Prices
    @Query("SELECT * FROM products ORDER BY CASE code WHEN 'botellon_agua' THEN 0 WHEN 'hielo_3kg' THEN 1 WHEN 'paca_24' THEN 2 ELSE 3 END")
    suspend fun getAllProducts(): List<ProductEntity>

    @Query("SELECT * FROM products WHERE code = :code LIMIT 1")
    suspend fun getProductByCode(code: String): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProduct(product: ProductEntity)

    @Query("UPDATE products SET current_stock = :stock, updated_at = :updatedAt WHERE code = :code")
    suspend fun updateProductStock(code: String, stock: Int, updatedAt: String)

    @Query("UPDATE products SET public_price = :pub, preferential_price = :pref, container_price = :cont, updated_at = :updatedAt WHERE code = :code")
    suspend fun updateProductBasePrices(code: String, pub: Long?, pref: Long?, cont: Long?, updatedAt: String)

    @Query("SELECT * FROM price_history WHERE product_code = :code AND effective_from <= :targetDate ORDER BY effective_from DESC, id DESC LIMIT 1")
    suspend fun getEffectivePriceForDate(code: String, targetDate: String): PriceHistoryEntity?

    @Query("SELECT * FROM price_history ORDER BY effective_from DESC, id DESC LIMIT 100")
    suspend fun getPriceHistory(): List<PriceHistoryEntity>

    @Insert
    suspend fun insertPriceHistory(item: PriceHistoryEntity): Long

    // Inventory & Physical Counts
    @Query("SELECT * FROM inventory_entries WHERE business_date = :date ORDER BY id DESC")
    suspend fun getInventoryEntriesByDate(date: String): List<InventoryEntryEntity>

    @Query("SELECT product_code, COALESCE(SUM(quantity), 0) as qty FROM inventory_entries WHERE business_date = :date GROUP BY product_code")
    suspend fun getEntriesTotalsByDate(date: String): List<ProductQtyTuple>

    @Insert
    suspend fun insertInventoryEntry(entry: InventoryEntryEntity): Long

    @Query("SELECT * FROM physical_counts WHERE business_date = :date")
    suspend fun getPhysicalCountsByDate(date: String): List<PhysicalCountEntity>

    @Query("SELECT * FROM physical_counts WHERE business_date = :date AND product_code = :code LIMIT 1")
    suspend fun getPhysicalCount(date: String, code: String): PhysicalCountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPhysicalCount(count: PhysicalCountEntity): Long

    @Query("SELECT * FROM inventory_movements WHERE business_date = :date ORDER BY id DESC")
    suspend fun getMovementsByDate(date: String): List<InventoryMovementEntity>

    @Query("SELECT * FROM inventory_movements ORDER BY id DESC LIMIT :limit")
    suspend fun getRecentMovements(limit: Int): List<InventoryMovementEntity>

    @Insert
    suspend fun insertInventoryMovement(movement: InventoryMovementEntity): Long

    // Direct Sales
    @Query("SELECT * FROM direct_sales WHERE business_date = :date ORDER BY id DESC")
    suspend fun getDirectSalesByDate(date: String): List<DirectSaleEntity>

    @Query("SELECT COALESCE(SUM(total_amount), 0) as totalAmount, COALESCE(SUM(botellon_exchange_qty + botellon_new_qty), 0) as botellones, COALESCE(SUM(hielo_qty), 0) as hielo, COALESCE(SUM(paca_qty), 0) as pacas, COALESCE(SUM(bolsa_6l_qty), 0) as bolsas6l FROM direct_sales WHERE business_date = :date")
    suspend fun getDirectSalesDaySummary(date: String): DirectSalesSumTuple

    @Query("SELECT COALESCE(SUM(total_amount), 0) FROM direct_sales WHERE substr(business_date, 1, 7) = :monthPrefix")
    suspend fun getDirectSalesMonthTotal(monthPrefix: String): Long

    @Query("SELECT COALESCE(SUM(total_amount), 0) FROM direct_sales WHERE business_date BETWEEN :start AND :end")
    suspend fun getDirectSalesRangeTotal(start: String, end: String): Long

    @Query("SELECT business_date as date, COALESCE(SUM(total_amount), 0) as total FROM direct_sales WHERE business_date BETWEEN :start AND :end GROUP BY business_date")
    suspend fun getDirectSalesDailyBreakdown(start: String, end: String): List<DateTotalTuple>

    @Query("SELECT * FROM direct_sales WHERE id = :id LIMIT 1")
    suspend fun getDirectSaleById(id: Long): DirectSaleEntity?

    @Insert
    suspend fun insertDirectSale(sale: DirectSaleEntity): Long

    @Update
    suspend fun updateDirectSale(sale: DirectSaleEntity)

    // Activity Log
    @Query("SELECT * FROM activity_logs ORDER BY id DESC LIMIT :limit")
    suspend fun getRecentActivityLogs(limit: Int): List<ActivityLogEntity>

    @Insert
    suspend fun insertActivityLog(log: ActivityLogEntity): Long
}

@Dao
interface DeliveryDao {
    @Query("SELECT * FROM drivers ORDER BY active DESC, full_name ASC")
    suspend fun getAllDrivers(): List<DriverEntity>

    @Query("SELECT * FROM drivers WHERE id = :id LIMIT 1")
    suspend fun getDriverById(id: Long): DriverEntity?

    @Query("SELECT * FROM drivers WHERE linked_user_id = :userId LIMIT 1")
    suspend fun getDriverByLinkedUserId(userId: Long): DriverEntity?

    @Insert
    suspend fun insertDriver(driver: DriverEntity): Long

    @Update
    suspend fun updateDriver(driver: DriverEntity)

    @Query("SELECT COUNT(*) FROM delivery_dispatches WHERE driver_id = :driverId")
    suspend fun countAllDispatchesByDriver(driverId: Long): Int

    @Query("SELECT COUNT(*) FROM driver_contracts WHERE driver_id = :driverId")
    suspend fun countAllContractsByDriver(driverId: Long): Int

    @Query("SELECT COUNT(*) FROM driver_settlements WHERE driver_id = :driverId")
    suspend fun countAllSettlementsByDriver(driverId: Long): Int

    @Query("DELETE FROM drivers WHERE id = :id")
    suspend fun deleteDriverById(id: Long)

    @Query("SELECT * FROM delivery_dispatches WHERE business_date = :date ORDER BY id DESC")
    suspend fun getDispatchesByDate(date: String): List<DeliveryDispatchEntity>

    @Query("SELECT * FROM delivery_dispatches WHERE business_date = :date AND driver_id = :driverId")
    suspend fun getDispatchesForDriver(date: String, driverId: Long): List<DeliveryDispatchEntity>

    @Query("SELECT * FROM delivery_dispatches WHERE id = :id LIMIT 1")
    suspend fun getDispatchById(id: Long): DeliveryDispatchEntity?

    @Query("SELECT COALESCE(MAX(trip_number), 0) FROM delivery_dispatches WHERE business_date = :date AND driver_id = :driverId")
    suspend fun getMaxTripNumber(date: String, driverId: Long): Int

    @Query("SELECT COUNT(*) FROM delivery_dispatches WHERE business_date = :date AND driver_id = :driverId")
    suspend fun countDispatchesForDriver(date: String, driverId: Long): Int

    @Insert
    suspend fun insertDispatch(dispatch: DeliveryDispatchEntity): Long

    @Update
    suspend fun updateDispatch(dispatch: DeliveryDispatchEntity)

    @Query("SELECT * FROM delivery_returns WHERE business_date = :date")
    suspend fun getReturnsByDate(date: String): List<DeliveryReturnEntity>

    @Query("SELECT * FROM delivery_returns WHERE business_date = :date AND driver_id = :driverId")
    suspend fun getReturnsForDriver(date: String, driverId: Long): List<DeliveryReturnEntity>

    @Query("SELECT * FROM delivery_returns WHERE dispatch_id = :dispatchId LIMIT 1")
    suspend fun getReturnByDispatchId(dispatchId: Long): DeliveryReturnEntity?

    @Query("SELECT COALESCE(SUM(company_total), 0) FROM delivery_returns WHERE substr(business_date, 1, 7) = :monthPrefix")
    suspend fun getReturnsCompanyMonthTotal(monthPrefix: String): Long

    @Query("SELECT COALESCE(SUM(company_total), 0) FROM delivery_returns WHERE business_date BETWEEN :start AND :end")
    suspend fun getReturnsCompanyRangeTotal(start: String, end: String): Long

    @Query("SELECT business_date as date, COALESCE(SUM(company_total), 0) as total FROM delivery_returns WHERE business_date BETWEEN :start AND :end GROUP BY business_date")
    suspend fun getReturnsCompanyDailyBreakdown(start: String, end: String): List<DateTotalTuple>

    @Insert
    suspend fun insertReturn(ret: DeliveryReturnEntity): Long

    @Update
    suspend fun updateReturn(ret: DeliveryReturnEntity)

    // Partner Companies & Tariffs
    @Query("SELECT * FROM partner_companies ORDER BY active DESC, name ASC")
    suspend fun getAllPartnerCompanies(): List<PartnerCompanyEntity>

    @Query("SELECT * FROM partner_companies WHERE id = :id LIMIT 1")
    suspend fun getPartnerCompanyById(id: Long): PartnerCompanyEntity?

    @Query("SELECT * FROM partner_companies WHERE LOWER(name) = LOWER(:name) LIMIT 1")
    suspend fun getPartnerCompanyByName(name: String): PartnerCompanyEntity?

    @Insert
    suspend fun insertPartnerCompany(company: PartnerCompanyEntity): Long

    @Update
    suspend fun updatePartnerCompany(company: PartnerCompanyEntity)

    @Query("SELECT * FROM partner_company_tariffs WHERE company_id = :companyId")
    suspend fun getTariffsForCompany(companyId: Long): List<PartnerCompanyTariffEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPartnerTariff(tariff: PartnerCompanyTariffEntity)

    // Driver Contracts
    @Query("SELECT * FROM driver_contracts WHERE business_date = :date ORDER BY id DESC")
    suspend fun getContractsByDate(date: String): List<DriverContractEntity>

    @Query("SELECT * FROM driver_contracts WHERE business_date = :date AND driver_id = :driverId")
    suspend fun getContractsForDriver(date: String, driverId: Long): List<DriverContractEntity>

    @Query("SELECT * FROM driver_contracts WHERE substr(business_date, 1, 7) = :monthPrefix ORDER BY business_date DESC, id DESC")
    suspend fun getContractsByMonth(monthPrefix: String): List<DriverContractEntity>

    @Query("SELECT * FROM driver_contracts WHERE substr(business_date, 1, 7) = :monthPrefix AND company_id = :companyId ORDER BY business_date DESC, id DESC")
    suspend fun getContractsByMonthAndCompany(monthPrefix: String, companyId: Long): List<DriverContractEntity>

    @Query("SELECT * FROM driver_contracts WHERE id = :id LIMIT 1")
    suspend fun getContractById(id: Long): DriverContractEntity?

    @Query("DELETE FROM driver_contracts WHERE id = :id")
    suspend fun deleteContractById(id: Long)

    @Insert
    suspend fun insertContract(contract: DriverContractEntity): Long

    @Query("SELECT * FROM driver_contract_items WHERE contract_id = :contractId ORDER BY id ASC")
    suspend fun getContractItems(contractId: Long): List<DriverContractItemEntity>

    @Query("SELECT dci.* FROM driver_contract_items dci JOIN driver_contracts dc ON dc.id = dci.contract_id WHERE dc.business_date = :date AND dc.driver_id = :driverId")
    suspend fun getContractItemsForDriverDate(date: String, driverId: Long): List<DriverContractItemEntity>

    @Insert
    suspend fun insertContractItem(item: DriverContractItemEntity): Long

    @Query("DELETE FROM driver_contract_items WHERE contract_id = :contractId")
    suspend fun deleteContractItems(contractId: Long)

    @Query("SELECT COALESCE(SUM(total_company_amount), 0) as companyTotal, COALESCE(SUM(total_driver_deduction), 0) as driverDeduction, COALESCE(SUM(total_driver_commission), 0) as driverCommission, COUNT(*) as contractsCount FROM driver_contracts WHERE substr(business_date, 1, 7) = :monthPrefix")
    suspend fun getContractsMonthTotals(monthPrefix: String): ContractMonthSumTuple

    @Query("SELECT COALESCE(SUM(total_company_amount), 0) as companyTotal, COALESCE(SUM(total_driver_deduction), 0) as driverDeduction, COALESCE(SUM(total_driver_commission), 0) as driverCommission, COUNT(*) as contractsCount FROM driver_contracts WHERE business_date BETWEEN :start AND :end")
    suspend fun getContractsRangeTotals(start: String, end: String): ContractMonthSumTuple

    @Query("SELECT business_date as date, COALESCE(SUM(total_company_amount), 0) as total FROM driver_contracts WHERE business_date BETWEEN :start AND :end GROUP BY business_date")
    suspend fun getContractsDailyCompanyBreakdown(start: String, end: String): List<DateTotalTuple>

    @Query("SELECT business_date as date, COALESCE(SUM(total_driver_deduction), 0) as total FROM driver_contracts WHERE business_date BETWEEN :start AND :end GROUP BY business_date")
    suspend fun getContractsDailyDeductionBreakdown(start: String, end: String): List<DateTotalTuple>

    // Driver Settlements
    @Query("SELECT * FROM driver_settlements WHERE business_date = :date AND driver_id = :driverId LIMIT 1")
    suspend fun getSettlement(date: String, driverId: Long): DriverSettlementEntity?

    @Query("SELECT * FROM driver_settlements WHERE business_date = :date")
    suspend fun getSettlementsByDate(date: String): List<DriverSettlementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettlement(settlement: DriverSettlementEntity): Long

    @Query("SELECT COALESCE(SUM(moto_rental_fee), 0) FROM driver_settlements WHERE substr(business_date, 1, 7) = :monthPrefix")
    suspend fun getMotoMonthTotal(monthPrefix: String): Long

    @Query("SELECT COALESCE(SUM(moto_rental_fee), 0) FROM driver_settlements WHERE business_date BETWEEN :start AND :end")
    suspend fun getMotoRangeTotal(start: String, end: String): Long

    @Query("SELECT business_date as date, COALESCE(SUM(moto_rental_fee), 0) as total FROM driver_settlements WHERE business_date BETWEEN :start AND :end GROUP BY business_date")
    suspend fun getMotoDailyBreakdown(start: String, end: String): List<DateTotalTuple>
}

@Dao
interface FinanceDao {
    // Cash Register
    @Query("SELECT * FROM cash_sessions WHERE business_date = :date LIMIT 1")
    suspend fun getCashSession(date: String): CashSessionEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCashSessionIgnore(session: CashSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCashSession(session: CashSessionEntity)

    @Query("SELECT * FROM cash_movements WHERE business_date = :date ORDER BY id DESC")
    suspend fun getCashMovementsByDate(date: String): List<CashMovementEntity>

    @Query("SELECT * FROM cash_movements WHERE id = :id LIMIT 1")
    suspend fun getCashMovementById(id: Long): CashMovementEntity?

    @Insert
    suspend fun insertCashMovement(movement: CashMovementEntity): Long

    @Update
    suspend fun updateCashMovement(movement: CashMovementEntity)

    // Purchases & Expenses
    @Query("SELECT * FROM purchases WHERE substr(business_date, 1, 7) = :month ORDER BY business_date DESC, id DESC")
    suspend fun getPurchasesByMonth(month: String): List<PurchaseEntity>

    @Query("SELECT COALESCE(SUM(total_cost), 0) FROM purchases WHERE substr(business_date, 1, 7) = :monthPrefix")
    suspend fun getPurchasesMonthTotal(monthPrefix: String): Long

    @Query("SELECT COALESCE(SUM(total_cost), 0) FROM purchases WHERE business_date BETWEEN :start AND :end")
    suspend fun getPurchasesRangeTotal(start: String, end: String): Long

    @Query("SELECT business_date as date, COALESCE(SUM(total_cost), 0) as total FROM purchases WHERE business_date BETWEEN :start AND :end GROUP BY business_date")
    suspend fun getPurchasesDailyBreakdown(start: String, end: String): List<DateTotalTuple>

    @Insert
    suspend fun insertPurchase(purchase: PurchaseEntity): Long

    @Query("SELECT * FROM expenses WHERE business_date = :date ORDER BY id DESC")
    suspend fun getExpensesByDate(date: String): List<ExpenseEntity>

    @Query("SELECT * FROM expenses WHERE substr(business_date, 1, 7) = :month ORDER BY business_date DESC, id DESC")
    suspend fun getExpensesByMonth(month: String): List<ExpenseEntity>

    @Query("SELECT COALESCE(SUM(amount), 0) FROM expenses WHERE business_date = :date")
    suspend fun getExpensesDayTotal(date: String): Long

    @Query("SELECT COALESCE(SUM(amount), 0) FROM expenses WHERE substr(business_date, 1, 7) = :monthPrefix")
    suspend fun getExpensesMonthTotal(monthPrefix: String): Long

    @Query("SELECT COALESCE(SUM(amount), 0) FROM expenses WHERE business_date BETWEEN :start AND :end")
    suspend fun getExpensesRangeTotal(start: String, end: String): Long

    @Query("SELECT business_date as date, COALESCE(SUM(amount), 0) as total FROM expenses WHERE business_date BETWEEN :start AND :end GROUP BY business_date")
    suspend fun getExpensesDailyBreakdown(start: String, end: String): List<DateTotalTuple>

    @Insert
    suspend fun insertExpense(expense: ExpenseEntity): Long

    // Employees & Payroll
    @Query("SELECT * FROM employees ORDER BY active DESC, full_name ASC")
    suspend fun getAllEmployees(): List<EmployeeEntity>

    @Query("SELECT * FROM employees WHERE id = :id LIMIT 1")
    suspend fun getEmployeeById(id: Long): EmployeeEntity?

    @Query("SELECT * FROM employees WHERE linked_user_id = :userId AND active = 1 LIMIT 1")
    suspend fun getEmployeeByLinkedUserId(userId: Long): EmployeeEntity?

    @Query("SELECT * FROM employees WHERE linked_user_id = :userId LIMIT 1")
    suspend fun getEmployeeAnyStatusByLinkedUserId(userId: Long): EmployeeEntity?

    @Insert
    suspend fun insertEmployee(employee: EmployeeEntity): Long

    @Update
    suspend fun updateEmployee(employee: EmployeeEntity)

    @Query("SELECT COUNT(*) FROM salary_advances WHERE employee_id = :employeeId")
    suspend fun countAdvancesForEmployee(employeeId: Long): Int

    @Query("SELECT COUNT(*) FROM salary_payments WHERE employee_id = :employeeId")
    suspend fun countSalaryPaymentsForEmployee(employeeId: Long): Int

    @Query("DELETE FROM employees WHERE id = :id")
    suspend fun deleteEmployeeById(id: Long)

    @Query("SELECT * FROM salary_advances ORDER BY id DESC LIMIT 100")
    suspend fun getAllAdvances(): List<SalaryAdvanceEntity>

    @Query("SELECT * FROM salary_advances WHERE employee_id = :empId ORDER BY id DESC LIMIT 100")
    suspend fun getAdvancesForEmployee(empId: Long): List<SalaryAdvanceEntity>

    @Query("SELECT * FROM salary_advances WHERE employee_id = :empId AND status = 'confirmado'")
    suspend fun getConfirmedAdvancesForEmployee(empId: Long): List<SalaryAdvanceEntity>

    @Query("SELECT * FROM salary_advances WHERE id = :id LIMIT 1")
    suspend fun getAdvanceById(id: Long): SalaryAdvanceEntity?

    @Query("SELECT COALESCE(SUM(amount), 0) FROM salary_advances WHERE business_date = :date")
    suspend fun getAdvancesDayTotal(date: String): Long

    @Query("SELECT COUNT(*) FROM salary_advances WHERE status = 'pendiente_confirmacion'")
    suspend fun countPendingAdvances(): Int

    @Insert
    suspend fun insertAdvance(advance: SalaryAdvanceEntity): Long

    @Update
    suspend fun updateAdvance(advance: SalaryAdvanceEntity)

    @Query("SELECT * FROM salary_payments ORDER BY id DESC LIMIT 100")
    suspend fun getAllSalaryPayments(): List<SalaryPaymentEntity>

    @Query("SELECT COALESCE(SUM(net_paid), 0) FROM salary_payments WHERE period_month = :monthPrefix")
    suspend fun getPayrollMonthTotal(monthPrefix: String): Long

    @Query("SELECT COALESCE(SUM(net_paid), 0) FROM salary_payments WHERE substr(paid_at, 1, 10) BETWEEN :start AND :end")
    suspend fun getPayrollRangeTotal(start: String, end: String): Long

    @Insert
    suspend fun insertSalaryPayment(payment: SalaryPaymentEntity): Long

    // Materials, Chemicals, Supply Requests
    @Query("SELECT * FROM materials_daily WHERE business_date = :date LIMIT 1")
    suspend fun getMaterialsByDate(date: String): MaterialsDailyEntity?

    @Query("SELECT * FROM materials_daily WHERE business_date < :date ORDER BY business_date DESC LIMIT 1")
    suspend fun getPreviousMaterialsByDate(date: String): MaterialsDailyEntity?

    @Query("SELECT * FROM materials_daily ORDER BY business_date DESC LIMIT 20")
    suspend fun getMaterialsHistory(): List<MaterialsDailyEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMaterialsDaily(materials: MaterialsDailyEntity)

    @Query("SELECT * FROM chemical_statuses ORDER BY code ASC")
    suspend fun getAllChemicals(): List<ChemicalStatusEntity>

    @Query("SELECT * FROM chemical_statuses WHERE code = :code LIMIT 1")
    suspend fun getChemicalByCode(code: String): ChemicalStatusEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChemical(chem: ChemicalStatusEntity)

    @Query("SELECT * FROM supply_requests ORDER BY CASE status WHEN 'solicitado_operario' THEN 0 WHEN 'solicitado_al_jefe' THEN 1 ELSE 2 END, id DESC LIMIT 60")
    suspend fun getAllSupplyRequests(): List<SupplyRequestEntity>

    @Query("SELECT COUNT(*) FROM supply_requests WHERE status != 'comprado_atendido'")
    suspend fun countPendingSupplyRequests(): Int

    @Query("SELECT * FROM supply_requests WHERE id = :id LIMIT 1")
    suspend fun getSupplyRequestById(id: Long): SupplyRequestEntity?

    @Insert
    suspend fun insertSupplyRequest(req: SupplyRequestEntity): Long

    @Update
    suspend fun updateSupplyRequest(req: SupplyRequestEntity)

    // Daily Closing
    @Query("SELECT * FROM daily_closings WHERE business_date = :date LIMIT 1")
    suspend fun getDailyClosing(date: String): DailyClosingEntity?

    @Query("SELECT * FROM daily_closings ORDER BY business_date DESC LIMIT 20")
    suspend fun getClosingHistory(): List<DailyClosingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyClosing(closing: DailyClosingEntity)

    @Query("SELECT * FROM closing_corrections WHERE business_date = :date ORDER BY id DESC")
    suspend fun getClosingCorrections(date: String): List<ClosingCorrectionEntity>

    @Insert
    suspend fun insertClosingCorrection(correction: ClosingCorrectionEntity): Long
}

data class ProductQtyTuple(
    @ColumnInfo(name = "product_code") val productCode: String,
    val qty: Int
)

data class DirectSalesSumTuple(
    val totalAmount: Long,
    val botellones: Int,
    val hielo: Int,
    val pacas: Int,
    val bolsas6l: Int
)

data class DateTotalTuple(
    val date: String,
    val total: Long
)

data class ContractMonthSumTuple(
    val companyTotal: Long,
    val driverDeduction: Long,
    val driverCommission: Long,
    val contractsCount: Int
)

@Dao
interface ClientDao {
    @Query("SELECT * FROM customers ORDER BY active DESC, full_name ASC")
    suspend fun getAllCustomers(): List<CustomerEntity>

    @Query("SELECT * FROM customers WHERE id = :id LIMIT 1")
    suspend fun getCustomerById(id: Long): CustomerEntity?

    @Query("SELECT * FROM customers WHERE linked_user_id = :userId LIMIT 1")
    suspend fun getCustomerByLinkedUserId(userId: Long): CustomerEntity?

    @Insert
    suspend fun insertCustomer(customer: CustomerEntity): Long

    @Update
    suspend fun updateCustomer(customer: CustomerEntity)

    @Query("DELETE FROM customers WHERE id = :id")
    suspend fun deleteCustomerById(id: Long)

    @Query("SELECT * FROM client_orders ORDER BY CASE status WHEN 'pendiente' THEN 0 WHEN 'en_camino' THEN 1 WHEN 'entregado' THEN 2 ELSE 3 END, id DESC LIMIT 120")
    suspend fun getAllClientOrders(): List<ClientOrderEntity>

    @Query("SELECT * FROM client_orders WHERE customer_id = :customerId ORDER BY id DESC LIMIT 60")
    suspend fun getOrdersForCustomer(customerId: Long): List<ClientOrderEntity>

    @Query("SELECT * FROM client_orders WHERE id = :id LIMIT 1")
    suspend fun getOrderById(id: Long): ClientOrderEntity?

    @Query("SELECT COUNT(*) FROM client_orders WHERE status IN ('pendiente', 'en_camino')")
    suspend fun countPendingOrders(): Int

    @Insert
    suspend fun insertOrder(order: ClientOrderEntity): Long

    @Update
    suspend fun updateOrder(order: ClientOrderEntity)
}
