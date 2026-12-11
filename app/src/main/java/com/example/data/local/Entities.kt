package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "app_config")
data class AppConfigEntity(
    @PrimaryKey val key: String,
    val value: String,
    @ColumnInfo(name = "updated_at") val updatedAt: String
)

@Entity(
    tableName = "users",
    indices = [Index(value = ["username"], unique = true)]
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val username: String,
    @ColumnInfo(name = "full_name") val fullName: String,
    @ColumnInfo(name = "password_hash") val passwordHash: String,
    val role: String,
    @ColumnInfo(name = "permissions_json") val permissionsJson: String,
    val active: Int = 1,
    @ColumnInfo(name = "created_at") val createdAt: String
)

@Entity(
    tableName = "password_reset_tokens",
    indices = [Index(value = ["token_hash"], unique = true)]
)
data class PasswordResetTokenEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "user_id") val userId: Long,
    @ColumnInfo(name = "token_hash") val tokenHash: String,
    @ColumnInfo(name = "expires_at") val expiresAt: String,
    @ColumnInfo(name = "used_at") val usedAt: String? = null,
    @ColumnInfo(name = "created_by") val createdBy: Long? = null,
    @ColumnInfo(name = "created_at") val createdAt: String
)

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val code: String,
    val name: String,
    @ColumnInfo(name = "unit_label") val unitLabel: String,
    @ColumnInfo(name = "has_commercial_inventory") val hasCommercialInventory: Int,
    @ColumnInfo(name = "current_stock") val currentStock: Int,
    @ColumnInfo(name = "public_price") val publicPrice: Long?,
    @ColumnInfo(name = "preferential_price") val preferentialPrice: Long?,
    @ColumnInfo(name = "container_price") val containerPrice: Long?,
    @ColumnInfo(name = "updated_at") val updatedAt: String
)

@Entity(tableName = "price_history")
data class PriceHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "product_code") val productCode: String,
    @ColumnInfo(name = "public_price") val publicPrice: Long?,
    @ColumnInfo(name = "preferential_price") val preferentialPrice: Long?,
    @ColumnInfo(name = "container_price") val containerPrice: Long?,
    @ColumnInfo(name = "effective_from") val effectiveFrom: String,
    @ColumnInfo(name = "created_by") val createdBy: Long?,
    @ColumnInfo(name = "created_by_name") val createdByName: String,
    val notes: String,
    @ColumnInfo(name = "created_at") val createdAt: String
)

@Entity(tableName = "inventory_entries")
data class InventoryEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "business_date") val businessDate: String,
    @ColumnInfo(name = "product_code") val productCode: String,
    val quantity: Int,
    @ColumnInfo(name = "balance_before") val balanceBefore: Int,
    @ColumnInfo(name = "balance_after") val balanceAfter: Int,
    @ColumnInfo(name = "recorded_by") val recordedBy: Long,
    @ColumnInfo(name = "recorded_by_name") val recordedByName: String,
    val notes: String,
    @ColumnInfo(name = "created_at") val createdAt: String
)

@Entity(
    tableName = "physical_counts",
    indices = [Index(value = ["business_date", "product_code"], unique = true)]
)
data class PhysicalCountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "business_date") val businessDate: String,
    @ColumnInfo(name = "product_code") val productCode: String,
    @ColumnInfo(name = "system_stock") val systemStock: Int,
    @ColumnInfo(name = "physical_stock") val physicalStock: Int,
    val difference: Int,
    val status: String,
    @ColumnInfo(name = "employees_participating") val employeesParticipating: String,
    val observations: String,
    @ColumnInfo(name = "recorded_by") val recordedBy: Long,
    @ColumnInfo(name = "recorded_by_name") val recordedByName: String,
    @ColumnInfo(name = "confirmed_by") val confirmedBy: Long?,
    @ColumnInfo(name = "confirmed_by_name") val confirmedByName: String?,
    @ColumnInfo(name = "confirmed_at") val confirmedAt: String?,
    @ColumnInfo(name = "created_at") val createdAt: String
)

@Entity(tableName = "inventory_movements")
data class InventoryMovementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "business_date") val businessDate: String,
    @ColumnInfo(name = "product_code") val productCode: String,
    @ColumnInfo(name = "movement_type") val movementType: String,
    @ColumnInfo(name = "quantity_delta") val quantityDelta: Int,
    @ColumnInfo(name = "balance_before") val balanceBefore: Int,
    @ColumnInfo(name = "balance_after") val balanceAfter: Int,
    @ColumnInfo(name = "reference_type") val referenceType: String?,
    @ColumnInfo(name = "reference_id") val referenceId: Long?,
    @ColumnInfo(name = "user_id") val userId: Long?,
    @ColumnInfo(name = "user_name") val userName: String,
    val notes: String,
    @ColumnInfo(name = "created_at") val createdAt: String
)

@Entity(tableName = "direct_sales")
data class DirectSaleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "business_date") val businessDate: String,
    @ColumnInfo(name = "botellon_exchange_qty") val botellonExchangeQty: Int,
    @ColumnInfo(name = "botellon_exchange_unit_price") val botellonExchangeUnitPrice: Long,
    @ColumnInfo(name = "botellon_new_qty") val botellonNewQty: Int,
    @ColumnInfo(name = "botellon_new_water_price") val botellonNewWaterPrice: Long,
    @ColumnInfo(name = "botellon_new_container_price") val botellonNewContainerPrice: Long,
    @ColumnInfo(name = "hielo_qty") val hieloQty: Int,
    @ColumnInfo(name = "hielo_unit_price") val hieloUnitPrice: Long,
    @ColumnInfo(name = "paca_qty") val pacaQty: Int,
    @ColumnInfo(name = "paca_unit_price") val pacaUnitPrice: Long,
    @ColumnInfo(name = "bolsa_6l_qty") val bolsa6lQty: Int,
    @ColumnInfo(name = "bolsa_6l_unit_price") val bolsa6lUnitPrice: Long,
    @ColumnInfo(name = "total_amount") val totalAmount: Long,
    @ColumnInfo(name = "recorded_by") val recordedBy: Long,
    @ColumnInfo(name = "recorded_by_name") val recordedByName: String,
    val notes: String,
    @ColumnInfo(name = "created_at") val createdAt: String
)

@Entity(tableName = "drivers")
data class DriverEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "full_name") val fullName: String,
    @ColumnInfo(name = "document_number") val documentNumber: String,
    val phone: String,
    @ColumnInfo(name = "vehicle_plate") val vehiclePlate: String,
    @ColumnInfo(name = "moto_rental_rate") val motoRentalRate: Long?,
    val active: Int = 1,
    @ColumnInfo(name = "linked_user_id") val linkedUserId: Long? = null,
    @ColumnInfo(name = "created_at") val createdAt: String
)

@Entity(tableName = "delivery_dispatches")
data class DeliveryDispatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "business_date") val businessDate: String,
    @ColumnInfo(name = "driver_id") val driverId: Long,
    @ColumnInfo(name = "trip_number") val tripNumber: Int,
    @ColumnInfo(name = "dispatched_at") val dispatchedAt: String,
    @ColumnInfo(name = "botellones_out") val botellonesOut: Int,
    @ColumnInfo(name = "hielo_out") val hieloOut: Int,
    @ColumnInfo(name = "pacas_out") val pacasOut: Int,
    @ColumnInfo(name = "bolsas_6l_out") val bolsas6lOut: Int,
    @ColumnInfo(name = "recorded_by") val recordedBy: Long,
    @ColumnInfo(name = "recorded_by_name") val recordedByName: String,
    val notes: String
)

@Entity(
    tableName = "delivery_returns",
    indices = [Index(value = ["dispatch_id"], unique = true)]
)
data class DeliveryReturnEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "dispatch_id") val dispatchId: Long,
    @ColumnInfo(name = "business_date") val businessDate: String,
    @ColumnInfo(name = "driver_id") val driverId: Long,
    @ColumnInfo(name = "returned_at") val returnedAt: String,
    @ColumnInfo(name = "botellones_empty_returned") val botellonesEmptyReturned: Int,
    @ColumnInfo(name = "botellones_full_returned") val botellonesFullReturned: Int,
    @ColumnInfo(name = "botellones_new_sold") val botellonesNewSold: Int,
    @ColumnInfo(name = "botellones_exchange_sold") val botellonesExchangeSold: Int,
    @ColumnInfo(name = "hielo_returned") val hieloReturned: Int,
    @ColumnInfo(name = "pacas_returned") val pacasReturned: Int,
    @ColumnInfo(name = "bolsas_6l_returned") val bolsas6lReturned: Int,
    @ColumnInfo(name = "hielo_sold") val hieloSold: Int,
    @ColumnInfo(name = "pacas_sold") val pacasSold: Int,
    @ColumnInfo(name = "bolsas_6l_sold") val bolsas6lSold: Int,
    @ColumnInfo(name = "public_total") val publicTotal: Long,
    @ColumnInfo(name = "company_total") val companyTotal: Long,
    @ColumnInfo(name = "driver_margin") val driverMargin: Long,
    @ColumnInfo(name = "recorded_by") val recordedBy: Long,
    @ColumnInfo(name = "recorded_by_name") val recordedByName: String,
    val notes: String
)

@Entity(
    tableName = "partner_companies",
    indices = [Index(value = ["name"], unique = true)]
)
data class PartnerCompanyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val nit: String,
    @ColumnInfo(name = "contact_name") val contactName: String,
    val phone: String,
    val address: String,
    val active: Int = 1,
    val notes: String,
    @ColumnInfo(name = "created_by") val createdBy: Long?,
    @ColumnInfo(name = "created_by_name") val createdByName: String,
    @ColumnInfo(name = "created_at") val createdAt: String
)

@Entity(
    tableName = "partner_company_tariffs",
    indices = [Index(value = ["company_id", "product_code"], unique = true)]
)
data class PartnerCompanyTariffEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "company_id") val companyId: Long,
    @ColumnInfo(name = "product_code") val productCode: String,
    @ColumnInfo(name = "company_price") val companyPrice: Long,
    @ColumnInfo(name = "driver_commission") val driverCommission: Long,
    @ColumnInfo(name = "updated_by") val updatedBy: Long?,
    @ColumnInfo(name = "updated_by_name") val updatedByName: String,
    @ColumnInfo(name = "updated_at") val updatedAt: String
)

@Entity(tableName = "driver_contracts")
data class DriverContractEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "business_date") val businessDate: String,
    @ColumnInfo(name = "driver_id") val driverId: Long,
    @ColumnInfo(name = "company_id") val companyId: Long,
    @ColumnInfo(name = "voucher_number") val voucherNumber: String,
    @ColumnInfo(name = "total_company_amount") val totalCompanyAmount: Long,
    @ColumnInfo(name = "total_driver_commission") val totalDriverCommission: Long,
    @ColumnInfo(name = "total_driver_deduction") val totalDriverDeduction: Long,
    val notes: String,
    @ColumnInfo(name = "recorded_by") val recordedBy: Long,
    @ColumnInfo(name = "recorded_by_name") val recordedByName: String,
    @ColumnInfo(name = "created_at") val createdAt: String
)

@Entity(tableName = "driver_contract_items")
data class DriverContractItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "contract_id") val contractId: Long,
    @ColumnInfo(name = "product_code") val productCode: String,
    val quantity: Int,
    @ColumnInfo(name = "company_unit_price") val companyUnitPrice: Long,
    @ColumnInfo(name = "preferential_unit_price") val preferentialUnitPrice: Long,
    @ColumnInfo(name = "driver_commission_unit") val driverCommissionUnit: Long,
    @ColumnInfo(name = "company_subtotal") val companySubtotal: Long,
    @ColumnInfo(name = "driver_commission_subtotal") val driverCommissionSubtotal: Long,
    @ColumnInfo(name = "driver_deduction_subtotal") val driverDeductionSubtotal: Long
)

@Entity(
    tableName = "driver_settlements",
    indices = [Index(value = ["business_date", "driver_id"], unique = true)]
)
data class DriverSettlementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "business_date") val businessDate: String,
    @ColumnInfo(name = "driver_id") val driverId: Long,
    @ColumnInfo(name = "total_public_sales") val totalPublicSales: Long,
    @ColumnInfo(name = "total_company_products_due") val totalCompanyProductsDue: Long,
    @ColumnInfo(name = "contracts_company_total") val contractsCompanyTotal: Long,
    @ColumnInfo(name = "contracts_driver_deduction") val contractsDriverDeduction: Long,
    @ColumnInfo(name = "contracts_driver_commission") val contractsDriverCommission: Long,
    @ColumnInfo(name = "driver_gross_margin") val driverGrossMargin: Long,
    @ColumnInfo(name = "moto_rental_fee") val motoRentalFee: Long,
    @ColumnInfo(name = "total_due_to_company") val totalDueToCompany: Long,
    @ColumnInfo(name = "cash_delivered") val cashDelivered: Long,
    @ColumnInfo(name = "pending_difference") val pendingDifference: Long,
    @ColumnInfo(name = "settled_by") val settledBy: Long,
    @ColumnInfo(name = "settled_by_name") val settledByName: String,
    val notes: String,
    @ColumnInfo(name = "settled_at") val settledAt: String
)

@Entity(
    tableName = "cash_sessions",
    indices = [Index(value = ["business_date"], unique = true)]
)
data class CashSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "business_date") val businessDate: String,
    @ColumnInfo(name = "opening_base") val openingBase: Long,
    @ColumnInfo(name = "counted_cash") val countedCash: Long? = null,
    @ColumnInfo(name = "expected_cash") val expectedCash: Long? = null,
    val difference: Long? = null,
    @ColumnInfo(name = "next_day_base") val nextDayBase: Long,
    @ColumnInfo(name = "surplus_to_company") val surplusToCompany: Long? = null,
    val status: String,
    @ColumnInfo(name = "closed_by") val closedBy: Long? = null,
    @ColumnInfo(name = "closed_by_name") val closedByName: String? = null,
    @ColumnInfo(name = "closed_at") val closedAt: String? = null,
    val notes: String = ""
)

@Entity(tableName = "cash_movements")
data class CashMovementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "business_date") val businessDate: String,
    @ColumnInfo(name = "movement_type") val movementType: String,
    val concept: String,
    val amount: Long,
    @ColumnInfo(name = "recorded_by") val recordedBy: Long,
    @ColumnInfo(name = "recorded_by_name") val recordedByName: String,
    val notes: String,
    @ColumnInfo(name = "created_at") val createdAt: String
)

@Entity(tableName = "purchases")
data class PurchaseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "business_date") val businessDate: String,
    val category: String,
    @ColumnInfo(name = "item_name") val itemName: String,
    val quantity: Int,
    @ColumnInfo(name = "unit_label") val unitLabel: String,
    @ColumnInfo(name = "total_cost") val totalCost: Long,
    @ColumnInfo(name = "payment_method") val paymentMethod: String,
    val supplier: String,
    @ColumnInfo(name = "recorded_by") val recordedBy: Long,
    @ColumnInfo(name = "recorded_by_name") val recordedByName: String,
    val notes: String,
    @ColumnInfo(name = "created_at") val createdAt: String
)

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "business_date") val businessDate: String,
    val category: String,
    val concept: String,
    val amount: Long,
    @ColumnInfo(name = "recorded_by") val recordedBy: Long,
    @ColumnInfo(name = "recorded_by_name") val recordedByName: String,
    val notes: String,
    @ColumnInfo(name = "created_at") val createdAt: String
)

@Entity(tableName = "employees")
data class EmployeeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "full_name") val fullName: String,
    val position: String,
    val phone: String,
    @ColumnInfo(name = "monthly_salary") val monthlySalary: Long,
    val active: Int = 1,
    @ColumnInfo(name = "linked_user_id") val linkedUserId: Long? = null,
    @ColumnInfo(name = "created_at") val createdAt: String
)

@Entity(tableName = "salary_advances")
data class SalaryAdvanceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "business_date") val businessDate: String,
    @ColumnInfo(name = "employee_id") val employeeId: Long,
    val amount: Long,
    val status: String,
    @ColumnInfo(name = "recorded_by") val recordedBy: Long,
    @ColumnInfo(name = "recorded_by_name") val recordedByName: String,
    @ColumnInfo(name = "confirmed_by") val confirmedBy: Long? = null,
    @ColumnInfo(name = "confirmed_by_name") val confirmedByName: String? = null,
    @ColumnInfo(name = "confirmed_at") val confirmedAt: String? = null,
    val notes: String,
    @ColumnInfo(name = "created_at") val createdAt: String
)

@Entity(tableName = "salary_payments")
data class SalaryPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "period_month") val periodMonth: String,
    @ColumnInfo(name = "employee_id") val employeeId: Long,
    @ColumnInfo(name = "base_salary") val baseSalary: Long,
    @ColumnInfo(name = "advances_deducted") val advancesDeducted: Long,
    @ColumnInfo(name = "net_paid") val netPaid: Long,
    @ColumnInfo(name = "paid_at") val paidAt: String,
    @ColumnInfo(name = "paid_by") val paidBy: Long,
    @ColumnInfo(name = "paid_by_name") val paidByName: String,
    val notes: String
)

@Entity(
    tableName = "materials_daily",
    indices = [Index(value = ["business_date"], unique = true)]
)
data class MaterialsDailyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "business_date") val businessDate: String,
    @ColumnInfo(name = "tapas_previous") val tapasPrevious: Int,
    @ColumnInfo(name = "tapas_entered") val tapasEntered: Int,
    @ColumnInfo(name = "tapas_used") val tapasUsed: Int,
    @ColumnInfo(name = "tapas_final") val tapasFinal: Int,
    @ColumnInfo(name = "bandas_previous_employees") val bandasPreviousEmployees: Int,
    @ColumnInfo(name = "bandas_received_from_boss") val bandasReceivedFromBoss: Int = 0,
    @ColumnInfo(name = "bandas_delivered_to_employees") val bandasDeliveredToEmployees: Int,
    @ColumnInfo(name = "bandas_final_available") val bandasFinalAvailable: Int,
    @ColumnInfo(name = "bandas_used") val bandasUsed: Int,
    @ColumnInfo(name = "verified_with_employees") val verifiedWithEmployees: String = "",
    @ColumnInfo(name = "recorded_by") val recordedBy: Long,
    @ColumnInfo(name = "recorded_by_name") val recordedByName: String,
    val notes: String,
    @ColumnInfo(name = "updated_at") val updatedAt: String
)

@Entity(tableName = "chemical_statuses")
data class ChemicalStatusEntity(
    @PrimaryKey val code: String,
    val name: String,
    val status: String,
    @ColumnInfo(name = "updated_by") val updatedBy: Long? = null,
    @ColumnInfo(name = "updated_by_name") val updatedByName: String? = null,
    val notes: String = "",
    @ColumnInfo(name = "updated_at") val updatedAt: String? = null
)

@Entity(tableName = "supply_requests")
data class SupplyRequestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "business_date") val businessDate: String,
    val category: String = "empaque",
    @ColumnInfo(name = "item_name") val itemName: String,
    @ColumnInfo(name = "quantity_note") val quantityNote: String,
    val urgency: String,
    val status: String,
    @ColumnInfo(name = "requested_by") val requestedBy: Long,
    @ColumnInfo(name = "requested_by_name") val requestedByName: String,
    @ColumnInfo(name = "forwarded_by") val forwardedBy: Long? = null,
    @ColumnInfo(name = "forwarded_by_name") val forwardedByName: String? = null,
    @ColumnInfo(name = "resolved_by") val resolvedBy: Long? = null,
    @ColumnInfo(name = "resolved_by_name") val resolvedByName: String? = null,
    val notes: String,
    @ColumnInfo(name = "created_at") val createdAt: String,
    @ColumnInfo(name = "updated_at") val updatedAt: String
)

@Entity(tableName = "daily_closings")
data class DailyClosingEntity(
    @PrimaryKey @ColumnInfo(name = "business_date") val businessDate: String,
    val status: String,
    @ColumnInfo(name = "snapshot_json") val snapshotJson: String,
    @ColumnInfo(name = "closed_by") val closedBy: Long? = null,
    @ColumnInfo(name = "closed_by_name") val closedByName: String? = null,
    @ColumnInfo(name = "closed_at") val closedAt: String? = null,
    val notes: String = ""
)

@Entity(tableName = "closing_corrections")
data class ClosingCorrectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "business_date") val businessDate: String,
    val reason: String,
    @ColumnInfo(name = "changes_json") val changesJson: String,
    @ColumnInfo(name = "corrected_by") val correctedBy: Long,
    @ColumnInfo(name = "corrected_by_name") val correctedByName: String,
    @ColumnInfo(name = "created_at") val createdAt: String
)

@Entity(tableName = "activity_logs")
data class ActivityLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "user_id") val userId: Long? = null,
    @ColumnInfo(name = "user_name") val userName: String,
    @ColumnInfo(name = "user_role") val userRole: String,
    @ColumnInfo(name = "action_type") val actionType: String,
    @ColumnInfo(name = "entity_type") val entityType: String,
    @ColumnInfo(name = "entity_id") val entityId: String,
    val summary: String,
    @ColumnInfo(name = "amount_cop") val amountCop: Long? = null,
    @ColumnInfo(name = "business_date") val businessDate: String,
    @ColumnInfo(name = "created_at") val createdAt: String
)

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "full_name") val fullName: String,
    val phone: String,
    val address: String,
    val neighborhood: String = "",
    val notes: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val active: Int = 1,
    @ColumnInfo(name = "linked_user_id") val linkedUserId: Long? = null,
    @ColumnInfo(name = "created_at") val createdAt: String
)

@Entity(tableName = "client_orders")
data class ClientOrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "customer_id") val customerId: Long,
    @ColumnInfo(name = "business_date") val businessDate: String,
    @ColumnInfo(name = "botellon_exchange_qty") val botellonExchangeQty: Int,
    @ColumnInfo(name = "botellon_new_qty") val botellonNewQty: Int,
    @ColumnInfo(name = "hielo_qty") val hieloQty: Int,
    @ColumnInfo(name = "paca_qty") val pacaQty: Int,
    @ColumnInfo(name = "bolsa_6l_qty") val bolsa6lQty: Int,
    @ColumnInfo(name = "total_amount") val totalAmount: Long,
    @ColumnInfo(name = "delivery_address") val deliveryAddress: String,
    @ColumnInfo(name = "contact_phone") val contactPhone: String,
    @ColumnInfo(name = "delivery_latitude") val deliveryLatitude: Double? = null,
    @ColumnInfo(name = "delivery_longitude") val deliveryLongitude: Double? = null,
    val status: String,
    @ColumnInfo(name = "assigned_driver_id") val assignedDriverId: Long? = null,
    @ColumnInfo(name = "assigned_driver_name") val assignedDriverName: String? = null,
    @ColumnInfo(name = "payment_confirmed") val paymentConfirmed: Int = 0,
    @ColumnInfo(name = "paid_amount") val paidAmount: Long? = null,
    @ColumnInfo(name = "driver_profit") val driverProfit: Long = 0L,
    val notes: String = "",
    @ColumnInfo(name = "created_at") val createdAt: String,
    @ColumnInfo(name = "updated_at") val updatedAt: String
)
