package ir.barforooshi.app.domain

import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode

/** قواعد مالی مستقل از رابط کاربری؛ وزن به گرم و مبلغ به ریال است. */
object FinancialRules {
    private val THOUSAND = BigInteger.valueOf(1_000L)
    private val TEN_THOUSAND = BigInteger.valueOf(10_000L)

    /**
     * Converts a kilogram value to integer grams without floating-point rounding.
     * Persian/Arabic digits and decimal separators are accepted; precision beyond one gram is rejected.
     */
    fun kilogramsToGrams(input: String): Long? {
        val normalized = buildString {
            input.trim().forEach { ch ->
                when {
                    ch in '۰'..'۹' -> append(('0'.code + ch.code - '۰'.code).toChar())
                    ch in '٠'..'٩' -> append(('0'.code + ch.code - '٠'.code).toChar())
                    ch == '٫' -> append('.')
                    ch == ',' || ch == '،' -> append('.')
                    ch == '٬' || ch.isWhitespace() -> Unit
                    else -> append(ch)
                }
            }
        }
        if (normalized.isEmpty() || !normalized.matches(Regex("(?:[0-9]+(?:\\.[0-9]{0,3})?|\\.[0-9]{1,3})"))) {
            return null
        }
        return runCatching {
            BigDecimal(normalized)
                .movePointRight(3)
                .setScale(0, RoundingMode.UNNECESSARY)
                .longValueExact()
        }.getOrNull()
    }

    /** Exact integer-rial amount for weight in grams and price per kilogram, rounded half-up. */
    fun purchaseGoodsAmountRial(weightGrams: Long, pricePerKgRial: Long): Long {
        require(weightGrams >= 0 && pricePerKgRial >= 0)
        val numerator = BigInteger.valueOf(weightGrams).multiply(BigInteger.valueOf(pricePerKgRial))
        return numerator.add(THOUSAND.divide(BigInteger.valueOf(2L))).divide(THOUSAND).longValueExact()
    }

    /** Allocates a total cost proportionally to a weight, with exact integer arithmetic and half-up rounding. */
    fun proportionalCostRial(totalCostRial: Long, partWeightGrams: Long, basisWeightGrams: Long): Long {
        require(totalCostRial >= 0 && partWeightGrams >= 0 && basisWeightGrams > 0)
        val denominator = BigInteger.valueOf(basisWeightGrams)
        val numerator = BigInteger.valueOf(totalCostRial).multiply(BigInteger.valueOf(partWeightGrams))
        return numerator.add(denominator.divide(BigInteger.valueOf(2L))).divide(denominator).longValueExact()
    }

    /** Full purchase cost includes unloading, which is added after the goods amount is rounded to rials. */
    fun purchaseCostRial(weightGrams: Long, pricePerKgRial: Long, unloadingCostRial: Long): Long {
        require(unloadingCostRial >= 0)
        return Math.addExact(purchaseGoodsAmountRial(weightGrams, pricePerKgRial), unloadingCostRial)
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
