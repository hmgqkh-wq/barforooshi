package ir.barforooshi.app.domain

import java.math.BigInteger

/** قواعد مالی مستقل از رابط کاربری؛ وزن به گرم و مبلغ به ریال است. */
object FinancialRules {
    private val THOUSAND = BigInteger.valueOf(1_000L)
    private val TEN_THOUSAND = BigInteger.valueOf(10_000L)

    /** بهای کالا بر اساس وزن گرم و نرخ ریال/کیلوگرم، با گردکردن ریالی؛ سپس هزینه تخلیه افزوده می‌شود. */
    fun purchaseCostRial(weightGrams: Long, pricePerKgRial: Long, unloadingCostRial: Long): Long {
        require(weightGrams >= 0 && pricePerKgRial >= 0 && unloadingCostRial >= 0)
        val numerator = BigInteger.valueOf(weightGrams).multiply(BigInteger.valueOf(pricePerKgRial))
        val goodsCost = numerator.add(THOUSAND.divide(BigInteger.valueOf(2L))).divide(THOUSAND)
        return goodsCost.add(BigInteger.valueOf(unloadingCostRial)).longValueExact()
    }

    /** نرخ درصد با دو رقم اعشار: 500 یعنی 5.00 درصد. */
    fun commissionRial(initialSalesBasisRial: Long, rateBasisPoints: Int): Long {
        require(initialSalesBasisRial >= 0 && rateBasisPoints in 0..10_000)
        return roundedRatio(initialSalesBasisRial, rateBasisPoints.toLong(), TEN_THOUSAND)
    }

    /** مبلغ قابل پرداخت صاحب بار؛ مبنای حق‌العمل فروش ناخالص اولیه است، نه فروش پس از برگشت. */
    fun ownerSettlementPayableRial(
        grossSalesRial: Long,
        returnedSalesRial: Long,
        commissionRial: Long,
        destinationFreightRial: Long,
        otherDeductionsRial: Long,
        advancesRial: Long
    ): Long {
        val values = listOf(grossSalesRial, returnedSalesRial, commissionRial,
            destinationFreightRial, otherDeductionsRial, advancesRial)
        require(values.all { it >= 0 }) { "مقادیر صافی نمی‌توانند منفی باشند." }
        require(returnedSalesRial <= grossSalesRial) { "برگشت از فروش از فروش اولیه بیشتر است." }
        require(commissionRial <= grossSalesRial) { "حق‌العمل از فروش اولیه بیشتر است." }
        return Math.subtractExact(
            Math.subtractExact(Math.subtractExact(Math.subtractExact(
                grossSalesRial - returnedSalesRial, commissionRial), destinationFreightRial),
                otherDeductionsRial), advancesRial
        ).also { require(it >= 0) { "جمع کسورات و پیش‌پرداخت از مبلغ قابل تسویه بیشتر است." } }
    }

    /** کرایه مبدأ با پرداخت صاحب بار کسر نمی‌شود؛ کرایه مقصد پرداخت‌شده توسط مجموعه کسر می‌شود. */
    fun freightDeductionRial(paidAt: String, paidByUs: Boolean, amountRial: Long): Long {
        require(amountRial >= 0)
        return if (paidAt == "DESTINATION" && paidByUs) amountRial else 0L
    }

    fun availableWeightAfterLoss(inputWeightGrams: Long, lossWeightGrams: Long): Long {
        require(inputWeightGrams >= 0 && lossWeightGrams >= 0)
        require(lossWeightGrams <= inputWeightGrams)
        return inputWeightGrams - lossWeightGrams
    }

    /** سود شریک بر اساس درصد سهم معتبر همان دوره. */
    fun partnerProfitRial(distributableProfitRial: Long, shareBasisPoints: Int): Long {
        require(distributableProfitRial >= 0 && shareBasisPoints in 0..10_000)
        return roundedRatio(distributableProfitRial, shareBasisPoints.toLong(), TEN_THOUSAND)
    }

    private fun roundedRatio(value: Long, multiplier: Long, divisor: BigInteger): Long {
        val numerator = BigInteger.valueOf(value).multiply(BigInteger.valueOf(multiplier))
        return numerator.add(divisor.divide(BigInteger.valueOf(2L))).divide(divisor).longValueExact()
    }
}
