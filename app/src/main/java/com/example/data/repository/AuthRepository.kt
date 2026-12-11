package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.ActivityLogEntity
import com.example.data.local.AppDatabase
import com.example.data.local.CustomerEntity
import com.example.data.local.DriverEntity
import com.example.data.local.UserEntity
import com.example.model.AuthUser
import com.example.model.PasswordResetTokenDto
import com.example.model.PermissionKey
import com.example.model.ROLE_DEFAULT_PERMISSIONS
import com.example.model.UserAdminDto
import com.example.model.UserRole
import com.example.util.ColombiaTime
import com.example.util.SecurityUtils
import org.json.JSONArray

class DomainValidationException(message: String) : IllegalArgumentException(message)

class AuthRepository(private val db: AppDatabase) {
    private val coreDao = db.coreDao()
    private val deliveryDao = db.deliveryDao()
    private val clientDao = db.clientDao()
    private val financeDao = db.financeDao()

    suspend fun hasAnyUser(): Boolean = coreDao.countUsers() > 0

    suspend fun getUserById(id: Long): AuthUser? = coreDao.getUserById(id)?.toAuthUser()

    suspend fun setupInitialJefe(
        fullName: String,
        username: String,
        password: String
    ): AuthUser {
        if (coreDao.countUsers() > 0) {
            throw DomainValidationException("El sistema ya fue inicializado.")
        }
        val cleanName = fullName.trim()
        val cleanUser = username.trim().lowercase()
        if (cleanName.length < 3) {
            throw DomainValidationException("Ingrese el nombre completo del Jefe.")
        }
        if (!Regex("^[a-zA-Z0-9_.-]{3,32}$").matches(cleanUser)) {
            throw DomainValidationException("Usuario inválido (3-32 caracteres alfanuméricos, _, . o -).")
        }
        if (password.length < 8) {
            throw DomainValidationException("La contraseña debe tener al menos 8 caracteres.")
        }

        val now = ColombiaTime.nowTimestamp()
        val perms = ROLE_DEFAULT_PERMISSIONS[UserRole.JEFE].orEmpty()
        val entity = UserEntity(
            username = cleanUser,
            fullName = cleanName,
            passwordHash = SecurityUtils.hashPassword(password),
            role = UserRole.JEFE.key,
            permissionsJson = permissionsToJson(perms),
            active = 1,
            createdAt = now
        )
        val userId = db.withTransaction {
            val id = coreDao.insertUser(entity)
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = id,
                    userName = cleanName,
                    userRole = UserRole.JEFE.key,
                    actionType = "setup_inicial",
                    entityType = "users",
                    entityId = id.toString(),
                    summary = "Cuenta inicial de Jefe ($cleanUser) configurada",
                    amountCop = null,
                    businessDate = ColombiaTime.today(),
                    createdAt = now
                )
            )
            id
        }
        return entity.copy(id = userId).toAuthUser()
    }

    suspend fun login(username: String, password: String): AuthUser {
        val cleanUser = username.trim().lowercase()
        if (cleanUser.isEmpty() || password.isEmpty()) {
            throw DomainValidationException("Ingrese usuario y contraseña.")
        }
        val entity = coreDao.getUserByUsername(cleanUser)
            ?: throw DomainValidationException("Usuario o contraseña incorrectos.")
        if (entity.active != 1) {
            throw DomainValidationException("Este usuario está inactivo. Contacte al Jefe.")
        }
        if (!SecurityUtils.verifyPassword(password, entity.passwordHash)) {
            throw DomainValidationException("Usuario o contraseña incorrectos.")
        }
        return entity.toAuthUser()
    }

    suspend fun registerClientSelf(
        fullName: String,
        phone: String,
        address: String,
        neighborhood: String,
        username: String,
        password: String,
        latitude: Double? = null,
        longitude: Double? = null
    ): AuthUser {
        val cleanName = fullName.trim()
        val cleanPhone = phone.trim()
        val cleanAddress = address.trim()
        val cleanNeighborhood = neighborhood.trim()
        val cleanUser = username.trim().lowercase()
        if (cleanName.length < 3) {
            throw DomainValidationException("Ingrese su nombre completo (mínimo 3 caracteres).")
        }
        if (cleanPhone.length < 7) {
            throw DomainValidationException("Ingrese un teléfono o WhatsApp de contacto válido.")
        }
        if (cleanAddress.length < 5) {
            throw DomainValidationException("Ingrese la dirección de entrega.")
        }
        if (!Regex("^[a-zA-Z0-9_.-]{3,32}$").matches(cleanUser)) {
            throw DomainValidationException("Usuario inválido (3-32 caracteres alfanuméricos, _, . o -).")
        }
        if (password.length < 8) {
            throw DomainValidationException("La contraseña debe tener al menos 8 caracteres.")
        }
        if (coreDao.getUserByUsername(cleanUser) != null) {
            throw DomainValidationException("El usuario '$cleanUser' ya está registrado. Intente con otro.")
        }
        val now = ColombiaTime.nowTimestamp()
        val entity = UserEntity(
            username = cleanUser,
            fullName = cleanName,
            passwordHash = SecurityUtils.hashPassword(password),
            role = UserRole.CLIENTE.key,
            permissionsJson = "[]",
            active = 1,
            createdAt = now
        )
        val userId = db.withTransaction {
            val id = coreDao.insertUser(entity)
            val customerId = clientDao.insertCustomer(
                CustomerEntity(
                    fullName = cleanName,
                    phone = cleanPhone,
                    address = cleanAddress,
                    neighborhood = cleanNeighborhood,
                    notes = "Auto-registro desde app",
                    latitude = latitude,
                    longitude = longitude,
                    active = 1,
                    linkedUserId = id,
                    createdAt = now
                )
            )
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = id,
                    userName = cleanName,
                    userRole = UserRole.CLIENTE.key,
                    actionType = "registro_cliente",
                    entityType = "customers",
                    entityId = customerId.toString(),
                    summary = "Nuevo cliente registrado desde app: $cleanName ($cleanUser)",
                    amountCop = null,
                    businessDate = ColombiaTime.today(),
                    createdAt = now
                )
            )
            id
        }
        return entity.copy(id = userId).toAuthUser()
    }

    suspend fun changeOwnPassword(userId: Long, currentPassword: String, newPassword: String) {
        if (newPassword.length < 8) {
            throw DomainValidationException("La nueva contraseña debe tener mínimo 8 caracteres.")
        }
        val entity = coreDao.getUserById(userId)
            ?: throw DomainValidationException("Usuario no encontrado.")
        if (!SecurityUtils.verifyPassword(currentPassword, entity.passwordHash)) {
            throw DomainValidationException("La contraseña actual no coincide.")
        }
        coreDao.updateUser(entity.copy(passwordHash = SecurityUtils.hashPassword(newPassword)))
    }

    suspend fun listUsers(actor: AuthUser): List<UserAdminDto> {
        requireJefe(actor)
        return coreDao.getAllUsers().map { it.toAdminDto() }
    }

    suspend fun createUser(
        actor: AuthUser,
        fullName: String,
        username: String,
        password: String,
        role: UserRole,
        permissions: Set<PermissionKey>?,
        linkDriverId: Long? = null,
        createDriverProfile: Boolean = false,
        driverDoc: String = "",
        driverPhone: String = "",
        driverPlate: String = "",
        driverMotoRate: Long? = null,
        clientPhone: String = "",
        clientAddress: String = "",
        clientNeighborhood: String = ""
    ): Long {
        requireJefe(actor)
        val cleanName = fullName.trim()
        val cleanUser = username.trim().lowercase()
        if (cleanName.length < 3) {
            throw DomainValidationException("Ingrese el nombre completo del usuario.")
        }
        if (!Regex("^[a-zA-Z0-9_.-]{3,32}$").matches(cleanUser)) {
            throw DomainValidationException("Usuario inválido (3-32 caracteres).")
        }
        if (password.length < 8) {
            throw DomainValidationException("La contraseña debe tener mínimo 8 caracteres.")
        }
        if (coreDao.getUserByUsername(cleanUser) != null) {
            throw DomainValidationException("El nombre de usuario '$cleanUser' ya existe.")
        }
        val linkedExistingDriver = if (role == UserRole.DOMICILIARIO && linkDriverId != null) {
            deliveryDao.getDriverById(linkDriverId)?.also { existingDriver ->
                if (existingDriver.linkedUserId != null) {
                    throw DomainValidationException("Este domiciliario ya tiene una cuenta de acceso vinculada.")
                }
            } ?: throw DomainValidationException("Domiciliario seleccionado no encontrado.")
        } else null
        val effectivePerms = permissions ?: ROLE_DEFAULT_PERMISSIONS[role].orEmpty()
        val initialActive = linkedExistingDriver?.active ?: 1
        val now = ColombiaTime.nowTimestamp()
        return db.withTransaction {
            val id = coreDao.insertUser(
                UserEntity(
                    username = cleanUser,
                    fullName = cleanName,
                    passwordHash = SecurityUtils.hashPassword(password),
                    role = role.key,
                    permissionsJson = permissionsToJson(effectivePerms),
                    active = initialActive,
                    createdAt = now
                )
            )
            if (role == UserRole.DOMICILIARIO) {
                if (linkedExistingDriver != null) {
                    deliveryDao.updateDriver(linkedExistingDriver.copy(linkedUserId = id))
                } else if (createDriverProfile) {
                    deliveryDao.insertDriver(
                        DriverEntity(
                            fullName = cleanName,
                            documentNumber = driverDoc.trim(),
                            phone = driverPhone.trim(),
                            vehiclePlate = driverPlate.trim().uppercase(),
                            motoRentalRate = driverMotoRate,
                            active = 1,
                            linkedUserId = id,
                            createdAt = now
                        )
                    )
                }
            } else if (role == UserRole.CLIENTE) {
                clientDao.insertCustomer(
                    CustomerEntity(
                        fullName = cleanName,
                        phone = clientPhone.trim(),
                        address = clientAddress.trim(),
                        neighborhood = clientNeighborhood.trim(),
                        notes = "Cuenta creada por ${actor.fullName}",
                        active = 1,
                        linkedUserId = id,
                        createdAt = now
                    )
                )
            }
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "crear_usuario",
                    entityType = "users",
                    entityId = id.toString(),
                    summary = "Usuario creado: $cleanName ($cleanUser) - Rol: ${role.label}",
                    amountCop = null,
                    businessDate = ColombiaTime.today(),
                    createdAt = now
                )
            )
            id
        }
    }

    suspend fun updateUser(
        actor: AuthUser,
        targetId: Long,
        fullName: String?,
        role: UserRole?,
        permissions: Set<PermissionKey>?,
        active: Boolean?,
        newPassword: String?,
        username: String? = null,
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
        requireJefe(actor)
        val existing = coreDao.getUserById(targetId)
            ?: throw DomainValidationException("Usuario no encontrado.")
        val existingRole = UserRole.fromKey(existing.role)
        val updatedName = if (fullName != null) {
            val trimmed = fullName.trim()
            if (trimmed.length < 3) throw DomainValidationException("El nombre debe tener al menos 3 caracteres.")
            trimmed
        } else {
            existing.fullName
        }
        val updatedUsername = if (username != null) {
            val cleanUser = username.trim().lowercase()
            if (!Regex("^[a-zA-Z0-9_.-]{3,32}$").matches(cleanUser)) {
                throw DomainValidationException("Usuario inválido (3-32 caracteres alfanuméricos, _, . o -).")
            }
            val taken = coreDao.getUserByUsername(cleanUser)
            if (taken != null && taken.id != existing.id) {
                throw DomainValidationException("El usuario '$cleanUser' ya está en uso.")
            }
            cleanUser
        } else {
            existing.username
        }
        val updatedRole = role ?: existingRole
        if (existing.id == actor.id && updatedRole != UserRole.JEFE) {
            throw DomainValidationException("No puede cambiar el rol de su propia cuenta de Jefe.")
        }
        val updatedPerms = when {
            permissions != null -> permissions
            role != null && role != existingRole -> ROLE_DEFAULT_PERMISSIONS[updatedRole].orEmpty()
            else -> parsePermissions(existing.permissionsJson)
        }
        val updatedActive = if (active == null) existing.active else if (active) 1 else 0
        if (existing.id == actor.id && updatedActive == 0) {
            throw DomainValidationException("No puede desactivar su propia cuenta de Jefe.")
        }
        val updatedHash = if (!newPassword.isNullOrBlank()) {
            if (newPassword.length < 8) {
                throw DomainValidationException("La contraseña debe tener mínimo 8 caracteres.")
            }
            SecurityUtils.hashPassword(newPassword)
        } else {
            existing.passwordHash
        }
        val now = ColombiaTime.nowTimestamp()
        db.withTransaction {
            coreDao.updateUser(
                existing.copy(
                    username = updatedUsername,
                    fullName = updatedName,
                    role = updatedRole.key,
                    permissionsJson = permissionsToJson(updatedPerms),
                    active = updatedActive,
                    passwordHash = updatedHash
                )
            )
            deliveryDao.getDriverByLinkedUserId(targetId)?.let { drv ->
                deliveryDao.updateDriver(
                    drv.copy(
                        fullName = updatedName,
                        documentNumber = driverDoc?.trim() ?: drv.documentNumber,
                        phone = driverPhone?.trim() ?: drv.phone,
                        vehiclePlate = driverPlate?.trim()?.uppercase() ?: drv.vehiclePlate,
                        motoRentalRate = if (updateDriverMotoRate) driverMotoRate else drv.motoRentalRate,
                        active = updatedActive
                    )
                )
            }
            clientDao.getCustomerByLinkedUserId(targetId)?.let { cust ->
                clientDao.updateCustomer(
                    cust.copy(
                        fullName = updatedName,
                        phone = clientPhone?.trim() ?: cust.phone,
                        address = clientAddress?.trim() ?: cust.address,
                        neighborhood = clientNeighborhood?.trim() ?: cust.neighborhood,
                        notes = clientNotes?.trim() ?: cust.notes,
                        active = updatedActive
                    )
                )
            }
            financeDao.getEmployeeAnyStatusByLinkedUserId(targetId)?.let { emp ->
                financeDao.updateEmployee(
                    emp.copy(
                        fullName = updatedName,
                        position = employeePosition?.trim()?.ifBlank { emp.position } ?: emp.position,
                        phone = employeePhone?.trim() ?: emp.phone,
                        monthlySalary = employeeSalary?.takeIf { it > 0L } ?: emp.monthlySalary,
                        active = updatedActive
                    )
                )
            }
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "actualizar_usuario",
                    entityType = "users",
                    entityId = targetId.toString(),
                    summary = "Usuario actualizado: $updatedName (@$updatedUsername)",
                    amountCop = null,
                    businessDate = ColombiaTime.today(),
                    createdAt = now
                )
            )
        }
    }

    suspend fun deleteUserAccount(actor: AuthUser, targetId: Long) {
        requireJefe(actor)
        if (actor.id == targetId) {
            throw DomainValidationException("No puede eliminar su propia cuenta en sesión.")
        }
        val existing = coreDao.getUserById(targetId)
            ?: throw DomainValidationException("Cuenta de usuario no encontrada.")
        if (UserRole.fromKey(existing.role) == UserRole.JEFE) {
            val activeJefes = coreDao.getAllUsers().count {
                it.id != targetId && it.role == UserRole.JEFE.key && it.active == 1
            }
            if (activeJefes == 0) {
                throw DomainValidationException("Debe existir al menos otra cuenta de Jefe activa en el sistema.")
            }
        }
        val now = ColombiaTime.nowTimestamp()
        db.withTransaction {
            coreDao.deleteResetTokensForUser(targetId)
            coreDao.deleteUserById(targetId)

            deliveryDao.getDriverByLinkedUserId(targetId)?.let { drv ->
                val hasHistory = deliveryDao.countAllDispatchesByDriver(drv.id) > 0 ||
                    deliveryDao.countAllContractsByDriver(drv.id) > 0 ||
                    deliveryDao.countAllSettlementsByDriver(drv.id) > 0
                if (hasHistory) {
                    deliveryDao.updateDriver(drv.copy(linkedUserId = null, active = 0))
                } else {
                    deliveryDao.deleteDriverById(drv.id)
                }
            }

            financeDao.getEmployeeAnyStatusByLinkedUserId(targetId)?.let { emp ->
                val hasHistory = financeDao.countAdvancesForEmployee(emp.id) > 0 ||
                    financeDao.countSalaryPaymentsForEmployee(emp.id) > 0
                if (hasHistory) {
                    financeDao.updateEmployee(emp.copy(linkedUserId = null, active = 0))
                } else {
                    financeDao.deleteEmployeeById(emp.id)
                }
            }

            clientDao.getCustomerByLinkedUserId(targetId)?.let { cust ->
                val hasOrders = clientDao.getOrdersForCustomer(cust.id).isNotEmpty()
                if (hasOrders) {
                    clientDao.updateCustomer(cust.copy(linkedUserId = null, active = 0))
                } else {
                    clientDao.deleteCustomerById(cust.id)
                }
            }

            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "eliminar_usuario",
                    entityType = "users",
                    entityId = targetId.toString(),
                    summary = "Cuenta eliminada: ${existing.fullName} (@${existing.username}, ${UserRole.fromKey(existing.role).label})",
                    amountCop = null,
                    businessDate = ColombiaTime.today(),
                    createdAt = now
                )
            )
        }
    }

    suspend fun generateRecoveryToken(actor: AuthUser, targetUserId: Long): PasswordResetTokenDto {
        requireJefe(actor)
        val target = coreDao.getUserById(targetUserId)
            ?: throw DomainValidationException("Usuario no encontrado.")
        val rawToken = SecurityUtils.generateRecoveryToken()
        val tokenHash = SecurityUtils.hashToken(rawToken)
        val now = ColombiaTime.nowTimestamp()
        val expiresAt = ColombiaTime.expiresInMinutes(15)
        db.withTransaction {
            coreDao.insertResetToken(
                userId = target.id,
                tokenHash = tokenHash,
                expiresAt = expiresAt,
                createdBy = actor.id,
                createdAt = now
            )
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = actor.id,
                    userName = actor.fullName,
                    userRole = actor.role.key,
                    actionType = "generar_token_recuperacion",
                    entityType = "users",
                    entityId = target.id.toString(),
                    summary = "Código de recuperación generado para ${target.username} (vigencia 15 min)",
                    amountCop = null,
                    businessDate = ColombiaTime.today(),
                    createdAt = now
                )
            )
        }
        return PasswordResetTokenDto(
            token = rawToken,
            username = target.username,
            fullName = target.fullName,
            expiresAt = expiresAt
        )
    }

    suspend fun resetPasswordWithToken(token: String, newPassword: String) {
        val cleanToken = token.trim()
        if (cleanToken.length < 6) {
            throw DomainValidationException("Ingrese un código de recuperación válido.")
        }
        if (newPassword.length < 8) {
            throw DomainValidationException("La nueva contraseña debe tener mínimo 8 caracteres.")
        }
        val tokenRow = coreDao.getResetTokenByHash(SecurityUtils.hashToken(cleanToken))
            ?: throw DomainValidationException("Código de recuperación inválido.")
        if (tokenRow.usedAt != null) {
            throw DomainValidationException("Este código de recuperación ya fue utilizado.")
        }
        if (ColombiaTime.isExpired(tokenRow.expiresAt)) {
            throw DomainValidationException("El código de recuperación ha expirado (vigencia de 15 minutos).")
        }
        val user = coreDao.getUserById(tokenRow.userId)
            ?: throw DomainValidationException("Usuario asociado no encontrado.")
        val now = ColombiaTime.nowTimestamp()
        db.withTransaction {
            coreDao.updateUser(user.copy(passwordHash = SecurityUtils.hashPassword(newPassword)))
            coreDao.markResetTokenUsed(tokenRow.id, now)
            coreDao.insertActivityLog(
                ActivityLogEntity(
                    userId = user.id,
                    userName = user.fullName,
                    userRole = user.role,
                    actionType = "recuperar_contrasena",
                    entityType = "users",
                    entityId = user.id.toString(),
                    summary = "Contraseña restablecida mediante código de recuperación para ${user.username}",
                    amountCop = null,
                    businessDate = ColombiaTime.today(),
                    createdAt = now
                )
            )
        }
    }

    private fun requireJefe(actor: AuthUser) {
        if (actor.role != UserRole.JEFE) {
            throw DomainValidationException("Esta acción es exclusiva del Jefe.")
        }
    }

    private fun UserEntity.toAuthUser(): AuthUser = AuthUser(
        id = id,
        username = username,
        fullName = fullName,
        role = UserRole.fromKey(role),
        permissions = parsePermissions(permissionsJson),
        active = active == 1
    )

    private fun UserEntity.toAdminDto(): UserAdminDto = UserAdminDto(
        id = id,
        username = username,
        fullName = fullName,
        role = UserRole.fromKey(role),
        permissions = parsePermissions(permissionsJson),
        active = active == 1,
        createdAt = createdAt
    )

    private fun permissionsToJson(perms: Set<PermissionKey>): String {
        val arr = JSONArray()
        perms.forEach { arr.put(it.key) }
        return arr.toString()
    }

    private fun parsePermissions(json: String): Set<PermissionKey> = runCatching {
        val arr = JSONArray(json)
        buildSet {
            for (i in 0 until arr.length()) {
                PermissionKey.fromKey(arr.optString(i))?.let { add(it) }
            }
        }
    }.getOrDefault(emptySet())
}
