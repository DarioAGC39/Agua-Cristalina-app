package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.util.ColombiaTime

@Database(
    entities = [
        AppConfigEntity::class,
        UserEntity::class,
        PasswordResetTokenEntity::class,
        ProductEntity::class,
        PriceHistoryEntity::class,
        InventoryEntryEntity::class,
        PhysicalCountEntity::class,
        InventoryMovementEntity::class,
        DirectSaleEntity::class,
        DriverEntity::class,
        DeliveryDispatchEntity::class,
        DeliveryReturnEntity::class,
        PartnerCompanyEntity::class,
        PartnerCompanyTariffEntity::class,
        DriverContractEntity::class,
        DriverContractItemEntity::class,
        DriverSettlementEntity::class,
        CashSessionEntity::class,
        CashMovementEntity::class,
        PurchaseEntity::class,
        ExpenseEntity::class,
        EmployeeEntity::class,
        SalaryAdvanceEntity::class,
        SalaryPaymentEntity::class,
        MaterialsDailyEntity::class,
        ChemicalStatusEntity::class,
        SupplyRequestEntity::class,
        DailyClosingEntity::class,
        ClosingCorrectionEntity::class,
        ActivityLogEntity::class,
        CustomerEntity::class,
        ClientOrderEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun coreDao(): CoreDao
    abstract fun deliveryDao(): DeliveryDao
    abstract fun financeDao(): FinanceDao
    abstract fun clientDao(): ClientDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `customers` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `full_name` TEXT NOT NULL,
                        `phone` TEXT NOT NULL,
                        `address` TEXT NOT NULL,
                        `neighborhood` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `active` INTEGER NOT NULL,
                        `linked_user_id` INTEGER,
                        `created_at` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `client_orders` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `customer_id` INTEGER NOT NULL,
                        `business_date` TEXT NOT NULL,
                        `botellon_exchange_qty` INTEGER NOT NULL,
                        `botellon_new_qty` INTEGER NOT NULL,
                        `hielo_qty` INTEGER NOT NULL,
                        `paca_qty` INTEGER NOT NULL,
                        `bolsa_6l_qty` INTEGER NOT NULL,
                        `total_amount` INTEGER NOT NULL,
                        `delivery_address` TEXT NOT NULL,
                        `contact_phone` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `assigned_driver_id` INTEGER,
                        `assigned_driver_name` TEXT,
                        `notes` TEXT NOT NULL,
                        `created_at` TEXT NOT NULL,
                        `updated_at` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `customers` ADD COLUMN `latitude` REAL")
                db.execSQL("ALTER TABLE `customers` ADD COLUMN `longitude` REAL")
                db.execSQL("ALTER TABLE `client_orders` ADD COLUMN `delivery_latitude` REAL")
                db.execSQL("ALTER TABLE `client_orders` ADD COLUMN `delivery_longitude` REAL")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val now = ColombiaTime.nowTimestamp()
                db.execSQL(
                    "INSERT OR IGNORE INTO app_config (key, value, updated_at) VALUES ('botellon_delivery_surcharge', '1000', ?)",
                    arrayOf(now)
                )
                db.execSQL(
                    "UPDATE products SET preferential_price = 4000, updated_at = ? WHERE code = 'botellon_agua' AND preferential_price = 5000",
                    arrayOf(now)
                )
                db.execSQL(
                    "UPDATE price_history SET preferential_price = 4000 WHERE product_code = 'botellon_agua' AND preferential_price = 5000 AND created_by_name = 'Sistema Inicial'"
                )
                db.execSQL(
                    "UPDATE products SET public_price = 6000, updated_at = ? WHERE code = 'paca_24' AND public_price IS NULL",
                    arrayOf(now)
                )
                db.execSQL(
                    "UPDATE price_history SET public_price = 6000, notes = 'Tarifa base inicial' WHERE product_code = 'paca_24' AND public_price IS NULL AND created_by_name = 'Sistema Inicial'"
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `client_orders` ADD COLUMN `payment_confirmed` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `client_orders` ADD COLUMN `paid_amount` INTEGER")
                db.execSQL("ALTER TABLE `client_orders` ADD COLUMN `driver_profit` INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "agua_cristalina.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            seedInitialRows(db)
                        }
                    })
                    .build()
                    .also { INSTANCE = it }
            }
        }

        private fun seedInitialRows(db: SupportSQLiteDatabase) {
            val now = ColombiaTime.nowTimestamp()
            val today = ColombiaTime.today()
            db.execSQL(
                "INSERT OR IGNORE INTO app_config (key, value, updated_at) VALUES ('moto_rental_rate', '3000', ?)",
                arrayOf(now)
            )
            db.execSQL(
                "INSERT OR IGNORE INTO app_config (key, value, updated_at) VALUES ('cash_base_amount', '50000', ?)",
                arrayOf(now)
            )
            db.execSQL(
                "INSERT OR IGNORE INTO app_config (key, value, updated_at) VALUES ('botellon_delivery_surcharge', '1000', ?)",
                arrayOf(now)
            )

            // Seed 4 core products
            db.execSQL(
                "INSERT OR IGNORE INTO products (code, name, unit_label, has_commercial_inventory, current_stock, public_price, preferential_price, container_price, updated_at) VALUES ('botellon_agua', 'Botellón de Agua Potable', 'unidad', 0, 0, 5000, 4000, 18000, ?)",
                arrayOf(now)
            )
            db.execSQL(
                "INSERT OR IGNORE INTO products (code, name, unit_label, has_commercial_inventory, current_stock, public_price, preferential_price, container_price, updated_at) VALUES ('hielo_3kg', 'Bolsa de Hielo 3 kg', 'bolsa', 1, 0, 5000, 4500, NULL, ?)",
                arrayOf(now)
            )
            db.execSQL(
                "INSERT OR IGNORE INTO products (code, name, unit_label, has_commercial_inventory, current_stock, public_price, preferential_price, container_price, updated_at) VALUES ('paca_24', 'Paca de Agua (24 bolsitas)', 'paca', 1, 0, 6000, 5000, NULL, ?)",
                arrayOf(now)
            )
            db.execSQL(
                "INSERT OR IGNORE INTO products (code, name, unit_label, has_commercial_inventory, current_stock, public_price, preferential_price, container_price, updated_at) VALUES ('bolsa_6l', 'Bolsa de Agua 6 Litros', 'bolsa', 1, 0, 2000, 1700, NULL, ?)",
                arrayOf(now)
            )

            // Initial price history entries
            db.execSQL(
                "INSERT INTO price_history (product_code, public_price, preferential_price, container_price, effective_from, created_by, created_by_name, notes, created_at) VALUES ('botellon_agua', 5000, 4000, 18000, ?, NULL, 'Sistema Inicial', 'Tarifa base inicial', ?)",
                arrayOf(today, now)
            )
            db.execSQL(
                "INSERT INTO price_history (product_code, public_price, preferential_price, container_price, effective_from, created_by, created_by_name, notes, created_at) VALUES ('hielo_3kg', 5000, 4500, NULL, ?, NULL, 'Sistema Inicial', 'Tarifa base inicial', ?)",
                arrayOf(today, now)
            )
            db.execSQL(
                "INSERT INTO price_history (product_code, public_price, preferential_price, container_price, effective_from, created_by, created_by_name, notes, created_at) VALUES ('paca_24', 6000, 5000, NULL, ?, NULL, 'Sistema Inicial', 'Tarifa base inicial', ?)",
                arrayOf(today, now)
            )
            db.execSQL(
                "INSERT INTO price_history (product_code, public_price, preferential_price, container_price, effective_from, created_by, created_by_name, notes, created_at) VALUES ('bolsa_6l', 2000, 1700, NULL, ?, NULL, 'Sistema Inicial', 'Tarifa base inicial', ?)",
                arrayOf(today, now)
            )

            // Seed 3 chemical statuses
            db.execSQL(
                "INSERT OR IGNORE INTO chemical_statuses (code, name, status, updated_by, updated_by_name, notes, updated_at) VALUES ('polimero', 'Polímero', 'disponible', NULL, 'Sistema Inicial', '', ?)",
                arrayOf(now)
            )
            db.execSQL(
                "INSERT OR IGNORE INTO chemical_statuses (code, name, status, updated_by, updated_by_name, notes, updated_at) VALUES ('sulfato_aluminio', 'Sulfato de aluminio', 'disponible', NULL, 'Sistema Inicial', '', ?)",
                arrayOf(now)
            )
            db.execSQL(
                "INSERT OR IGNORE INTO chemical_statuses (code, name, status, updated_by, updated_by_name, notes, updated_at) VALUES ('dioxido_cloro', 'Dióxido de cloro', 'disponible', NULL, 'Sistema Inicial', '', ?)",
                arrayOf(now)
            )
        }
    }
}
