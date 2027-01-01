package com.patoia7.calculadoratienda.ui.calculator

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

data class ProfitMarginBreakdown(
    val cost: BigDecimal,
    val units: Int,
    val percent: BigDecimal,
    val percentLabel: String,
    // Total del paquete / compra
    val profitAmount: BigDecimal,
    val profitAmountDisplay: String,
    val profitAmountExact: String,
    val totalWithProfit: BigDecimal,
    val totalWithProfitDisplay: String,
    val totalWithProfitExact: String,
    // Por unidad
    val unitCost: BigDecimal,
    val unitCostDisplay: String,
    val unitCostExact: String,
    val unitSalePrice: BigDecimal,
    val unitSalePriceDisplay: String,
    val unitSalePriceExact: String,
    val unitSalePriceRounded05: BigDecimal,
    val unitSalePriceRounded05Display: String,
    val unitProfit: BigDecimal,
    val unitProfitDisplay: String,
    val unitProfitExact: String,
    // Modo Descuento (-%)
    val discountAmount: BigDecimal,
    val discountAmountDisplay: String,
    val discountAmountExact: String,
    val totalWithDiscount: BigDecimal,
    val totalWithDiscountDisplay: String,
    val totalWithDiscountExact: String,
    val unitDiscountedPrice: BigDecimal,
    val unitDiscountedPriceDisplay: String,
    val unitDiscountedPriceExact: String,
    val unitDiscountedPriceRounded05Display: String
)

object ProfitMarginCalculator {
    private val mathContext = MathContext(16, RoundingMode.HALF_UP)
    private val hundred = BigDecimal(100)
    private val nickel = BigDecimal("0.05")

    fun calculate(
        costInput: String,
        unitsInput: String,
        percentInput: String
    ): ProfitMarginBreakdown? {
        val cost = parseNonNegativeDecimal(costInput) ?: return null
        if (cost.compareTo(BigDecimal.ZERO) <= 0) return null

        val parsedUnits = unitsInput.trim().toIntOrNull()
        val units = if (parsedUnits != null && parsedUnits > 0) parsedUnits else 1
        val unitsDecimal = BigDecimal(units)

        val percent = parseNonNegativeDecimal(percentInput) ?: BigDecimal.ZERO
        val delta = cost.multiply(percent, mathContext).divide(hundred, mathContext)
        val totalWithProfit = cost.add(delta, mathContext)
        val totalWithDiscount = cost.subtract(delta, mathContext).coerceAtLeast(BigDecimal.ZERO)

        val unitCost = cost.divide(unitsDecimal, mathContext)
        val unitProfit = delta.divide(unitsDecimal, mathContext)
        val unitSalePrice = totalWithProfit.divide(unitsDecimal, mathContext)
        val unitSaleRounded05 = roundToNearestFiveCents(unitSalePrice)
        val unitDiscountedPrice = totalWithDiscount.divide(unitsDecimal, mathContext)
        val unitDiscountedRounded05 = roundToNearestFiveCents(unitDiscountedPrice)

        return ProfitMarginBreakdown(
            cost = cost,
            units = units,
            percent = percent,
            percentLabel = ExpressionEvaluator.format(percent),
            profitAmount = delta,
            profitAmountDisplay = formatMoney(delta),
            profitAmountExact = formatExact(delta),
            totalWithProfit = totalWithProfit,
            totalWithProfitDisplay = formatMoney(totalWithProfit),
            totalWithProfitExact = formatExact(totalWithProfit),
            unitCost = unitCost,
            unitCostDisplay = formatMoney(unitCost),
            unitCostExact = formatThreeDecimals(unitCost),
            unitSalePrice = unitSalePrice,
            unitSalePriceDisplay = formatMoney(unitSalePrice),
            unitSalePriceExact = formatThreeDecimals(unitSalePrice),
            unitSalePriceRounded05 = unitSaleRounded05,
            unitSalePriceRounded05Display = formatMoney(unitSaleRounded05),
            unitProfit = unitProfit,
            unitProfitDisplay = formatMoney(unitProfit),
            unitProfitExact = formatThreeDecimals(unitProfit),
            discountAmount = delta,
            discountAmountDisplay = formatMoney(delta),
            discountAmountExact = formatExact(delta),
            totalWithDiscount = totalWithDiscount,
            totalWithDiscountDisplay = formatMoney(totalWithDiscount),
            totalWithDiscountExact = formatExact(totalWithDiscount),
            unitDiscountedPrice = unitDiscountedPrice,
            unitDiscountedPriceDisplay = formatMoney(unitDiscountedPrice),
            unitDiscountedPriceExact = formatThreeDecimals(unitDiscountedPrice),
            unitDiscountedPriceRounded05Display = formatMoney(unitDiscountedRounded05)
        )
    }

    fun roundToNearestFiveCents(value: BigDecimal): BigDecimal {
        val steps = value.divide(nickel, 0, RoundingMode.HALF_UP)
        return steps.multiply(nickel).setScale(2, RoundingMode.HALF_UP)
    }

    fun formatMoney(value: BigDecimal): String {
        return value.setScale(2, RoundingMode.HALF_UP).toPlainString()
    }

    fun formatThreeDecimals(value: BigDecimal): String {
        return value.setScale(3, RoundingMode.HALF_UP).toPlainString()
    }

    fun formatExact(value: BigDecimal): String {
        return if (value.compareTo(BigDecimal.ZERO) == 0) {
            "0"
        } else {
            value.setScale(4, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
        }
    }

    private fun parseNonNegativeDecimal(raw: String): BigDecimal? {
        val normalized = raw.trim().replace(',', '.')
        if (normalized.isEmpty() || normalized == ".") return null
        val cleaned = if (normalized.endsWith(".")) normalized.dropLast(1) else normalized
        val value = cleaned.toBigDecimalOrNull() ?: return null
        return if (value >= BigDecimal.ZERO) value else null
    }
}
