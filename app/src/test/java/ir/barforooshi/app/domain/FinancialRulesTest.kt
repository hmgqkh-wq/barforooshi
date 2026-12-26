package ir.barforooshi.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class FinancialRulesTest {
    @Test fun commissionUsesInitialSalesBasis() {
        assertEquals(5_000L, FinancialRules.commissionRial(100_000L, 500))
        assertEquals(5_000L, FinancialRules.commissionRial(100_000L, 500))
    }

    @Test fun returnedSaleDoesNotReduceCommissionBasisOrCommission() {
        val commission = FinancialRules.commissionRial(100_000L, 500)
        val payable = FinancialRules.ownerSettlementPayableRial(
            grossSalesRial = 100_000L,
            returnedSalesRial = 90_000L,
            commissionRial = commission,
            destinationFreightRial = 0L,
            otherDeductionsRial = 0L,
            advancesRial = 0L
        )
        assertEquals(5_000L, commission)
        assertEquals(5_000L, payable)
    }

    @Test fun settlementIncludesOnlyExplicitDeductionsAndAdvances() {
        assertEquals(71_000L, FinancialRules.ownerSettlementPayableRial(
            grossSalesRial = 100_000L, returnedSalesRial = 10_000L,
            commissionRial = 5_000L, destinationFreightRial = 2_000L,
            otherDeductionsRial = 1_000L, advancesRial = 11_000L
        ))
    }

    @Test fun purchaseCostRoundsExactlyAndAddsUnloading() {
        assertEquals(1_501L, FinancialRules.purchaseCostRial(1_000L, 1_500L, 1L))
        assertEquals(2L, FinancialRules.purchaseCostRial(1L, 1_500L, 0L))
    }

    @Test fun destinationFreightDeductionFollowsPayerAndLocation() {
        assertEquals(500L, FinancialRules.freightDeductionRial("DESTINATION", true, 500L))
        assertEquals(0L, FinancialRules.freightDeductionRial("ORIGIN", true, 500L))
        assertEquals(0L, FinancialRules.freightDeductionRial("DESTINATION", false, 500L))
    }

    @Test fun lossCannotExceedIntakeWeight() {
        assertEquals(750L, FinancialRules.availableWeightAfterLoss(1_000L, 250L))
        assertThrows(IllegalArgumentException::class.java) {
            FinancialRules.availableWeightAfterLoss(100L, 101L)
        }
    }

    @Test fun arithmeticOverflowIsNotSilentlyAccepted() {
        assertThrows(ArithmeticException::class.java) {
            FinancialRules.purchaseCostRial(Long.MAX_VALUE, Long.MAX_VALUE, 0L)
        }
    }
}
