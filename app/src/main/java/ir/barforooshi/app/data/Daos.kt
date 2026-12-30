package ir.barforooshi.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.OnConflictStrategy
import kotlinx.coroutines.flow.Flow
import ir.barforooshi.app.domain.FinancialRules

@Dao
interface PersonDao {
    @Insert suspend fun insert(person: PersonEntity): Long
    @Query("SELECT * FROM persons ORDER BY name") fun observeAll(): Flow<List<PersonEntity>>
    @Query("SELECT * FROM persons WHERE id = :id LIMIT 1") suspend fun getById(id: Long): PersonEntity?
    @Query("SELECT COUNT(*) FROM persons") suspend fun count(): Int
}

@Dao
interface CargoDao {
    @Insert suspend fun insert(file: CargoFileEntity): Long
    @Insert suspend fun insertItems(items: List<CargoItemEntity>): List<Long>
    @Query("SELECT * FROM cargo_items WHERE cargoFileId = :cargoId ORDER BY sortOrder, id")
    fun observeItems(cargoId: Long): Flow<List<CargoItemEntity>>
    @Query("SELECT * FROM cargo_items WHERE cargoFileId = :cargoId ORDER BY sortOrder, id")
    suspend fun getItems(cargoId: Long): List<CargoItemEntity>

    @Transaction
    suspend fun insertCargoWithItems(file: CargoFileEntity, itemNames: List<String>): Long {
        require(itemNames.isNotEmpty()) { "حداقل یک ردیف کالا لازم است." }
        val cargoId = insert(file)
        insertItems(itemNames.mapIndexed { index, name ->
            CargoItemEntity(cargoFileId = cargoId, itemName = name.trim(), sortOrder = index)
        })
        return cargoId
    }
    @Insert suspend fun insertWeighing(item: WeighingEntity): Long
    @Insert suspend fun insertCost(item: PurchaseCostEntity): Long
    @Insert suspend fun insertFreight(item: FreightChargeEntity): Long
    @Query("SELECT * FROM cargo_files ORDER BY id DESC") fun observeAll(): Flow<List<CargoFileEntity>>
    @Query("SELECT * FROM cargo_files WHERE id = :id LIMIT 1") suspend fun getById(id: Long): CargoFileEntity?
    @Query("SELECT * FROM cargo_files ORDER BY id DESC LIMIT 1") suspend fun latest(): CargoFileEntity?
    @Query("SELECT COALESCE(SUM(weightGrams), 0) FROM inventory_movements WHERE cargoFileId = :cargoId AND ((:itemId IS NULL AND itemId IS NULL) OR itemId = :itemId)")
    suspend fun currentStockGrams(cargoId: Long, itemId: Long? = null): Long
    @Insert suspend fun insertMovement(movement: InventoryMovementEntity): Long
}

@Dao
interface SaleDao {
    @Insert suspend fun insertSale(sale: SaleEntity): Long
    @Insert suspend fun insertJournalEntry(entry: JournalEntryEntity): Long
    @Insert suspend fun insertJournalLines(lines: List<JournalLineEntity>)
    @Insert suspend fun insertAudit(log: AuditLogEntity)
    @Query("SELECT * FROM sales ORDER BY id DESC") fun observeSales(): Flow<List<SaleEntity>>
    @Query("SELECT * FROM sales WHERE id = :id LIMIT 1") suspend fun getSale(id: Long): SaleEntity?
    @Insert suspend fun insertReturn(ret: SaleReturnEntity): Long
    @Query("SELECT COALESCE(SUM(returnAmountRial), 0) FROM sale_returns WHERE saleId = :saleId")
    suspend fun returnedAmount(saleId: Long): Long
    @Query("SELECT COALESCE(SUM(returnedWeightGrams), 0) FROM sale_returns WHERE saleId = :saleId")
    suspend fun returnedWeight(saleId: Long): Long
}

@Dao
abstract class OperationsDao {
    @Insert abstract suspend fun insertSale(sale: SaleEntity): Long
    @Insert abstract suspend fun insertMovement(movement: InventoryMovementEntity)
    @Insert abstract suspend fun insertJournalEntry(entry: JournalEntryEntity): Long
    @Insert abstract suspend fun insertJournalLines(lines: List<JournalLineEntity>)
    @Insert abstract suspend fun insertAudit(log: AuditLogEntity)
    @Query("SELECT * FROM audit_logs ORDER BY createdAt DESC LIMIT 500") abstract fun observeAuditLogs(): Flow<List<AuditLogEntity>>
    @Insert abstract suspend fun insertPurchase(record: PurchaseRecordEntity): Long
    @Insert abstract suspend fun insertItemPurchase(record: ItemPurchaseRecordEntity): Long
    @Insert abstract suspend fun insertReturn(ret: SaleReturnEntity): Long
    @Insert abstract suspend fun insertAdvance(item: OwnerAdvanceEntity): Long
    @Insert abstract suspend fun insertSettlement(item: SettlementEntity): Long
    @Insert abstract suspend fun insertFreight(item: FreightChargeEntity): Long
    @Insert abstract suspend fun insertMoneyTransaction(item: MoneyTransactionEntity): Long
    @Insert abstract suspend fun insertCheck(item: CheckEntity): Long
    @Query("SELECT * FROM checks ORDER BY createdAt DESC") abstract fun observeChecks(): Flow<List<CheckEntity>>
    @Query("SELECT * FROM checks WHERE id = :id LIMIT 1") abstract suspend fun getCheck(id: Long): CheckEntity?
    @Query("UPDATE checks SET status = :status, clearedAt = :clearedAt WHERE id = :id")
    abstract suspend fun updateCheckStatus(id: Long, status: String, clearedAt: Long?)
    @Query("SELECT accountCode, COALESCE(SUM(debitRial - creditRial), 0) AS balanceRial FROM journal_lines GROUP BY accountCode ORDER BY accountCode")
    abstract fun observeAccountBalances(): Flow<List<AccountBalanceRow>>

    @Query("SELECT COALESCE(SUM(weightGrams), 0) FROM inventory_movements WHERE cargoFileId = :cargoId AND ((:itemId IS NULL AND itemId IS NULL) OR itemId = :itemId)")
    abstract suspend fun currentStockGrams(cargoId: Long, itemId: Long? = null): Long
    @Query("SELECT * FROM cargo_files WHERE id = :id LIMIT 1")
    abstract suspend fun getCargo(id: Long): CargoFileEntity?
    @Query("SELECT * FROM cargo_items WHERE cargoFileId = :cargoId ORDER BY sortOrder, id")
    abstract suspend fun getCargoItems(cargoId: Long): List<CargoItemEntity>
    @Query("SELECT * FROM purchase_records WHERE cargoFileId = :cargoId LIMIT 1")
    abstract suspend fun getPurchase(cargoId: Long): PurchaseRecordEntity?
    @Query("SELECT * FROM item_purchase_records WHERE itemId = :itemId LIMIT 1")
    abstract suspend fun getItemPurchase(itemId: Long): ItemPurchaseRecordEntity?
    @Query("SELECT * FROM sales WHERE id = :saleId LIMIT 1")
    abstract suspend fun getSale(saleId: Long): SaleEntity?
    @Query("SELECT COALESCE(SUM(returnedWeightGrams), 0) FROM sale_returns WHERE saleId = :saleId")
    abstract suspend fun returnedWeight(saleId: Long): Long
    @Query("SELECT COALESCE(SUM(returnAmountRial), 0) FROM sale_returns WHERE saleId = :saleId")
    abstract suspend fun returnedAmount(saleId: Long): Long
    @Query("SELECT COALESCE(SUM(grossAmountRial), 0) FROM sales WHERE cargoFileId = :cargoId")
    abstract suspend fun cargoGrossSales(cargoId: Long): Long
    @Query("SELECT COALESCE(SUM(r.returnAmountRial), 0) FROM sale_returns r INNER JOIN sales s ON s.id = r.saleId WHERE s.cargoFileId = :cargoId")
    abstract suspend fun cargoReturnedAmount(cargoId: Long): Long
    @Query("SELECT COALESCE(SUM(amountRial), 0) FROM freight_charges WHERE cargoFileId = :cargoId AND paidAt = 'DESTINATION' AND paidBy = 'OUR_BUSINESS' AND deductFromSettlement = 1")
    abstract suspend fun deductibleDestinationFreight(cargoId: Long): Long
    @Query("SELECT COALESCE(SUM(amountRial), 0) FROM owner_advances WHERE cargoFileId = :cargoId")
    abstract suspend fun totalAdvances(cargoId: Long): Long
    @Query("SELECT * FROM settlements WHERE cargoFileId = :cargoId LIMIT 1")
    abstract suspend fun getSettlement(cargoId: Long): SettlementEntity?
    @Query("SELECT COALESCE(SUM(amountRial), 0) FROM money_transactions WHERE transactionType = 'OWNER_PAYMENT' AND cargoFileId = :cargoId")
    abstract suspend fun totalOwnerPayments(cargoId: Long): Long
    @Query("SELECT COALESCE(SUM(grossAmountRial), 0) FROM sales WHERE buyerPersonId = :personId")
    abstract suspend fun buyerGrossSales(personId: Long): Long
    @Query("SELECT COALESCE(SUM(r.returnAmountRial), 0) FROM sale_returns r INNER JOIN sales s ON s.id = r.saleId WHERE s.buyerPersonId = :personId")
    abstract suspend fun buyerReturns(personId: Long): Long
    @Query("SELECT COALESCE(SUM(amountRial), 0) FROM money_transactions WHERE transactionType = 'BUYER_RECEIPT' AND personId = :personId")
    abstract suspend fun buyerReceipts(personId: Long): Long

    @Transaction
    open suspend fun recordPurchase(
        cargoId: Long,
        weightGrams: Long,
        unitPriceRialPerKg: Long,
        unloadingCostRial: Long,
        entryNumber: String
    ): Long {
        require(weightGrams > 0) { "وزن خرید باید بیشتر از صفر باشد." }
        require(unitPriceRialPerKg > 0) { "فی خرید باید بیشتر از صفر باشد." }
        require(unloadingCostRial >= 0) { "هزینه تخلیه نامعتبر است." }
        val cargo = getCargo(cargoId) ?: error("پرونده بار پیدا نشد.")
        require(cargo.arrangement == "PURCHASED") { "ثبت خرید فقط برای پرونده خریداری‌شده مجاز است." }
        require(getPurchase(cargoId) == null) { "برای این پرونده قبلاً خرید ثبت شده است." }
        val goodsAmount = FinancialRules.purchaseGoodsAmountRial(weightGrams, unitPriceRialPerKg)
        val totalCost = Math.addExact(goodsAmount, unloadingCostRial)
        val purchaseId = insertPurchase(
            PurchaseRecordEntity(
                cargoFileId = cargoId, purchasedWeightGrams = weightGrams,
                unitPriceRialPerKg = unitPriceRialPerKg, unloadingCostRial = unloadingCostRial,
                goodsAmountRial = goodsAmount, totalCostRial = totalCost
            )
        )
        val journalId = insertJournalEntry(
            JournalEntryEntity(
                entryNumber = entryNumber, sourceType = "PURCHASE", sourceId = purchaseId,
                description = "ثبت خرید پرونده ${cargo.fileNumber}"
            )
        )
        // موجودی کالا بدهکار؛ طرف حساب فروشنده/بستانکار بستانکار.
        insertJournalLines(
            listOf(
                JournalLineEntity(entryId = journalId, accountCode = "1301", debitRial = totalCost, creditRial = 0),
                JournalLineEntity(entryId = journalId, accountCode = "2101", debitRial = 0, creditRial = totalCost)
            )
        )
        insertAudit(
            AuditLogEntity(entityType = "PURCHASE", entityId = purchaseId, action = "CREATE",
                detail = "وزن ${weightGrams} گرم، فی $unitPriceRialPerKg ریال، تخلیه $unloadingCostRial ریال")
        )
        return purchaseId
    }

    @Transaction
    open suspend fun recordItemPurchase(
        cargoId: Long, itemId: Long, weightGrams: Long,
        unitPriceRialPerKg: Long, unloadingCostRial: Long, entryNumber: String
    ): Long {
        require(weightGrams > 0) { "وزن خرید باید بیشتر از صفر باشد." }
        require(unitPriceRialPerKg > 0) { "فی خرید باید بیشتر از صفر باشد." }
        require(unloadingCostRial >= 0) { "هزینه تخلیه نامعتبر است." }
        val cargo = getCargo(cargoId) ?: error("پرونده بار پیدا نشد.")
        require(cargo.arrangement == "PURCHASED") { "ثبت خرید فقط برای پرونده خریداری‌شده مجاز است." }
        require(getCargoItems(cargoId).any { it.id == itemId }) { "ردیف کالا متعلق به این پرونده نیست." }
        require(getItemPurchase(itemId) == null) { "برای این کالا قبلاً خرید ثبت شده است." }
        val goodsAmount = FinancialRules.purchaseGoodsAmountRial(weightGrams, unitPriceRialPerKg)
        val totalCost = Math.addExact(goodsAmount, unloadingCostRial)
        val purchaseId = insertItemPurchase(ItemPurchaseRecordEntity(
            cargoFileId = cargoId, itemId = itemId, purchasedWeightGrams = weightGrams,
            unitPriceRialPerKg = unitPriceRialPerKg, unloadingCostRial = unloadingCostRial,
            goodsAmountRial = goodsAmount, totalCostRial = totalCost
        ))
        val journalId = insertJournalEntry(JournalEntryEntity(
            entryNumber = entryNumber, sourceType = "ITEM_PURCHASE", sourceId = purchaseId,
            description = "خرید ردیف کالا پرونده ${cargo.fileNumber}"
        ))
        insertJournalLines(listOf(
            JournalLineEntity(entryId = journalId, accountCode = "1301", debitRial = totalCost, creditRial = 0),
            JournalLineEntity(entryId = journalId, accountCode = "2101", debitRial = 0, creditRial = totalCost)
        ))
        insertAudit(AuditLogEntity(entityType = "ITEM_PURCHASE", entityId = purchaseId, action = "CREATE",
            detail = "کالا $itemId؛ وزن $weightGrams گرم؛ فی $unitPriceRialPerKg؛ تخلیه $unloadingCostRial"))
        return purchaseId
    }

    @Transaction
    open suspend fun recordIntake(
        cargoId: Long,
        netWeightGrams: Long,
        grossWeightGrams: Long,
        tareWeightGrams: Long,
        stage: String,
        ticketNumber: String,
        itemId: Long? = null
    ) {
        require(netWeightGrams > 0) { "وزن خالص باید بیشتر از صفر باشد." }
        require(grossWeightGrams >= tareWeightGrams) { "وزن ناخالص نمی‌تواند کمتر از وزن خالی باشد." }
        require(grossWeightGrams - tareWeightGrams == netWeightGrams) { "وزن خالص با تفاضل ناخالص و خالی برابر نیست." }
        require(stage == "ORIGIN" || stage == "DESTINATION") { "مرحله باسکول باید مبدأ یا مقصد باشد." }
        val cargo = getCargo(cargoId) ?: error("پرونده بار پیدا نشد.")
        if (itemId != null) require(getCargoItems(cargoId).any { it.id == itemId }) { "ردیف کالا متعلق به این پرونده نیست." }
        insertWeighingInternal(WeighingEntity(
            cargoFileId = cargoId, itemId = itemId, stage = stage, grossWeightGrams = grossWeightGrams,
            tareWeightGrams = tareWeightGrams, netWeightGrams = netWeightGrams, ticketNumber = ticketNumber
        ))
        // هر دو توزین در جدول باسکول ثبت می‌شوند؛ موجودی فقط با توزین مقصد افزایش می‌یابد.
        if (stage == "DESTINATION") {
            insertMovement(InventoryMovementEntity(
                cargoFileId = cargoId, itemId = itemId, movementType = "IN", weightGrams = netWeightGrams,
                note = "ورود بار - باسکول مقصد $ticketNumber"
            ))
        }
        insertAudit(AuditLogEntity(entityType = "CARGO", entityId = cargoId, action = "WEIGHING",
            detail = "ثبت توزین ${if (stage == "ORIGIN") "مبدأ" else "مقصد"} با وزن خالص ${netWeightGrams} گرم برای پرونده ${cargo.fileNumber}"))
    }

    @Insert
    abstract suspend fun insertWeighingInternal(item: WeighingEntity): Long

    @Transaction
    open suspend fun recordLoss(cargoId: Long, lossWeightGrams: Long, note: String, itemId: Long? = null) {
        require(lossWeightGrams > 0) { "مقدار افت باید بیشتر از صفر باشد." }
        val cargo = getCargo(cargoId) ?: error("پرونده بار پیدا نشد.")
        if (itemId != null) require(getCargoItems(cargoId).any { it.id == itemId }) { "ردیف کالا متعلق به این پرونده نیست." }
        val stock = currentStockGrams(cargoId, itemId)
        require(lossWeightGrams <= stock) { "افت نمی‌تواند از موجودی فعلی بیشتر باشد." }
        insertMovement(InventoryMovementEntity(
            cargoFileId = cargoId, itemId = itemId, movementType = "LOSS", weightGrams = -lossWeightGrams, note = note
        ))
        insertAudit(AuditLogEntity(entityType = "CARGO", entityId = cargoId, action = "LOSS",
            detail = "ثبت افت ${lossWeightGrams} گرم برای پرونده ${cargo.fileNumber}: $note"))
    }

    @Transaction
    open suspend fun recordSale(
        sale: SaleEntity,
        entryNumber: String,
        description: String
    ): Long {
        require(sale.soldWeightGrams > 0) { "وزن فروش باید بیشتر از صفر باشد." }
        require(sale.grossAmountRial > 0) { "مبلغ فروش باید بیشتر از صفر باشد." }
        val cargo = getCargo(sale.cargoFileId) ?: error("پرونده بار پیدا نشد.")
        if (sale.itemId != null) {
            require(getCargoItems(sale.cargoFileId).any { it.id == sale.itemId }) { "ردیف کالای انتخاب‌شده متعلق به این پرونده نیست." }
        }
        require(currentStockGrams(sale.cargoFileId, sale.itemId) >= sale.soldWeightGrams) { "موجودی قابل فروش این کالا کافی نیست." }
        val saleId = insertSale(sale)
        insertMovement(InventoryMovementEntity(
            cargoFileId = sale.cargoFileId, itemId = sale.itemId, movementType = "SALE_OUT",
            weightGrams = -sale.soldWeightGrams, note = "خروج بابت فروش ${sale.saleNumber}"
        ))
        val journalId = insertJournalEntry(JournalEntryEntity(
            entryNumber = entryNumber, sourceType = "SALE", sourceId = saleId, description = description
        ))
        if (cargo.arrangement == "PURCHASED") {
            val purchase = if (sale.itemId != null) getItemPurchase(sale.itemId) else null
            val (purchaseTotalCostRial, purchasedWeightGrams) = if (purchase != null) {
                purchase.totalCostRial to purchase.purchasedWeightGrams
            } else {
                val legacyPurchase = getPurchase(sale.cargoFileId)
                    ?: error("ابتدا خرید همین کالا را ثبت کنید.")
                legacyPurchase.totalCostRial to legacyPurchase.purchasedWeightGrams
            }
            val costOfSale = FinancialRules.proportionalCostRial(
                purchaseTotalCostRial, sale.soldWeightGrams, purchasedWeightGrams
            )
            insertJournalLines(listOf(
                JournalLineEntity(entryId = journalId, accountCode = "1101", debitRial = sale.grossAmountRial, creditRial = 0, personId = sale.buyerPersonId),
                JournalLineEntity(entryId = journalId, accountCode = "4101", debitRial = 0, creditRial = sale.grossAmountRial),
                JournalLineEntity(entryId = journalId, accountCode = "5101", debitRial = costOfSale, creditRial = 0),
                JournalLineEntity(entryId = journalId, accountCode = "1301", debitRial = 0, creditRial = costOfSale)
            ))
        } else {
            // در فروش حق‌العمل‌کاری، کل مبلغ فروش بدهی صاحب بار است؛ درآمد مجموعه حق‌العمل است
            // و در مرحله صافی/تسویه ثبت می‌شود، نه به‌عنوان فروش کالای متعلق به مجموعه.
            insertJournalLines(listOf(
                JournalLineEntity(entryId = journalId, accountCode = "1101", debitRial = sale.grossAmountRial, creditRial = 0, personId = sale.buyerPersonId),
                JournalLineEntity(entryId = journalId, accountCode = "2201", debitRial = 0, creditRial = sale.grossAmountRial, personId = cargo.ownerPersonId)
            ))
        }
        insertAudit(AuditLogEntity(entityType = "SALE", entityId = saleId, action = "CREATE",
            detail = "ثبت فروش ${sale.saleNumber} برای پرونده ${cargo.fileNumber}"))
        return saleId
    }

    @Transaction
    open suspend fun recordSaleReturn(
        saleId: Long,
        returnedWeightGrams: Long,
        returnAmountRial: Long,
        entryNumber: String,
        note: String
    ) {
        require(returnedWeightGrams > 0 && returnAmountRial > 0) { "وزن و مبلغ برگشت باید بیشتر از صفر باشند." }
        val sale = getSale(saleId) ?: error("فاکتور فروش پیدا نشد.")
        val previousWeight = returnedWeight(saleId)
        val previousAmount = returnedAmount(saleId)
        require(previousWeight + returnedWeightGrams <= sale.soldWeightGrams) { "وزن برگشتی از وزن فروش بیشتر می‌شود." }
        require(previousAmount + returnAmountRial <= sale.grossAmountRial) { "مبلغ برگشتی از مبلغ فروش بیشتر می‌شود." }
        val cargo = getCargo(sale.cargoFileId) ?: error("پرونده بار پیدا نشد.")
        insertReturn(SaleReturnEntity(
            saleId = saleId, returnedWeightGrams = returnedWeightGrams,
            returnAmountRial = returnAmountRial, note = note
        ))
        insertMovement(InventoryMovementEntity(
            cargoFileId = sale.cargoFileId, itemId = sale.itemId, movementType = "RETURN_IN",
            weightGrams = returnedWeightGrams, note = "برگشت از فروش ${sale.saleNumber}"
        ))
        val journalId = insertJournalEntry(JournalEntryEntity(
            entryNumber = entryNumber, sourceType = "SALE_RETURN", sourceId = saleId,
            description = "برگشت از فروش ${sale.saleNumber}"
        ))
        if (cargo.arrangement == "PURCHASED") {
            val purchase = if (sale.itemId != null) getItemPurchase(sale.itemId) else null
            val (purchaseTotalCostRial, purchasedWeightGrams) = if (purchase != null) {
                purchase.totalCostRial to purchase.purchasedWeightGrams
            } else {
                val legacyPurchase = getPurchase(sale.cargoFileId)
                    ?: error("اطلاعات خرید این کالا موجود نیست.")
                legacyPurchase.totalCostRial to legacyPurchase.purchasedWeightGrams
            }
            val restoredCost = FinancialRules.proportionalCostRial(
                purchaseTotalCostRial, returnedWeightGrams, purchasedWeightGrams
            )
            insertJournalLines(listOf(
                JournalLineEntity(entryId = journalId, accountCode = "4190", debitRial = returnAmountRial, creditRial = 0, personId = sale.buyerPersonId),
                JournalLineEntity(entryId = journalId, accountCode = "1101", debitRial = 0, creditRial = returnAmountRial, personId = sale.buyerPersonId),
                JournalLineEntity(entryId = journalId, accountCode = "1301", debitRial = restoredCost, creditRial = 0),
                JournalLineEntity(entryId = journalId, accountCode = "5101", debitRial = 0, creditRial = restoredCost)
            ))
        } else {
            insertJournalLines(listOf(
                JournalLineEntity(entryId = journalId, accountCode = "2201", debitRial = returnAmountRial, creditRial = 0, personId = cargo.ownerPersonId),
                JournalLineEntity(entryId = journalId, accountCode = "1101", debitRial = 0, creditRial = returnAmountRial)
            ))
        }
        // مبنای حق‌العمل پرونده در برگشت تغییر نمی‌کند؛ مبلغ فروش اولیه در SaleEntity محفوظ است.
        insertAudit(AuditLogEntity(entityType = "SALE_RETURN", entityId = saleId, action = "CREATE",
            detail = "برگشت ${returnedWeightGrams} گرم به مبلغ $returnAmountRial ریال؛ مبنای حق‌العمل بدون تغییر"))
    }

    @Transaction
    open suspend fun recordDestinationFreight(cargoId: Long, amountRial: Long, note: String, entryNumber: String): Long {
        require(amountRial > 0) { "مبلغ کرایه باید بیشتر از صفر باشد." }
        val cargo = getCargo(cargoId) ?: error("پرونده پیدا نشد.")
        require(cargo.arrangement == "COMMISSION") { "این کرایه برای صافی صاحب بار ثبت می‌شود و باید پرونده حق‌العمل‌کاری باشد." }
        require(getSettlement(cargoId) == null) { "پس از صافی نهایی امکان ثبت کرایه جدید نیست." }
        val id = insertFreight(FreightChargeEntity(
            cargoFileId = cargoId, paidAt = "DESTINATION", paidBy = "OUR_BUSINESS",
            amountRial = amountRial, deductFromSettlement = true
        ))
        val journalId = insertJournalEntry(JournalEntryEntity(
            entryNumber = entryNumber, sourceType = "DESTINATION_FREIGHT", sourceId = id,
            description = "پرداخت کرایه مقصد پرونده ${cargo.fileNumber}"
        ))
        insertJournalLines(listOf(
            JournalLineEntity(entryId = journalId, accountCode = "5202", debitRial = amountRial, creditRial = 0),
            JournalLineEntity(entryId = journalId, accountCode = "1001", debitRial = 0, creditRial = amountRial)
        ))
        insertAudit(AuditLogEntity(entityType = "FREIGHT", entityId = id, action = "CREATE", detail = "کرایه مقصد پرداخت‌شده توسط مجموعه: $amountRial ریال؛ $note"))
        return id
    }

    @Transaction
    open suspend fun recordOwnerAdvance(cargoId: Long, amountRial: Long, note: String, entryNumber: String): Long {
        require(amountRial > 0) { "مبلغ پیش‌پرداخت باید بیشتر از صفر باشد." }
        val cargo = getCargo(cargoId) ?: error("پرونده پیدا نشد.")
        require(cargo.arrangement == "COMMISSION") { "پیش‌پرداخت صاحب بار فقط برای پرونده حق‌العمل‌کاری است." }
        require(getSettlement(cargoId) == null) { "این پرونده قبلاً تسویه نهایی شده است." }
        val id = insertAdvance(OwnerAdvanceEntity(cargoFileId = cargoId, amountRial = amountRial, note = note))
        val journalId = insertJournalEntry(JournalEntryEntity(
            entryNumber = entryNumber, sourceType = "OWNER_ADVANCE", sourceId = id,
            description = "پیش‌پرداخت به صاحب بار پرونده ${cargo.fileNumber}"
        ))
        insertJournalLines(listOf(
            JournalLineEntity(entryId = journalId, accountCode = "2201", debitRial = amountRial, creditRial = 0, personId = cargo.ownerPersonId),
            JournalLineEntity(entryId = journalId, accountCode = "1001", debitRial = 0, creditRial = amountRial)
        ))
        insertAudit(AuditLogEntity(entityType = "OWNER_ADVANCE", entityId = id, action = "CREATE", detail = "پیش‌پرداخت $amountRial ریال؛ $note"))
        return id
    }

    @Transaction
    open suspend fun closeOwnerSettlement(
        cargoId: Long, manualCommissionRial: Long?, otherDeductionsRial: Long,
        deductionNote: String, entryNumber: String
    ): Long {
        val cargo = getCargo(cargoId) ?: error("پرونده پیدا نشد.")
        require(cargo.arrangement == "COMMISSION") { "صافی فقط برای پرونده حق‌العمل‌کاری است." }
        require(getSettlement(cargoId) == null) { "این پرونده قبلاً تسویه نهایی شده است." }
        require(otherDeductionsRial >= 0) { "کسورات نامعتبر است." }
        val grossSales = cargoGrossSales(cargoId)
        require(grossSales > 0) { "برای این پرونده هنوز فروشی ثبت نشده است." }
        val returned = cargoReturnedAmount(cargoId)
        val netSales = grossSales - returned
        require(netSales >= 0) { "مبلغ برگشت از فروش نامعتبر است." }
        // تا زمان تعیین تکلیف قاعده برگشت، مبنای حق‌العمل مطابق رفتار نسخه قبل، فروش ناخالص است.
        val commission = if (cargo.commissionMethod == "MANUAL") {
            manualCommissionRial ?: cargo.commissionManualRial
        } else {
            FinancialRules.commissionRial(grossSales, cargo.commissionRateBasisPoints)
        }
        // طبق پیوست قطعی ۱.۲، برگشت بعدی فروش مبنای حق‌العمل را کاهش نمی‌دهد.
        // بنابراین حق‌العمل نباید با فروش خالص پس از برگشت سقف‌گذاری شود.
        require(commission >= 0 && commission <= grossSales) { "مبلغ حق‌العمل باید بین صفر و فروش اولیه باشد." }
        val freight = deductibleDestinationFreight(cargoId)
        val advances = totalAdvances(cargoId)
        val payable = FinancialRules.ownerSettlementPayableRial(
            grossSalesRial = grossSales,
            returnedSalesRial = returned,
            commissionRial = commission,
            destinationFreightRial = freight,
            otherDeductionsRial = otherDeductionsRial,
            advancesRial = advances
        )
        val settlementId = insertSettlement(SettlementEntity(
            cargoFileId = cargoId, grossSalesRial = grossSales, returnedSalesRial = returned,
            commissionBaseRial = grossSales, commissionRial = commission,
            destinationFreightRial = freight, otherDeductionsRial = otherDeductionsRial,
            advancesRial = advances, payableRial = payable, deductionNote = deductionNote
        ))
        val journalId = insertJournalEntry(JournalEntryEntity(
            entryNumber = entryNumber, sourceType = "OWNER_SETTLEMENT", sourceId = settlementId,
            description = "تسویه نهایی صاحب بار پرونده ${cargo.fileNumber}"
        ))
        val recovery = Math.addExact(freight, otherDeductionsRial)
        // پیش‌پرداخت قبلاً بدهی صاحب بار را بدهکار کرده است؛ در صافی فقط حق‌العمل و کسورات
        // از بدهی کسر می‌شوند. مانده قابل پرداخت در حساب 2201 باقی می‌ماند تا هنگام پرداخت واقعی.
        val commissionAndRecovery = Math.addExact(commission, recovery)
        val lines = mutableListOf(
            JournalLineEntity(entryId = journalId, accountCode = "2201", debitRial = commissionAndRecovery, creditRial = 0, personId = cargo.ownerPersonId),
            JournalLineEntity(entryId = journalId, accountCode = "4201", debitRial = 0, creditRial = commission)
        )
        if (recovery > 0) lines.add(JournalLineEntity(entryId = journalId, accountCode = "4202", debitRial = 0, creditRial = recovery))
        insertJournalLines(lines)
        insertAudit(AuditLogEntity(entityType = "OWNER_SETTLEMENT", entityId = settlementId, action = "CLOSE",
            detail = "فروش $grossSales، برگشت $returned، حق‌العمل $commission، کرایه $freight، کسورات $otherDeductionsRial، پیش‌پرداخت $advances، پرداخت نهایی $payable ریال"))
        return settlementId
    }


    @Transaction
    open suspend fun recordOwnerPayment(cargoId: Long, amountRial: Long, accountCode: String, note: String, entryNumber: String): Long {
        require(amountRial > 0) { "مبلغ پرداخت باید بیشتر از صفر باشد." }
        require(accountCode == "1001" || accountCode == "1002") { "حساب پرداخت نامعتبر است." }
        val cargo = getCargo(cargoId) ?: error("پرونده پیدا نشد.")
        require(cargo.arrangement == "COMMISSION") { "پرداخت صاحب بار فقط برای پرونده حق‌العمل‌کاری مجاز است." }
        val settlement = getSettlement(cargoId) ?: error("ابتدا صافی نهایی پرونده را ثبت کنید.")
        val paid = totalOwnerPayments(cargoId)
        val remaining = settlement.payableRial - paid
        require(remaining > 0) { "مانده‌ای برای پرداخت وجود ندارد." }
        require(amountRial <= remaining) { "مبلغ پرداخت از مانده صاحب بار بیشتر است. مانده: $remaining ریال" }
        val txId = insertMoneyTransaction(MoneyTransactionEntity(transactionType = "OWNER_PAYMENT", cargoFileId = cargoId, personId = cargo.ownerPersonId, amountRial = amountRial, accountCode = accountCode, note = note))
        val journalId = insertJournalEntry(JournalEntryEntity(entryNumber = entryNumber, sourceType = "OWNER_PAYMENT", sourceId = txId, description = "پرداخت به صاحب بار پرونده ${cargo.fileNumber}"))
        insertJournalLines(listOf(
            JournalLineEntity(entryId = journalId, accountCode = "2201", debitRial = amountRial, creditRial = 0, personId = cargo.ownerPersonId),
            JournalLineEntity(entryId = journalId, accountCode = accountCode, debitRial = 0, creditRial = amountRial)
        ))
        insertAudit(AuditLogEntity(entityType = "MONEY", entityId = txId, action = "OWNER_PAYMENT", detail = "پرداخت $amountRial ریال از حساب $accountCode؛ مانده قبل از پرداخت $remaining ریال؛ $note"))
        return txId
    }

    @Transaction
    open suspend fun recordBuyerReceipt(personId: Long, amountRial: Long, accountCode: String, note: String, entryNumber: String): Long {
        require(amountRial > 0) { "مبلغ دریافت باید بیشتر از صفر باشد." }
        require(accountCode == "1001" || accountCode == "1002") { "حساب دریافت نامعتبر است." }
        val gross = buyerGrossSales(personId)
        require(gross > 0) { "برای این خریدار فروشی ثبت نشده است." }
        val outstanding = gross - buyerReturns(personId) - buyerReceipts(personId)
        require(outstanding > 0) { "این خریدار مانده دریافتنی ندارد." }
        require(amountRial <= outstanding) { "مبلغ دریافت از مانده خریدار بیشتر است. مانده: $outstanding ریال" }
        val txId = insertMoneyTransaction(MoneyTransactionEntity(transactionType = "BUYER_RECEIPT", personId = personId, amountRial = amountRial, accountCode = accountCode, note = note))
        val journalId = insertJournalEntry(JournalEntryEntity(entryNumber = entryNumber, sourceType = "BUYER_RECEIPT", sourceId = txId, description = "دریافت از خریدار شماره $personId"))
        insertJournalLines(listOf(
            JournalLineEntity(entryId = journalId, accountCode = accountCode, debitRial = amountRial, creditRial = 0),
            JournalLineEntity(entryId = journalId, accountCode = "1101", debitRial = 0, creditRial = amountRial, personId = personId)
        ))
        insertAudit(AuditLogEntity(entityType = "MONEY", entityId = txId, action = "BUYER_RECEIPT", detail = "دریافت $amountRial ریال از خریدار $personId به حساب $accountCode؛ مانده قبل از دریافت $outstanding ریال؛ $note"))
        return txId
    }


    @Transaction
    open suspend fun registerCheck(side: String, checkNumber: String, bankName: String, branchName: String,
        personId: Long, amountRial: Long, dueDateJalali: String, note: String): Long {
        require(side == "RECEIVED" || side == "ISSUED") { "نوع چک نامعتبر است." }
        require(checkNumber.isNotBlank() && bankName.isNotBlank() && dueDateJalali.isNotBlank()) { "شماره چک، بانک و تاریخ سررسید الزامی است." }
        require(personId > 0 && amountRial > 0) { "شخص و مبلغ چک باید معتبر باشند." }
        val id = insertCheck(CheckEntity(side=side, checkNumber=checkNumber.trim(), bankName=bankName.trim(),
            branchName=branchName.trim(), personId=personId, amountRial=amountRial, dueDateJalali=dueDateJalali.trim(), note=note.trim()))
        val journalId = insertJournalEntry(JournalEntryEntity(
            entryNumber="CHK-REG-${System.currentTimeMillis()}", sourceType="CHECK_REGISTER", sourceId=id,
            description=if (side == "RECEIVED") "ثبت چک دریافتی ${checkNumber}" else "ثبت چک صادره ${checkNumber}"))
        val lines = if (side == "RECEIVED") listOf(
            JournalLineEntity(entryId=journalId, accountCode="1102", debitRial=amountRial, creditRial=0),
            JournalLineEntity(entryId=journalId, accountCode="1101", debitRial=0, creditRial=amountRial, personId=personId)
        ) else listOf(
            JournalLineEntity(entryId=journalId, accountCode="2101", debitRial=amountRial, creditRial=0, personId=personId),
            JournalLineEntity(entryId=journalId, accountCode="2202", debitRial=0, creditRial=amountRial)
        )
        insertJournalLines(lines)
        insertAudit(AuditLogEntity(entityType="CHECK", entityId=id, action="REGISTER",
            detail="${if (side == "RECEIVED") "دریافت" else "صدور"} چک $checkNumber به مبلغ $amountRial؛ سررسید $dueDateJalali"))
        return id
    }

    @Transaction
    open suspend fun clearCheck(checkId: Long, entryNumber: String): Long {
        val check = getCheck(checkId) ?: error("چک پیدا نشد.")
        require(check.status == "REGISTERED") { "وضعیت این چک اجازه وصول/پرداخت ندارد." }
        val journalId = insertJournalEntry(JournalEntryEntity(entryNumber=entryNumber,
            sourceType=if (check.side == "RECEIVED") "CHECK_CLEAR_RECEIVED" else "CHECK_CLEAR_ISSUED",
            sourceId=check.id, description=if (check.side == "RECEIVED") "وصول چک دریافتی ${check.checkNumber}" else "پرداخت چک صادره ${check.checkNumber}"))
        val lines = if (check.side == "RECEIVED") listOf(
            JournalLineEntity(entryId=journalId, accountCode=check.cashAccountCode, debitRial=check.amountRial, creditRial=0),
            JournalLineEntity(entryId=journalId, accountCode="1102", debitRial=0, creditRial=check.amountRial)
        ) else listOf(
            JournalLineEntity(entryId=journalId, accountCode="2202", debitRial=check.amountRial, creditRial=0),
            JournalLineEntity(entryId=journalId, accountCode=check.cashAccountCode, debitRial=0, creditRial=check.amountRial)
        )
        insertJournalLines(lines)
        updateCheckStatus(checkId, "CLEARED", System.currentTimeMillis())
        insertAudit(AuditLogEntity(entityType="CHECK", entityId=checkId, action="CLEAR", detail="چک ${check.checkNumber} تعیین تکلیف و ثبت حسابداری شد."))
        return journalId
    }

    @Transaction
    open suspend fun markCheckBounced(checkId: Long) {
        val check = getCheck(checkId) ?: error("چک پیدا نشد.")
        require(check.status == "REGISTERED") { "فقط چک ثبت‌شده قابل برگشت است." }
        val journalId = insertJournalEntry(JournalEntryEntity(entryNumber="CHK-BOUNCE-${System.currentTimeMillis()}",
            sourceType="CHECK_BOUNCE", sourceId=checkId, description="برگشت چک ${check.checkNumber}"))
        val reversal = if (check.side == "RECEIVED") listOf(
            JournalLineEntity(entryId=journalId, accountCode="1101", debitRial=check.amountRial, creditRial=0, personId=check.personId),
            JournalLineEntity(entryId=journalId, accountCode="1102", debitRial=0, creditRial=check.amountRial)
        ) else listOf(
            JournalLineEntity(entryId=journalId, accountCode="2202", debitRial=check.amountRial, creditRial=0),
            JournalLineEntity(entryId=journalId, accountCode="2101", debitRial=0, creditRial=check.amountRial, personId=check.personId)
        )
        insertJournalLines(reversal)
        updateCheckStatus(checkId, "BOUNCED", System.currentTimeMillis())
        insertAudit(AuditLogEntity(entityType="CHECK", entityId=checkId, action="BOUNCE", detail="چک ${check.checkNumber} برگشت خورد؛ سند اصلاحی ثبت شد و وجهی وارد صندوق/بانک نشد."))
    }

    @Transaction
    open suspend fun transferBetweenAccounts(fromAccount: String, toAccount: String, amountRial: Long, note: String, entryNumber: String): Long {
        require(fromAccount in listOf("1001", "1002") && toAccount in listOf("1001", "1002") && fromAccount != toAccount) { "حساب‌های مبدأ و مقصد باید متفاوت و معتبر باشند." }
        require(amountRial > 0) { "مبلغ انتقال باید بیشتر از صفر باشد." }
        val current = accountBalance(fromAccount)
        require(current >= amountRial) { "موجودی حساب مبدأ کافی نیست. مانده: $current ریال" }
        val journalId = insertJournalEntry(JournalEntryEntity(entryNumber=entryNumber, sourceType="INTERNAL_TRANSFER",
            sourceId=System.currentTimeMillis(), description="انتقال داخلی از $fromAccount به $toAccount؛ $note"))
        insertJournalLines(listOf(
            JournalLineEntity(entryId=journalId, accountCode=toAccount, debitRial=amountRial, creditRial=0),
            JournalLineEntity(entryId=journalId, accountCode=fromAccount, debitRial=0, creditRial=amountRial)))
        insertAudit(AuditLogEntity(entityType="TREASURY", entityId=journalId, action="TRANSFER", detail="انتقال $amountRial ریال از $fromAccount به $toAccount؛ $note"))
        return journalId
    }

    @Query("SELECT COALESCE(SUM(debitRial - creditRial), 0) FROM journal_lines WHERE accountCode = :code")
    abstract suspend fun accountBalance(code: String): Long

}


@Dao
interface FinancialReportsDao {
    @Query("""SELECT ci.id AS itemId, ci.itemName AS itemName, cf.fileNumber AS cargoFileNumber,
        COALESCE((SELECT SUM(s.grossAmountRial) FROM sales s WHERE s.itemId=ci.id),0) AS grossSalesRial,
        COALESCE((SELECT SUM(r.returnAmountRial) FROM sale_returns r JOIN sales sr ON sr.id=r.saleId WHERE sr.itemId=ci.id),0) AS returnedSalesRial,
        COALESCE((SELECT SUM(jl.debitRial-jl.creditRial) FROM journal_lines jl JOIN journal_entries je ON je.id=jl.entryId JOIN sales ss ON ((je.sourceType='SALE' AND ss.id=je.sourceId) OR (je.sourceType='SALE_RETURN' AND ss.id=je.sourceId)) WHERE ss.itemId=ci.id AND jl.accountCode='5101'),0) AS costOfGoodsSoldRial
        FROM cargo_items ci JOIN cargo_files cf ON cf.id=ci.cargoFileId
        WHERE cf.arrangement='PURCHASED' ORDER BY cf.id DESC, ci.sortOrder, ci.id""")
    fun observeItemProfit(): Flow<List<ItemProfitRow>>

    @Query("""SELECT a.code AS accountCode, a.title AS accountTitle, a.accountType AS accountType,
        COALESCE(SUM(l.debitRial),0) AS debitRial, COALESCE(SUM(l.creditRial),0) AS creditRial
        FROM accounts a LEFT JOIN journal_lines l ON l.accountCode=a.code
        GROUP BY a.code,a.title,a.accountType ORDER BY a.code""")
    fun observeTrialBalance(): Flow<List<TrialBalanceRow>>

    @Query("""SELECT l.id AS lineId, je.createdAt AS occurredAt, je.entryNumber AS entryNumber,
        je.description AS description, l.debitRial AS debitRial, l.creditRial AS creditRial
        FROM journal_lines l JOIN journal_entries je ON je.id=l.entryId
        WHERE l.accountCode=:accountCode ORDER BY je.createdAt,l.id""")
    fun observeLedger(accountCode: String): Flow<List<LedgerRawRow>>

    @Query("""SELECT l.personId AS personId, p.name AS personName, l.accountCode AS accountCode,
        a.title AS accountTitle, l.debitRial AS debitRial, l.creditRial AS creditRial,
        je.createdAt AS occurredAt, je.entryNumber AS entryNumber, je.description AS description
        FROM journal_lines l JOIN journal_entries je ON je.id=l.entryId
        JOIN persons p ON p.id=l.personId LEFT JOIN accounts a ON a.code=l.accountCode
        WHERE l.personId=:personId ORDER BY je.createdAt,l.id""")
    fun observePersonLedger(personId: Long): Flow<List<PersonLedgerRow>>

    @Query("SELECT * FROM accounts WHERE isActive=1 ORDER BY code")
    fun observeAccounts(): Flow<List<AccountEntity>>

    @Query("""SELECT p.id AS personId, p.name AS personName, l.accountCode AS accountCode,
        a.title AS accountTitle, SUM(l.debitRial-l.creditRial) AS balanceRial
        FROM journal_lines l JOIN persons p ON p.id=l.personId JOIN accounts a ON a.code=l.accountCode
        WHERE l.personId IS NOT NULL AND l.accountCode IN ('1101','2101','2201')
        GROUP BY p.id,p.name,l.accountCode,a.title HAVING SUM(l.debitRial-l.creditRial) != 0
        ORDER BY p.name,l.accountCode""")
    fun observePartyBalances(): Flow<List<PartyBalanceRow>>
}

/** DAO توسعه‌یافته برای اشخاص چندنقشی، حساب‌های بانکی، هزینه‌ها و شرکا. */
@Dao
abstract class ExtendedFinanceDao {
    @Query("SELECT * FROM operational_settings WHERE settingKey LIKE :prefix ORDER BY settingValue")
    abstract fun observeOperationalSettings(prefix: String): Flow<List<OperationalSettingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun saveOperationalSetting(item: OperationalSettingEntity)

    @Query("DELETE FROM operational_settings WHERE settingKey = :key")
    abstract suspend fun deleteOperationalSetting(key: String)
    @Insert abstract suspend fun insertPersonRoleInternal(item: PersonRoleEntity): Long
    @Insert abstract suspend fun insertBankAccountInternal(item: BankAccountEntity): Long
    @Insert abstract suspend fun insertExpenseInternal(item: ExpenseRecordEntity): Long
    @Insert abstract suspend fun insertShareholderProfileInternal(item: ShareholderProfileEntity): Long
    @Insert abstract suspend fun insertShareholderTransactionInternal(item: ShareholderTransactionEntity): Long
    @Insert abstract suspend fun insertJournalEntryInternal(item: JournalEntryEntity): Long
    @Insert abstract suspend fun insertJournalLinesInternal(items: List<JournalLineEntity>)
    @Insert abstract suspend fun insertAuditInternal(item: AuditLogEntity)
    @Insert abstract suspend fun insertBankAccount(item: BankAccountEntity): Long
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertShareholderProfile(item: ShareholderProfileEntity): Long

    @Query("SELECT * FROM person_roles WHERE personId=:personId ORDER BY role")
    abstract fun observePersonRoles(personId: Long): Flow<List<PersonRoleEntity>>
    @Query("SELECT * FROM bank_accounts WHERE isActive=1 ORDER BY title")
    abstract fun observeBankAccounts(): Flow<List<BankAccountEntity>>
    @Query("SELECT * FROM expense_records ORDER BY createdAt DESC")
    abstract fun observeExpenses(): Flow<List<ExpenseRecordEntity>>
    @Query("SELECT * FROM shareholder_profiles ORDER BY personId")
    abstract fun observeShareholderProfiles(): Flow<List<ShareholderProfileEntity>>
    @Query("SELECT * FROM shareholder_transactions WHERE personId=:personId ORDER BY createdAt DESC")
    abstract fun observeShareholderTransactions(personId: Long): Flow<List<ShareholderTransactionEntity>>
    @Query("SELECT COALESCE(SUM(amountRial),0) FROM expense_records WHERE cargoFileId=:cargoId")
    abstract suspend fun cargoExpenses(cargoId: Long): Long

    @Transaction
    open suspend fun addPersonRole(item: PersonRoleEntity): Long {
        require(item.role in setOf("OWNER", "BUYER", "DRIVER", "PARTNER", "SUPPLIER"))
        require(item.personId > 0)
        return insertPersonRoleInternal(item)
    }

    @Transaction
    open suspend fun addExpense(item: ExpenseRecordEntity, entryNumber: String): Long {
        require(item.amountRial > 0) { "مبلغ هزینه باید بیشتر از صفر باشد." }
        require(item.title.isNotBlank()) { "عنوان هزینه الزامی است." }
        require(item.paymentAccountCode in setOf("1001", "1002")) { "حساب پرداخت نامعتبر است." }
        val id = insertExpenseInternal(item)
        val entryId = insertJournalEntryInternal(JournalEntryEntity(
            entryNumber = entryNumber, sourceType = "EXPENSE", sourceId = id,
            description = "هزینه: ${item.title}"
        ))
        insertJournalLinesInternal(listOf(
            JournalLineEntity(entryId = entryId, accountCode = "5300", debitRial = item.amountRial, creditRial = 0, personId = item.personId),
            JournalLineEntity(entryId = entryId, accountCode = item.paymentAccountCode, debitRial = 0, creditRial = item.amountRial, personId = item.personId)
        ))
        insertAuditInternal(AuditLogEntity(entityType = "EXPENSE", entityId = id, action = "CREATE", detail = "ثبت هزینه ${item.amountRial} ریال"))
        return id
    }

    @Transaction
    open suspend fun addShareholderCapital(item: ShareholderTransactionEntity, entryNumber: String): Long {
        require(item.personId > 0 && item.amountRial > 0) { "شریک و مبلغ معتبر الزامی است." }
        require(item.transactionType == "CONTRIBUTION" || item.transactionType == "WITHDRAWAL") {
            "در این عملیات فقط آورده و برداشت قابل ثبت است؛ تخصیص سود و زیان نیازمند بستن دوره مالی است."
        }
        require(item.accountCode in setOf("1001", "1002")) { "حساب صندوق یا بانک را انتخاب کنید." }
        val id = insertShareholderTransactionInternal(item)
        val entryId = insertJournalEntryInternal(JournalEntryEntity(
            entryNumber = entryNumber, sourceType = "SHAREHOLDER_${item.transactionType}", sourceId = id,
            description = if (item.transactionType == "CONTRIBUTION") "آورده شریک" else "برداشت شریک"
        ))
        val capitalCode = if (item.transactionType == "CONTRIBUTION") "3101" else "3102"
        val lines = if (item.transactionType == "CONTRIBUTION") listOf(
            JournalLineEntity(entryId = entryId, accountCode = item.accountCode, debitRial = item.amountRial, creditRial = 0),
            JournalLineEntity(entryId = entryId, accountCode = capitalCode, debitRial = 0, creditRial = item.amountRial, personId = item.personId)
        ) else listOf(
            JournalLineEntity(entryId = entryId, accountCode = capitalCode, debitRial = item.amountRial, creditRial = 0, personId = item.personId),
            JournalLineEntity(entryId = entryId, accountCode = item.accountCode, debitRial = 0, creditRial = item.amountRial)
        )
        insertJournalLinesInternal(lines)
        insertAuditInternal(AuditLogEntity(entityType = "SHAREHOLDER", entityId = id, action = item.transactionType, detail = "مبلغ ${item.amountRial} ریال"))
        return id
    }
}
