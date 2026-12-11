package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.ActivityLogEntity
import com.example.data.local.AppDatabase
import com.example.data.local.CashMovementEntity
import com.example.data.local.CashSessionEntity
import com.example.data.local.ClosingCorrectionEntity
import com.example.data.local.DailyClosingEntity
import com.example.data.local.EmployeeEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.MaterialsDailyEntity
import com.example.data.local.PurchaseEntity
import com.example.data.local.SalaryAdvanceEntity
import com.example.data.local.SalaryPaymentEntity
import com.example.data.local.SupplyRequestEntity
import com.example.model.ActivityLogDto
import com.example.model.AuthUser
import com.example.model.BossPrivateFinanceDto
import com.example.model.CashMovementDto
import com.example.model.CashSummaryDto
import com.example.model.ChemicalStatusDto
import com.example.model.ClientPortalSummaryDto
import com.example.model.ClosingBalanceItemDto
import com.example.model.ClosingCorrectionDto
import com.example.model.ClosingEntryItemDto
import com.example.model.ClosingHistoryItemDto
import com.example.model.DailyClosingSummaryDto
import com.example.model.DashboardDto
import com.example.model.DriverPortalSummaryDto
import com.example.model.EmployeeDto
import com.example.model.ExpenseDto
import com.example.model.InventoryMovementDto
import com.example.model.MaterialsDailyDto
import com.example.model.OperarioSummaryDto
import com.example.model.PermissionKey
import com.example.model.PhysicalCountDto
import com.example.model.PurchaseDto
import com.example.model.ReportDayBreakdownDto
import com.example.model.ReportSummaryDto
import com.example.model.SalaryAdvanceDto
import com.example.model.SalaryPaymentDto
import com.example.model.SupplyRequestDto
import com.example.model.UserRole
import com.example.util.ColombiaTime
import org.json.JSONObject

class PlantCashFinanceRepository(
    private val db: AppDatabase,
    private val ops: OperationsRepository
) {
    private val coreDao = db.coreDao()
    private val deliveryDao = db.deliveryDao()
    private val financeDao = db.financeDao()
    private val clientDao = db.clientDao()

    // ==================== MATERIALS, CHEMICALS & SUPPLY REQUESTS ====================
    suspend fun getMaterialsState(businessDate: String, actor: AuthUser): Triple<MaterialsDailyDto, List<ChemicalStatusDto>, List<SupplyRequestDto>> {
        val current = financeDao.getMaterialsByDate(businessDate)
        val prev = financeDao.getPreviousMaterialsByDate(businessDate)
        val isOperario = actor.role == UserRole.OPERARIO

        val record = if (current != null) {
            MaterialsDailyDto(
                id = current.id,
                businessDate = current.businessDate,
                tapasPrevious = current.tapasPrevious,
                tapasEntered = current.tapasEntered,
                tapasUsed = current.tapasUsed,
                tapasFinal = current.tapasFinal,
                bandasPreviousEmployees = current.bandasPreviousEmployees,
                bandasReceivedFromBoss = if (isOperario) 0 else current.bandasReceivedFromBoss,
                bandasDeliveredToEmployees = current.bandasDeliveredToEmployees,
                bandasFinalAvailable = current.bandasFinalAvailable,
                bandasUsed = current.bandasUsed,
                verifiedWithEmployees = current.verifiedWithEmployees,
                recordedByName = current.recordedByName,
                notes = current.notes,
                updatedAt = current.updatedAt
            )
        } else {
            MaterialsDailyDto(
                id = 0,
                businessDate = businessDate,
                tapasPrevious = prev?.tapasFinal ?: 0,
                tapasEntered = 0,
                tapasUsed = 0,
                tapasFinal = prev?.tapasFinal ?: 0,
                bandasPreviousEmployees = prev?.bandasFinalAvailable ?: 0,
                bandasReceivedFromBoss = 0,
                bandasDeliveredToEmployees = 0,
                bandasFinalAvailable = prev?.bandasFinalAvailable ?: 0,
                bandasUsed = 0,
                verifiedWithEmployees = "",
                recordedByName = "",
                notes = "",
                updatedAt = ""
            )
        }

        val chemicals = financeDao.getAllChemicals().map {
            ChemicalStatusDto(
                code = it.code,
                name = it.name,
                status = it.status,
                updatedByName = it.updatedByName,
                notes = it.notes,
                updatedAt = it.updatedAt
            )
        }
        val requests = financeDao.getAllSupplyRequests().map {
            SupplyRequestDto(
                id = it.id,
                businessDate = it.businessDate,
                category = it.category,
                itemName = it.itemName,
                quantityNote = it.quantityNote,
                urgency = it.urgency,
                status = it.status,
                requestedByName = it.requestedByName,
                forwardedByName = it.forwardedByName,
                resolvedByName = it.resolvedByName,
                notes = it.notes,
                createdAt = it.createdAt,
                updatedAt = it.updatedAt
            )
        }
        return Triple(record, chemicals, requests)
    }

    suspend fun saveMaterials(
        actor: AuthUser,
        businessDate: String,
        bandasPreviousEmployees: Int,
        bandasReceivedFromBoss: Int,
        bandasDeliveredToEmployees: Int,
        bandasFinalAvailable: Int,
        tapasPreviousInput: Int,
        tapasEnteredInput: Int,
        verifiedWithEmployees: String,
        notes: String
    ) {
        if (actor.role == UserRole.JEFE) {
            throw DomainValidationException("El Jefe solo visualiza el control de tapas y bandas; su registro corresponde al Administrador y empleados.")
        }
        if (!actor.hasPermission(PermissionKey.REGISTER_MATERIALS)) {
            throw DomainValidationException("No tiene permiso para registrar tapas y bandas.")
        }
        if (ops.isDayClosed(businessDate)) {
            throw DomainValidationException("La jornada $businessDate ya está cerrada.")
        }
        if (bandasPreviousEmployees < 0 || bandasDeliveredToEmployees < 0 || bandasFinalAvailable < 0) {
            throw DomainValidationException("Las cantidades de bandas no pueden ser negativas.")
        }

        val isOperario = actor.role == UserRole.OPERARIO
        val existing = financeDao.getMaterialsByDate(businessDate)
        val prev = financeDao.getPreviousMaterialsByDate(businessDate)

        val effectiveBandasBoss = if (isOperario) existing?.bandasReceivedFromBoss ?: 0 else maxOf(0, bandasReceivedFromBoss)
        val tapasPrevious = if (isOperario) maxOf(0, tapasPreviousInput) else existing?.tapasPrevious ?: (prev?.tapasFinal ?: 0)
        val tapasEntered = if (isOperario) maxOf(0, tapasEnteredInput) else existing?.tapasEntered ?: 0

        val bandasUsed = bandasPreviousEmployees + bandasDeliveredToEmployees - bandasFinalAvailable
        if (bandasUsed < 0) {
            throw DomainValidationException("Las bandas finales disponibles superan las bandas anteriores más las entregadas.")
        }
        val tapasUsed = bandasUsed
        val tapasFinal = tapasPrevious + tapasEntered - tapasUsed
        if (isOperario && tapasFinal < 0) {
            throw DomainValidationException("Las tapas utilizadas (según bandas) superan las tapas anteriores más las ingresadas.")
        }

        val now = ColombiaTime.nowTimestamp()
        db.withTransaction {
            financeDao.upsertMaterialsDaily(
                MaterialsDailyEntity(
                    id = existing?.id ?: 0,
                    businessDate = businessDate,
                    tapasPrevious = tapasPrevious,
                    tapasEntered = tapasEntered,
                    tapasUsed = tapasUsed,
                    tapasFinal = tapasFinal,
                    bandasPreviousEmployees = bandasPreviousEmployees,
                    bandasReceivedFromBoss = effectiveBandasBoss,
                    bandasDeliveredToEmployees = bandasDeliveredToEmployees,
                    bandasFinalAvailable = bandasFinalAvailable,
                    bandasUsed = bandasUsed,
                    verifiedWithEmployees = verifiedWithEmployees.trim(),
                    recordedBy = actor.id,
                    recordedByName = actor.fullName,
                    notes = notes.trim(),
                    updatedAt = now
                )
            )
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "control_tapas_bandas",
                    entityType = "materials_daily",
                    entityId = businessDate,
                    summary = if (isOperario) {
                        "Registro de tapas y bandas $businessDate: bandas usadas=$bandasUsed, tapas finales=$tapasFinal"
                    } else {
                        "Control de bandas $businessDate: bandas usadas=$bandasUsed"
                    },
                    amountCop = null,
                    businessDate = businessDate,
                    createdAt = now
                )
            )
        }
    }

    suspend fun updateChemicalStatus(actor: AuthUser, code: String, status: String, notes: String) {
        if (actor.role == UserRole.JEFE) {
            throw DomainValidationException("El Jefe solo visualiza los químicos; la actualización en planta la realiza el Administrador o empleados.")
        }
        if (!actor.hasPermission(PermissionKey.REGISTER_MATERIALS)) {
            throw DomainValidationException("No tiene permiso para actualizar químicos.")
        }
        if (status !in setOf("disponible", "por_agotarse", "agotado")) {
            throw DomainValidationException("Estado de químico inválido.")
        }
        val existing = financeDao.getChemicalByCode(code)
            ?: throw DomainValidationException("Químico no encontrado.")
        val now = ColombiaTime.nowTimestamp()
        db.withTransaction {
            financeDao.upsertChemical(
                existing.copy(
                    status = status,
                    updatedBy = actor.id,
                    updatedByName = actor.fullName,
                    notes = notes.trim(),
                    updatedAt = now
                )
            )
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "estado_quimico",
                    entityType = "chemical_statuses",
                    entityId = code,
                    summary = "Estado químico ${existing.name} actualizado a \"$status\"",
                    amountCop = null,
                    businessDate = ColombiaTime.today(),
                    createdAt = now
                )
            )
        }
    }

    suspend fun createSupplyRequest(
        actor: AuthUser,
        businessDate: String,
        category: String,
        itemName: String,
        quantityNote: String,
        urgency: String,
        notes: String
    ) {
        if (actor.role == UserRole.JEFE) {
            throw DomainValidationException("El Jefe recibe y confirma compras de insumos; las solicitudes las crean empleados o administradores.")
        }
        if (category !in setOf("empaque", "sellado", "limpieza", "quimico")) {
            throw DomainValidationException("Categoría de insumo inválida.")
        }
        val cleanItem = itemName.trim()
        if (cleanItem.length < 3) {
            throw DomainValidationException("Indique el material de empaque o insumo requerido.")
        }
        if (urgency !in setOf("normal", "urgente")) {
            throw DomainValidationException("Urgencia inválida.")
        }
        val now = ColombiaTime.nowTimestamp()
        val isAdmin = actor.role != UserRole.OPERARIO
        val initialStatus = if (isAdmin) "solicitado_al_jefe" else "solicitado_operario"
        db.withTransaction {
            val id = financeDao.insertSupplyRequest(
                SupplyRequestEntity(
                    businessDate = businessDate,
                    category = category,
                    itemName = cleanItem,
                    quantityNote = quantityNote.trim(),
                    urgency = urgency,
                    status = initialStatus,
                    requestedBy = actor.id,
                    requestedByName = actor.fullName,
                    forwardedBy = if (isAdmin) actor.id else null,
                    forwardedByName = if (isAdmin) actor.fullName else null,
                    notes = notes.trim(),
                    createdAt = now,
                    updatedAt = now
                )
            )
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "solicitar_insumo",
                    entityType = "supply_requests",
                    entityId = id.toString(),
                    summary = "Solicitud de insumo ($urgency): $cleanItem${if (quantityNote.isNotBlank()) " ($quantityNote)" else ""}",
                    amountCop = null,
                    businessDate = businessDate,
                    createdAt = now
                )
            )
        }
    }

    suspend fun advanceSupplyRequest(actor: AuthUser, requestId: Long, nextStatus: String, notes: String?) {
        if (actor.role == UserRole.OPERARIO || actor.role == UserRole.DOMICILIARIO) {
            throw DomainValidationException("No autorizado para avanzar solicitudes de insumos.")
        }
        if (nextStatus !in setOf("solicitado_al_jefe", "comprado_atendido")) {
            throw DomainValidationException("Estado de solicitud inválido.")
        }
        if (nextStatus == "comprado_atendido" && actor.role != UserRole.JEFE) {
            throw DomainValidationException("Solo el Jefe / Propietario confirma la compra y entrega del insumo.")
        }
        val existing = financeDao.getSupplyRequestById(requestId)
            ?: throw DomainValidationException("Solicitud de insumo no encontrada.")
        val now = ColombiaTime.nowTimestamp()
        db.withTransaction {
            val updated = if (nextStatus == "solicitado_al_jefe") {
                existing.copy(
                    status = "solicitado_al_jefe",
                    forwardedBy = actor.id,
                    forwardedByName = actor.fullName,
                    notes = notes?.trim() ?: existing.notes,
                    updatedAt = now
                )
            } else {
                existing.copy(
                    status = "comprado_atendido",
                    resolvedBy = actor.id,
                    resolvedByName = actor.fullName,
                    notes = notes?.trim() ?: existing.notes,
                    updatedAt = now
                )
            }
            financeDao.updateSupplyRequest(updated)
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "actualizar_solicitud_insumo",
                    entityType = "supply_requests",
                    entityId = requestId.toString(),
                    summary = "Solicitud #$requestId (${existing.itemName}) -> $nextStatus",
                    amountCop = null,
                    businessDate = ColombiaTime.today(),
                    createdAt = now
                )
            )
        }
    }

    // ==================== CASH REGISTER ====================
    suspend fun getCashSummary(businessDate: String): CashSummaryDto {
        val defaultBase = ops.getAppConfigLong("cash_base_amount", 50000L)
        val session = financeDao.getCashSession(businessDate)
        val directSalesCash = coreDao.getDirectSalesDaySummary(businessDate).totalAmount
        val driverCashDelivered = deliveryDao.getSettlementsByDate(businessDate).sumOf { it.cashDelivered }
        val movements = financeDao.getCashMovementsByDate(businessDate).map {
            CashMovementDto(
                id = it.id,
                businessDate = it.businessDate,
                movementType = it.movementType,
                concept = it.concept,
                amount = it.amount,
                recordedBy = it.recordedBy,
                recordedByName = it.recordedByName,
                notes = it.notes,
                createdAt = it.createdAt
            )
        }
        val manualIncome = movements.filter { it.movementType == "ingreso" }.sumOf { it.amount }
        val expensesTotal = movements.filter { it.movementType == "gasto" }.sumOf { it.amount }
        val withdrawalsTotal = movements.filter { it.movementType == "retiro" }.sumOf { it.amount }
        val advancesTotal = movements.filter { it.movementType == "anticipo" }.sumOf { it.amount }

        val openingBase = session?.openingBase ?: defaultBase
        val nextDayBase = session?.nextDayBase ?: defaultBase
        val expectedCash = openingBase + directSalesCash + driverCashDelivered + manualIncome - expensesTotal - withdrawalsTotal - advancesTotal

        val liveDifference = session?.countedCash?.let { it - expectedCash }

        return CashSummaryDto(
            businessDate = businessDate,
            openingBase = openingBase,
            directSalesCash = directSalesCash,
            driverCashDelivered = driverCashDelivered,
            manualIncome = manualIncome,
            expensesTotal = expensesTotal,
            withdrawalsTotal = withdrawalsTotal,
            advancesTotal = advancesTotal,
            expectedCash = expectedCash,
            countedCash = session?.countedCash,
            difference = liveDifference,
            nextDayBase = nextDayBase,
            surplusToCompany = session?.surplusToCompany,
            status = session?.status ?: "abierta",
            closedByName = session?.closedByName,
            closedAt = session?.closedAt,
            notes = session?.notes ?: "",
            dayClosed = ops.isDayClosed(businessDate),
            movements = movements
        )
    }

    suspend fun addCashMovement(
        actor: AuthUser,
        businessDate: String,
        movementType: String,
        concept: String,
        amount: Long,
        notes: String
    ) {
        if (actor.role == UserRole.JEFE) {
            throw DomainValidationException("El Jefe solo visualiza la caja diaria; los movimientos los realiza el Administrador.")
        }
        if (!actor.hasPermission(PermissionKey.REGISTER_CASH)) {
            throw DomainValidationException("Sin permiso para registrar movimientos de caja.")
        }
        if (ops.isDayClosed(businessDate)) {
            throw DomainValidationException("La jornada $businessDate ya está cerrada.")
        }
        if (movementType !in setOf("ingreso", "gasto", "retiro", "anticipo")) {
            throw DomainValidationException("Tipo de movimiento inválido.")
        }
        val cleanConcept = concept.trim()
        if (cleanConcept.length < 3 || amount <= 0) {
            throw DomainValidationException("Ingrese un concepto válido y un monto mayor a cero.")
        }
        val defaultBase = ops.getAppConfigLong("cash_base_amount", 50000L)
        val now = ColombiaTime.nowTimestamp()
        db.withTransaction {
            financeDao.insertCashSessionIgnore(
                CashSessionEntity(
                    businessDate = businessDate,
                    openingBase = defaultBase,
                    nextDayBase = defaultBase,
                    status = "abierta"
                )
            )
            val id = financeDao.insertCashMovement(
                CashMovementEntity(
                    businessDate = businessDate,
                    movementType = movementType,
                    concept = cleanConcept,
                    amount = amount,
                    recordedBy = actor.id,
                    recordedByName = actor.fullName,
                    notes = notes.trim(),
                    createdAt = now
                )
            )
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "movimiento_caja",
                    entityType = "cash_movements",
                    entityId = id.toString(),
                    summary = "Movimiento de caja ($movementType): $cleanConcept por $amount COP",
                    amountCop = amount,
                    businessDate = businessDate,
                    createdAt = now
                )
            )
        }
    }

    suspend fun updateCashMovement(
        actor: AuthUser,
        movementId: Long,
        movementType: String,
        concept: String,
        amount: Long,
        notes: String
    ) {
        if (actor.role == UserRole.JEFE) {
            throw DomainValidationException("El Jefe solo visualiza la caja diaria; la edición corresponde al Administrador.")
        }
        if (!actor.hasPermission(PermissionKey.REGISTER_CASH)) {
            throw DomainValidationException("Sin permiso para editar movimientos de caja.")
        }
        val existing = financeDao.getCashMovementById(movementId)
            ?: throw DomainValidationException("Movimiento de caja no encontrado.")
        if (ops.isDayClosed(existing.businessDate)) {
            throw DomainValidationException("La jornada ${existing.businessDate} ya está cerrada.")
        }
        if (existing.recordedBy != actor.id) {
            throw DomainValidationException("Solo puede editar movimientos de caja registrados desde su propia cuenta.")
        }
        if (existing.movementType == "anticipo" &&
            financeDao.getAllAdvances().any {
                it.businessDate == existing.businessDate &&
                    it.amount == existing.amount &&
                    it.createdAt == existing.createdAt
            }
        ) {
            throw DomainValidationException("Los anticipos vinculados a nómina no se editan desde caja.")
        }
        if (movementType !in setOf("ingreso", "gasto", "retiro", "anticipo")) {
            throw DomainValidationException("Tipo de movimiento inválido.")
        }
        val cleanConcept = concept.trim()
        if (cleanConcept.length < 3 || amount <= 0) {
            throw DomainValidationException("Ingrese un concepto válido y un monto mayor a cero.")
        }
        val now = ColombiaTime.nowTimestamp()
        db.withTransaction {
            financeDao.updateCashMovement(
                existing.copy(
                    movementType = movementType,
                    concept = cleanConcept,
                    amount = amount,
                    notes = notes.trim()
                )
            )
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "editar_movimiento_caja",
                    entityType = "cash_movements",
                    entityId = movementId.toString(),
                    summary = "Movimiento de caja #$movementId editado ($movementType): $cleanConcept por $amount COP",
                    amountCop = amount,
                    businessDate = existing.businessDate,
                    createdAt = now
                )
            )
        }
    }

    suspend fun closeCashRegister(actor: AuthUser, businessDate: String, countedCash: Long, notes: String) {
        if (actor.role == UserRole.JEFE) {
            throw DomainValidationException("El Jefe solo visualiza el arqueo de caja; el cierre de caja lo realiza el Administrador.")
        }
        if (!actor.hasPermission(PermissionKey.REGISTER_CASH)) {
            throw DomainValidationException("Sin permiso para realizar arqueo de caja.")
        }
        if (ops.isDayClosed(businessDate)) {
            throw DomainValidationException("La jornada $businessDate ya está cerrada.")
        }
        if (countedCash < 0) {
            throw DomainValidationException("El efectivo contado debe ser mayor o igual a cero.")
        }
        val summary = getCashSummary(businessDate)
        val difference = countedCash - summary.expectedCash
        val surplusToCompany = countedCash - summary.nextDayBase
        val now = ColombiaTime.nowTimestamp()
        db.withTransaction {
            val existing = financeDao.getCashSession(businessDate)
            financeDao.upsertCashSession(
                CashSessionEntity(
                    id = existing?.id ?: 0,
                    businessDate = businessDate,
                    openingBase = summary.openingBase,
                    countedCash = countedCash,
                    expectedCash = summary.expectedCash,
                    difference = difference,
                    nextDayBase = summary.nextDayBase,
                    surplusToCompany = surplusToCompany,
                    status = "cerrada",
                    closedBy = actor.id,
                    closedByName = actor.fullName,
                    closedAt = now,
                    notes = notes.trim()
                )
            )
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "arqueo_caja",
                    entityType = "cash_sessions",
                    entityId = businessDate,
                    summary = "Arqueo de caja $businessDate: contado=$countedCash, esperado=${summary.expectedCash}, base=${summary.nextDayBase}, sobrante=$surplusToCompany COP",
                    amountCop = countedCash,
                    businessDate = businessDate,
                    createdAt = now
                )
            )
        }
    }

    // ==================== PURCHASES, EXPENSES & PAYROLL ====================
    suspend fun getPurchases(actor: AuthUser, month: String): List<PurchaseDto> {
        if (actor.role != UserRole.JEFE) {
            throw DomainValidationException("Las compras de contado son privadas del Jefe.")
        }
        return financeDao.getPurchasesByMonth(month).map {
            PurchaseDto(
                id = it.id,
                businessDate = it.businessDate,
                category = it.category,
                itemName = it.itemName,
                quantity = it.quantity,
                unitLabel = it.unitLabel,
                totalCost = it.totalCost,
                paymentMethod = it.paymentMethod,
                supplier = it.supplier,
                recordedByName = it.recordedByName,
                notes = it.notes,
                createdAt = it.createdAt
            )
        }
    }

    suspend fun createPurchase(
        actor: AuthUser,
        businessDate: String,
        category: String,
        itemName: String,
        quantity: Int,
        unitLabel: String,
        totalCost: Long,
        paymentMethod: String,
        supplier: String,
        notes: String
    ) {
        if (actor.role != UserRole.JEFE) {
            throw DomainValidationException("Solo el Jefe registra compras de contado.")
        }
        val cleanItem = itemName.trim()
        if (cleanItem.length < 2 || totalCost <= 0) {
            throw DomainValidationException("Ingrese el detalle del insumo comprado y el costo total mayor a cero.")
        }
        val now = ColombiaTime.nowTimestamp()
        db.withTransaction {
            val id = financeDao.insertPurchase(
                PurchaseEntity(
                    businessDate = businessDate,
                    category = category,
                    itemName = cleanItem,
                    quantity = maxOf(1, quantity),
                    unitLabel = unitLabel.trim().ifEmpty { "unidad" },
                    totalCost = totalCost,
                    paymentMethod = paymentMethod.trim().ifEmpty { "Contado / Efectivo" },
                    supplier = supplier.trim(),
                    recordedBy = actor.id,
                    recordedByName = actor.fullName,
                    notes = notes.trim(),
                    createdAt = now
                )
            )
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "compra_insumos",
                    entityType = "purchases",
                    entityId = id.toString(),
                    summary = "Compra ($category): $cleanItem por $totalCost COP",
                    amountCop = totalCost,
                    businessDate = businessDate,
                    createdAt = now
                )
            )
        }
    }

    suspend fun getExpenses(actor: AuthUser, businessDate: String, month: String): List<ExpenseDto> {
        val rows = if (actor.role == UserRole.JEFE) {
            financeDao.getExpensesByMonth(month)
        } else {
            financeDao.getExpensesByDate(businessDate).filter { it.category == "operacion_otros" }
        }
        return rows.map {
            ExpenseDto(
                id = it.id,
                businessDate = it.businessDate,
                category = it.category,
                concept = it.concept,
                amount = it.amount,
                recordedByName = it.recordedByName,
                notes = it.notes,
                createdAt = it.createdAt
            )
        }
    }

    suspend fun createExpense(
        actor: AuthUser,
        businessDate: String,
        category: String,
        concept: String,
        amount: Long,
        notes: String,
        deductFromCash: Boolean
    ) {
        if (!actor.hasPermission(PermissionKey.REGISTER_EXPENSES)) {
            throw DomainValidationException("No tiene permiso para registrar gastos.")
        }
        if (actor.role != UserRole.JEFE && ops.isDayClosed(businessDate)) {
            throw DomainValidationException("La jornada $businessDate ya está cerrada.")
        }
        if (actor.role != UserRole.JEFE && category != "operacion_otros") {
            throw DomainValidationException("Solo el Jefe puede registrar pagos de servicios, impuestos o arriendo; el Administrador registra gastos operativos diarios.")
        }
        val cleanConcept = concept.trim()
        if (cleanConcept.length < 3 || amount <= 0) {
            throw DomainValidationException("Ingrese el concepto y el valor del gasto mayor a cero.")
        }
        val now = ColombiaTime.nowTimestamp()
        val defaultBase = ops.getAppConfigLong("cash_base_amount", 50000L)
        db.withTransaction {
            val expId = financeDao.insertExpense(
                ExpenseEntity(
                    businessDate = businessDate,
                    category = category,
                    concept = cleanConcept,
                    amount = amount,
                    recordedBy = actor.id,
                    recordedByName = actor.fullName,
                    notes = notes.trim(),
                    createdAt = now
                )
            )
            if (deductFromCash && actor.role != UserRole.JEFE && !ops.isDayClosed(businessDate)) {
                financeDao.insertCashSessionIgnore(
                    CashSessionEntity(businessDate = businessDate, openingBase = defaultBase, nextDayBase = defaultBase, status = "abierta")
                )
                financeDao.insertCashMovement(
                    CashMovementEntity(
                        businessDate = businessDate,
                        movementType = "gasto",
                        concept = cleanConcept,
                        amount = amount,
                        recordedBy = actor.id,
                        recordedByName = actor.fullName,
                        notes = notes.trim(),
                        createdAt = now
                    )
                )
            }
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "registrar_gasto",
                    entityType = "expenses",
                    entityId = expId.toString(),
                    summary = "Gasto ($category): $cleanConcept por $amount COP",
                    amountCop = amount,
                    businessDate = businessDate,
                    createdAt = now
                )
            )
        }
    }

    suspend fun getEmployees(actor: AuthUser): List<EmployeeDto> {
        val isJefe = actor.role == UserRole.JEFE
        val isOperario = actor.role == UserRole.OPERARIO
        val usersMap = if (isJefe) coreDao.getAllUsers().associateBy { it.id } else emptyMap()
        val allAdvances = financeDao.getAllAdvances()
        val allEmps = financeDao.getAllEmployees().filter {
            !isOperario || it.linkedUserId == actor.id
        }
        return allEmps.map { e ->
            val empAdvs = allAdvances.filter { it.employeeId == e.id }
            EmployeeDto(
                id = e.id,
                fullName = e.fullName,
                position = e.position,
                phone = e.phone,
                monthlySalary = if (isJefe) e.monthlySalary else null,
                active = e.active == 1,
                linkedUserId = if (isJefe) e.linkedUserId else null,
                linkedUsername = if (isJefe && e.linkedUserId != null) usersMap[e.linkedUserId]?.username else null,
                pendingAdvances = empAdvs.filter { it.status == "pendiente_confirmacion" }.sumOf { it.amount },
                confirmedAdvances = empAdvs.filter { it.status == "confirmado" }.sumOf { it.amount }
            )
        }
    }

    suspend fun createEmployee(
        actor: AuthUser,
        fullName: String,
        position: String,
        phone: String,
        monthlySalary: Long,
        linkedUserId: Long?
    ) {
        if (actor.role != UserRole.JEFE) {
            throw DomainValidationException("Solo el Jefe registra empleados y salarios base.")
        }
        val cleanName = fullName.trim()
        if (cleanName.length < 3 || monthlySalary <= 0) {
            throw DomainValidationException("Ingrese nombre y salario mensual válido.")
        }
        val now = ColombiaTime.nowTimestamp()
        db.withTransaction {
            val id = financeDao.insertEmployee(
                EmployeeEntity(
                    fullName = cleanName,
                    position = position.trim().ifEmpty { "Operario de Planta" },
                    phone = phone.trim(),
                    monthlySalary = monthlySalary,
                    active = 1,
                    linkedUserId = linkedUserId,
                    createdAt = now
                )
            )
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "crear_empleado",
                    entityType = "employees",
                    entityId = id.toString(),
                    summary = "Empleado registrado: $cleanName (${position.trim()})",
                    amountCop = monthlySalary,
                    businessDate = ColombiaTime.today(),
                    createdAt = now
                )
            )
        }
    }

    suspend fun getAdvances(actor: AuthUser): List<SalaryAdvanceDto> {
        val empsMap = financeDao.getAllEmployees().associateBy { it.id }
        val rows = if (actor.role == UserRole.OPERARIO) {
            val linked = financeDao.getEmployeeByLinkedUserId(actor.id)
            if (linked != null) financeDao.getAdvancesForEmployee(linked.id) else emptyList()
        } else {
            financeDao.getAllAdvances()
        }
        return rows.map { a ->
            SalaryAdvanceDto(
                id = a.id,
                businessDate = a.businessDate,
                employeeId = a.employeeId,
                employeeName = empsMap[a.employeeId]?.fullName ?: "Empleado #${a.employeeId}",
                amount = a.amount,
                status = a.status,
                recordedByName = a.recordedByName,
                confirmedByName = a.confirmedByName,
                confirmedAt = a.confirmedAt,
                notes = a.notes,
                createdAt = a.createdAt
            )
        }
    }

    suspend fun createAdvance(
        actor: AuthUser,
        businessDate: String,
        employeeId: Long,
        amount: Long,
        notes: String,
        deductFromCash: Boolean
    ) {
        if (actor.role == UserRole.JEFE) {
            throw DomainValidationException("Los anticipos desde planta/caja los registra el Administrador; el Jefe los revisa y confirma.")
        }
        if (!actor.hasPermission(PermissionKey.REGISTER_ADVANCES)) {
            throw DomainValidationException("No tiene permiso para registrar anticipos.")
        }
        if (ops.isDayClosed(businessDate)) {
            throw DomainValidationException("La jornada $businessDate ya está cerrada.")
        }
        val emp = financeDao.getEmployeeById(employeeId)
        if (emp == null || emp.active != 1 || amount <= 0) {
            throw DomainValidationException("Empleado activo y valor mayor a cero son obligatorios.")
        }
        val defaultBase = ops.getAppConfigLong("cash_base_amount", 50000L)
        val now = ColombiaTime.nowTimestamp()
        db.withTransaction {
            val advId = financeDao.insertAdvance(
                SalaryAdvanceEntity(
                    businessDate = businessDate,
                    employeeId = employeeId,
                    amount = amount,
                    status = "pendiente_confirmacion",
                    recordedBy = actor.id,
                    recordedByName = actor.fullName,
                    notes = notes.trim(),
                    createdAt = now
                )
            )
            if (deductFromCash && !ops.isDayClosed(businessDate)) {
                financeDao.insertCashSessionIgnore(
                    CashSessionEntity(businessDate = businessDate, openingBase = defaultBase, nextDayBase = defaultBase, status = "abierta")
                )
                financeDao.insertCashMovement(
                    CashMovementEntity(
                        businessDate = businessDate,
                        movementType = "anticipo",
                        concept = "Anticipo: ${emp.fullName}",
                        amount = amount,
                        recordedBy = actor.id,
                        recordedByName = actor.fullName,
                        notes = notes.trim(),
                        createdAt = now
                    )
                )
            }
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "registrar_anticipo",
                    entityType = "salary_advances",
                    entityId = advId.toString(),
                    summary = "Anticipo registrado para ${emp.fullName} por $amount COP (pendiente confirmación Jefe)",
                    amountCop = amount,
                    businessDate = businessDate,
                    createdAt = now
                )
            )
        }
    }

    suspend fun confirmAdvance(actor: AuthUser, advanceId: Long) {
        if (actor.role != UserRole.JEFE) {
            throw DomainValidationException("Solo el Jefe confirma anticipos.")
        }
        val adv = financeDao.getAdvanceById(advanceId)
        if (adv == null || adv.status != "pendiente_confirmacion") {
            throw DomainValidationException("Anticipo no encontrado o ya fue confirmado/descontado.")
        }
        val now = ColombiaTime.nowTimestamp()
        db.withTransaction {
            financeDao.updateAdvance(
                adv.copy(
                    status = "confirmado",
                    confirmedBy = actor.id,
                    confirmedByName = actor.fullName,
                    confirmedAt = now
                )
            )
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "confirmar_anticipo",
                    entityType = "salary_advances",
                    entityId = advanceId.toString(),
                    summary = "Anticipo #$advanceId confirmado por Jefe (${adv.amount} COP)",
                    amountCop = adv.amount,
                    businessDate = ColombiaTime.today(),
                    createdAt = now
                )
            )
        }
    }

    suspend fun getSalaryPayments(actor: AuthUser): List<SalaryPaymentDto> {
        if (actor.role != UserRole.JEFE) {
            throw DomainValidationException("La liquidación de salarios es privada del Jefe.")
        }
        val empsMap = financeDao.getAllEmployees().associateBy { it.id }
        return financeDao.getAllSalaryPayments().map { p ->
            SalaryPaymentDto(
                id = p.id,
                periodMonth = p.periodMonth,
                employeeId = p.employeeId,
                employeeName = empsMap[p.employeeId]?.fullName ?: "Empleado #${p.employeeId}",
                baseSalary = p.baseSalary,
                advancesDeducted = p.advancesDeducted,
                netPaid = p.netPaid,
                paidAt = p.paidAt,
                paidByName = p.paidByName,
                notes = p.notes
            )
        }
    }

    suspend fun paySalary(actor: AuthUser, employeeId: Long, periodMonth: String, notes: String): Long {
        if (actor.role != UserRole.JEFE) {
            throw DomainValidationException("Solo el Jefe liquida salarios.")
        }
        if (!ColombiaTime.isValidMonthStr(periodMonth)) {
            throw DomainValidationException("Período mensual inválido (YYYY-MM).")
        }
        val emp = financeDao.getEmployeeById(employeeId)
            ?: throw DomainValidationException("Empleado no encontrado.")
        val now = ColombiaTime.nowTimestamp()
        return db.withTransaction {
            val confirmed = financeDao.getConfirmedAdvancesForEmployee(employeeId)
            val deducted = confirmed.sumOf { it.amount }
            val netPaid = maxOf(0L, emp.monthlySalary - deducted)
            val payId = financeDao.insertSalaryPayment(
                SalaryPaymentEntity(
                    periodMonth = periodMonth,
                    employeeId = employeeId,
                    baseSalary = emp.monthlySalary,
                    advancesDeducted = deducted,
                    netPaid = netPaid,
                    paidAt = now,
                    paidBy = actor.id,
                    paidByName = actor.fullName,
                    notes = notes.trim()
                )
            )
            for (adv in confirmed) {
                financeDao.updateAdvance(adv.copy(status = "descontado"))
            }
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "pago_salario",
                    entityType = "salary_payments",
                    entityId = payId.toString(),
                    summary = "Pago salario $periodMonth a ${emp.fullName}: base=${emp.monthlySalary}, anticipos=$deducted, neto=$netPaid COP",
                    amountCop = netPaid,
                    businessDate = ColombiaTime.today(),
                    createdAt = now
                )
            )
            netPaid
        }
    }

    // ==================== DAILY CLOSING ====================
    suspend fun getClosingSummary(businessDate: String): Pair<DailyClosingSummaryDto, List<ClosingHistoryItemDto>> {
        val closing = financeDao.getDailyClosing(businessDate)
        val products = coreDao.getAllProducts()
        val productsMap = products.associateBy { it.code }
        val entriesTotals = coreDao.getEntriesTotalsByDate(businessDate)
        val entriesSummary = entriesTotals.map { t ->
            ClosingEntryItemDto(
                productCode = t.productCode,
                productName = productsMap[t.productCode]?.name ?: t.productCode,
                qty = t.qty
            )
        }
        val countsMap = coreDao.getPhysicalCountsByDate(businessDate).associateBy { it.productCode }
        val commercialProducts = products.filter { it.hasCommercialInventory == 1 }
        val closingBalances = commercialProducts.map { p ->
            val pc = countsMap[p.code]
            val liveDiff = pc?.let { it.physicalStock - p.currentStock }
            ClosingBalanceItemDto(
                productCode = p.code,
                productName = p.name,
                systemStock = p.currentStock,
                physicalStock = pc?.physicalStock,
                difference = liveDiff,
                countStatus = pc?.status ?: "pendiente"
            )
        }
        val physicalCountsConfirmed = closingBalances.isNotEmpty() && closingBalances.all { it.countStatus == "confirmado" }
        val hasInventoryDiscrepancy = closingBalances.any { (it.difference ?: 0) != 0 }

        val directSalesTotal = coreDao.getDirectSalesDaySummary(businessDate).totalAmount
        val daySettlements = ops.buildDriverSettlements(businessDate)
        val driversRegularProductsTotal = daySettlements.sumOf { it.regularProductsDue }
        val driversNetCompanyTotal = daySettlements.sumOf { it.netProductsDueToCompany }
        val driversRegularPublicTotal = daySettlements.sumOf { it.regularPublicSales }
        val driversEffectiveMarginTotal = daySettlements.sumOf { it.driverGrossMargin }
        val contractsExcludedBaseTotal = daySettlements.sumOf { it.contractsExcludedBaseTotal }

        val contracts = deliveryDao.getContractsByDate(businessDate)
        val settlements = deliveryDao.getSettlementsByDate(businessDate)
        val cashRow = financeDao.getCashSession(businessDate)
        val matRow = financeDao.getMaterialsByDate(businessDate)
        val expTotal = financeDao.getExpensesDayTotal(businessDate)
        val advTotal = financeDao.getAdvancesDayTotal(businessDate)
        val defaultBase = ops.getAppConfigLong("cash_base_amount", 50000L)
        val corrections = financeDao.getClosingCorrections(businessDate).map {
            ClosingCorrectionDto(it.id, it.reason, it.correctedByName, it.createdAt)
        }

        val summary = DailyClosingSummaryDto(
            businessDate = businessDate,
            status = closing?.status ?: "abierto",
            closedByName = closing?.closedByName,
            closedAt = closing?.closedAt,
            entriesSummary = entriesSummary,
            closingBalances = closingBalances,
            directSalesTotal = directSalesTotal,
            driversPublicTotal = driversRegularPublicTotal,
            driversCompanyTotal = driversNetCompanyTotal,
            driversRegularProductsTotal = driversRegularProductsTotal,
            contractsExcludedBaseTotal = contractsExcludedBaseTotal,
            contractsCount = contracts.size,
            contractsCompanyTotal = contracts.sumOf { it.totalCompanyAmount },
            contractsDriverDeduction = contracts.sumOf { it.totalDriverDeduction },
            contractsDriverCommission = contracts.sumOf { it.totalDriverCommission },
            driversMarginTotal = driversEffectiveMarginTotal,
            driversMotoTotal = settlements.sumOf { it.motoRentalFee },
            driversCashDelivered = settlements.sumOf { it.cashDelivered },
            physicalCountsConfirmed = physicalCountsConfirmed,
            hasInventoryDiscrepancy = hasInventoryDiscrepancy,
            cashCounted = cashRow?.countedCash,
            cashNextBase = cashRow?.nextDayBase ?: defaultBase,
            cashSurplus = cashRow?.surplusToCompany,
            bandasUsed = matRow?.bandasUsed,
            tapasFinal = matRow?.tapasFinal,
            expensesTotal = expTotal,
            advancesTotal = advTotal,
            notes = closing?.notes ?: "",
            corrections = corrections
        )
        val history = financeDao.getClosingHistory().map {
            ClosingHistoryItemDto(it.businessDate, it.status, it.closedByName, it.closedAt, it.notes)
        }
        return summary to history
    }

    suspend fun confirmDailyClosing(actor: AuthUser, businessDate: String, notes: String) {
        if (actor.role == UserRole.JEFE) {
            throw DomainValidationException("El Jefe solo visualiza el cierre diario o autoriza correcciones posteriores; la confirmación la realiza el Administrador.")
        }
        if (!actor.hasPermission(PermissionKey.REGISTER_INVENTORY)) {
            throw DomainValidationException("Sin permiso para confirmar el cierre diario.")
        }
        if (ops.isDayClosed(businessDate)) {
            throw DomainValidationException("La jornada $businessDate ya se encuentra cerrada.")
        }
        val settlements = ops.buildDriverSettlements(businessDate)
        val pendingTrips = settlements.filter { it.pendingReturnsCount > 0 }
        if (pendingTrips.isNotEmpty()) {
            throw DomainValidationException("Hay domiciliarios con viajes sin retorno registrado (${pendingTrips.joinToString { it.driverName }}). Registre todos los retornos antes de cerrar.")
        }
        val (summary, _) = getClosingSummary(businessDate)
        if (!summary.physicalCountsConfirmed) {
            throw DomainValidationException("Debe confirmar el conteo físico de cierre de Hielo 3kg, Pacas y Bolsas 6L junto con los empleados antes de cerrar la jornada.")
        }
        val now = ColombiaTime.nowTimestamp()
        val snapshotJson = JSONObject().apply {
            put("businessDate", summary.businessDate)
            put("directSalesTotal", summary.directSalesTotal)
            put("driversCompanyTotal", summary.driversCompanyTotal)
            put("contractsCompanyTotal", summary.contractsCompanyTotal)
            put("driversMotoTotal", summary.driversMotoTotal)
        }.toString()

        db.withTransaction {
            financeDao.upsertDailyClosing(
                DailyClosingEntity(
                    businessDate = businessDate,
                    status = "cerrado",
                    snapshotJson = snapshotJson,
                    closedBy = actor.id,
                    closedByName = actor.fullName,
                    closedAt = now,
                    notes = notes.trim()
                )
            )
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "cierre_diario",
                    entityType = "daily_closings",
                    entityId = businessDate,
                    summary = "Cierre diario confirmado para $businessDate. Ventas directas=${summary.directSalesTotal} COP, Domiciliarios empresa=${summary.driversCompanyTotal} COP",
                    amountCop = summary.directSalesTotal + summary.driversCompanyTotal,
                    businessDate = businessDate,
                    createdAt = now
                )
            )
        }
    }

    suspend fun authorizeClosingCorrection(actor: AuthUser, businessDate: String, reason: String, reopenDay: Boolean) {
        if (actor.role != UserRole.JEFE) {
            throw DomainValidationException("Solo el Jefe puede autorizar correcciones sobre cierres diarios.")
        }
        val cleanReason = reason.trim()
        if (cleanReason.length < 8) {
            throw DomainValidationException("Debe ingresar una justificación detallada (mínimo 8 caracteres) para corregir un cierre.")
        }
        val existing = financeDao.getDailyClosing(businessDate)
            ?: throw DomainValidationException("Cierre diario no encontrado.")
        val now = ColombiaTime.nowTimestamp()
        db.withTransaction {
            financeDao.insertClosingCorrection(
                ClosingCorrectionEntity(
                    businessDate = businessDate,
                    reason = cleanReason,
                    changesJson = JSONObject().put("reopenDay", reopenDay).toString(),
                    correctedBy = actor.id,
                    correctedByName = actor.fullName,
                    createdAt = now
                )
            )
            if (reopenDay) {
                financeDao.upsertDailyClosing(existing.copy(status = "abierto"))
            }
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "correccion_cierre",
                    entityType = "daily_closings",
                    entityId = businessDate,
                    summary = "Corrección autorizada por Jefe en cierre $businessDate (reabrir=$reopenDay). Motivo: $cleanReason",
                    amountCop = null,
                    businessDate = businessDate,
                    createdAt = now
                )
            )
        }
    }

    // ==================== DASHBOARD, REPORTS & AUDIT ====================
    suspend fun getDashboard(actor: AuthUser, businessDate: String): DashboardDto {
        val isJefe = actor.role == UserRole.JEFE
        val isOperario = actor.role == UserRole.OPERARIO
        val isDomiciliario = actor.role == UserRole.DOMICILIARIO
        val isCliente = actor.role == UserRole.CLIENTE
        val deliverySurcharge = ops.getAppConfigLong("botellon_delivery_surcharge", 1000L)
        val products = ops.getEffectiveProductsForDate(businessDate, maskPricesForOperario = isOperario)
        val productsMap = products.associateBy { it.code.code }
        val entriesMap = if (isDomiciliario || isCliente) emptyMap() else coreDao.getEntriesTotalsByDate(businessDate).associate { it.productCode to it.qty }
        val movements = if (isDomiciliario || isCliente) emptyList() else coreDao.getRecentMovements(12).map { m ->
            InventoryMovementDto(
                id = m.id,
                businessDate = m.businessDate,
                productCode = m.productCode,
                productName = productsMap[m.productCode]?.name ?: m.productCode,
                movementType = m.movementType,
                quantityDelta = m.quantityDelta,
                balanceBefore = m.balanceBefore,
                balanceAfter = m.balanceAfter,
                userName = m.userName,
                notes = m.notes,
                createdAt = m.createdAt
            )
        }
        val dayClosed = ops.isDayClosed(businessDate)

        if (isCliente) {
            val customer = ops.getCustomerByLinkedUserId(actor.id)
            val orders = ops.getClientOrdersForUser(actor.id)
            return DashboardDto(
                businessDate = businessDate,
                products = products,
                entriesToday = emptyMap(),
                directSalesTotal = 0L,
                directSalesBotellones = 0,
                directSalesHielo = 0,
                directSalesPacas = 0,
                directSalesBolsas6l = 0,
                driversCompanyProductsTotal = 0L,
                driversContractsCompanyTotal = 0L,
                driversContractsDriverCommission = 0L,
                driversPublicTotal = 0L,
                driversMotoRentalTotal = 0L,
                driversMarginTotal = 0L,
                activeTripsCount = 0,
                pendingReturnsCount = 0,
                settlementsBreakdown = emptyList(),
                cashOpeningBase = 0L,
                cashExpected = 0L,
                cashStatus = "restringido",
                cashSurplus = null,
                dayClosed = dayClosed,
                recentMovements = emptyList(),
                bossPrivateFinance = null,
                operarioSummary = null,
                driverPortalSummary = null,
                clientPortalSummary = ClientPortalSummaryDto(
                    customer = customer,
                    orders = orders
                ),
                botellonDeliverySurcharge = deliverySurcharge
            )
        }

        if (isDomiciliario) {
            val driver = ops.getDriverByLinkedUserId(actor.id)
            val driverDispatches = if (driver != null) {
                ops.getDispatchesForDay(businessDate).filter { it.driverId == driver.id }
            } else emptyList()
            val driverContracts = if (driver != null) {
                ops.getDriverContractsByDate(businessDate).filter { it.driverId == driver.id }
            } else emptyList()
            val driverSettlement = if (driver != null) {
                ops.buildDriverSettlements(businessDate).firstOrNull { it.driverId == driver.id }
            } else null

            val (availableOrders, assignedOrders) = if (driver != null) {
                ops.getOrdersForDriverPortal(driver.id)
            } else {
                emptyList<com.example.model.ClientOrderDto>() to emptyList()
            }

            val inRouteDispatches = driverDispatches.filter { it.returnRecord == null }
            val inRouteBot = inRouteDispatches.sumOf { it.botellonesOut }
            val inRouteHielo = inRouteDispatches.sumOf { it.hieloOut }
            val inRoutePacas = inRouteDispatches.sumOf { it.pacasOut }
            val inRoute6l = inRouteDispatches.sumOf { it.bolsas6lOut }

            val prodMap = products.associateBy { it.code }
            val botPref = prodMap[com.example.model.ProductCode.BOTELLON_AGUA]?.preferentialPrice ?: 4000L
            val botPub = (prodMap[com.example.model.ProductCode.BOTELLON_AGUA]?.publicPrice ?: 5000L) + deliverySurcharge
            val hieloPref = prodMap[com.example.model.ProductCode.HIELO_3KG]?.preferentialPrice ?: 4500L
            val hieloPub = prodMap[com.example.model.ProductCode.HIELO_3KG]?.publicPrice ?: 5000L
            val pacaPref = prodMap[com.example.model.ProductCode.PACA_24]?.preferentialPrice ?: 5000L
            val pacaPub = prodMap[com.example.model.ProductCode.PACA_24]?.publicPrice ?: 6000L
            val b6lPref = prodMap[com.example.model.ProductCode.BOLSA_6L]?.preferentialPrice ?: 1700L
            val b6lPub = prodMap[com.example.model.ProductCode.BOLSA_6L]?.publicPrice ?: 2000L

            val inRouteCompanyEst = inRouteBot * botPref +
                inRouteHielo * hieloPref +
                inRoutePacas * pacaPref +
                inRoute6l * b6lPref
            val inRoutePublicEst = inRouteBot * botPub +
                inRouteHielo * hieloPub +
                inRoutePacas * pacaPub +
                inRoute6l * b6lPub

            return DashboardDto(
                businessDate = businessDate,
                products = products,
                entriesToday = emptyMap(),
                directSalesTotal = 0L,
                directSalesBotellones = 0,
                directSalesHielo = 0,
                directSalesPacas = 0,
                directSalesBolsas6l = 0,
                driversCompanyProductsTotal = 0L,
                driversContractsCompanyTotal = 0L,
                driversContractsDriverCommission = 0L,
                driversPublicTotal = 0L,
                driversMotoRentalTotal = 0L,
                driversMarginTotal = 0L,
                activeTripsCount = driverDispatches.size,
                pendingReturnsCount = driverDispatches.count { it.returnRecord == null },
                settlementsBreakdown = listOfNotNull(driverSettlement),
                cashOpeningBase = 0L,
                cashExpected = 0L,
                cashStatus = "restringido",
                cashSurplus = null,
                dayClosed = dayClosed,
                recentMovements = emptyList(),
                bossPrivateFinance = null,
                operarioSummary = null,
                driverPortalSummary = DriverPortalSummaryDto(
                    driver = driver,
                    dispatches = driverDispatches,
                    contracts = driverContracts,
                    settlement = driverSettlement,
                    dayClosed = dayClosed,
                    availableClientOrders = availableOrders,
                    assignedClientOrders = assignedOrders,
                    inRouteBotellones = inRouteBot,
                    inRouteHielo = inRouteHielo,
                    inRoutePacas = inRoutePacas,
                    inRouteBolsas6l = inRoute6l,
                    inRouteCompanyEstimate = inRouteCompanyEst,
                    inRoutePublicEstimate = inRoutePublicEst,
                    liveNetProfit = driverSettlement?.driverGrossMargin ?: 0L,
                    paidDeliveriesCount = driverSettlement?.paidDeliveriesCount ?: 0,
                    paidDeliveriesTotalCollected = driverSettlement?.paidDeliveriesPublicTotal ?: 0L,
                    paidDeliveriesProfit = driverSettlement?.paidDeliveriesProfit ?: 0L
                ),
                botellonDeliverySurcharge = deliverySurcharge
            )
        }

        if (isOperario) {
            val counts = coreDao.getPhysicalCountsByDate(businessDate).map { c ->
                PhysicalCountDto(
                    id = c.id,
                    businessDate = c.businessDate,
                    productCode = c.productCode,
                    productName = productsMap[c.productCode]?.name ?: c.productCode,
                    systemStock = c.systemStock,
                    physicalStock = c.physicalStock,
                    difference = c.difference,
                    status = c.status,
                    employeesParticipating = c.employeesParticipating,
                    observations = c.observations,
                    recordedByName = c.recordedByName,
                    confirmedByName = c.confirmedByName
                )
            }
            val chemicals = financeDao.getAllChemicals().map {
                ChemicalStatusDto(it.code, it.name, it.status, it.updatedByName, it.notes, it.updatedAt)
            }
            val mat = financeDao.getMaterialsByDate(businessDate)
            val pendingReqs = financeDao.countPendingSupplyRequests()
            val linkedEmp = financeDao.getEmployeeByLinkedUserId(actor.id)

            return DashboardDto(
                businessDate = businessDate,
                products = products,
                entriesToday = entriesMap,
                directSalesTotal = 0L,
                directSalesBotellones = 0,
                directSalesHielo = 0,
                directSalesPacas = 0,
                directSalesBolsas6l = 0,
                driversCompanyProductsTotal = 0L,
                driversContractsCompanyTotal = 0L,
                driversContractsDriverCommission = 0L,
                driversPublicTotal = 0L,
                driversMotoRentalTotal = 0L,
                driversMarginTotal = 0L,
                activeTripsCount = 0,
                pendingReturnsCount = 0,
                settlementsBreakdown = emptyList(),
                cashOpeningBase = 0L,
                cashExpected = 0L,
                cashStatus = "restringido",
                cashSurplus = null,
                dayClosed = dayClosed,
                recentMovements = movements,
                bossPrivateFinance = null,
                operarioSummary = OperarioSummaryDto(
                    physicalCounts = counts,
                    chemicals = chemicals,
                    bandasFinalAvailable = mat?.bandasFinalAvailable,
                    tapasFinal = mat?.tapasFinal,
                    bandasUsed = mat?.bandasUsed,
                    pendingSupplyRequestsCount = pendingReqs,
                    linkedEmployeeName = linkedEmp?.fullName,
                    linkedEmployeePosition = linkedEmp?.position
                ),
                botellonDeliverySurcharge = deliverySurcharge
            )
        }

        val directSum = coreDao.getDirectSalesDaySummary(businessDate)
        val settlements = ops.buildDriverSettlements(businessDate)
        val cash = getCashSummary(businessDate)

        val bossFinance = if (isJefe) {
            val monthPrefix = businessDate.substring(0, 7)
            val monthDirect = coreDao.getDirectSalesMonthTotal(monthPrefix)
            val monthDriversGross = deliveryDao.getReturnsCompanyMonthTotal(monthPrefix)
            val monthContracts = deliveryDao.getContractsMonthTotals(monthPrefix)
            val monthDriversCashProducts = monthDriversGross - monthContracts.driverDeduction
            val monthMoto = deliveryDao.getMotoMonthTotal(monthPrefix)
            val monthPurchases = financeDao.getPurchasesMonthTotal(monthPrefix)
            val monthExpenses = financeDao.getExpensesMonthTotal(monthPrefix)
            val monthPayroll = financeDao.getPayrollMonthTotal(monthPrefix)
            val pendingAdvs = financeDao.countPendingAdvances()
            val monthRevenue = monthDirect + monthDriversCashProducts + monthContracts.companyTotal + monthMoto
            val monthCosts = monthPurchases + monthExpenses + monthPayroll
            BossPrivateFinanceDto(
                monthPrefix = monthPrefix,
                monthDirectSales = monthDirect,
                monthDriversCompanySales = monthDriversCashProducts,
                monthContractsTotal = monthContracts.companyTotal,
                monthMotoRental = monthMoto,
                monthRevenue = monthRevenue,
                monthPurchases = monthPurchases,
                monthExpenses = monthExpenses,
                monthPayroll = monthPayroll,
                monthEstimatedProfit = monthRevenue - monthCosts,
                pendingAdvancesCount = pendingAdvs
            )
        } else null

        return DashboardDto(
            businessDate = businessDate,
            products = products,
            entriesToday = entriesMap,
            directSalesTotal = directSum.totalAmount,
            directSalesBotellones = directSum.botellones,
            directSalesHielo = directSum.hielo,
            directSalesPacas = directSum.pacas,
            directSalesBolsas6l = directSum.bolsas6l,
            driversCompanyProductsTotal = settlements.sumOf { it.netProductsDueToCompany },
            driversContractsCompanyTotal = settlements.sumOf { it.contractsCompanyTotal },
            driversContractsDriverCommission = settlements.sumOf { it.contractsDriverCommission },
            driversPublicTotal = settlements.sumOf { it.regularPublicSales },
            driversMotoRentalTotal = settlements.sumOf { it.motoRentalFee },
            driversMarginTotal = settlements.sumOf { it.driverGrossMargin },
            activeTripsCount = settlements.sumOf { it.tripsCount },
            pendingReturnsCount = settlements.sumOf { it.pendingReturnsCount },
            settlementsBreakdown = settlements,
            cashOpeningBase = cash.openingBase,
            cashExpected = cash.expectedCash,
            cashStatus = cash.status,
            cashSurplus = cash.surplusToCompany,
            dayClosed = dayClosed,
            recentMovements = movements,
            bossPrivateFinance = bossFinance,
            operarioSummary = null,
            pendingClientOrdersCount = clientDao.countPendingOrders(),
            botellonDeliverySurcharge = deliverySurcharge
        )
    }

    suspend fun getReports(actor: AuthUser, period: String, targetDate: String): ReportSummaryDto {
        if (actor.role != UserRole.JEFE) {
            throw DomainValidationException("Los reportes financieros consolidados son exclusivos del Jefe.")
        }
        val year = targetDate.substring(0, 4)
        val month = targetDate.substring(0, 7)
        val (startDate, endDate) = when (period) {
            "daily" -> targetDate to targetDate
            "weekly" -> ColombiaTime.addDays(targetDate, -6) to targetDate
            "monthly" -> "$month-01" to "$month-31"
            "annual" -> "$year-01-01" to "$year-12-31"
            else -> "$month-01" to "$month-31"
        }

        val directTotal = coreDao.getDirectSalesRangeTotal(startDate, endDate)
        val returnsCompanyGross = deliveryDao.getReturnsCompanyRangeTotal(startDate, endDate)
        val contractsRange = deliveryDao.getContractsRangeTotals(startDate, endDate)
        val driversProductsTotal = returnsCompanyGross - contractsRange.driverDeduction
        val motoTotal = deliveryDao.getMotoRangeTotal(startDate, endDate)
        val purchasesTotal = financeDao.getPurchasesRangeTotal(startDate, endDate)
        val expensesTotal = financeDao.getExpensesRangeTotal(startDate, endDate)
        val payrollTotal = when (period) {
            "daily", "weekly" -> 0L
            "monthly" -> financeDao.getPayrollMonthTotal(month)
            else -> financeDao.getPayrollRangeTotal(startDate, endDate)
        }
        val totalIncome = directTotal + driversProductsTotal + contractsRange.companyTotal + motoTotal
        val totalCosts = purchasesTotal + expensesTotal + payrollTotal

        val directMap = coreDao.getDirectSalesDailyBreakdown(startDate, endDate).associate { it.date to it.total }
        val returnsMap = deliveryDao.getReturnsCompanyDailyBreakdown(startDate, endDate).associate { it.date to it.total }
        val contractsCompMap = deliveryDao.getContractsDailyCompanyBreakdown(startDate, endDate).associate { it.date to it.total }
        val contractsDedMap = deliveryDao.getContractsDailyDeductionBreakdown(startDate, endDate).associate { it.date to it.total }
        val motoMap = deliveryDao.getMotoDailyBreakdown(startDate, endDate).associate { it.date to it.total }
        val purchMap = financeDao.getPurchasesDailyBreakdown(startDate, endDate).associate { it.date to it.total }
        val expMap = financeDao.getExpensesDailyBreakdown(startDate, endDate).associate { it.date to it.total }

        val allDates = (directMap.keys + returnsMap.keys + contractsCompMap.keys + motoMap.keys + purchMap.keys + expMap.keys)
            .toSortedSet(compareByDescending { it })

        val breakdown = allDates.map { d ->
            val drv = (returnsMap[d] ?: 0L) - (contractsDedMap[d] ?: 0L)
            ReportDayBreakdownDto(
                date = d,
                directSales = directMap[d] ?: 0L,
                driversCompany = drv,
                contractsTotal = contractsCompMap[d] ?: 0L,
                motoRental = motoMap[d] ?: 0L,
                purchases = purchMap[d] ?: 0L,
                expenses = expMap[d] ?: 0L
            )
        }

        return ReportSummaryDto(
            period = period,
            startDate = startDate,
            endDate = endDate,
            directSalesTotal = directTotal,
            driversProductsTotal = driversProductsTotal,
            contractsTotal = contractsRange.companyTotal,
            motoRentalTotal = motoTotal,
            totalIncome = totalIncome,
            purchasesTotal = purchasesTotal,
            expensesTotal = expensesTotal,
            payrollTotal = payrollTotal,
            totalCosts = totalCosts,
            estimatedProfit = totalIncome - totalCosts,
            breakdown = breakdown
        )
    }

    suspend fun getAuditLogs(actor: AuthUser): List<ActivityLogDto> {
        if (actor.role == UserRole.DOMICILIARIO || actor.role == UserRole.CLIENTE) return emptyList()
        val raw = coreDao.getRecentActivityLogs(120)
        val filtered = when (actor.role) {
            UserRole.JEFE -> raw
            UserRole.OPERARIO -> raw.filter {
                it.entityType in setOf("inventory_entries", "physical_counts", "materials_daily", "chemical_statuses", "supply_requests", "products")
            }
            else -> raw.filter {
                it.entityType !in setOf("purchases", "salary_payments", "employees", "partner_company_payments") &&
                    !(it.entityType == "expenses" && !it.summary.startsWith("Gasto (operacion_otros)"))
            }
        }
        return filtered.map {
            ActivityLogDto(
                id = it.id,
                userId = it.userId,
                userName = it.userName,
                userRole = it.userRole,
                actionType = it.actionType,
                entityType = it.entityType,
                entityId = it.entityId,
                summary = it.summary,
                amountCop = if (actor.role == UserRole.OPERARIO) null else it.amountCop,
                businessDate = it.businessDate,
                createdAt = it.createdAt
            )
        }
    }
}
