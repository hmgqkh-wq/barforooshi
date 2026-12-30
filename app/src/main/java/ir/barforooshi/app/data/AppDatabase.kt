package ir.barforooshi.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PersonEntity::class, CargoFileEntity::class, CargoItemEntity::class, InventoryMovementEntity::class,
        SaleEntity::class, SaleReturnEntity::class, JournalEntryEntity::class,
        JournalLineEntity::class, AccountEntity::class, AuditLogEntity::class,
        WeighingEntity::class, PurchaseCostEntity::class, FreightChargeEntity::class, PurchaseRecordEntity::class, ItemPurchaseRecordEntity::class, OwnerAdvanceEntity::class, SettlementEntity::class, MoneyTransactionEntity::class, CheckEntity::class, PersonRoleEntity::class, BankAccountEntity::class, ExpenseRecordEntity::class,
        ShareholderProfileEntity::class, ShareholderTransactionEntity::class, CargoAttachmentEntity::class, OperationalSettingEntity::class
    ],
    version = 11,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun personDao(): PersonDao
    abstract fun cargoDao(): CargoDao
    abstract fun saleDao(): SaleDao
    abstract fun operationsDao(): OperationsDao
    abstract fun financialReportsDao(): FinancialReportsDao
    abstract fun extendedFinanceDao(): ExtendedFinanceDao

    companion object {
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS owner_advances (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, cargoFileId INTEGER NOT NULL, amountRial INTEGER NOT NULL, paymentAccountCode TEXT NOT NULL, note TEXT NOT NULL, createdAt INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_owner_advances_cargoFileId ON owner_advances(cargoFileId)")
                db.execSQL("CREATE TABLE IF NOT EXISTS settlements (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, cargoFileId INTEGER NOT NULL, grossSalesRial INTEGER NOT NULL, returnedSalesRial INTEGER NOT NULL, commissionBaseRial INTEGER NOT NULL, commissionRial INTEGER NOT NULL, destinationFreightRial INTEGER NOT NULL, otherDeductionsRial INTEGER NOT NULL, advancesRial INTEGER NOT NULL, payableRial INTEGER NOT NULL, deductionNote TEXT NOT NULL, status TEXT NOT NULL, createdAt INTEGER NOT NULL)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_settlements_cargoFileId ON settlements(cargoFileId)")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS money_transactions (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, transactionType TEXT NOT NULL, cargoFileId INTEGER, personId INTEGER NOT NULL, amountRial INTEGER NOT NULL, accountCode TEXT NOT NULL, note TEXT NOT NULL, createdAt INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_money_transactions_cargoFileId ON money_transactions(cargoFileId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_money_transactions_personId ON money_transactions(personId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_money_transactions_transactionType ON money_transactions(transactionType)")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""CREATE TABLE IF NOT EXISTS checks (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, side TEXT NOT NULL,
                    checkNumber TEXT NOT NULL, bankName TEXT NOT NULL, branchName TEXT NOT NULL,
                    personId INTEGER NOT NULL, amountRial INTEGER NOT NULL, dueDateJalali TEXT NOT NULL,
                    status TEXT NOT NULL, cashAccountCode TEXT NOT NULL, note TEXT NOT NULL,
                    createdAt INTEGER NOT NULL, clearedAt INTEGER)""")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_checks_checkNumber ON checks(checkNumber)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_checks_status ON checks(status)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_checks_side ON checks(side)")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE journal_lines ADD COLUMN personId INTEGER")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_journal_lines_personId ON journal_lines(personId)")
                db.execSQL("CREATE TABLE IF NOT EXISTS accounts (code TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, accountType TEXT NOT NULL, normalSide TEXT NOT NULL, parentCode TEXT, level INTEGER NOT NULL, isActive INTEGER NOT NULL)")
                seedAccounts(db)
                // اتصال اسناد دریافت/پرداخت قدیمی به شخص؛ سایر اسناد فاقد تفصیل تاریخی می‌مانند.
                db.execSQL("UPDATE journal_lines SET personId=(SELECT mt.personId FROM journal_entries je JOIN money_transactions mt ON mt.id=je.sourceId WHERE je.id=journal_lines.entryId AND ((je.sourceType='BUYER_RECEIPT' AND journal_lines.accountCode='1101') OR (je.sourceType='OWNER_PAYMENT' AND journal_lines.accountCode='2201')) LIMIT 1) WHERE personId IS NULL AND accountCode IN ('1101','2201')")
                db.execSQL("UPDATE journal_lines SET personId=(SELECT s.buyerPersonId FROM journal_entries je JOIN sales s ON s.id=je.sourceId WHERE je.id=journal_lines.entryId AND je.sourceType='SALE' LIMIT 1) WHERE personId IS NULL AND accountCode='1101'")
                db.execSQL("UPDATE journal_lines SET personId=(SELECT c.ownerPersonId FROM journal_entries je JOIN sales s ON s.id=je.sourceId JOIN cargo_files c ON c.id=s.cargoFileId WHERE je.id=journal_lines.entryId AND je.sourceType='SALE' AND c.arrangement='COMMISSION' LIMIT 1) WHERE personId IS NULL AND accountCode='2201'")
                db.execSQL("UPDATE journal_lines SET personId=(SELECT c.personId FROM journal_entries je JOIN checks c ON c.id=je.sourceId WHERE je.id=journal_lines.entryId AND je.sourceType IN ('CHECK_REGISTER','CHECK_BOUNCE') LIMIT 1) WHERE personId IS NULL AND accountCode IN ('1101','2101')")
                db.execSQL("UPDATE journal_lines SET personId=(SELECT c.ownerPersonId FROM journal_entries je JOIN owner_advances oa ON oa.id=je.sourceId JOIN cargo_files c ON c.id=oa.cargoFileId WHERE je.id=journal_lines.entryId AND je.sourceType='OWNER_ADVANCE' LIMIT 1) WHERE personId IS NULL AND accountCode='2201'")
                db.execSQL("UPDATE journal_lines SET personId=(SELECT c.ownerPersonId FROM journal_entries je JOIN settlements st ON st.id=je.sourceId JOIN cargo_files c ON c.id=st.cargoFileId WHERE je.id=journal_lines.entryId AND je.sourceType='OWNER_SETTLEMENT' LIMIT 1) WHERE personId IS NULL AND accountCode='2201'")
                db.execSQL("UPDATE journal_lines SET personId=(SELECT s.buyerPersonId FROM journal_entries je JOIN sales s ON s.id=je.sourceId WHERE je.id=journal_lines.entryId AND je.sourceType='SALE_RETURN' LIMIT 1) WHERE personId IS NULL AND accountCode='1101'")
                db.execSQL("UPDATE journal_lines SET personId=(SELECT c.ownerPersonId FROM journal_entries je JOIN sales s ON s.id=je.sourceId JOIN cargo_files c ON c.id=s.cargoFileId WHERE je.id=journal_lines.entryId AND je.sourceType='SALE_RETURN' AND c.arrangement='COMMISSION' LIMIT 1) WHERE personId IS NULL AND accountCode='2201'")
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS cargo_items (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, cargoFileId INTEGER NOT NULL, itemName TEXT NOT NULL, variety TEXT NOT NULL, packageType TEXT NOT NULL, note TEXT NOT NULL, sortOrder INTEGER NOT NULL, createdAt INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_cargo_items_cargoFileId ON cargo_items(cargoFileId)")
                // برای هر پرونده قدیمی یک ردیف پیش‌فرض می‌سازیم تا داده قبلی از دست نرود.
                db.execSQL("INSERT INTO cargo_items(cargoFileId,itemName,variety,packageType,note,sortOrder,createdAt) SELECT id,cargoTitle,'','','ردیف انتقال‌یافته از نسخه قبلی',0,createdAt FROM cargo_files")
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE inventory_movements ADD COLUMN itemId INTEGER")
                db.execSQL("ALTER TABLE sales ADD COLUMN itemId INTEGER")
                db.execSQL("ALTER TABLE weighings ADD COLUMN itemId INTEGER")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_inventory_movements_itemId ON inventory_movements(itemId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sales_itemId ON sales(itemId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_weighings_itemId ON weighings(itemId)")
                // سوابق قدیمی هر پرونده به اولین ردیف کالای منتقل‌شده متصل می‌شوند.
                db.execSQL("UPDATE inventory_movements SET itemId=(SELECT ci.id FROM cargo_items ci WHERE ci.cargoFileId=inventory_movements.cargoFileId ORDER BY ci.sortOrder,ci.id LIMIT 1)")
                db.execSQL("UPDATE sales SET itemId=(SELECT ci.id FROM cargo_items ci WHERE ci.cargoFileId=sales.cargoFileId ORDER BY ci.sortOrder,ci.id LIMIT 1)")
                db.execSQL("UPDATE weighings SET itemId=(SELECT ci.id FROM cargo_items ci WHERE ci.cargoFileId=weighings.cargoFileId ORDER BY ci.sortOrder,ci.id LIMIT 1)")
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS item_purchase_records (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, cargoFileId INTEGER NOT NULL, itemId INTEGER NOT NULL, purchasedWeightGrams INTEGER NOT NULL, unitPriceRialPerKg INTEGER NOT NULL, unloadingCostRial INTEGER NOT NULL, goodsAmountRial INTEGER NOT NULL, totalCostRial INTEGER NOT NULL, createdAt INTEGER NOT NULL)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_item_purchase_records_itemId ON item_purchase_records(itemId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_item_purchase_records_cargoFileId ON item_purchase_records(cargoFileId)")
                // خریدهای قدیمی به اولین ردیف کالای همان پرونده منتقل می‌شوند.
                db.execSQL("INSERT INTO item_purchase_records(cargoFileId,itemId,purchasedWeightGrams,unitPriceRialPerKg,unloadingCostRial,goodsAmountRial,totalCostRial,createdAt) SELECT p.cargoFileId,(SELECT ci.id FROM cargo_items ci WHERE ci.cargoFileId=p.cargoFileId ORDER BY ci.sortOrder,ci.id LIMIT 1),p.purchasedWeightGrams,p.unitPriceRialPerKg,p.unloadingCostRial,p.goodsAmountRial,p.totalCostRial,p.createdAt FROM purchase_records p WHERE EXISTS(SELECT 1 FROM cargo_items ci WHERE ci.cargoFileId=p.cargoFileId)")
            }
        }

        private fun seedAccounts(db: SupportSQLiteDatabase) {
            val rows = listOf(
                arrayOf("1000","دارایی‌های جاری","ASSET","DEBIT",null,"1"),
                arrayOf("1001","صندوق نقدی","ASSET","DEBIT","1000","2"),
                arrayOf("1002","بانک","ASSET","DEBIT","1000","2"),
                arrayOf("1100","حساب‌های دریافتنی و اسناد","ASSET","DEBIT","1000","2"),
                arrayOf("1101","حساب‌های دریافتنی اشخاص","ASSET","DEBIT","1100","3"),
                arrayOf("1102","چک‌های دریافتنی","ASSET","DEBIT","1100","3"),
                arrayOf("1301","موجودی کالا","ASSET","DEBIT","1000","2"),
                arrayOf("2000","بدهی‌های جاری","LIABILITY","CREDIT",null,"1"),
                arrayOf("2101","بستانکاران","LIABILITY","CREDIT","2000","2"),
                arrayOf("2201","بدهی به صاحبان بار","LIABILITY","CREDIT","2000","2"),
                arrayOf("2202","چک‌های پرداختنی","LIABILITY","CREDIT","2000","2"),
                arrayOf("4000","درآمدها","REVENUE","CREDIT",null,"1"),
                arrayOf("4101","فروش کالا","REVENUE","CREDIT","4000","2"),
                arrayOf("4190","برگشت از فروش","REVENUE","DEBIT","4000","2"),
                arrayOf("4201","درآمد حق‌العمل","REVENUE","CREDIT","4000","2"),
                arrayOf("4202","بازیافت کسورات/هزینه‌ها - نیازمند بازبینی","REVENUE","CREDIT","4000","2"),
                arrayOf("5000","هزینه‌ها و بهای تمام‌شده","EXPENSE","DEBIT",null,"1"),
                arrayOf("5101","بهای تمام‌شده کالای فروش‌رفته","EXPENSE","DEBIT","5000","2"),
                arrayOf("5202","هزینه کرایه مقصد","EXPENSE","DEBIT","5000","2"),
                arrayOf("5300","سایر هزینه‌های عملیاتی","EXPENSE","DEBIT","5000","2"),
                arrayOf("3000","حقوق مالکانه و سرمایه","EQUITY","CREDIT",null,"1"),
                arrayOf("3101","سرمایه شرکا","EQUITY","CREDIT","3000","2"),
                arrayOf("3102","برداشت شرکا","EQUITY","DEBIT","3000","2")
            )
            val stmt = db.compileStatement("INSERT OR IGNORE INTO accounts(code,title,accountType,normalSide,parentCode,level,isActive) VALUES(?,?,?,?,?,?,1)")
            rows.forEach { a ->
                stmt.clearBindings(); stmt.bindString(1,a[0]!!); stmt.bindString(2,a[1]!!); stmt.bindString(3,a[2]!!); stmt.bindString(4,a[3]!!)
                if (a[4] == null) stmt.bindNull(5) else stmt.bindString(5,a[4]!!)
                stmt.bindLong(6,a[5]!!.toLong()); stmt.executeInsert()
            }
        }

        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS person_roles (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, personId INTEGER NOT NULL, role TEXT NOT NULL, address TEXT NOT NULL, nationalId TEXT NOT NULL, bankInfo TEXT NOT NULL, creditLimitRial INTEGER NOT NULL, dueDays INTEGER NOT NULL, createdAt INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_person_roles_personId ON person_roles(personId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_person_roles_role ON person_roles(role)")
                db.execSQL("CREATE TABLE IF NOT EXISTS bank_accounts (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, bankName TEXT NOT NULL, accountOwner TEXT NOT NULL, accountNumber TEXT NOT NULL, iban TEXT NOT NULL, ledgerAccountCode TEXT NOT NULL, isActive INTEGER NOT NULL, createdAt INTEGER NOT NULL)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_bank_accounts_accountNumber ON bank_accounts(accountNumber)")
                db.execSQL("CREATE TABLE IF NOT EXISTS expense_records (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, expenseGroup TEXT NOT NULL, title TEXT NOT NULL, amountRial INTEGER NOT NULL, personId INTEGER, cargoFileId INTEGER, paymentAccountCode TEXT NOT NULL, referenceNumber TEXT NOT NULL, note TEXT NOT NULL, createdAt INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_expense_records_personId ON expense_records(personId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_expense_records_cargoFileId ON expense_records(cargoFileId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_expense_records_createdAt ON expense_records(createdAt)")
                db.execSQL("CREATE TABLE IF NOT EXISTS shareholder_profiles (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, personId INTEGER NOT NULL, capitalShareBasisPoints INTEGER NOT NULL, profitShareBasisPoints INTEGER NOT NULL, effectiveFrom INTEGER NOT NULL, note TEXT NOT NULL)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_shareholder_profiles_personId ON shareholder_profiles(personId)")
                db.execSQL("CREATE TABLE IF NOT EXISTS shareholder_transactions (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, personId INTEGER NOT NULL, transactionType TEXT NOT NULL, amountRial INTEGER NOT NULL, accountCode TEXT NOT NULL, referenceNumber TEXT NOT NULL, note TEXT NOT NULL, createdAt INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_shareholder_transactions_personId ON shareholder_transactions(personId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_shareholder_transactions_createdAt ON shareholder_transactions(createdAt)")
                db.execSQL("CREATE TABLE IF NOT EXISTS cargo_attachments (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, cargoFileId INTEGER NOT NULL, displayName TEXT NOT NULL, mimeType TEXT NOT NULL, contentUri TEXT NOT NULL, note TEXT NOT NULL, createdAt INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_cargo_attachments_cargoFileId ON cargo_attachments(cargoFileId)")
                db.execSQL("CREATE TABLE IF NOT EXISTS operational_settings (settingKey TEXT NOT NULL PRIMARY KEY, settingValue TEXT NOT NULL, updatedAt INTEGER NOT NULL)")
                db.execSQL("INSERT OR IGNORE INTO accounts(code,title,accountType,normalSide,parentCode,level,isActive) VALUES ('5300','سایر هزینه‌های عملیاتی','EXPENSE','DEBIT','5000',2,1)")
                db.execSQL("INSERT OR IGNORE INTO accounts(code,title,accountType,normalSide,parentCode,level,isActive) VALUES ('3000','حقوق مالکانه و سرمایه','EQUITY','CREDIT',NULL,1,1)")
                db.execSQL("INSERT OR IGNORE INTO accounts(code,title,accountType,normalSide,parentCode,level,isActive) VALUES ('3101','سرمایه شرکا','EQUITY','CREDIT','3000',2,1)")
                db.execSQL("INSERT OR IGNORE INTO accounts(code,title,accountType,normalSide,parentCode,level,isActive) VALUES ('3102','برداشت شرکا','EQUITY','DEBIT','3000',2,1)")
            }
        }

        @Volatile private var INSTANCE: AppDatabase? = null
        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "barforooshi.db"
                ).addMigrations(MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11)
                    .addCallback(object : RoomDatabase.Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) { seedAccounts(db) }
                    }).build().also { INSTANCE = it }
            }

        /** Flushes Room's WAL before a consistent file-level backup. */
        fun checkpointForBackup() {
            INSTANCE?.query("PRAGMA wal_checkpoint(FULL)", null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    check(cursor.getInt(0) == 0) {
                        "پایگاه داده در حال استفاده است؛ تهیه پشتیبان کامل نشد. کمی بعد دوباره تلاش کنید."
                    }
                }
            }
        }

        /** Closes Room before a validated backup replaces the database file. */
        fun closeForRestore() {
            synchronized(this) {
                INSTANCE?.close()
                INSTANCE = null
            }
        }
    }
}
