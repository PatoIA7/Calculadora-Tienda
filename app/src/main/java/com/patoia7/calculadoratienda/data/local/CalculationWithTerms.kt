package com.patoia7.calculadoratienda.data.local

import androidx.room.Embedded
import androidx.room.Relation

data class CalculationWithTerms(
    @Embedded
    val calculation: CalculationEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "calculationId"
    )
    val terms: List<CalculationTermEntity>
) {
    val orderedTerms: List<CalculationTermEntity>
        get() = terms.sortedBy { it.position }
}
