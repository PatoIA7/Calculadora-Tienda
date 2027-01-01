package com.patoia7.calculadoratienda

import com.patoia7.calculadoratienda.ui.calculator.ProfitMarginCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ProfitMarginCalculatorTest {

    @Test
    fun calculatesBulkPackProfitAndDiscountBreakdown() {
        val breakdown = ProfitMarginCalculator.calculate(
            costInput = "8.75",
            unitsInput = "15",
            percentInput = "10"
        )
        assertNotNull(breakdown)
        val result = breakdown!!

        assertEquals(15, result.units)
        assertEquals("10", result.percentLabel)

        // Package totals (+%)
        assertEquals("0.88", result.profitAmountDisplay)
        assertEquals("0.875", result.profitAmountExact)
        assertEquals("9.63", result.totalWithProfitDisplay)
        assertEquals("9.625", result.totalWithProfitExact)

        // Unit breakdown (+%)
        assertEquals("0.58", result.unitCostDisplay)
        assertEquals("0.583", result.unitCostExact)
        assertEquals("0.64", result.unitSalePriceDisplay)
        assertEquals("0.642", result.unitSalePriceExact)
        assertEquals("0.65", result.unitSalePriceRounded05Display)
        assertEquals("0.06", result.unitProfitDisplay)
        assertEquals("0.058", result.unitProfitExact)

        // Discount mode (-%)
        assertEquals("0.88", result.discountAmountDisplay)
        assertEquals("0.875", result.discountAmountExact)
        assertEquals("7.88", result.totalWithDiscountDisplay)
        assertEquals("7.875", result.totalWithDiscountExact)
        assertEquals("0.53", result.unitDiscountedPriceDisplay)
        assertEquals("0.525", result.unitDiscountedPriceExact)
    }

    @Test
    fun defaultsUnitsToOneWhenBlankOrZero() {
        val blank = ProfitMarginCalculator.calculate("10", "", "20")
        assertNotNull(blank)
        assertEquals(1, blank!!.units)
        assertEquals("12.00", blank.totalWithProfitDisplay)
        assertEquals("8.00", blank.totalWithDiscountDisplay)

        val zero = ProfitMarginCalculator.calculate("10", "0", "20")
        assertNotNull(zero)
        assertEquals(1, zero!!.units)
    }

    @Test
    fun returnsNullForInvalidOrZeroCost() {
        assertNull(ProfitMarginCalculator.calculate("", "10", "10"))
        assertNull(ProfitMarginCalculator.calculate("0", "10", "10"))
        assertNull(ProfitMarginCalculator.calculate(".", "10", "10"))
    }
}
