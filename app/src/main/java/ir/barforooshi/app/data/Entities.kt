package ir.barforooshi.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Index

/**
 * تمام مبالغ به ریال و به صورت Long ذخیره می‌شوند.
 * وزن به گرم ذخیره می‌شود تا خطای اعشاری در محاسبات رخ ندهد.
 */
@Entity(tableName = "persons", indices = [Index("name")])
data class PersonEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val mobile: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "cargo_files", indices = [Index("fileNumber", unique = true)])
data class CargoFileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fileNumber: String,
    val ownerPersonId: Long,
    val cargoTitle: String,
    val arrangement: String, // PURCHASED | COMMISSION
    val commissionMethod: String = "PERCENT", // PERCENT | MANUAL
    val commissionRateBasisPoints: Int = 0, // 500 = 5.00%
    val commissionManualRial: Long = 0,
    val initialSalesBasisRial: Long = 0,
    val createdAt: Long = System.currentTimeMillis()
)


@Entity(tableName = "cargo_items", indices = [Index("cargoFileId")])
data class CargoItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cargoFileId: Long,
    val itemName: String,
    val variety: String = "",
    val packageType: String = "",
    val note: String = "",
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "inventory_movements", indices = [Index("cargoFileId"), Index("itemId")])
data class InventoryMovementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cargoFileId: Long,
    val itemId: Long? = null,
    val movementType: String, // IN, LOSS, SALE_OUT, RETURN_IN, ADJUSTMENT
    val weightGrams: Long, // signed: positive=increase, negative=decrease
    val occurredAt: Long = System.currentTimeMillis(),
    val note: String = ""
)

@Entity(tableName = "sales", indices = [Index("saleNumber", unique = true), Index("itemId")])
data class SaleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val saleNumber: String,
    val cargoFileId: Long,
    val buyerPersonId: Long,
    val itemId: Long? = null,
    val soldWeightGrams: Long,
    val unitPriceRialPerKg: Long,
    val grossAmountRial: Long,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "sale_returns", indices = [Index("saleId")])
data class SaleReturnEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val saleId: Long,
    val returnedWeightGrams: Long,
    val returnAmountRial: Long,
    val createdAt: Long = System.currentTimeMillis(),
    val note: String = ""
)

@Entity(tableName = "journal_entries", indices = [Index("entryNumber", unique = true)])
data class JournalEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entryNumber: String,
    val sourceType: String,
    val sourceId: Long,
    val description: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "journal_lines", indices = [Index("entryId"), Index("personId")])
data class JournalLineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entryId: Long,
    val accountCode: String,
    val debitRial: Long,
    val creditRial: Long,
    val personId: Long? = null
)

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey val code: String,
    val title: String,
    val accountType: String, // ASSET | LIABILITY | EQUITY | REVENUE | EXPENSE
    val normalSide: String, // DEBIT | CREDIT
    val parentCode: String? = null,
    val level: Int = 1,
    val isActive: Boolean = true
)

data class TrialBalanceRow(
    val accountCode: String, val accountTitle: String, val accountType: String,
    val debitRial: Long, val creditRial: Long
)

data class LedgerRawRow(
    val lineId: Long, val occurredAt: Long, val entryNumber: String, val description: String,
    val debitRial: Long, val creditRial: Long
)

data class PersonLedgerRow(
    val personId: Long, val personName: String, val accountCode: String,
    val accountTitle: String, val debitRial: Long, val creditRial: Long, val occurredAt: Long,
    val entryNumber: String, val description: String
)

data class PartyBalanceRow(
    val personId: Long, val personName: String, val accountCode: String,
    val accountTitle: String, val balanceRial: Long
)

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entityType: String,
    val entityId: Long,
    val action: String,
    val detail: String,
    val createdAt: Long = System.currentTimeMillis()
)


@Entity(tableName = "weighings", indices = [Index("cargoFileId"), Index("itemId")])
data class WeighingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cargoFileId: Long,
    val itemId: Long? = null,
    val stage: String, // ORIGIN | DESTINATION
    val grossWeightGrams: Long,
    val tareWeightGrams: Long,
    val netWeightGrams: Long,
    val ticketNumber: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "purchase_costs", indices = [Index("cargoFileId")])
data class PurchaseCostEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cargoFileId: Long,
    val costType: String, // GOODS | UNLOADING
    val amountRial: Long,
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "freight_charges", indices = [Index("cargoFileId")])
data class FreightChargeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cargoFileId: Long,
    val paidAt: String, // ORIGIN | DESTINATION
    val paidBy: String, // OWNER | OUR_BUSINESS
    val amountRial: Long,
    val deductFromSettlement: Boolean,
    val createdAt: Long = System.currentTimeMillis()
)


@Entity(tableName = "purchase_records", indices = [Index("cargoFileId", unique = true)])
data class PurchaseRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cargoFileId: Long,
    val purchasedWeightGrams: Long,
    val unitPriceRialPerKg: Long,
    val unloadingCostRial: Long,
    val goodsAmountRial: Long,
    val totalCostRial: Long,
    val createdAt: Long = System.currentTimeMillis()
)


@Entity(tableName = "item_purchase_records", indices = [Index(value = ["itemId"], unique = true), Index("cargoFileId")])
data class ItemPurchaseRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cargoFileId: Long,
    val itemId: Long,
    val purchasedWeightGrams: Long,
    val unitPriceRialPerKg: Long,
    val unloadingCostRial: Long,
    val goodsAmountRial: Long,
    val totalCostRial: Long,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "owner_advances", indices = [Index("cargoFileId")])
data class OwnerAdvanceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cargoFileId: Long,
    val amountRial: Long,
    val paymentAccountCode: String = "1001",
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "settlements", indices = [Index("cargoFileId", unique = true)])
data class SettlementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cargoFileId: Long,
    val grossSalesRial: Long,
    val returnedSalesRial: Long,
    val commissionBaseRial: Long,
    val commissionRial: Long,
    val destinationFreightRial: Long,
    val otherDeductionsRial: Long,
    val advancesRial: Long,
    val payableRial: Long,
    val deductionNote: String = "",
    val status: String = "SETTLED",
    val createdAt: Long = System.currentTimeMillis()
)


@Entity(tableName = "money_transactions", indices = [Index("cargoFileId"), Index("personId"), Index("transactionType")])
data class MoneyTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val transactionType: String, // OWNER_PAYMENT | BUYER_RECEIPT
    val cargoFileId: Long? = null,
    val personId: Long,
    val amountRial: Long,
    val accountCode: String, // 1001 cash | 1002 bank
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)


@Entity(tableName = "checks", indices = [Index("checkNumber"), Index("status"), Index("side")])
data class CheckEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val side: String, // RECEIVED | ISSUED
    val checkNumber: String,
    val bankName: String,
    val branchName: String = "",
    val personId: Long,
    val amountRial: Long,
    val dueDateJalali: String,
    val status: String = "REGISTERED", // REGISTERED | CLEARED | BOUNCED | CANCELLED
    val cashAccountCode: String = "1002",
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val clearedAt: Long? = null
)

data class AccountBalanceRow(val accountCode: String, val balanceRial: Long)


data class ItemProfitRow(
    val itemId: Long, val itemName: String, val cargoFileNumber: String,
    val grossSalesRial: Long, val returnedSalesRial: Long, val costOfGoodsSoldRial: Long
)

/** اطلاعات تکمیلی شخص؛ نقش‌ها مستقل‌اند تا یک شخص چند نقش داشته باشد. */
@Entity(tableName = "person_roles", indices = [Index("personId"), Index("role")])
data class PersonRoleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val personId: Long,
    val role: String, // OWNER, BUYER, DRIVER, PARTNER, SUPPLIER
    val address: String = "",
    val nationalId: String = "",
    val bankInfo: String = "",
    val creditLimitRial: Long = 0,
    val dueDays: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "bank_accounts", indices = [Index(value = ["accountNumber"], unique = true)])
data class BankAccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val bankName: String,
    val accountOwner: String,
    val accountNumber: String,
    val iban: String = "",
    val ledgerAccountCode: String,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "expense_records", indices = [Index("personId"), Index("cargoFileId"), Index("createdAt")])
data class ExpenseRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val expenseGroup: String,
    val title: String,
    val amountRial: Long,
    val personId: Long? = null,
    val cargoFileId: Long? = null,
    val paymentAccountCode: String,
    val referenceNumber: String = "",
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "shareholder_profiles", indices = [Index(value = ["personId"], unique = true)])
data class ShareholderProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val personId: Long,
    val capitalShareBasisPoints: Int,
    val profitShareBasisPoints: Int,
    val effectiveFrom: Long = System.currentTimeMillis(),
    val note: String = ""
)

@Entity(tableName = "shareholder_transactions", indices = [Index("personId"), Index("createdAt")])
data class ShareholderTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val personId: Long,
    val transactionType: String, // CONTRIBUTION, WITHDRAWAL, PROFIT_ALLOCATION, LOSS_ALLOCATION
    val amountRial: Long,
    val accountCode: String,
    val referenceNumber: String = "",
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "cargo_attachments", indices = [Index("cargoFileId")])
data class CargoAttachmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cargoFileId: Long,
    val displayName: String,
    val mimeType: String,
    val contentUri: String,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "operational_settings")
data class OperationalSettingEntity(
    @PrimaryKey val settingKey: String,
    val settingValue: String,
    val updatedAt: Long = System.currentTimeMillis()
)
