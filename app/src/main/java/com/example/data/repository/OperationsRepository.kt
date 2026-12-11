package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.ActivityLogEntity
import com.example.data.local.AppConfigEntity
import com.example.data.local.AppDatabase
import com.example.data.local.ClientOrderEntity
import com.example.data.local.CustomerEntity
import com.example.data.local.DeliveryDispatchEntity
import com.example.data.local.DeliveryReturnEntity
import com.example.data.local.DirectSaleEntity
import com.example.data.local.DriverContractEntity
import com.example.data.local.DriverContractItemEntity
import com.example.data.local.DriverEntity
import com.example.data.local.DriverSettlementEntity
import com.example.data.local.InventoryEntryEntity
import com.example.data.local.InventoryMovementEntity
import com.example.data.local.PartnerCompanyEntity
import com.example.data.local.PartnerCompanyTariffEntity
import com.example.data.local.PhysicalCountEntity
import com.example.data.local.PriceHistoryEntity
import com.example.data.local.UserEntity
import com.example.model.AuthUser
import com.example.model.ClientOrderDto
import com.example.model.ContractProductCode
import com.example.model.CustomerDto
import com.example.model.DeliveryDispatchDto
import com.example.model.DeliveryReturnDto
import com.example.model.DirectSaleDto
import com.example.model.DriverContractDto
import com.example.model.DriverContractItemDto
import com.example.model.DriverDto
import com.example.model.DriverSettlementDto
import com.example.model.InventoryEntryDto
import com.example.model.InventoryMovementDto
import com.example.model.PartnerCompanyDto
import com.example.model.PartnerCompanyMonthlyRowDto
import com.example.model.PartnerProductPricingDto
import com.example.model.PermissionKey
import com.example.model.PhysicalCountDto
import com.example.model.PriceHistoryItemDto
import com.example.model.ProductCode
import com.example.model.ProductDto
import com.example.model.UserRole
import com.example.util.ColombiaTime
import com.example.util.SecurityUtils

class OperationsRepository(private val db: AppDatabase) {
    private val coreDao = db.coreDao()
    private val deliveryDao = db.deliveryDao()
    private val financeDao = db.financeDao()
    private val clientDao = db.clientDao()

    suspend fun isDayClosed(businessDate: String): Boolean =
        financeDao.getDailyClosing(businessDate)?.status == "cerrado"

    suspend fun getAppConfigLong(key: String, default: Long): Long =
        coreDao.getConfigValue(key)?.toLongOrNull() ?: default

    suspend fun getEffectiveProductsForDate(targetDate: String, maskPricesForOperario: Boolean = false): List<ProductDto> {
        val products = coreDao.getAllProducts()
        return products.map { p ->
            val hist = coreDao.getEffectivePriceForDate(p.code, targetDate)
            val pub = if (hist != null) hist.publicPrice else p.publicPrice
            val pref = if (hist != null) hist.preferentialPrice else p.preferentialPrice
            val cont = if (hist != null) hist.containerPrice else p.containerPrice
            ProductDto(
                code = ProductCode.fromCode(p.code),
                name = p.name,
                unitLabel = p.unitLabel,
                hasCommercialInventory = p.hasCommercialInventory == 1,
                currentStock = p.currentStock,
                publicPrice = if (maskPricesForOperario) null else pub,
                preferentialPrice = if (maskPricesForOperario) null else pref,
                containerPrice = if (maskPricesForOperario) null else cont,
                effectiveFrom = hist?.effectiveFrom
            )
        }
    }

    // ==================== PRICES & CONFIG ====================
    suspend fun getPriceHistory(): List<PriceHistoryItemDto> {
        val productsMap = coreDao.getAllProducts().associateBy { it.code }
        return coreDao.getPriceHistory().map { h ->
            PriceHistoryItemDto(
                id = h.id,
                productCode = h.productCode,
                productName = productsMap[h.productCode]?.name ?: h.productCode,
                publicPrice = h.publicPrice,
                preferentialPrice = h.preferentialPrice,
                containerPrice = h.containerPrice,
                effectiveFrom = h.effectiveFrom,
                createdByName = h.createdByName,
                notes = h.notes,
                createdAt = h.createdAt
            )
        }
    }

    suspend fun updateProductPrice(
        actor: AuthUser,
        productCode: ProductCode,
        publicPrice: Long?,
        preferentialPrice: Long?,
        containerPrice: Long?,
        effectiveFrom: String,
        notes: String
    ) {
        if (actor.role != UserRole.JEFE && !actor.hasPermission(PermissionKey.MANAGE_PRICES)) {
            throw DomainValidationException("Solo el Jefe puede modificar precios.")
        }
        if (!ColombiaTime.isValidDateStr(effectiveFrom)) {
            throw DomainValidationException("Fecha de vigencia inválida (YYYY-MM-DD).")
        }
        val product = coreDao.getProductByCode(productCode.code)
            ?: throw DomainValidationException("Producto no encontrado.")
        val now = ColombiaTime.nowTimestamp()
        val today = ColombiaTime.today()

        db.withTransaction {
            coreDao.insertPriceHistory(
                PriceHistoryEntity(
                    productCode = productCode.code,
                    publicPrice = publicPrice,
                    preferentialPrice = preferentialPrice,
                    containerPrice = containerPrice,
                    effectiveFrom = effectiveFrom,
                    createdBy = actor.id,
                    createdByName = actor.fullName,
                    notes = notes.trim(),
                    createdAt = now
                )
            )
            val effectiveToday = coreDao.getEffectivePriceForDate(productCode.code, today)
            if (effectiveToday != null) {
                coreDao.updateProductBasePrices(
                    productCode.code,
                    effectiveToday.publicPrice,
                    effectiveToday.preferentialPrice,
                    effectiveToday.containerPrice,
                    now
                )
            }
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "actualizar_precio",
                    entityType = "price_history",
                    entityId = productCode.code,
                    summary = "Tarifa ${product.name} desde $effectiveFrom: Público=${publicPrice ?: "Pendiente"}, Domiciliario=${preferentialPrice ?: "N/A"}",
                    amountCop = publicPrice ?: preferentialPrice,
                    businessDate = today,
                    createdAt = now
                )
            )
        }
    }

    suspend fun updateAppConfig(
        actor: AuthUser,
        motoRentalRate: Long,
        cashBaseAmount: Long,
        botellonDeliverySurcharge: Long = 1000L
    ) {
        if (actor.role != UserRole.JEFE) {
            throw DomainValidationException("Solo el Jefe puede cambiar la configuración global.")
        }
        if (motoRentalRate < 0 || cashBaseAmount < 0 || botellonDeliverySurcharge < 0) {
            throw DomainValidationException("Los valores de configuración no pueden ser negativos.")
        }
        val now = ColombiaTime.nowTimestamp()
        val today = ColombiaTime.today()
        db.withTransaction {
            coreDao.upsertConfig(AppConfigEntity("moto_rental_rate", motoRentalRate.toString(), now))
            coreDao.upsertConfig(AppConfigEntity("cash_base_amount", cashBaseAmount.toString(), now))
            coreDao.upsertConfig(AppConfigEntity("botellon_delivery_surcharge", botellonDeliverySurcharge.toString(), now))
            val todaySession = financeDao.getCashSession(today)
            if (todaySession != null && todaySession.countedCash == null) {
                financeDao.upsertCashSession(
                    todaySession.copy(
                        openingBase = cashBaseAmount,
                        nextDayBase = cashBaseAmount
                    )
                )
            }
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "configuracion_tarifas",
                    entityType = "app_config",
                    entityId = "global",
                    summary = "Configuración actualizada: Alquiler moto=$motoRentalRate COP, Base caja=$cashBaseAmount COP, Domicilio botellón=$botellonDeliverySurcharge COP",
                    amountCop = motoRentalRate,
                    businessDate = today,
                    createdAt = now
                )
            )
        }
    }

    // ==================== INVENTORY ====================
    suspend fun getInventoryDay(businessDate: String, actor: AuthUser): Triple<List<InventoryEntryDto>, List<PhysicalCountDto>, List<InventoryMovementDto>> {
        val productsMap = coreDao.getAllProducts().associateBy { it.code }
        val entries = coreDao.getInventoryEntriesByDate(businessDate).map { e ->
            InventoryEntryDto(
                id = e.id,
                businessDate = e.businessDate,
                productCode = e.productCode,
                productName = productsMap[e.productCode]?.name ?: e.productCode,
                quantity = e.quantity,
                balanceBefore = e.balanceBefore,
                balanceAfter = e.balanceAfter,
                recordedByName = e.recordedByName,
                notes = e.notes,
                createdAt = e.createdAt
            )
        }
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
        val movements = coreDao.getMovementsByDate(businessDate).map { m ->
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
        return Triple(entries, counts, movements)
    }

    suspend fun addInventoryEntry(
        actor: AuthUser,
        businessDate: String,
        productCode: ProductCode,
        quantity: Int,
        notes: String
    ) {
        if (actor.role == UserRole.JEFE) {
            throw DomainValidationException("El Jefe solo visualiza el inventario diario; las entradas las registra el Administrador.")
        }
        if (!actor.hasPermission(PermissionKey.REGISTER_INVENTORY) || actor.role == UserRole.OPERARIO) {
            throw DomainValidationException("Solo el Administrador registra entradas de producción al inventario comercial.")
        }
        if (isDayClosed(businessDate)) {
            throw DomainValidationException("La jornada $businessDate ya está cerrada.")
        }
        if (quantity <= 0) {
            throw DomainValidationException("La cantidad a ingresar debe ser mayor a cero.")
        }
        val product = coreDao.getProductByCode(productCode.code)
            ?: throw DomainValidationException("Producto no encontrado.")
        if (product.hasCommercialInventory != 1) {
            throw DomainValidationException("Este producto no maneja saldo diario de inventario comercial.")
        }

        val now = ColombiaTime.nowTimestamp()
        db.withTransaction {
            val fresh = coreDao.getProductByCode(productCode.code)!!
            val before = fresh.currentStock
            val after = before + quantity
            coreDao.updateProductStock(productCode.code, after, now)
            val entryId = coreDao.insertInventoryEntry(
                InventoryEntryEntity(
                    businessDate = businessDate,
                    productCode = productCode.code,
                    quantity = quantity,
                    balanceBefore = before,
                    balanceAfter = after,
                    recordedBy = actor.id,
                    recordedByName = actor.fullName,
                    notes = notes.trim(),
                    createdAt = now
                )
            )
            coreDao.insertInventoryMovement(
                InventoryMovementEntity(
                    businessDate = businessDate,
                    productCode = productCode.code,
                    movementType = "entrada_produccion",
                    quantityDelta = quantity,
                    balanceBefore = before,
                    balanceAfter = after,
                    referenceType = "inventory_entry",
                    referenceId = entryId,
                    userId = actor.id,
                    userName = actor.fullName,
                    notes = notes.trim().ifEmpty { "Entrada de producción" },
                    createdAt = now
                )
            )
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "entrada_inventario",
                    entityType = "inventory_entries",
                    entityId = entryId.toString(),
                    summary = "Entrada de $quantity ${product.unitLabel}(s) de ${product.name} ($before -> $after)",
                    amountCop = null,
                    businessDate = businessDate,
                    createdAt = now
                )
            )
        }
    }

    suspend fun savePhysicalCount(
        actor: AuthUser,
        businessDate: String,
        productCode: ProductCode,
        physicalStock: Int,
        employeesParticipating: String,
        observations: String,
        confirmCount: Boolean
    ) {
        if (actor.role == UserRole.JEFE) {
            throw DomainValidationException("El Jefe solo visualiza conteos físicos; los conteos los realiza planta/administración.")
        }
        if (!actor.hasPermission(PermissionKey.REGISTER_INVENTORY)) {
            throw DomainValidationException("No tiene permisos para registrar conteo físico.")
        }
        if (isDayClosed(businessDate)) {
            throw DomainValidationException("La jornada $businessDate ya está cerrada.")
        }
        if (physicalStock < 0) {
            throw DomainValidationException("El conteo físico no puede ser negativo.")
        }
        val product = coreDao.getProductByCode(productCode.code)
            ?: throw DomainValidationException("Producto no encontrado.")
        if (product.hasCommercialInventory != 1) {
            throw DomainValidationException("Solo los productos con inventario comercial requieren conteo físico.")
        }

        val difference = physicalStock - product.currentStock
        val isOperario = actor.role == UserRole.OPERARIO
        val status = if (!isOperario && confirmCount) "confirmado" else "en_revision"
        if (status == "confirmado" && difference != 0 && observations.trim().length < 4) {
            throw DomainValidationException("Si existe diferencia ($difference) debe registrar observaciones justificadas antes de confirmar.")
        }
        val cleanParticipants = employeesParticipating.trim().ifEmpty { actor.fullName }
        if (status == "confirmado" && cleanParticipants.isEmpty()) {
            throw DomainValidationException("Debe indicar los empleados participantes en el conteo conjunto.")
        }

        val now = ColombiaTime.nowTimestamp()
        db.withTransaction {
            val existing = coreDao.getPhysicalCount(businessDate, productCode.code)
            coreDao.upsertPhysicalCount(
                PhysicalCountEntity(
                    id = existing?.id ?: 0,
                    businessDate = businessDate,
                    productCode = productCode.code,
                    systemStock = product.currentStock,
                    physicalStock = physicalStock,
                    difference = difference,
                    status = status,
                    employeesParticipating = cleanParticipants,
                    observations = observations.trim(),
                    recordedBy = actor.id,
                    recordedByName = actor.fullName,
                    confirmedBy = if (status == "confirmado") actor.id else null,
                    confirmedByName = if (status == "confirmado") actor.fullName else null,
                    confirmedAt = if (status == "confirmado") now else null,
                    createdAt = now
                )
            )
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "conteo_fisico",
                    entityType = "physical_counts",
                    entityId = "$businessDate:${productCode.code}",
                    summary = "Conteo físico ${product.name}: sistema=${product.currentStock}, físico=$physicalStock, dif=$difference ($status)",
                    amountCop = null,
                    businessDate = businessDate,
                    createdAt = now
                )
            )
        }
    }

    suspend fun authorizedInventoryAdjustment(
        actor: AuthUser,
        businessDate: String,
        productCode: ProductCode,
        newStock: Int,
        reason: String
    ) {
        if (actor.role != UserRole.JEFE) {
            throw DomainValidationException("Solo el Jefe puede autorizar ajustes de saldo de inventario.")
        }
        val cleanReason = reason.trim()
        if (newStock < 0 || cleanReason.length < 5) {
            throw DomainValidationException("Debe especificar el nuevo saldo válido y una justificación detallada (mín. 5 caracteres).")
        }
        val product = coreDao.getProductByCode(productCode.code)
            ?: throw DomainValidationException("Producto inválido.")
        if (product.hasCommercialInventory != 1) {
            throw DomainValidationException("Producto inválido para ajuste de inventario comercial.")
        }
        val now = ColombiaTime.nowTimestamp()
        db.withTransaction {
            val fresh = coreDao.getProductByCode(productCode.code)!!
            val before = fresh.currentStock
            val delta = newStock - before
            coreDao.updateProductStock(productCode.code, newStock, now)
            coreDao.insertInventoryMovement(
                InventoryMovementEntity(
                    businessDate = businessDate,
                    productCode = productCode.code,
                    movementType = "ajuste_autorizado",
                    quantityDelta = delta,
                    balanceBefore = before,
                    balanceAfter = newStock,
                    referenceType = "authorized_adjustment",
                    referenceId = null,
                    userId = actor.id,
                    userName = actor.fullName,
                    notes = cleanReason,
                    createdAt = now
                )
            )
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "ajuste_inventario_autorizado",
                    entityType = "products",
                    entityId = productCode.code,
                    summary = "Ajuste autorizado por Jefe en ${product.name}: $before -> $newStock. Motivo: $cleanReason",
                    amountCop = null,
                    businessDate = businessDate,
                    createdAt = now
                )
            )
        }
    }

    // ==================== DIRECT SALES ====================
    suspend fun getDirectSalesByDate(businessDate: String): List<DirectSaleDto> =
        coreDao.getDirectSalesByDate(businessDate).map {
            DirectSaleDto(
                id = it.id,
                businessDate = it.businessDate,
                botellonExchangeQty = it.botellonExchangeQty,
                botellonExchangeUnitPrice = it.botellonExchangeUnitPrice,
                botellonNewQty = it.botellonNewQty,
                botellonNewWaterPrice = it.botellonNewWaterPrice,
                botellonNewContainerPrice = it.botellonNewContainerPrice,
                hieloQty = it.hieloQty,
                hieloUnitPrice = it.hieloUnitPrice,
                pacaQty = it.pacaQty,
                pacaUnitPrice = it.pacaUnitPrice,
                bolsa6lQty = it.bolsa6lQty,
                bolsa6lUnitPrice = it.bolsa6lUnitPrice,
                totalAmount = it.totalAmount,
                recordedBy = it.recordedBy,
                recordedByName = it.recordedByName,
                notes = it.notes,
                createdAt = it.createdAt
            )
        }

    suspend fun registerDirectSale(
        actor: AuthUser,
        businessDate: String,
        botellonExchangeQty: Int,
        botellonNewQty: Int,
        hieloQty: Int,
        pacaQty: Int,
        bolsa6lQty: Int,
        notes: String
    ): Long {
        if (actor.role == UserRole.JEFE) {
            throw DomainValidationException("El Jefe solo visualiza las ventas directas; el registro en punto de venta lo realiza el Administrador.")
        }
        if (!actor.hasPermission(PermissionKey.REGISTER_SALES)) {
            throw DomainValidationException("No tiene permiso para registrar ventas directas.")
        }
        if (isDayClosed(businessDate)) {
            throw DomainValidationException("La jornada $businessDate ya está cerrada.")
        }
        if (botellonExchangeQty < 0 || botellonNewQty < 0 || hieloQty < 0 || pacaQty < 0 || bolsa6lQty < 0) {
            throw DomainValidationException("Las cantidades no pueden ser negativas.")
        }
        if (botellonExchangeQty + botellonNewQty + hieloQty + pacaQty + bolsa6lQty == 0) {
            throw DomainValidationException("Debe registrar al menos una unidad vendida.")
        }

        val productsMap = getEffectiveProductsForDate(businessDate).associateBy { it.code }
        val pacaProd = productsMap[ProductCode.PACA_24]!!
        val botProd = productsMap[ProductCode.BOTELLON_AGUA]!!
        val hieloProd = productsMap[ProductCode.HIELO_3KG]!!
        val bolsaProd = productsMap[ProductCode.BOLSA_6L]!!

        if (pacaQty > 0 && pacaProd.publicPrice == null) {
            throw DomainValidationException("El precio público de la Paca de Agua (24 uds) está pendiente por definir por el Jefe en el módulo PRECIOS.")
        }
        if (botellonNewQty > 0 && botProd.containerPrice == null) {
            throw DomainValidationException("El precio del envase nuevo de botellón está pendiente por definir por el Jefe.")
        }

        val botWaterPrice = botProd.publicPrice ?: 5000L
        val botContainerPrice = botProd.containerPrice ?: 0L
        val hieloPrice = hieloProd.publicPrice ?: 5000L
        val pacaPrice = pacaProd.publicPrice ?: 0L
        val bolsa6lPrice = bolsaProd.publicPrice ?: 2000L

        val totalAmount = botellonExchangeQty * botWaterPrice +
            botellonNewQty * (botWaterPrice + botContainerPrice) +
            hieloQty * hieloPrice +
            pacaQty * pacaPrice +
            bolsa6lQty * bolsa6lPrice

        val now = ColombiaTime.nowTimestamp()
        db.withTransaction {
            suspend fun checkAndDeduct(code: ProductCode, qty: Int, saleId: Long) {
                if (qty <= 0) return
                val row = coreDao.getProductByCode(code.code)!!
                if (row.currentStock < qty) {
                    throw DomainValidationException("Stock insuficiente de ${row.name}: disponibles ${row.currentStock}, intentado vender $qty.")
                }
                val after = row.currentStock - qty
                coreDao.updateProductStock(code.code, after, now)
                coreDao.insertInventoryMovement(
                    InventoryMovementEntity(
                        businessDate = businessDate,
                        productCode = code.code,
                        movementType = "venta_directa",
                        quantityDelta = -qty,
                        balanceBefore = row.currentStock,
                        balanceAfter = after,
                        referenceType = "direct_sale",
                        referenceId = saleId,
                        userId = actor.id,
                        userName = actor.fullName,
                        notes = notes.trim().ifEmpty { "Venta directa administrador" },
                        createdAt = now
                    )
                )
            }

            val saleId = coreDao.insertDirectSale(
                DirectSaleEntity(
                    businessDate = businessDate,
                    botellonExchangeQty = botellonExchangeQty,
                    botellonExchangeUnitPrice = botWaterPrice,
                    botellonNewQty = botellonNewQty,
                    botellonNewWaterPrice = botWaterPrice,
                    botellonNewContainerPrice = botContainerPrice,
                    hieloQty = hieloQty,
                    hieloUnitPrice = hieloPrice,
                    pacaQty = pacaQty,
                    pacaUnitPrice = pacaPrice,
                    bolsa6lQty = bolsa6lQty,
                    bolsa6lUnitPrice = bolsa6lPrice,
                    totalAmount = totalAmount,
                    recordedBy = actor.id,
                    recordedByName = actor.fullName,
                    notes = notes.trim(),
                    createdAt = now
                )
            )
            checkAndDeduct(ProductCode.HIELO_3KG, hieloQty, saleId)
            checkAndDeduct(ProductCode.PACA_24, pacaQty, saleId)
            checkAndDeduct(ProductCode.BOLSA_6L, bolsa6lQty, saleId)
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "venta_directa",
                    entityType = "direct_sales",
                    entityId = saleId.toString(),
                    summary = "Venta directa registrada por $totalAmount COP (Bot=${botellonExchangeQty + botellonNewQty}, Hielo=$hieloQty, Pacas=$pacaQty, 6L=$bolsa6lQty)",
                    amountCop = totalAmount,
                    businessDate = businessDate,
                    createdAt = now
                )
            )
        }
        return totalAmount
    }

    suspend fun updateDirectSale(
        actor: AuthUser,
        saleId: Long,
        botellonExchangeQty: Int,
        botellonNewQty: Int,
        hieloQty: Int,
        pacaQty: Int,
        bolsa6lQty: Int,
        notes: String
    ): Long {
        if (actor.role == UserRole.JEFE) {
            throw DomainValidationException("El Jefe solo visualiza las ventas directas; el registro y edición los realiza el Administrador.")
        }
        if (!actor.hasPermission(PermissionKey.REGISTER_SALES)) {
            throw DomainValidationException("No tiene permiso para editar ventas directas.")
        }
        val existing = coreDao.getDirectSaleById(saleId)
            ?: throw DomainValidationException("Venta directa no encontrada.")
        if (isDayClosed(existing.businessDate)) {
            throw DomainValidationException("La jornada ${existing.businessDate} ya está cerrada.")
        }
        if (existing.recordedBy != actor.id) {
            throw DomainValidationException("Solo puede editar ventas directas registradas desde su propia cuenta.")
        }
        if (botellonExchangeQty < 0 || botellonNewQty < 0 || hieloQty < 0 || pacaQty < 0 || bolsa6lQty < 0) {
            throw DomainValidationException("Las cantidades no pueden ser negativas.")
        }
        if (botellonExchangeQty + botellonNewQty + hieloQty + pacaQty + bolsa6lQty == 0) {
            throw DomainValidationException("La venta debe incluir al menos una unidad.")
        }

        val productsMap = getEffectiveProductsForDate(existing.businessDate).associateBy { it.code }
        val pacaProd = productsMap[ProductCode.PACA_24]!!
        val botProd = productsMap[ProductCode.BOTELLON_AGUA]!!
        val hieloProd = productsMap[ProductCode.HIELO_3KG]!!
        val bolsaProd = productsMap[ProductCode.BOLSA_6L]!!

        if (pacaQty > 0 && pacaProd.publicPrice == null) {
            throw DomainValidationException("El precio público de la Paca de Agua (24 uds) está pendiente por definir por el Jefe.")
        }
        if (botellonNewQty > 0 && botProd.containerPrice == null) {
            throw DomainValidationException("El precio del envase nuevo de botellón está pendiente por definir por el Jefe.")
        }

        val botWaterPrice = botProd.publicPrice ?: existing.botellonExchangeUnitPrice
        val botContainerPrice = botProd.containerPrice ?: existing.botellonNewContainerPrice
        val hieloPrice = hieloProd.publicPrice ?: existing.hieloUnitPrice
        val pacaPrice = pacaProd.publicPrice ?: existing.pacaUnitPrice
        val bolsa6lPrice = bolsaProd.publicPrice ?: existing.bolsa6lUnitPrice

        val newTotal = botellonExchangeQty * botWaterPrice +
            botellonNewQty * (botWaterPrice + botContainerPrice) +
            hieloQty * hieloPrice +
            pacaQty * pacaPrice +
            bolsa6lQty * bolsa6lPrice

        val now = ColombiaTime.nowTimestamp()
        db.withTransaction {
            suspend fun adjustStock(code: ProductCode, oldQty: Int, newQty: Int) {
                val soldDelta = newQty - oldQty
                if (soldDelta == 0) return
                val row = coreDao.getProductByCode(code.code)!!
                val after = row.currentStock - soldDelta
                if (after < 0) {
                    throw DomainValidationException("Stock insuficiente de ${row.name}: disponibles ${row.currentStock}, adicionales requeridos $soldDelta.")
                }
                coreDao.updateProductStock(code.code, after, now)
                coreDao.insertInventoryMovement(
                    InventoryMovementEntity(
                        businessDate = existing.businessDate,
                        productCode = code.code,
                        movementType = "ajuste_venta_directa",
                        quantityDelta = -soldDelta,
                        balanceBefore = row.currentStock,
                        balanceAfter = after,
                        referenceType = "direct_sale",
                        referenceId = saleId,
                        userId = actor.id,
                        userName = actor.fullName,
                        notes = "Edición venta #$saleId",
                        createdAt = now
                    )
                )
            }
            adjustStock(ProductCode.HIELO_3KG, existing.hieloQty, hieloQty)
            adjustStock(ProductCode.PACA_24, existing.pacaQty, pacaQty)
            adjustStock(ProductCode.BOLSA_6L, existing.bolsa6lQty, bolsa6lQty)

            coreDao.updateDirectSale(
                existing.copy(
                    botellonExchangeQty = botellonExchangeQty,
                    botellonExchangeUnitPrice = botWaterPrice,
                    botellonNewQty = botellonNewQty,
                    botellonNewWaterPrice = botWaterPrice,
                    botellonNewContainerPrice = botContainerPrice,
                    hieloQty = hieloQty,
                    hieloUnitPrice = hieloPrice,
                    pacaQty = pacaQty,
                    pacaUnitPrice = pacaPrice,
                    bolsa6lQty = bolsa6lQty,
                    bolsa6lUnitPrice = bolsa6lPrice,
                    totalAmount = newTotal,
                    notes = notes.trim()
                )
            )
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "editar_venta_directa",
                    entityType = "direct_sales",
                    entityId = saleId.toString(),
                    summary = "Venta directa #$saleId editada: ${existing.totalAmount} -> $newTotal COP",
                    amountCop = newTotal,
                    businessDate = existing.businessDate,
                    createdAt = now
                )
            )
        }
        return newTotal
    }

    // ==================== DRIVERS, DISPATCHES, RETURNS & AGREEMENTS ====================
    suspend fun getDrivers(): List<DriverDto> {
        val usersMap = coreDao.getAllUsers().associateBy { it.id }
        return deliveryDao.getAllDrivers().map {
            DriverDto(
                id = it.id,
                fullName = it.fullName,
                documentNumber = it.documentNumber,
                phone = it.phone,
                vehiclePlate = it.vehiclePlate,
                motoRentalRate = it.motoRentalRate,
                active = it.active == 1,
                linkedUserId = it.linkedUserId,
                linkedUsername = it.linkedUserId?.let { uid -> usersMap[uid]?.username }
            )
        }
    }

    suspend fun getDriverByLinkedUserId(userId: Long): DriverDto? {
        val d = deliveryDao.getDriverByLinkedUserId(userId) ?: return null
        val username = coreDao.getUserById(userId)?.username
        return DriverDto(
            id = d.id,
            fullName = d.fullName,
            documentNumber = d.documentNumber,
            phone = d.phone,
            vehiclePlate = d.vehiclePlate,
            motoRentalRate = d.motoRentalRate,
            active = d.active == 1,
            linkedUserId = d.linkedUserId,
            linkedUsername = username
        )
    }

    suspend fun createDriver(
        actor: AuthUser,
        fullName: String,
        documentNumber: String,
        phone: String,
        vehiclePlate: String,
        motoRentalRate: Long?,
        createAccount: Boolean = false,
        username: String = "",
        password: String = ""
    ) {
        if (!actor.hasPermission(PermissionKey.REGISTER_DELIVERIES)) {
            throw DomainValidationException("Sin permiso para registrar domiciliarios.")
        }
        if (createAccount && actor.role != UserRole.JEFE) {
            throw DomainValidationException("Solo el Jefe puede crear cuentas de acceso.")
        }
        val cleanName = fullName.trim()
        if (cleanName.length < 3) {
            throw DomainValidationException("Ingrese el nombre completo del domiciliario.")
        }
        val cleanUser = username.trim().lowercase()
        if (createAccount) {
            if (!Regex("^[a-zA-Z0-9_.-]{3,32}$").matches(cleanUser)) {
                throw DomainValidationException("Usuario inválido para la cuenta (3-32 caracteres alfanuméricos, _, . o -).")
            }
            if (password.length < 8) {
                throw DomainValidationException("La contraseña de la cuenta debe tener mínimo 8 caracteres.")
            }
            if (coreDao.getUserByUsername(cleanUser) != null) {
                throw DomainValidationException("El nombre de usuario '$cleanUser' ya existe.")
            }
        }
        val plate = vehiclePlate.trim().uppercase()
        val now = ColombiaTime.nowTimestamp()
        db.withTransaction {
            val linkedUserId = if (createAccount) {
                coreDao.insertUser(
                    UserEntity(
                        username = cleanUser,
                        fullName = cleanName,
                        passwordHash = SecurityUtils.hashPassword(password),
                        role = UserRole.DOMICILIARIO.key,
                        permissionsJson = "[]",
                        active = 1,
                        createdAt = now
                    )
                )
            } else null

            val id = deliveryDao.insertDriver(
                DriverEntity(
                    fullName = cleanName,
                    documentNumber = documentNumber.trim(),
                    phone = phone.trim(),
                    vehiclePlate = plate,
                    motoRentalRate = motoRentalRate,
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
                    actionType = "registrar_domiciliario",
                    entityType = "drivers",
                    entityId = id.toString(),
                    summary = if (createAccount) {
                        "Domiciliario y cuenta (@$cleanUser) registrados: $cleanName (Placa ${plate.ifEmpty { "N/A" }})"
                    } else {
                        "Domiciliario registrado: $cleanName (Placa ${plate.ifEmpty { "N/A" }})"
                    },
                    amountCop = null,
                    businessDate = ColombiaTime.today(),
                    createdAt = now
                )
            )
        }
    }

    suspend fun createAccountForDriver(
        actor: AuthUser,
        driverId: Long,
        username: String,
        password: String
    ) {
        requireJefeAccountManager(actor)
        val driver = deliveryDao.getDriverById(driverId)
            ?: throw DomainValidationException("Domiciliario no encontrado.")
        if (driver.linkedUserId != null) {
            throw DomainValidationException("Este domiciliario ya tiene una cuenta de acceso asociada.")
        }
        val cleanUser = username.trim().lowercase()
        if (!Regex("^[a-zA-Z0-9_.-]{3,32}$").matches(cleanUser)) {
            throw DomainValidationException("Usuario inválido (3-32 caracteres alfanuméricos, _, . o -).")
        }
        if (password.length < 8) {
            throw DomainValidationException("La contraseña debe tener mínimo 8 caracteres.")
        }
        if (coreDao.getUserByUsername(cleanUser) != null) {
            throw DomainValidationException("El nombre de usuario '$cleanUser' ya existe.")
        }
        val now = ColombiaTime.nowTimestamp()
        db.withTransaction {
            val userId = coreDao.insertUser(
                UserEntity(
                    username = cleanUser,
                    fullName = driver.fullName,
                    passwordHash = SecurityUtils.hashPassword(password),
                    role = UserRole.DOMICILIARIO.key,
                    permissionsJson = "[]",
                    active = driver.active,
                    createdAt = now
                )
            )
            deliveryDao.updateDriver(driver.copy(linkedUserId = userId))
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "crear_cuenta_domiciliario",
                    entityType = "users",
                    entityId = userId.toString(),
                    summary = "Cuenta de acceso (@$cleanUser) creada para domiciliario ${driver.fullName}",
                    amountCop = null,
                    businessDate = ColombiaTime.today(),
                    createdAt = now
                )
            )
        }
    }

    suspend fun toggleDriverActive(actor: AuthUser, driverId: Long, active: Boolean) {
        requireJefeAccountManager(actor)
        val d = deliveryDao.getDriverById(driverId)
            ?: throw DomainValidationException("Domiciliario no encontrado.")
        val now = ColombiaTime.nowTimestamp()
        val activeInt = if (active) 1 else 0
        db.withTransaction {
            deliveryDao.updateDriver(d.copy(active = activeInt))
            d.linkedUserId?.let { uid ->
                coreDao.getUserById(uid)?.let { linkedUser ->
                    if (linkedUser.active != activeInt) {
                        coreDao.updateUser(linkedUser.copy(active = activeInt))
                    }
                }
            }
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "estado_domiciliario",
                    entityType = "drivers",
                    entityId = driverId.toString(),
                    summary = "Domiciliario ${d.fullName} marcado como ${if (active) "Activo" else "Inactivo"}",
                    amountCop = null,
                    businessDate = ColombiaTime.today(),
                    createdAt = now
                )
            )
        }
    }

    suspend fun updateDriver(
        actor: AuthUser,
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
        requireJefeAccountManager(actor)
        val d = deliveryDao.getDriverById(driverId)
            ?: throw DomainValidationException("Domiciliario no encontrado.")
        val cleanName = fullName.trim()
        if (cleanName.length < 3) {
            throw DomainValidationException("El nombre completo debe tener mínimo 3 caracteres.")
        }
        val activeInt = if (active) 1 else 0
        val now = ColombiaTime.nowTimestamp()
        db.withTransaction {
            deliveryDao.updateDriver(
                d.copy(
                    fullName = cleanName,
                    documentNumber = documentNumber.trim(),
                    phone = phone.trim(),
                    vehiclePlate = vehiclePlate.trim().uppercase(),
                    motoRentalRate = motoRentalRate,
                    active = activeInt
                )
            )
            d.linkedUserId?.let { uid ->
                coreDao.getUserById(uid)?.let { u ->
                    val updatedUser = if (!username.isNullOrBlank()) {
                        val cleanUser = username.trim().lowercase()
                        if (!Regex("^[a-zA-Z0-9_.-]{3,32}$").matches(cleanUser)) {
                            throw DomainValidationException("Usuario inválido (3-32 caracteres).")
                        }
                        val taken = coreDao.getUserByUsername(cleanUser)
                        if (taken != null && taken.id != u.id) {
                            throw DomainValidationException("El usuario '$cleanUser' ya está registrado.")
                        }
                        cleanUser
                    } else {
                        u.username
                    }
                    val updatedHash = if (!newPassword.isNullOrBlank()) {
                        if (newPassword.length < 8) {
                            throw DomainValidationException("La contraseña debe tener mínimo 8 caracteres.")
                        }
                        SecurityUtils.hashPassword(newPassword)
                    } else {
                        u.passwordHash
                    }
                    coreDao.updateUser(
                        u.copy(
                            fullName = cleanName,
                            username = updatedUser,
                            active = activeInt,
                            passwordHash = updatedHash
                        )
                    )
                }
            }
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "actualizar_domiciliario",
                    entityType = "drivers",
                    entityId = driverId.toString(),
                    summary = "Domiciliario actualizado: $cleanName (Placa ${vehiclePlate.trim().uppercase()})",
                    amountCop = null,
                    businessDate = ColombiaTime.today(),
                    createdAt = now
                )
            )
        }
    }

    suspend fun deleteDriver(actor: AuthUser, driverId: Long) {
        requireJefeAccountManager(actor)
        val d = deliveryDao.getDriverById(driverId)
            ?: throw DomainValidationException("Domiciliario no encontrado.")
        val now = ColombiaTime.nowTimestamp()
        db.withTransaction {
            d.linkedUserId?.let { uid ->
                coreDao.deleteResetTokensForUser(uid)
                coreDao.deleteUserById(uid)
            }
            val hasHistory = deliveryDao.countAllDispatchesByDriver(driverId) > 0 ||
                deliveryDao.countAllContractsByDriver(driverId) > 0 ||
                deliveryDao.countAllSettlementsByDriver(driverId) > 0
            if (hasHistory) {
                deliveryDao.updateDriver(d.copy(linkedUserId = null, active = 0))
            } else {
                deliveryDao.deleteDriverById(driverId)
            }
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "eliminar_domiciliario",
                    entityType = "drivers",
                    entityId = driverId.toString(),
                    summary = if (hasHistory) {
                        "Cuenta de acceso eliminada y domiciliario ${d.fullName} archivado (posee historial operativo)"
                    } else {
                        "Domiciliario eliminado: ${d.fullName}"
                    },
                    amountCop = null,
                    businessDate = ColombiaTime.today(),
                    createdAt = now
                )
            )
        }
    }

    suspend fun resolvePartnerProductPricing(companyId: Long?, targetDate: String): Map<ContractProductCode, PartnerProductPricingDto> {
        val productsMap = getEffectiveProductsForDate(targetDate).associateBy { it.code }
        val tariffsMap = if (companyId != null) {
            deliveryDao.getTariffsForCompany(companyId).associateBy { it.productCode }
        } else {
            emptyMap()
        }
        val botPref = productsMap[ProductCode.BOTELLON_AGUA]?.preferentialPrice ?: 4000L
        val botPub = productsMap[ProductCode.BOTELLON_AGUA]?.publicPrice ?: 5000L
        val botCont = productsMap[ProductCode.BOTELLON_AGUA]?.containerPrice ?: 18000L

        val baseDefaults = mapOf(
            ContractProductCode.BOTELLON_AGUA to (botPref to botPub),
            ContractProductCode.BOTELLON_NUEVO to ((botPref + botCont) to (botPub + botCont)),
            ContractProductCode.HIELO_3KG to ((productsMap[ProductCode.HIELO_3KG]?.preferentialPrice ?: 4500L) to (productsMap[ProductCode.HIELO_3KG]?.publicPrice ?: 5000L)),
            ContractProductCode.PACA_24 to ((productsMap[ProductCode.PACA_24]?.preferentialPrice ?: 5000L) to (productsMap[ProductCode.PACA_24]?.publicPrice ?: 6000L)),
            ContractProductCode.BOLSA_6L to ((productsMap[ProductCode.BOLSA_6L]?.preferentialPrice ?: 1700L) to (productsMap[ProductCode.BOLSA_6L]?.publicPrice ?: 2000L))
        )

        return ContractProductCode.entries.associateWith { code ->
            val (pref, pub) = baseDefaults[code]!!
            val custom = tariffsMap[code.code]
            val companyUnit = custom?.companyPrice ?: pub
            val commissionUnit = custom?.driverCommission ?: maxOf(0L, pub - pref)
            PartnerProductPricingDto(
                productCode = code,
                productName = code.displayName,
                preferentialUnitPrice = pref,
                defaultPublicPrice = pub,
                companyUnitPrice = companyUnit,
                driverCommissionUnit = commissionUnit,
                driverDeductionUnit = pref + commissionUnit
            )
        }
    }

    suspend fun getDispatchesForDay(businessDate: String): List<DeliveryDispatchDto> {
        val driversMap = deliveryDao.getAllDrivers().associateBy { it.id }
        val usersMap = coreDao.getAllUsers().associateBy { it.id }
        val returnsByDispatch = deliveryDao.getReturnsByDate(businessDate).associateBy { it.dispatchId }
        return deliveryDao.getDispatchesByDate(businessDate).map { d ->
            val r = returnsByDispatch[d.id]
            val dispRole = usersMap[d.recordedBy]?.role ?: ""
            DeliveryDispatchDto(
                id = d.id,
                businessDate = d.businessDate,
                driverId = d.driverId,
                driverName = driversMap[d.driverId]?.fullName ?: "Domiciliario #${d.driverId}",
                tripNumber = d.tripNumber,
                dispatchedAt = d.dispatchedAt,
                botellonesOut = d.botellonesOut,
                hieloOut = d.hieloOut,
                pacasOut = d.pacasOut,
                bolsas6lOut = d.bolsas6lOut,
                recordedBy = d.recordedBy,
                recordedByRole = dispRole,
                createdByDriver = dispRole == UserRole.DOMICILIARIO.key,
                recordedByName = d.recordedByName,
                notes = d.notes,
                returnRecord = r?.let {
                    val retRole = usersMap[it.recordedBy]?.role ?: ""
                    DeliveryReturnDto(
                        id = it.id,
                        dispatchId = it.dispatchId,
                        businessDate = it.businessDate,
                        driverId = it.driverId,
                        returnedAt = it.returnedAt,
                        botellonesEmptyReturned = it.botellonesEmptyReturned,
                        botellonesFullReturned = it.botellonesFullReturned,
                        botellonesNewSold = it.botellonesNewSold,
                        botellonesExchangeSold = it.botellonesExchangeSold,
                        hieloReturned = it.hieloReturned,
                        pacasReturned = it.pacasReturned,
                        bolsas6lReturned = it.bolsas6lReturned,
                        hieloSold = it.hieloSold,
                        pacasSold = it.pacasSold,
                        bolsas6lSold = it.bolsas6lSold,
                        publicTotal = it.publicTotal,
                        companyTotal = it.companyTotal,
                        driverMargin = it.driverMargin,
                        recordedBy = it.recordedBy,
                        recordedByRole = retRole,
                        createdByDriver = retRole == UserRole.DOMICILIARIO.key,
                        recordedByName = it.recordedByName,
                        notes = it.notes
                    )
                }
            )
        }
    }

    suspend fun createSelfDispatch(
        actor: AuthUser,
        businessDate: String,
        botellonesOut: Int,
        hieloOut: Int,
        pacasOut: Int,
        bolsas6lOut: Int,
        notes: String
    ): Int {
        if (actor.role != UserRole.DOMICILIARIO) {
            throw DomainValidationException("Esta acción es exclusiva para cuentas de domiciliario.")
        }
        val driver = deliveryDao.getDriverByLinkedUserId(actor.id)
            ?: throw DomainValidationException("Tu usuario aún no está vinculado a un perfil de domiciliario activo.")
        return createDispatch(
            actor = actor,
            businessDate = businessDate,
            driverId = driver.id,
            botellonesOut = botellonesOut,
            hieloOut = hieloOut,
            pacasOut = pacasOut,
            bolsas6lOut = bolsas6lOut,
            notes = notes
        )
    }

    suspend fun createDispatch(
        actor: AuthUser,
        businessDate: String,
        driverId: Long,
        botellonesOut: Int,
        hieloOut: Int,
        pacasOut: Int,
        bolsas6lOut: Int,
        notes: String
    ): Int {
        if (actor.role == UserRole.JEFE) {
            throw DomainValidationException("El Jefe solo visualiza las entregas de domiciliarios; las salidas de producto las registra el Administrador.")
        }
        if (actor.role == UserRole.DOMICILIARIO) {
            val ownDriver = deliveryDao.getDriverByLinkedUserId(actor.id)
                ?: throw DomainValidationException("Su cuenta no está vinculada a un domiciliario.")
            if (ownDriver.id != driverId) {
                throw DomainValidationException("Solo puede registrar salidas para su propio perfil.")
            }
        } else if (!actor.hasPermission(PermissionKey.REGISTER_DELIVERIES)) {
            throw DomainValidationException("Sin permiso para registrar salidas.")
        }
        if (isDayClosed(businessDate)) {
            throw DomainValidationException("La jornada $businessDate ya está cerrada.")
        }
        if (botellonesOut < 0 || hieloOut < 0 || pacasOut < 0 || bolsas6lOut < 0) {
            throw DomainValidationException("Las cantidades no pueden ser negativas.")
        }
        if (botellonesOut > 5) {
            throw DomainValidationException("Capacidad máxima superada: un domiciliario puede transportar máximo 5 botellones por viaje.")
        }
        if (botellonesOut + hieloOut + pacasOut + bolsas6lOut == 0) {
            throw DomainValidationException("La salida debe incluir al menos un producto.")
        }
        val driver = deliveryDao.getDriverById(driverId)
        if (driver == null || driver.active != 1) {
            throw DomainValidationException("Domiciliario inválido o inactivo.")
        }

        val now = ColombiaTime.nowTimestamp()
        return db.withTransaction {
            val tripNumber = deliveryDao.getMaxTripNumber(businessDate, driverId) + 1
            val dispatchId = deliveryDao.insertDispatch(
                DeliveryDispatchEntity(
                    businessDate = businessDate,
                    driverId = driverId,
                    tripNumber = tripNumber,
                    dispatchedAt = now,
                    botellonesOut = botellonesOut,
                    hieloOut = hieloOut,
                    pacasOut = pacasOut,
                    bolsas6lOut = bolsas6lOut,
                    recordedBy = actor.id,
                    recordedByName = actor.fullName,
                    notes = notes.trim()
                )
            )
            suspend fun deduct(code: ProductCode, qty: Int) {
                if (qty <= 0) return
                val prod = coreDao.getProductByCode(code.code)!!
                if (prod.currentStock < qty) {
                    throw DomainValidationException("Inventario insuficiente de ${prod.name}: disponibles ${prod.currentStock}, requeridos $qty.")
                }
                val after = prod.currentStock - qty
                coreDao.updateProductStock(code.code, after, now)
                coreDao.insertInventoryMovement(
                    InventoryMovementEntity(
                        businessDate = businessDate,
                        productCode = code.code,
                        movementType = "salida_domiciliario",
                        quantityDelta = -qty,
                        balanceBefore = prod.currentStock,
                        balanceAfter = after,
                        referenceType = "delivery_dispatch",
                        referenceId = dispatchId,
                        userId = actor.id,
                        userName = actor.fullName,
                        notes = "Salida Viaje #$tripNumber - ${driver.fullName}",
                        createdAt = now
                    )
                )
            }
            deduct(ProductCode.HIELO_3KG, hieloOut)
            deduct(ProductCode.PACA_24, pacasOut)
            deduct(ProductCode.BOLSA_6L, bolsas6lOut)

            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "salida_domiciliario",
                    entityType = "delivery_dispatches",
                    entityId = dispatchId.toString(),
                    summary = "Salida Viaje #$tripNumber (${driver.fullName}): Bot=$botellonesOut, Hielo=$hieloOut, Pacas=$pacasOut, 6L=$bolsas6lOut",
                    amountCop = null,
                    businessDate = businessDate,
                    createdAt = now
                )
            )
            syncSettlementIfPresent(businessDate, driverId)
            tripNumber
        }
    }

    suspend fun updateDispatch(
        actor: AuthUser,
        dispatchId: Long,
        botellonesOut: Int,
        hieloOut: Int,
        pacasOut: Int,
        bolsas6lOut: Int,
        notes: String
    ) {
        if (actor.role == UserRole.JEFE) {
            throw DomainValidationException("El Jefe solo visualiza las entregas de domiciliarios.")
        }
        val dispatch = deliveryDao.getDispatchById(dispatchId)
            ?: throw DomainValidationException("Salida de domiciliario no encontrada.")
        val creator = coreDao.getUserById(dispatch.recordedBy)
        if (actor.role == UserRole.DOMICILIARIO) {
            val ownDriver = deliveryDao.getDriverByLinkedUserId(actor.id)
                ?: throw DomainValidationException("Su cuenta no está vinculada a un domiciliario.")
            if (ownDriver.id != dispatch.driverId || dispatch.recordedBy != actor.id) {
                throw DomainValidationException("Solo puede editar las salidas registradas desde su propia cuenta.")
            }
        } else {
            if (!actor.hasPermission(PermissionKey.REGISTER_DELIVERIES)) {
                throw DomainValidationException("Sin permiso para editar salidas.")
            }
            if (creator?.role == UserRole.DOMICILIARIO.key) {
                throw DomainValidationException("Seguridad: el Administrador no puede modificar ni editar la salida de productos registrada por el domiciliario.")
            }
            if (dispatch.recordedBy != actor.id) {
                throw DomainValidationException("Solo puede editar las salidas registradas desde su propia cuenta.")
            }
        }
        if (isDayClosed(dispatch.businessDate)) {
            throw DomainValidationException("La jornada ${dispatch.businessDate} ya está cerrada.")
        }
        if (deliveryDao.getReturnByDispatchId(dispatchId) != null) {
            throw DomainValidationException("No se puede editar la salida porque el viaje #${dispatch.tripNumber} ya tiene un retorno registrado.")
        }
        if (botellonesOut < 0 || hieloOut < 0 || pacasOut < 0 || bolsas6lOut < 0) {
            throw DomainValidationException("Las cantidades no pueden ser negativas.")
        }
        if (botellonesOut > 5) {
            throw DomainValidationException("Capacidad máxima superada: máximo 5 botellones por viaje.")
        }
        if (botellonesOut + hieloOut + pacasOut + bolsas6lOut == 0) {
            throw DomainValidationException("La salida debe incluir al menos un producto.")
        }

        val now = ColombiaTime.nowTimestamp()
        db.withTransaction {
            suspend fun adjustOut(code: ProductCode, oldQty: Int, newQty: Int) {
                val deltaOut = newQty - oldQty
                if (deltaOut == 0) return
                val prod = coreDao.getProductByCode(code.code)!!
                val after = prod.currentStock - deltaOut
                if (after < 0) {
                    throw DomainValidationException("Inventario insuficiente de ${prod.name}: disponibles ${prod.currentStock}, adicionales requeridos $deltaOut.")
                }
                coreDao.updateProductStock(code.code, after, now)
                coreDao.insertInventoryMovement(
                    InventoryMovementEntity(
                        businessDate = dispatch.businessDate,
                        productCode = code.code,
                        movementType = "ajuste_salida_domiciliario",
                        quantityDelta = -deltaOut,
                        balanceBefore = prod.currentStock,
                        balanceAfter = after,
                        referenceType = "delivery_dispatch",
                        referenceId = dispatchId,
                        userId = actor.id,
                        userName = actor.fullName,
                        notes = "Edición Salida Viaje #${dispatch.tripNumber}",
                        createdAt = now
                    )
                )
            }
            adjustOut(ProductCode.HIELO_3KG, dispatch.hieloOut, hieloOut)
            adjustOut(ProductCode.PACA_24, dispatch.pacasOut, pacasOut)
            adjustOut(ProductCode.BOLSA_6L, dispatch.bolsas6lOut, bolsas6lOut)

            deliveryDao.updateDispatch(
                dispatch.copy(
                    botellonesOut = botellonesOut,
                    hieloOut = hieloOut,
                    pacasOut = pacasOut,
                    bolsas6lOut = bolsas6lOut,
                    notes = notes.trim()
                )
            )
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "editar_salida_domiciliario",
                    entityType = "delivery_dispatches",
                    entityId = dispatchId.toString(),
                    summary = "Salida Viaje #${dispatch.tripNumber} editada: Bot=$botellonesOut, Hielo=$hieloOut, Pacas=$pacasOut, 6L=$bolsas6lOut",
                    amountCop = null,
                    businessDate = dispatch.businessDate,
                    createdAt = now
                )
            )
            syncSettlementIfPresent(dispatch.businessDate, dispatch.driverId)
        }
    }

    suspend fun registerReturn(
        actor: AuthUser,
        dispatchId: Long,
        botellonesFullReturned: Int,
        botellonesNewSold: Int,
        botellonesEmptyReturned: Int,
        hieloReturned: Int,
        pacasReturned: Int,
        bolsas6lReturned: Int,
        notes: String,
        customerFinalTotalOverride: Long? = null
    ) {
        if (actor.role == UserRole.JEFE) {
            throw DomainValidationException("El Jefe solo visualiza los retornos de domiciliarios; el registro lo realiza el Administrador.")
        }
        val dispatch = deliveryDao.getDispatchById(dispatchId)
            ?: throw DomainValidationException("Salida de domiciliario no encontrada.")
        val dispatchCreator = coreDao.getUserById(dispatch.recordedBy)
        if (actor.role == UserRole.DOMICILIARIO) {
            val ownDriver = deliveryDao.getDriverByLinkedUserId(actor.id)
                ?: throw DomainValidationException("Su cuenta no está vinculada a un domiciliario.")
            if (ownDriver.id != dispatch.driverId) {
                throw DomainValidationException("Solo puede registrar el retorno de sus propios viajes.")
            }
        } else {
            if (!actor.hasPermission(PermissionKey.REGISTER_DELIVERIES)) {
                throw DomainValidationException("Sin permiso para registrar retornos.")
            }
            if (dispatchCreator?.role == UserRole.DOMICILIARIO.key) {
                throw DomainValidationException("Seguridad: esta salida pertenece al domiciliario; el Administrador no puede modificar ni cerrar los viajes del vendedor.")
            }
        }
        if (isDayClosed(dispatch.businessDate)) {
            throw DomainValidationException("La jornada ${dispatch.businessDate} ya está cerrada.")
        }
        if (deliveryDao.getReturnByDispatchId(dispatchId) != null) {
            throw DomainValidationException("Este viaje ya tiene un retorno registrado.")
        }
        if (customerFinalTotalOverride != null && customerFinalTotalOverride < 0L) {
            throw DomainValidationException("El valor final cobrado al cliente no puede ser negativo.")
        }
        if (botellonesFullReturned + botellonesNewSold > dispatch.botellonesOut) {
            throw DomainValidationException("Los botellones llenos devueltos ($botellonesFullReturned) más nuevos vendidos ($botellonesNewSold) superan los ${dispatch.botellonesOut} retirados.")
        }
        val botellonesExchangeSold = dispatch.botellonesOut - botellonesFullReturned - botellonesNewSold
        if (botellonesEmptyReturned > dispatch.botellonesOut - botellonesFullReturned) {
            throw DomainValidationException("Los botellones vacíos devueltos superan los botellones vendidos.")
        }
        if (hieloReturned > dispatch.hieloOut || pacasReturned > dispatch.pacasOut || bolsas6lReturned > dispatch.bolsas6lOut) {
            throw DomainValidationException("Las unidades devueltas no pueden superar las cantidades retiradas en este viaje.")
        }

        val hieloSold = dispatch.hieloOut - hieloReturned
        val pacasSold = dispatch.pacasOut - pacasReturned
        val bolsas6lSold = dispatch.bolsas6lOut - bolsas6lReturned

        val map = getEffectiveProductsForDate(dispatch.businessDate).associateBy { it.code }
        val deliverySurcharge = getAppConfigLong("botellon_delivery_surcharge", 1000L)
        val botPublicBase = map[ProductCode.BOTELLON_AGUA]?.publicPrice ?: 5000L
        val botDeliveryPublic = botPublicBase + deliverySurcharge
        val botPref = map[ProductCode.BOTELLON_AGUA]?.preferentialPrice ?: 4000L
        val botContainer = map[ProductCode.BOTELLON_AGUA]?.containerPrice ?: 18000L
        val hieloPublic = map[ProductCode.HIELO_3KG]?.publicPrice ?: 5000L
        val hieloPref = map[ProductCode.HIELO_3KG]?.preferentialPrice ?: 4500L
        val pacaPref = map[ProductCode.PACA_24]?.preferentialPrice ?: 5000L
        val pacaPublic = map[ProductCode.PACA_24]?.publicPrice ?: 6000L
        val bolsa6lPublic = map[ProductCode.BOLSA_6L]?.publicPrice ?: 2000L
        val bolsa6lPref = map[ProductCode.BOLSA_6L]?.preferentialPrice ?: 1700L

        val calculatedPublicTotal = botellonesExchangeSold * botDeliveryPublic +
            botellonesNewSold * (botDeliveryPublic + botContainer) +
            hieloSold * hieloPublic +
            pacasSold * pacaPublic +
            bolsas6lSold * bolsa6lPublic

        val publicTotal = customerFinalTotalOverride ?: calculatedPublicTotal

        val companyTotal = botellonesExchangeSold * botPref +
            botellonesNewSold * (botPref + botContainer) +
            hieloSold * hieloPref +
            pacasSold * pacaPref +
            bolsas6lSold * bolsa6lPref

        val driverMargin = publicTotal - companyTotal
        val now = ColombiaTime.nowTimestamp()

        db.withTransaction {
            val returnId = deliveryDao.insertReturn(
                DeliveryReturnEntity(
                    dispatchId = dispatchId,
                    businessDate = dispatch.businessDate,
                    driverId = dispatch.driverId,
                    returnedAt = now,
                    botellonesEmptyReturned = botellonesEmptyReturned,
                    botellonesFullReturned = botellonesFullReturned,
                    botellonesNewSold = botellonesNewSold,
                    botellonesExchangeSold = botellonesExchangeSold,
                    hieloReturned = hieloReturned,
                    pacasReturned = pacasReturned,
                    bolsas6lReturned = bolsas6lReturned,
                    hieloSold = hieloSold,
                    pacasSold = pacasSold,
                    bolsas6lSold = bolsas6lSold,
                    publicTotal = publicTotal,
                    companyTotal = companyTotal,
                    driverMargin = driverMargin,
                    recordedBy = actor.id,
                    recordedByName = actor.fullName,
                    notes = notes.trim()
                )
            )
            suspend fun restock(code: ProductCode, qty: Int) {
                if (qty <= 0) return
                val prod = coreDao.getProductByCode(code.code)!!
                val after = prod.currentStock + qty
                coreDao.updateProductStock(code.code, after, now)
                coreDao.insertInventoryMovement(
                    InventoryMovementEntity(
                        businessDate = dispatch.businessDate,
                        productCode = code.code,
                        movementType = "retorno_domiciliario",
                        quantityDelta = qty,
                        balanceBefore = prod.currentStock,
                        balanceAfter = after,
                        referenceType = "delivery_return",
                        referenceId = returnId,
                        userId = actor.id,
                        userName = actor.fullName,
                        notes = "Retorno no vendido Viaje #${dispatch.tripNumber}",
                        createdAt = now
                    )
                )
            }
            restock(ProductCode.HIELO_3KG, hieloReturned)
            restock(ProductCode.PACA_24, pacasReturned)
            restock(ProductCode.BOLSA_6L, bolsas6lReturned)
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "retorno_domiciliario",
                    entityType = "delivery_returns",
                    entityId = returnId.toString(),
                    summary = "Retorno Viaje #${dispatch.tripNumber}: cobrado cliente=$publicTotal COP${if (customerFinalTotalOverride != null) " (ingresado)" else ""}, empresa=$companyTotal COP, ganancia=$driverMargin COP",
                    amountCop = companyTotal,
                    businessDate = dispatch.businessDate,
                    createdAt = now
                )
            )
            syncSettlementIfPresent(dispatch.businessDate, dispatch.driverId)
        }
    }

    suspend fun updateReturn(
        actor: AuthUser,
        dispatchId: Long,
        botellonesFullReturned: Int,
        botellonesNewSold: Int,
        botellonesEmptyReturned: Int,
        hieloReturned: Int,
        pacasReturned: Int,
        bolsas6lReturned: Int,
        notes: String,
        customerFinalTotalOverride: Long? = null
    ) {
        if (actor.role == UserRole.JEFE) {
            throw DomainValidationException("El Jefe solo visualiza los retornos de domiciliarios.")
        }
        val dispatch = deliveryDao.getDispatchById(dispatchId)
            ?: throw DomainValidationException("Salida de domiciliario no encontrada.")
        val existingReturn = deliveryDao.getReturnByDispatchId(dispatchId)
            ?: throw DomainValidationException("Este viaje aún no tiene retorno registrado.")
        val dispatchCreator = coreDao.getUserById(dispatch.recordedBy)
        val returnCreator = coreDao.getUserById(existingReturn.recordedBy)

        if (actor.role == UserRole.DOMICILIARIO) {
            val ownDriver = deliveryDao.getDriverByLinkedUserId(actor.id)
                ?: throw DomainValidationException("Su cuenta no está vinculada a un domiciliario.")
            if (ownDriver.id != dispatch.driverId || existingReturn.recordedBy != actor.id) {
                throw DomainValidationException("Solo puede editar los retornos registrados desde su propia cuenta.")
            }
        } else {
            if (!actor.hasPermission(PermissionKey.REGISTER_DELIVERIES)) {
                throw DomainValidationException("Sin permiso para editar retornos.")
            }
            if (dispatchCreator?.role == UserRole.DOMICILIARIO.key || returnCreator?.role == UserRole.DOMICILIARIO.key) {
                throw DomainValidationException("Seguridad: el Administrador no puede modificar ni editar los retornos o cuentas del domiciliario.")
            }
            if (existingReturn.recordedBy != actor.id) {
                throw DomainValidationException("Solo puede editar los retornos registrados desde su propia cuenta.")
            }
        }
        if (isDayClosed(dispatch.businessDate)) {
            throw DomainValidationException("La jornada ${dispatch.businessDate} ya está cerrada.")
        }
        if (deliveryDao.getSettlement(dispatch.businessDate, dispatch.driverId) != null) {
            throw DomainValidationException("No se puede editar el retorno porque este domiciliario ya fue liquidado en la jornada.")
        }
        if (botellonesFullReturned < 0 || botellonesNewSold < 0 || botellonesEmptyReturned < 0 ||
            hieloReturned < 0 || pacasReturned < 0 || bolsas6lReturned < 0
        ) {
            throw DomainValidationException("Las cantidades devueltas no pueden ser negativas.")
        }
        if (customerFinalTotalOverride != null && customerFinalTotalOverride < 0L) {
            throw DomainValidationException("El valor final cobrado al cliente no puede ser negativo.")
        }
        if (botellonesFullReturned + botellonesNewSold > dispatch.botellonesOut) {
            throw DomainValidationException("Los botellones llenos devueltos ($botellonesFullReturned) más nuevos vendidos ($botellonesNewSold) superan los ${dispatch.botellonesOut} retirados.")
        }
        val botellonesExchangeSold = dispatch.botellonesOut - botellonesFullReturned - botellonesNewSold
        if (botellonesEmptyReturned > dispatch.botellonesOut - botellonesFullReturned) {
            throw DomainValidationException("Los botellones vacíos devueltos superan los botellones vendidos.")
        }
        if (hieloReturned > dispatch.hieloOut || pacasReturned > dispatch.pacasOut || bolsas6lReturned > dispatch.bolsas6lOut) {
            throw DomainValidationException("Las unidades devueltas no pueden superar las cantidades retiradas en este viaje.")
        }

        val hieloSold = dispatch.hieloOut - hieloReturned
        val pacasSold = dispatch.pacasOut - pacasReturned
        val bolsas6lSold = dispatch.bolsas6lOut - bolsas6lReturned

        val map = getEffectiveProductsForDate(dispatch.businessDate).associateBy { it.code }
        val deliverySurcharge = getAppConfigLong("botellon_delivery_surcharge", 1000L)
        val botPublicBase = map[ProductCode.BOTELLON_AGUA]?.publicPrice ?: 5000L
        val botDeliveryPublic = botPublicBase + deliverySurcharge
        val botPref = map[ProductCode.BOTELLON_AGUA]?.preferentialPrice ?: 4000L
        val botContainer = map[ProductCode.BOTELLON_AGUA]?.containerPrice ?: 18000L
        val hieloPublic = map[ProductCode.HIELO_3KG]?.publicPrice ?: 5000L
        val hieloPref = map[ProductCode.HIELO_3KG]?.preferentialPrice ?: 4500L
        val pacaPref = map[ProductCode.PACA_24]?.preferentialPrice ?: 5000L
        val pacaPublic = map[ProductCode.PACA_24]?.publicPrice ?: 6000L
        val bolsa6lPublic = map[ProductCode.BOLSA_6L]?.publicPrice ?: 2000L
        val bolsa6lPref = map[ProductCode.BOLSA_6L]?.preferentialPrice ?: 1700L

        val calculatedPublicTotal = botellonesExchangeSold * botDeliveryPublic +
            botellonesNewSold * (botDeliveryPublic + botContainer) +
            hieloSold * hieloPublic +
            pacasSold * pacaPublic +
            bolsas6lSold * bolsa6lPublic

        val publicTotal = customerFinalTotalOverride ?: calculatedPublicTotal

        val companyTotal = botellonesExchangeSold * botPref +
            botellonesNewSold * (botPref + botContainer) +
            hieloSold * hieloPref +
            pacasSold * pacaPref +
            bolsas6lSold * bolsa6lPref

        val driverMargin = publicTotal - companyTotal
        val now = ColombiaTime.nowTimestamp()

        db.withTransaction {
            suspend fun adjustRestock(code: ProductCode, oldRet: Int, newRet: Int) {
                val deltaRet = newRet - oldRet
                if (deltaRet == 0) return
                val prod = coreDao.getProductByCode(code.code)!!
                val after = prod.currentStock + deltaRet
                if (after < 0) {
                    throw DomainValidationException("Stock insuficiente de ${prod.name} para reducir el retorno (disponible ${prod.currentStock}).")
                }
                coreDao.updateProductStock(code.code, after, now)
                coreDao.insertInventoryMovement(
                    InventoryMovementEntity(
                        businessDate = dispatch.businessDate,
                        productCode = code.code,
                        movementType = "ajuste_retorno_domiciliario",
                        quantityDelta = deltaRet,
                        balanceBefore = prod.currentStock,
                        balanceAfter = after,
                        referenceType = "delivery_return",
                        referenceId = existingReturn.id,
                        userId = actor.id,
                        userName = actor.fullName,
                        notes = "Edición Retorno Viaje #${dispatch.tripNumber}",
                        createdAt = now
                    )
                )
            }
            adjustRestock(ProductCode.HIELO_3KG, existingReturn.hieloReturned, hieloReturned)
            adjustRestock(ProductCode.PACA_24, existingReturn.pacasReturned, pacasReturned)
            adjustRestock(ProductCode.BOLSA_6L, existingReturn.bolsas6lReturned, bolsas6lReturned)

            deliveryDao.updateReturn(
                existingReturn.copy(
                    botellonesEmptyReturned = botellonesEmptyReturned,
                    botellonesFullReturned = botellonesFullReturned,
                    botellonesNewSold = botellonesNewSold,
                    botellonesExchangeSold = botellonesExchangeSold,
                    hieloReturned = hieloReturned,
                    pacasReturned = pacasReturned,
                    bolsas6lReturned = bolsas6lReturned,
                    hieloSold = hieloSold,
                    pacasSold = pacasSold,
                    bolsas6lSold = bolsas6lSold,
                    publicTotal = publicTotal,
                    companyTotal = companyTotal,
                    driverMargin = driverMargin,
                    notes = notes.trim()
                )
            )
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "editar_retorno_domiciliario",
                    entityType = "delivery_returns",
                    entityId = existingReturn.id.toString(),
                    summary = "Retorno Viaje #${dispatch.tripNumber} editado: cobrado=$publicTotal COP, empresa=$companyTotal COP, ganancia=$driverMargin COP",
                    amountCop = companyTotal,
                    businessDate = dispatch.businessDate,
                    createdAt = now
                )
            )
            syncSettlementIfPresent(dispatch.businessDate, dispatch.driverId)
        }
    }

    private suspend fun computeOrderCompanyCost(order: ClientOrderEntity, pricingDate: String): Long {
        val map = getEffectiveProductsForDate(pricingDate).associateBy { it.code }
        val botPref = map[ProductCode.BOTELLON_AGUA]?.preferentialPrice ?: 4000L
        val botContainer = map[ProductCode.BOTELLON_AGUA]?.containerPrice ?: 18000L
        val hieloPref = map[ProductCode.HIELO_3KG]?.preferentialPrice ?: 4500L
        val pacaPref = map[ProductCode.PACA_24]?.preferentialPrice ?: 5000L
        val bolsa6lPref = map[ProductCode.BOLSA_6L]?.preferentialPrice ?: 1700L
        return order.botellonExchangeQty * botPref +
            order.botellonNewQty * (botPref + botContainer) +
            order.hieloQty * hieloPref +
            order.pacaQty * pacaPref +
            order.bolsa6lQty * bolsa6lPref
    }

    suspend fun buildDriverSettlements(businessDate: String): List<DriverSettlementDto> {
        val globalMotoRate = getAppConfigLong("moto_rental_rate", 3000L)
        val deliverySurcharge = getAppConfigLong("botellon_delivery_surcharge", 1000L)
        val defaultPricing = resolvePartnerProductPricing(null, businessDate)
        val productsMap = getEffectiveProductsForDate(businessDate).associateBy { it.code }
        val botPref = productsMap[ProductCode.BOTELLON_AGUA]?.preferentialPrice ?: 4000L
        val botPub = productsMap[ProductCode.BOTELLON_AGUA]?.publicPrice ?: 5000L
        val botContainer = productsMap[ProductCode.BOTELLON_AGUA]?.containerPrice ?: 18000L
        val hieloPref = productsMap[ProductCode.HIELO_3KG]?.preferentialPrice ?: 4500L
        val hieloPub = productsMap[ProductCode.HIELO_3KG]?.publicPrice ?: 5000L
        val pacaPref = productsMap[ProductCode.PACA_24]?.preferentialPrice ?: 5000L
        val pacaPub = productsMap[ProductCode.PACA_24]?.publicPrice ?: 6000L
        val bolsa6lPref = productsMap[ProductCode.BOLSA_6L]?.preferentialPrice ?: 1700L
        val bolsa6lPub = productsMap[ProductCode.BOLSA_6L]?.publicPrice ?: 2000L

        val drivers = deliveryDao.getAllDrivers()
        val allOrders = clientDao.getAllClientOrders()
        val result = mutableListOf<DriverSettlementDto>()

        for (d in drivers) {
            val dispatches = deliveryDao.getDispatchesForDriver(businessDate, d.id)
            val paidDeliveredOrders = allOrders.filter { o ->
                val deliveryDate = if (o.updatedAt.length >= 10) o.updatedAt.substring(0, 10) else o.businessDate
                o.assignedDriverId == d.id &&
                    o.status == "entregado" &&
                    deliveryDate == businessDate
            }
            if (d.active != 1 && dispatches.isEmpty() && paidDeliveredOrders.isEmpty()) continue
            val returns = deliveryDao.getReturnsForDriver(businessDate, d.id)
            val contracts = deliveryDao.getContractsForDriver(businessDate, d.id)
            val contractItems = if (contracts.isNotEmpty()) {
                deliveryDao.getContractItemsForDriverDate(businessDate, d.id)
            } else emptyList()
            val settlement = deliveryDao.getSettlement(businessDate, d.id)

            val botellonesOut = dispatches.sumOf { it.botellonesOut }
            val hieloOut = dispatches.sumOf { it.hieloOut }
            val pacasOut = dispatches.sumOf { it.pacasOut }
            val bolsas6lOut = dispatches.sumOf { it.bolsas6lOut }

            val botellonesExchangeSold = returns.sumOf { it.botellonesExchangeSold }
            val botellonesNewSold = returns.sumOf { it.botellonesNewSold }
            val botellonesEmptyReturned = returns.sumOf { it.botellonesEmptyReturned }
            val botellonesFullReturned = returns.sumOf { it.botellonesFullReturned }
            val hieloReturned = returns.sumOf { it.hieloReturned }
            val pacasReturned = returns.sumOf { it.pacasReturned }
            val bolsas6lReturned = returns.sumOf { it.bolsas6lReturned }
            val hieloSold = returns.sumOf { it.hieloSold }
            val pacasSold = returns.sumOf { it.pacasSold }
            val bolsas6lSold = returns.sumOf { it.bolsas6lSold }

            val totalPublicSales = returns.sumOf { it.publicTotal }
            val totalCompanyProductsDue = returns.sumOf { it.companyTotal }
            val returnsDriverMargin = returns.sumOf { it.driverMargin }

            val contractsCompanyTotal = contracts.sumOf { it.totalCompanyAmount }
            val contractsDriverDeduction = contracts.sumOf { it.totalDriverDeduction }
            val contractsDriverCommission = contracts.sumOf { it.totalDriverCommission }

            val contractedByProduct = mutableMapOf<ContractProductCode, Int>()
            var contractsExcludedBaseTotal = 0L
            var contractsExcludedPublicTotal = 0L
            for (item in contractItems) {
                val cCode = ContractProductCode.fromCode(item.productCode)
                contractedByProduct[cCode] = (contractedByProduct[cCode] ?: 0) + item.quantity
                contractsExcludedBaseTotal += item.preferentialUnitPrice * item.quantity
                val defPub = defaultPricing[cCode]?.defaultPublicPrice ?: item.preferentialUnitPrice
                contractsExcludedPublicTotal += defPub * item.quantity
            }

            val botExContracted = contractedByProduct[ContractProductCode.BOTELLON_AGUA] ?: 0
            val botNewContracted = contractedByProduct[ContractProductCode.BOTELLON_NUEVO] ?: 0
            val hieloContracted = contractedByProduct[ContractProductCode.HIELO_3KG] ?: 0
            val pacasContracted = contractedByProduct[ContractProductCode.PACA_24] ?: 0
            val bolsas6lContracted = contractedByProduct[ContractProductCode.BOLSA_6L] ?: 0

            val standardMarginInReturns = contractItems.sumOf { item ->
                val cCode = ContractProductCode.fromCode(item.productCode)
                val defPub = defaultPricing[cCode]?.defaultPublicPrice ?: item.preferentialUnitPrice
                val stdUnitMargin = maxOf(0L, defPub - item.preferentialUnitPrice)
                stdUnitMargin * item.quantity
            }

            var paidDeliveriesPublicTotal = 0L
            var paidDeliveriesProfit = 0L
            var uncoveredDeliveriesProfit = 0L
            var remBotEx = botellonesExchangeSold
            var remBotNew = botellonesNewSold
            var remHielo = hieloSold
            var remPaca = pacasSold
            var remBolsa6l = bolsas6lSold

            for (o in paidDeliveredOrders.sortedBy { it.id }) {
                val paid = o.paidAmount ?: o.totalAmount
                val companyCost = o.botellonExchangeQty * botPref +
                    o.botellonNewQty * (botPref + botContainer) +
                    o.hieloQty * hieloPref +
                    o.pacaQty * pacaPref +
                    o.bolsa6lQty * bolsa6lPref
                val orderProfit = if (o.paymentConfirmed == 1) o.driverProfit else (paid - companyCost)
                paidDeliveriesPublicTotal += paid
                paidDeliveriesProfit += orderProfit

                val covBotEx = minOf(remBotEx, o.botellonExchangeQty)
                remBotEx -= covBotEx
                val covBotNew = minOf(remBotNew, o.botellonNewQty)
                remBotNew -= covBotNew
                val covHielo = minOf(remHielo, o.hieloQty)
                remHielo -= covHielo
                val covPaca = minOf(remPaca, o.pacaQty)
                remPaca -= covPaca
                val covBolsa6l = minOf(remBolsa6l, o.bolsa6lQty)
                remBolsa6l -= covBolsa6l

                val uncovUnits = (o.botellonExchangeQty - covBotEx) +
                    (o.botellonNewQty - covBotNew) +
                    (o.hieloQty - covHielo) +
                    (o.pacaQty - covPaca) +
                    (o.bolsa6lQty - covBolsa6l)

                if (uncovUnits > 0) {
                    val covUnits = covBotEx + covBotNew + covHielo + covPaca + covBolsa6l
                    if (covUnits == 0) {
                        uncoveredDeliveriesProfit += orderProfit
                    } else {
                        val covCompany = covBotEx * botPref +
                            covBotNew * (botPref + botContainer) +
                            covHielo * hieloPref +
                            covPaca * pacaPref +
                            covBolsa6l * bolsa6lPref
                        val covStdPublic = covBotEx * (botPub + deliverySurcharge) +
                            covBotNew * (botPub + deliverySurcharge + botContainer) +
                            covHielo * hieloPub +
                            covPaca * pacaPub +
                            covBolsa6l * bolsa6lPub
                        val covStdMargin = covStdPublic - covCompany
                        uncoveredDeliveriesProfit += (orderProfit - covStdMargin)
                    }
                }
            }

            val driverGrossMargin = returnsDriverMargin - standardMarginInReturns + contractsDriverCommission + uncoveredDeliveriesProfit
            val regularProductsDue = maxOf(0L, totalCompanyProductsDue - contractsExcludedBaseTotal)
            val regularPublicSales = maxOf(0L, totalPublicSales - contractsExcludedPublicTotal)
            val netProductsDueToCompany = regularProductsDue - contractsDriverCommission
            val motoRentalFee = settlement?.motoRentalFee ?: if (dispatches.isNotEmpty()) (d.motoRentalRate ?: globalMotoRate) else 0L
            val totalDueToCompany = netProductsDueToCompany + motoRentalFee
            val cashDelivered = settlement?.cashDelivered ?: 0L
            val pendingDifference = totalDueToCompany - cashDelivered

            result.add(
                DriverSettlementDto(
                    driverId = d.id,
                    driverName = d.fullName,
                    vehiclePlate = d.vehiclePlate,
                    tripsCount = dispatches.size,
                    returnsCount = returns.size,
                    pendingReturnsCount = maxOf(0, dispatches.size - returns.size),
                    botellonesOut = botellonesOut,
                    botellonesExchangeSold = botellonesExchangeSold,
                    botellonesNewSold = botellonesNewSold,
                    botellonesEmptyReturned = botellonesEmptyReturned,
                    botellonesFullReturned = botellonesFullReturned,
                    hieloOut = hieloOut,
                    hieloReturned = hieloReturned,
                    hieloSold = hieloSold,
                    pacasOut = pacasOut,
                    pacasReturned = pacasReturned,
                    pacasSold = pacasSold,
                    bolsas6lOut = bolsas6lOut,
                    bolsas6lReturned = bolsas6lReturned,
                    bolsas6lSold = bolsas6lSold,
                    totalPublicSales = totalPublicSales,
                    regularPublicSales = regularPublicSales,
                    totalCompanyProductsDue = totalCompanyProductsDue,
                    regularProductsDue = regularProductsDue,
                    contractsExcludedBaseTotal = contractsExcludedBaseTotal,
                    botellonesExchangeContracted = botExContracted,
                    botellonesNewContracted = botNewContracted,
                    hieloContracted = hieloContracted,
                    pacasContracted = pacasContracted,
                    bolsas6lContracted = bolsas6lContracted,
                    botellonesExchangeRegular = maxOf(0, botellonesExchangeSold - botExContracted),
                    botellonesNewRegular = maxOf(0, botellonesNewSold - botNewContracted),
                    hieloRegular = maxOf(0, hieloSold - hieloContracted),
                    pacasRegular = maxOf(0, pacasSold - pacasContracted),
                    bolsas6lRegular = maxOf(0, bolsas6lSold - bolsas6lContracted),
                    contractsCount = contracts.size,
                    contractsCompanyTotal = contractsCompanyTotal,
                    contractsDriverDeduction = contractsDriverDeduction,
                    contractsDriverCommission = contractsDriverCommission,
                    netProductsDueToCompany = netProductsDueToCompany,
                    driverGrossMargin = driverGrossMargin,
                    motoRentalFee = motoRentalFee,
                    totalDueToCompany = totalDueToCompany,
                    cashDelivered = cashDelivered,
                    pendingDifference = pendingDifference,
                    settled = settlement != null,
                    settlementId = settlement?.id,
                    settledByName = settlement?.settledByName,
                    notes = settlement?.notes ?: "",
                    paidDeliveriesCount = paidDeliveredOrders.size,
                    paidDeliveriesPublicTotal = paidDeliveriesPublicTotal,
                    paidDeliveriesProfit = paidDeliveriesProfit,
                    uncoveredDeliveriesProfit = uncoveredDeliveriesProfit
                )
            )
        }
        return result
    }

    suspend fun settleDriver(
        actor: AuthUser,
        businessDate: String,
        driverId: Long,
        cashDelivered: Long,
        motoRentalFeeOverride: Long?,
        notes: String
    ) {
        if (actor.role == UserRole.JEFE) {
            throw DomainValidationException("El Jefe solo visualiza las liquidaciones; la liquidación diaria la registra el Administrador.")
        }
        if (!actor.hasPermission(PermissionKey.REGISTER_DELIVERIES)) {
            throw DomainValidationException("Sin permiso para liquidar domiciliarios.")
        }
        if (isDayClosed(businessDate)) {
            throw DomainValidationException("La jornada $businessDate ya está cerrada.")
        }
        val summary = buildDriverSettlements(businessDate).firstOrNull { it.driverId == driverId }
            ?: throw DomainValidationException("Domiciliario no encontrado.")
        if (summary.pendingReturnsCount > 0) {
            throw DomainValidationException("Debe registrar el retorno de todos los viajes del domiciliario antes de liquidar.")
        }
        if (cashDelivered < 0) {
            throw DomainValidationException("El efectivo entregado no puede ser negativo.")
        }
        val motoRentalFee = motoRentalFeeOverride ?: summary.motoRentalFee
        val totalDueToCompany = summary.netProductsDueToCompany + motoRentalFee
        val pendingDifference = totalDueToCompany - cashDelivered
        val now = ColombiaTime.nowTimestamp()

        db.withTransaction {
            val existing = deliveryDao.getSettlement(businessDate, driverId)
            deliveryDao.upsertSettlement(
                DriverSettlementEntity(
                    id = existing?.id ?: 0,
                    businessDate = businessDate,
                    driverId = driverId,
                    totalPublicSales = summary.totalPublicSales,
                    totalCompanyProductsDue = summary.totalCompanyProductsDue,
                    contractsCompanyTotal = summary.contractsCompanyTotal,
                    contractsDriverDeduction = summary.contractsDriverDeduction,
                    contractsDriverCommission = summary.contractsDriverCommission,
                    driverGrossMargin = summary.driverGrossMargin,
                    motoRentalFee = motoRentalFee,
                    totalDueToCompany = totalDueToCompany,
                    cashDelivered = cashDelivered,
                    pendingDifference = pendingDifference,
                    settledBy = actor.id,
                    settledByName = actor.fullName,
                    notes = notes.trim(),
                    settledAt = now
                )
            )
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "liquidacion_domiciliario",
                    entityType = "driver_settlements",
                    entityId = "$businessDate:$driverId",
                    summary = "Liquidación ${summary.driverName}: regulares=${summary.regularProductsDue} - contrato=${summary.contractsDriverCommission} => neto productos=${summary.netProductsDueToCompany}, moto=$motoRentalFee, a entregar=$totalDueToCompany COP, entregado=$cashDelivered COP",
                    amountCop = cashDelivered,
                    businessDate = businessDate,
                    createdAt = now
                )
            )
        }
    }

    // ==================== PARTNER COMPANIES & CONTRACTS ====================
    suspend fun getPartnerCompanies(targetDate: String): List<PartnerCompanyDto> {
        return deliveryDao.getAllPartnerCompanies().map { c ->
            val pricing = resolvePartnerProductPricing(c.id, targetDate)
            PartnerCompanyDto(
                id = c.id,
                name = c.name,
                nit = c.nit,
                contactName = c.contactName,
                phone = c.phone,
                address = c.address,
                active = c.active == 1,
                notes = c.notes,
                tariffs = ContractProductCode.entries.map { pricing[it]!! }
            )
        }
    }

    suspend fun createPartnerCompany(
        actor: AuthUser,
        name: String,
        nit: String,
        contactName: String,
        phone: String,
        address: String,
        notes: String
    ): Long {
        if (actor.role != UserRole.JEFE) {
            throw DomainValidationException("Solo el Jefe puede crear empresas con convenio.")
        }
        val cleanName = name.trim()
        if (cleanName.length < 2) {
            throw DomainValidationException("Ingrese el nombre o razón social de la empresa.")
        }
        if (deliveryDao.getPartnerCompanyByName(cleanName) != null) {
            throw DomainValidationException("Ya existe una empresa con ese nombre.")
        }
        val now = ColombiaTime.nowTimestamp()
        return db.withTransaction {
            val id = deliveryDao.insertPartnerCompany(
                PartnerCompanyEntity(
                    name = cleanName,
                    nit = nit.trim(),
                    contactName = contactName.trim(),
                    phone = phone.trim(),
                    address = address.trim(),
                    active = 1,
                    notes = notes.trim(),
                    createdBy = actor.id,
                    createdByName = actor.fullName,
                    createdAt = now
                )
            )
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "crear_empresa_convenio",
                    entityType = "partner_companies",
                    entityId = id.toString(),
                    summary = "Empresa convenio registrada: $cleanName",
                    amountCop = null,
                    businessDate = ColombiaTime.today(),
                    createdAt = now
                )
            )
            id
        }
    }

    suspend fun updatePartnerTariff(
        actor: AuthUser,
        companyId: Long,
        productCode: ContractProductCode,
        companyPrice: Long,
        driverCommission: Long
    ) {
        if (actor.role != UserRole.JEFE) {
            throw DomainValidationException("Solo el Jefe puede modificar tarifas de convenios.")
        }
        if (companyPrice < 0 || driverCommission < 0) {
            throw DomainValidationException("Los valores de tarifa y comisión deben ser mayores o iguales a cero.")
        }
        val existingList = deliveryDao.getTariffsForCompany(companyId)
        val existing = existingList.firstOrNull { it.productCode == productCode.code }
        val now = ColombiaTime.nowTimestamp()
        deliveryDao.upsertPartnerTariff(
            PartnerCompanyTariffEntity(
                id = existing?.id ?: 0,
                companyId = companyId,
                productCode = productCode.code,
                companyPrice = companyPrice,
                driverCommission = driverCommission,
                updatedBy = actor.id,
                updatedByName = actor.fullName,
                updatedAt = now
            )
        )
    }

    suspend fun getDriverContractsByDate(businessDate: String): List<DriverContractDto> =
        loadContractDtos(deliveryDao.getContractsByDate(businessDate))

    suspend fun getMonthlyPartnerSummary(actor: AuthUser, month: String, companyIdFilter: Long?): Pair<List<PartnerCompanyMonthlyRowDto>, List<DriverContractDto>> {
        if (actor.role != UserRole.JEFE) {
            throw DomainValidationException("El consolidado mensual de facturación por convenio es exclusivo del Jefe.")
        }
        val contractsRaw = if (companyIdFilter != null) {
            deliveryDao.getContractsByMonthAndCompany(month, companyIdFilter)
        } else {
            deliveryDao.getContractsByMonth(month)
        }
        val contractDtos = loadContractDtos(contractsRaw)
        val companies = deliveryDao.getAllPartnerCompanies()
        val rows = companies.mapNotNull { c ->
            if (companyIdFilter != null && c.id != companyIdFilter) return@mapNotNull null
            val matching = contractDtos.filter { it.companyId == c.id }
            PartnerCompanyMonthlyRowDto(
                companyId = c.id,
                companyName = c.name,
                nit = c.nit,
                contractsCount = matching.size,
                totalUnits = matching.sumOf { d -> d.items.sumOf { it.quantity } },
                totalCompanyAmount = matching.sumOf { it.totalCompanyAmount },
                totalDriverCommission = matching.sumOf { it.totalDriverCommission }
            )
        }
        return rows to contractDtos
    }

    private suspend fun loadContractDtos(contracts: List<DriverContractEntity>): List<DriverContractDto> {
        val driversMap = deliveryDao.getAllDrivers().associateBy { it.id }
        val companiesMap = deliveryDao.getAllPartnerCompanies().associateBy { it.id }
        return contracts.map { c ->
            val items = deliveryDao.getContractItems(c.id).map { i ->
                val code = ContractProductCode.fromCode(i.productCode)
                DriverContractItemDto(
                    id = i.id,
                    productCode = code,
                    productName = code.displayName,
                    quantity = i.quantity,
                    companyUnitPrice = i.companyUnitPrice,
                    preferentialUnitPrice = i.preferentialUnitPrice,
                    driverCommissionUnit = i.driverCommissionUnit,
                    companySubtotal = i.companySubtotal,
                    driverCommissionSubtotal = i.driverCommissionSubtotal,
                    driverDeductionSubtotal = i.driverDeductionSubtotal
                )
            }
            DriverContractDto(
                id = c.id,
                businessDate = c.businessDate,
                driverId = c.driverId,
                driverName = driversMap[c.driverId]?.fullName ?: "Domiciliario #${c.driverId}",
                companyId = c.companyId,
                companyName = companiesMap[c.companyId]?.name ?: "Empresa #${c.companyId}",
                voucherNumber = c.voucherNumber,
                totalCompanyAmount = c.totalCompanyAmount,
                totalDriverCommission = c.totalDriverCommission,
                totalDriverDeduction = c.totalDriverDeduction,
                notes = c.notes,
                recordedByName = c.recordedByName,
                createdAt = c.createdAt,
                items = items
            )
        }
    }

    suspend fun createDriverContract(
        actor: AuthUser,
        businessDate: String,
        driverId: Long,
        companyId: Long,
        voucherNumber: String,
        quantities: Map<ContractProductCode, Int>,
        notes: String
    ) {
        if (actor.role == UserRole.JEFE) {
            throw DomainValidationException("El Jefe solo consulta contratos diarios; el registro diario lo realiza el Administrador.")
        }
        if (!actor.hasPermission(PermissionKey.REGISTER_DELIVERIES)) {
            throw DomainValidationException("Sin permiso para registrar contratos.")
        }
        if (isDayClosed(businessDate)) {
            throw DomainValidationException("La jornada $businessDate ya está cerrada.")
        }
        val cleanItems = quantities.filterValues { it > 0 }
        if (cleanItems.isEmpty()) {
            throw DomainValidationException("Debe incluir al menos un producto entregado por contrato.")
        }
        val company = deliveryDao.getPartnerCompanyById(companyId)
        if (company == null || company.active != 1) {
            throw DomainValidationException("Empresa convenio inválida o inactiva.")
        }

        val settlement = buildDriverSettlements(businessDate).firstOrNull { it.driverId == driverId }
            ?: throw DomainValidationException("Domiciliario no encontrado.")
        if (settlement.pendingReturnsCount > 0) {
            throw DomainValidationException("Registre el retorno de los viajes del domiciliario antes de asignar entregas por contrato.")
        }

        // Validate against remaining non-contracted sold units
        val remainingMap = mapOf(
            ContractProductCode.BOTELLON_AGUA to settlement.botellonesExchangeRegular,
            ContractProductCode.BOTELLON_NUEVO to settlement.botellonesNewRegular,
            ContractProductCode.HIELO_3KG to settlement.hieloRegular,
            ContractProductCode.PACA_24 to settlement.pacasRegular,
            ContractProductCode.BOLSA_6L to settlement.bolsas6lRegular
        )
        for ((code, qty) in cleanItems) {
            val avail = remainingMap[code] ?: 0
            if (qty > avail) {
                throw DomainValidationException("Cantidad de ${code.displayName} ($qty) supera las unidades vendidas disponibles sin contrato ($avail).")
            }
        }

        val pricing = resolvePartnerProductPricing(companyId, businessDate)
        var totalCompanyAmount = 0L
        var totalDriverCommission = 0L
        var totalDriverDeduction = 0L
        val prepared = cleanItems.map { (code, qty) ->
            val p = pricing[code]!!
            val compSub = p.companyUnitPrice * qty
            val commSub = p.driverCommissionUnit * qty
            val dedSub = p.driverDeductionUnit * qty
            totalCompanyAmount += compSub
            totalDriverCommission += commSub
            totalDriverDeduction += dedSub
            Triple(code, qty, p)
        }

        val now = ColombiaTime.nowTimestamp()
        db.withTransaction {
            val contractId = deliveryDao.insertContract(
                DriverContractEntity(
                    businessDate = businessDate,
                    driverId = driverId,
                    companyId = companyId,
                    voucherNumber = voucherNumber.trim(),
                    totalCompanyAmount = totalCompanyAmount,
                    totalDriverCommission = totalDriverCommission,
                    totalDriverDeduction = totalDriverDeduction,
                    notes = notes.trim(),
                    recordedBy = actor.id,
                    recordedByName = actor.fullName,
                    createdAt = now
                )
            )
            prepared.forEach { (code, qty, p) ->
                deliveryDao.insertContractItem(
                    DriverContractItemEntity(
                        contractId = contractId,
                        productCode = code.code,
                        quantity = qty,
                        companyUnitPrice = p.companyUnitPrice,
                        preferentialUnitPrice = p.preferentialUnitPrice,
                        driverCommissionUnit = p.driverCommissionUnit,
                        companySubtotal = p.companyUnitPrice * qty,
                        driverCommissionSubtotal = p.driverCommissionUnit * qty,
                        driverDeductionSubtotal = p.driverDeductionUnit * qty
                    )
                )
            }
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "contrato_convenio",
                    entityType = "driver_contracts",
                    entityId = contractId.toString(),
                    summary = "Contrato ${company.name} (${settlement.driverName}): Factura=$totalCompanyAmount COP, Comisión dom.=$totalDriverCommission COP",
                    amountCop = totalCompanyAmount,
                    businessDate = businessDate,
                    createdAt = now
                )
            )
            syncSettlementIfPresent(businessDate, driverId)
        }
    }

    suspend fun deleteDriverContract(actor: AuthUser, contractId: Long) {
        if (actor.role == UserRole.JEFE) {
            throw DomainValidationException("El Jefe solo consulta contratos diarios.")
        }
        val contract = deliveryDao.getContractById(contractId)
            ?: throw DomainValidationException("Contrato no encontrado.")
        if (isDayClosed(contract.businessDate)) {
            throw DomainValidationException("La jornada ${contract.businessDate} ya está cerrada.")
        }
        val now = ColombiaTime.nowTimestamp()
        db.withTransaction {
            deliveryDao.deleteContractItems(contractId)
            deliveryDao.deleteContractById(contractId)
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "anular_contrato",
                    entityType = "driver_contracts",
                    entityId = contractId.toString(),
                    summary = "Contrato #$contractId anulado (${contract.totalCompanyAmount} COP)",
                    amountCop = contract.totalCompanyAmount,
                    businessDate = contract.businessDate,
                    createdAt = now
                )
            )
            syncSettlementIfPresent(contract.businessDate, contract.driverId)
        }
    }

    private suspend fun syncSettlementIfPresent(businessDate: String, driverId: Long) {
        val existing = deliveryDao.getSettlement(businessDate, driverId) ?: return
        val summary = buildDriverSettlements(businessDate).firstOrNull { it.driverId == driverId } ?: return
        val totalDueToCompany = summary.netProductsDueToCompany + existing.motoRentalFee
        val pendingDifference = totalDueToCompany - existing.cashDelivered
        deliveryDao.upsertSettlement(
            existing.copy(
                totalPublicSales = summary.totalPublicSales,
                totalCompanyProductsDue = summary.totalCompanyProductsDue,
                contractsCompanyTotal = summary.contractsCompanyTotal,
                contractsDriverDeduction = summary.contractsDriverDeduction,
                contractsDriverCommission = summary.contractsDriverCommission,
                driverGrossMargin = summary.driverGrossMargin,
                totalDueToCompany = totalDueToCompany,
                pendingDifference = pendingDifference
            )
        )
    }

    // ==================== CLIENTES Y PEDIDOS A DOMICILIO ====================
    private fun CustomerEntity.toDto(usersMap: Map<Long, UserEntity>, ordersCountMap: Map<Long, Int>): CustomerDto =
        CustomerDto(
            id = id,
            fullName = fullName,
            phone = phone,
            address = address,
            neighborhood = neighborhood,
            notes = notes,
            latitude = latitude,
            longitude = longitude,
            active = active == 1,
            linkedUserId = linkedUserId,
            linkedUsername = linkedUserId?.let { usersMap[it]?.username },
            ordersCount = ordersCountMap[id] ?: 0,
            createdAt = createdAt
        )

    private fun ClientOrderEntity.toDto(customersMap: Map<Long, CustomerEntity>): ClientOrderDto {
        val customer = customersMap[customerId]
        return ClientOrderDto(
            id = id,
            customerId = customerId,
            customerName = customer?.fullName ?: "Cliente #$customerId",
            businessDate = businessDate,
            botellonExchangeQty = botellonExchangeQty,
            botellonNewQty = botellonNewQty,
            hieloQty = hieloQty,
            pacaQty = pacaQty,
            bolsa6lQty = bolsa6lQty,
            totalAmount = totalAmount,
            deliveryAddress = deliveryAddress,
            contactPhone = contactPhone,
            deliveryLatitude = deliveryLatitude ?: customer?.latitude,
            deliveryLongitude = deliveryLongitude ?: customer?.longitude,
            status = status,
            assignedDriverId = assignedDriverId,
            assignedDriverName = assignedDriverName,
            paymentConfirmed = paymentConfirmed == 1,
            paidAmount = paidAmount,
            driverProfit = driverProfit,
            notes = notes,
            createdAt = createdAt,
            updatedAt = updatedAt
        )
    }

    private fun requireJefeAccountManager(actor: AuthUser) {
        if (actor.role != UserRole.JEFE) {
            throw DomainValidationException("Esta acción sobre cuentas es exclusiva del Jefe.")
        }
    }

    private fun requireClientManager(actor: AuthUser) {
        val allowed = actor.role == UserRole.JEFE ||
            actor.hasPermission(PermissionKey.REGISTER_DELIVERIES) ||
            actor.hasPermission(PermissionKey.REGISTER_SALES)
        if (!allowed) {
            throw DomainValidationException("No tiene permiso para gestionar clientes y pedidos.")
        }
    }

    suspend fun getCustomers(): List<CustomerDto> {
        val usersMap = coreDao.getAllUsers().associateBy { it.id }
        val ordersCountMap = clientDao.getAllClientOrders().groupingBy { it.customerId }.eachCount()
        return clientDao.getAllCustomers().map { it.toDto(usersMap, ordersCountMap) }
    }

    suspend fun getCustomerByLinkedUserId(userId: Long): CustomerDto? {
        val entity = clientDao.getCustomerByLinkedUserId(userId) ?: return null
        val user = coreDao.getUserById(userId)
        val count = clientDao.getOrdersForCustomer(entity.id).size
        return CustomerDto(
            id = entity.id,
            fullName = entity.fullName,
            phone = entity.phone,
            address = entity.address,
            neighborhood = entity.neighborhood,
            notes = entity.notes,
            latitude = entity.latitude,
            longitude = entity.longitude,
            active = entity.active == 1,
            linkedUserId = entity.linkedUserId,
            linkedUsername = user?.username,
            ordersCount = count,
            createdAt = entity.createdAt
        )
    }

    suspend fun createCustomer(
        actor: AuthUser,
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
    ): Long {
        requireClientManager(actor)
        if (createAccount && actor.role != UserRole.JEFE) {
            throw DomainValidationException("Solo el Jefe puede crear cuentas de acceso.")
        }
        val cleanName = fullName.trim()
        val cleanPhone = phone.trim()
        val cleanAddress = address.trim()
        val cleanNeighborhood = neighborhood.trim()
        if (cleanName.length < 3) {
            throw DomainValidationException("Ingrese el nombre completo del cliente.")
        }
        if (cleanPhone.length < 7) {
            throw DomainValidationException("Ingrese el teléfono de contacto del cliente.")
        }
        if (cleanAddress.length < 5) {
            throw DomainValidationException("Ingrese la dirección de entrega del cliente.")
        }
        val cleanUser = username.trim().lowercase()
        if (createAccount) {
            if (!Regex("^[a-zA-Z0-9_.-]{3,32}$").matches(cleanUser)) {
                throw DomainValidationException("Usuario inválido (3-32 caracteres alfanuméricos, _, . o -).")
            }
            if (password.length < 8) {
                throw DomainValidationException("La contraseña debe tener mínimo 8 caracteres.")
            }
            if (coreDao.getUserByUsername(cleanUser) != null) {
                throw DomainValidationException("El nombre de usuario '$cleanUser' ya existe.")
            }
        }
        val now = ColombiaTime.nowTimestamp()
        return db.withTransaction {
            val userId = if (createAccount) {
                coreDao.insertUser(
                    UserEntity(
                        username = cleanUser,
                        fullName = cleanName,
                        passwordHash = SecurityUtils.hashPassword(password),
                        role = UserRole.CLIENTE.key,
                        permissionsJson = "[]",
                        active = 1,
                        createdAt = now
                    )
                )
            } else null
            val customerId = clientDao.insertCustomer(
                CustomerEntity(
                    fullName = cleanName,
                    phone = cleanPhone,
                    address = cleanAddress,
                    neighborhood = cleanNeighborhood,
                    notes = notes.trim(),
                    latitude = latitude,
                    longitude = longitude,
                    active = 1,
                    linkedUserId = userId,
                    createdAt = now
                )
            )
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "crear_cliente",
                    entityType = "customers",
                    entityId = customerId.toString(),
                    summary = "Cliente registrado: $cleanName ($cleanPhone)${if (createAccount) " con cuenta @$cleanUser" else ""}",
                    amountCop = null,
                    businessDate = ColombiaTime.today(),
                    createdAt = now
                )
            )
            customerId
        }
    }

    suspend fun createAccountForCustomer(
        actor: AuthUser,
        customerId: Long,
        username: String,
        password: String
    ) {
        requireJefeAccountManager(actor)
        val customer = clientDao.getCustomerById(customerId)
            ?: throw DomainValidationException("Cliente no encontrado.")
        if (customer.linkedUserId != null) {
            throw DomainValidationException("Este cliente ya tiene una cuenta de acceso vinculada.")
        }
        val cleanUser = username.trim().lowercase()
        if (!Regex("^[a-zA-Z0-9_.-]{3,32}$").matches(cleanUser)) {
            throw DomainValidationException("Usuario inválido (3-32 caracteres alfanuméricos, _, . o -).")
        }
        if (password.length < 8) {
            throw DomainValidationException("La contraseña debe tener mínimo 8 caracteres.")
        }
        if (coreDao.getUserByUsername(cleanUser) != null) {
            throw DomainValidationException("El nombre de usuario '$cleanUser' ya existe.")
        }
        val now = ColombiaTime.nowTimestamp()
        db.withTransaction {
            val userId = coreDao.insertUser(
                UserEntity(
                    username = cleanUser,
                    fullName = customer.fullName,
                    passwordHash = SecurityUtils.hashPassword(password),
                    role = UserRole.CLIENTE.key,
                    permissionsJson = "[]",
                    active = if (customer.active == 1) 1 else 0,
                    createdAt = now
                )
            )
            clientDao.updateCustomer(customer.copy(linkedUserId = userId))
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "crear_cuenta_cliente",
                    entityType = "customers",
                    entityId = customer.id.toString(),
                    summary = "Cuenta creada para cliente ${customer.fullName}: @$cleanUser",
                    amountCop = null,
                    businessDate = ColombiaTime.today(),
                    createdAt = now
                )
            )
        }
    }

    suspend fun toggleCustomerActive(actor: AuthUser, customerId: Long, active: Boolean) {
        requireJefeAccountManager(actor)
        val customer = clientDao.getCustomerById(customerId)
            ?: throw DomainValidationException("Cliente no encontrado.")
        val now = ColombiaTime.nowTimestamp()
        val activeInt = if (active) 1 else 0
        db.withTransaction {
            clientDao.updateCustomer(customer.copy(active = activeInt))
            customer.linkedUserId?.let { uid ->
                coreDao.getUserById(uid)?.let { u ->
                    coreDao.updateUser(u.copy(active = activeInt))
                }
            }
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "estado_cliente",
                    entityType = "customers",
                    entityId = customer.id.toString(),
                    summary = "Cliente ${customer.fullName} marcado como ${if (active) "Activo" else "Inactivo"}",
                    amountCop = null,
                    businessDate = ColombiaTime.today(),
                    createdAt = now
                )
            )
        }
    }

    suspend fun updateCustomer(
        actor: AuthUser,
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
        requireJefeAccountManager(actor)
        val customer = clientDao.getCustomerById(customerId)
            ?: throw DomainValidationException("Cliente no encontrado.")
        val cleanName = fullName.trim()
        val cleanPhone = phone.trim()
        val cleanAddress = address.trim()
        if (cleanName.length < 3) {
            throw DomainValidationException("El nombre debe tener mínimo 3 caracteres.")
        }
        if (cleanPhone.length < 7) {
            throw DomainValidationException("Ingrese un teléfono válido.")
        }
        if (cleanAddress.length < 5) {
            throw DomainValidationException("Ingrese una dirección válida.")
        }
        val activeInt = if (active) 1 else 0
        val now = ColombiaTime.nowTimestamp()
        db.withTransaction {
            clientDao.updateCustomer(
                customer.copy(
                    fullName = cleanName,
                    phone = cleanPhone,
                    address = cleanAddress,
                    neighborhood = neighborhood.trim(),
                    notes = notes.trim(),
                    active = activeInt
                )
            )
            customer.linkedUserId?.let { uid ->
                coreDao.getUserById(uid)?.let { u ->
                    val updatedUser = if (!username.isNullOrBlank()) {
                        val cleanUser = username.trim().lowercase()
                        if (!Regex("^[a-zA-Z0-9_.-]{3,32}$").matches(cleanUser)) {
                            throw DomainValidationException("Usuario inválido (3-32 caracteres).")
                        }
                        val taken = coreDao.getUserByUsername(cleanUser)
                        if (taken != null && taken.id != u.id) {
                            throw DomainValidationException("El usuario '$cleanUser' ya está registrado.")
                        }
                        cleanUser
                    } else {
                        u.username
                    }
                    val updatedHash = if (!newPassword.isNullOrBlank()) {
                        if (newPassword.length < 8) {
                            throw DomainValidationException("La contraseña debe tener mínimo 8 caracteres.")
                        }
                        SecurityUtils.hashPassword(newPassword)
                    } else {
                        u.passwordHash
                    }
                    coreDao.updateUser(
                        u.copy(
                            fullName = cleanName,
                            username = updatedUser,
                            active = activeInt,
                            passwordHash = updatedHash
                        )
                    )
                }
            }
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "actualizar_cliente",
                    entityType = "customers",
                    entityId = customer.id.toString(),
                    summary = "Cliente actualizado: $cleanName ($cleanPhone)",
                    amountCop = null,
                    businessDate = ColombiaTime.today(),
                    createdAt = now
                )
            )
        }
    }

    suspend fun deleteCustomer(actor: AuthUser, customerId: Long) {
        requireJefeAccountManager(actor)
        val customer = clientDao.getCustomerById(customerId)
            ?: throw DomainValidationException("Cliente no encontrado.")
        val now = ColombiaTime.nowTimestamp()
        db.withTransaction {
            customer.linkedUserId?.let { uid ->
                if (uid == actor.id) {
                    throw DomainValidationException("No puede eliminar su propia cuenta en sesión.")
                }
                coreDao.deleteResetTokensForUser(uid)
                coreDao.deleteUserById(uid)
            }
            clientDao.deleteCustomerById(customerId)
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "eliminar_cliente",
                    entityType = "customers",
                    entityId = customerId.toString(),
                    summary = "Cliente y cuenta eliminados: ${customer.fullName}",
                    amountCop = null,
                    businessDate = ColombiaTime.today(),
                    createdAt = now
                )
            )
        }
    }

    suspend fun updateOwnCustomerProfile(
        actor: AuthUser,
        phone: String,
        address: String,
        neighborhood: String,
        latitude: Double? = null,
        longitude: Double? = null
    ) {
        if (actor.role != UserRole.CLIENTE) {
            throw DomainValidationException("Esta acción es exclusiva para clientes.")
        }
        val cleanPhone = phone.trim()
        val cleanAddress = address.trim()
        val cleanNeighborhood = neighborhood.trim()
        if (cleanPhone.length < 7) {
            throw DomainValidationException("Ingrese un número de teléfono válido.")
        }
        if (cleanAddress.length < 5) {
            throw DomainValidationException("Ingrese una dirección de entrega válida.")
        }
        val now = ColombiaTime.nowTimestamp()
        val existing = clientDao.getCustomerByLinkedUserId(actor.id)
        if (existing == null) {
            clientDao.insertCustomer(
                CustomerEntity(
                    fullName = actor.fullName,
                    phone = cleanPhone,
                    address = cleanAddress,
                    neighborhood = cleanNeighborhood,
                    notes = "Perfil completado por cliente",
                    latitude = latitude,
                    longitude = longitude,
                    active = 1,
                    linkedUserId = actor.id,
                    createdAt = now
                )
            )
        } else {
            clientDao.updateCustomer(
                existing.copy(
                    phone = cleanPhone,
                    address = cleanAddress,
                    neighborhood = cleanNeighborhood,
                    latitude = latitude ?: existing.latitude,
                    longitude = longitude ?: existing.longitude
                )
            )
        }
    }

    suspend fun getClientOrders(): List<ClientOrderDto> {
        val customersMap = clientDao.getAllCustomers().associateBy { it.id }
        return clientDao.getAllClientOrders().map { it.toDto(customersMap) }
    }

    suspend fun getClientOrdersForUser(userId: Long): List<ClientOrderDto> {
        val customer = clientDao.getCustomerByLinkedUserId(userId) ?: return emptyList()
        val customersMap = mapOf(customer.id to customer)
        return clientDao.getOrdersForCustomer(customer.id).map { it.toDto(customersMap) }
    }

    suspend fun getOrdersForDriverPortal(driverId: Long): Pair<List<ClientOrderDto>, List<ClientOrderDto>> {
        val customersMap = clientDao.getAllCustomers().associateBy { it.id }
        val allOrders = clientDao.getAllClientOrders().map { it.toDto(customersMap) }
        val availablePending = allOrders.filter { it.status == "pendiente" && it.assignedDriverId == null }
        val myAssigned = allOrders.filter { it.assignedDriverId == driverId && (it.status == "en_camino" || it.status == "entregado") }
        return availablePending to myAssigned
    }

    suspend fun createClientOrder(
        actor: AuthUser,
        businessDate: String,
        customerIdOverride: Long?,
        botellonExchangeQty: Int,
        botellonNewQty: Int,
        hieloQty: Int,
        pacaQty: Int,
        bolsa6lQty: Int,
        deliveryAddress: String,
        contactPhone: String,
        notes: String,
        deliveryLatitude: Double? = null,
        deliveryLongitude: Double? = null
    ): Long {
        if (botellonExchangeQty < 0 || botellonNewQty < 0 || hieloQty < 0 || pacaQty < 0 || bolsa6lQty < 0) {
            throw DomainValidationException("Las cantidades no pueden ser negativas.")
        }
        if (botellonExchangeQty + botellonNewQty + hieloQty + pacaQty + bolsa6lQty == 0) {
            throw DomainValidationException("Seleccione al menos un producto para el pedido.")
        }

        val now = ColombiaTime.nowTimestamp()
        val customer = if (actor.role == UserRole.CLIENTE) {
            var existing = clientDao.getCustomerByLinkedUserId(actor.id)
            if (existing == null) {
                val cleanAddr = deliveryAddress.trim()
                val cleanPhone = contactPhone.trim()
                if (cleanAddr.length < 5 || cleanPhone.length < 7) {
                    throw DomainValidationException("Complete su dirección y teléfono para realizar el pedido.")
                }
                val newId = clientDao.insertCustomer(
                    CustomerEntity(
                        fullName = actor.fullName,
                        phone = cleanPhone,
                        address = cleanAddr,
                        neighborhood = "",
                        notes = "Perfil creado en primer pedido",
                        latitude = deliveryLatitude,
                        longitude = deliveryLongitude,
                        active = 1,
                        linkedUserId = actor.id,
                        createdAt = now
                    )
                )
                existing = clientDao.getCustomerById(newId)!!
            }
            if (existing.active != 1) {
                throw DomainValidationException("Su cuenta de cliente se encuentra inactiva. Comuníquese con Agua Cristalina.")
            }
            existing
        } else {
            if (actor.role == UserRole.JEFE) {
                throw DomainValidationException("El Jefe solo visualiza los pedidos; no puede registrar pedidos nuevos.")
            }
            requireClientManager(actor)
            val targetId = customerIdOverride
                ?: throw DomainValidationException("Seleccione un cliente para registrar el pedido.")
            clientDao.getCustomerById(targetId)
                ?: throw DomainValidationException("Cliente seleccionado no encontrado.")
        }

        val finalAddress = deliveryAddress.trim().ifBlank { customer.address }
        val finalPhone = contactPhone.trim().ifBlank { customer.phone }
        val finalLat = deliveryLatitude ?: customer.latitude
        val finalLng = deliveryLongitude ?: customer.longitude
        if (finalAddress.length < 5) {
            throw DomainValidationException("Ingrese una dirección de entrega válida.")
        }
        if (finalPhone.length < 7) {
            throw DomainValidationException("Ingrese un teléfono de contacto válido.")
        }

        val productsMap = getEffectiveProductsForDate(businessDate).associateBy { it.code }
        val pacaProd = productsMap[ProductCode.PACA_24]!!
        val botProd = productsMap[ProductCode.BOTELLON_AGUA]!!
        val hieloProd = productsMap[ProductCode.HIELO_3KG]!!
        val bolsaProd = productsMap[ProductCode.BOLSA_6L]!!

        if (pacaQty > 0 && pacaProd.publicPrice == null) {
            throw DomainValidationException("El precio público de la Paca de Agua (24 uds) aún no está definido.")
        }
        if (botellonNewQty > 0 && botProd.containerPrice == null) {
            throw DomainValidationException("El precio del botellón nuevo aún no está definido.")
        }

        val deliverySurcharge = getAppConfigLong("botellon_delivery_surcharge", 1000L)
        val botWaterPrice = (botProd.publicPrice ?: 5000L) + deliverySurcharge
        val botContainerPrice = botProd.containerPrice ?: 0L
        val hieloPrice = hieloProd.publicPrice ?: 5000L
        val pacaPrice = pacaProd.publicPrice ?: 6000L
        val bolsa6lPrice = bolsaProd.publicPrice ?: 2000L

        val totalAmount = botellonExchangeQty * botWaterPrice +
            botellonNewQty * (botWaterPrice + botContainerPrice) +
            hieloQty * hieloPrice +
            pacaQty * pacaPrice +
            bolsa6lQty * bolsa6lPrice

        return db.withTransaction {
            if (finalLat != null && finalLng != null && (customer.latitude == null || customer.longitude == null)) {
                clientDao.updateCustomer(customer.copy(latitude = finalLat, longitude = finalLng))
            }
            val orderId = clientDao.insertOrder(
                ClientOrderEntity(
                    customerId = customer.id,
                    businessDate = businessDate,
                    botellonExchangeQty = botellonExchangeQty,
                    botellonNewQty = botellonNewQty,
                    hieloQty = hieloQty,
                    pacaQty = pacaQty,
                    bolsa6lQty = bolsa6lQty,
                    totalAmount = totalAmount,
                    deliveryAddress = finalAddress,
                    contactPhone = finalPhone,
                    deliveryLatitude = finalLat,
                    deliveryLongitude = finalLng,
                    status = "pendiente",
                    assignedDriverId = null,
                    assignedDriverName = null,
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
                    actionType = "pedido_cliente",
                    entityType = "client_orders",
                    entityId = orderId.toString(),
                    summary = "Pedido #$orderId de ${customer.fullName} ($finalAddress) por $totalAmount COP",
                    amountCop = totalAmount,
                    businessDate = businessDate,
                    createdAt = now
                )
            )
            orderId
        }
    }

    suspend fun acceptClientOrderByDriver(actor: AuthUser, orderId: Long) {
        if (actor.role != UserRole.DOMICILIARIO) {
            throw DomainValidationException("Solo un vendedor a domicilio puede aceptar pedidos desde este panel.")
        }
        val driver = deliveryDao.getDriverByLinkedUserId(actor.id)
            ?: throw DomainValidationException("Su cuenta no está vinculada a un perfil de domiciliario.")
        if (driver.active != 1) {
            throw DomainValidationException("Su perfil de domiciliario está inactivo.")
        }
        val order = clientDao.getOrderById(orderId)
            ?: throw DomainValidationException("Pedido #$orderId no encontrado.")
        if (order.status != "pendiente" || order.assignedDriverId != null) {
            throw DomainValidationException("Este pedido ya fue aceptado o atendido.")
        }
        val now = ColombiaTime.nowTimestamp()
        db.withTransaction {
            clientDao.updateOrder(
                order.copy(
                    status = "en_camino",
                    assignedDriverId = driver.id,
                    assignedDriverName = driver.fullName,
                    updatedAt = now
                )
            )
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "aceptar_pedido_cliente",
                    entityType = "client_orders",
                    entityId = order.id.toString(),
                    summary = "Domiciliario ${driver.fullName} aceptó pedido #${order.id} (${order.deliveryAddress})",
                    amountCop = order.totalAmount,
                    businessDate = order.businessDate,
                    createdAt = now
                )
            )
        }
    }

    suspend fun updateClientOrderStatus(
        actor: AuthUser,
        orderId: Long,
        nextStatus: String,
        driverId: Long? = null,
        paidAmountOverride: Long? = null,
        paymentNote: String? = null
    ) {
        val order = clientDao.getOrderById(orderId)
            ?: throw DomainValidationException("Pedido #$orderId no encontrado.")
        val validStatuses = setOf("pendiente", "en_camino", "entregado", "cancelado")
        if (nextStatus !in validStatuses) {
            throw DomainValidationException("Estado de pedido inválido.")
        }

        when (actor.role) {
            UserRole.CLIENTE -> {
                val ownCustomer = clientDao.getCustomerByLinkedUserId(actor.id)
                    ?: throw DomainValidationException("Perfil de cliente no encontrado.")
                if (order.customerId != ownCustomer.id) {
                    throw DomainValidationException("No puede modificar pedidos de otro cliente.")
                }
                if (nextStatus != "cancelado" || order.status != "pendiente") {
                    throw DomainValidationException("Solo puede cancelar pedidos que aún estén en estado Pendiente.")
                }
            }
            UserRole.DOMICILIARIO -> {
                val driver = deliveryDao.getDriverByLinkedUserId(actor.id)
                    ?: throw DomainValidationException("Perfil de domiciliario no encontrado.")
                if (order.assignedDriverId != driver.id) {
                    throw DomainValidationException("Este pedido no está asignado a usted.")
                }
                if (nextStatus != "entregado" || order.status != "en_camino") {
                    throw DomainValidationException("Solo puede marcar como Entregado un pedido que aceptó y lleva en camino.")
                }
            }
            else -> {
                if (actor.role == UserRole.JEFE) {
                    throw DomainValidationException("El Jefe solo visualiza el estado de los pedidos; la gestión operativa la realiza el Administrador o el domiciliario.")
                }
                requireClientManager(actor)
                if (order.status == "entregado" || order.status == "cancelado") {
                    throw DomainValidationException("Este pedido ya fue cerrado (${order.status}).")
                }
            }
        }

        val assignedDriver = if (nextStatus == "en_camino" && driverId != null) {
            deliveryDao.getDriverById(driverId)?.also {
                if (it.active != 1) {
                    throw DomainValidationException("El domiciliario seleccionado está inactivo.")
                }
            } ?: throw DomainValidationException("Domiciliario seleccionado no encontrado.")
        } else null

        val now = ColombiaTime.nowTimestamp()
        val finalDriverId = when {
            assignedDriver != null -> assignedDriver.id
            nextStatus == "pendiente" -> null
            else -> order.assignedDriverId
        }
        val finalDriverName = when {
            assignedDriver != null -> assignedDriver.fullName
            nextStatus == "pendiente" -> null
            else -> order.assignedDriverName
        }

        val deliveryDate = if (now.length >= 10) now.substring(0, 10) else order.businessDate
        var isPaymentConfirmed = order.paymentConfirmed
        var finalPaidAmount = order.paidAmount
        var computedDriverProfit = order.driverProfit
        var finalNotes = order.notes

        if (nextStatus == "entregado") {
            val paid = paidAmountOverride ?: order.totalAmount
            if (paid < 0L) {
                throw DomainValidationException("El valor pagado por el cliente no puede ser negativo.")
            }
            val companyCost = computeOrderCompanyCost(order, deliveryDate)
            isPaymentConfirmed = 1
            finalPaidAmount = paid
            computedDriverProfit = paid - companyCost
            val extraNote = paymentNote?.trim().orEmpty()
            if (extraNote.isNotBlank()) {
                finalNotes = if (finalNotes.isBlank()) extraNote else "$finalNotes · $extraNote"
            }
        }

        db.withTransaction {
            clientDao.updateOrder(
                order.copy(
                    status = nextStatus,
                    assignedDriverId = finalDriverId,
                    assignedDriverName = finalDriverName,
                    paymentConfirmed = isPaymentConfirmed,
                    paidAmount = finalPaidAmount,
                    driverProfit = computedDriverProfit,
                    notes = finalNotes,
                    updatedAt = now
                )
            )
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "actualizar_pedido_cliente",
                    entityType = "client_orders",
                    entityId = order.id.toString(),
                    summary = if (nextStatus == "entregado") {
                        "Pedido #${order.id} entregado y pagado (${finalPaidAmount ?: order.totalAmount} COP, ganancia dom. $computedDriverProfit COP)${finalDriverName?.let { " · $it" } ?: ""}"
                    } else {
                        "Pedido #${order.id} actualizado a $nextStatus${finalDriverName?.let { " (Domiciliario: $it)" } ?: ""}"
                    },
                    amountCop = if (nextStatus == "entregado") (finalPaidAmount ?: order.totalAmount) else order.totalAmount,
                    businessDate = order.businessDate,
                    createdAt = now
                )
            )
            if (nextStatus == "entregado" && finalDriverId != null) {
                syncSettlementIfPresent(deliveryDate, finalDriverId)
            }
        }
    }
}
