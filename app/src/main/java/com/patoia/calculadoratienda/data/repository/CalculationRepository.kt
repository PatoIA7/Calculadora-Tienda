package com.patoia.calculadoratienda.data.repository

import com.patoia.calculadoratienda.data.local.CalculationDao
import com.patoia.calculadoratienda.data.local.CalculationEntity
import com.patoia.calculadoratienda.data.local.CalculationTermEntity
import com.patoia.calculadoratienda.data.local.CalculationWithTerms
import com.patoia.calculadoratienda.ui.model.ExpressionTerm
import kotlinx.coroutines.flow.Flow

class CalculationRepository(
    private val dao: CalculationDao
) {
    val history: Flow<List<CalculationWithTerms>> = dao.observeHistory()

    suspend fun saveCalculation(
        terms: List<ExpressionTerm>,
        expressionText: String,
        resultText: String
    ) {
        val entity = CalculationEntity(
            expressionText = expressionText,
            resultText = resultText,
            hasLabels = terms.any { !it.label.isNullOrBlank() }
        )
        val termEntities = terms.mapIndexed { index, term ->
            CalculationTermEntity(
                calculationId = 0,
                position = index,
                operatorSymbol = term.operator?.symbol,
                valueText = term.valueText,
                label = term.label?.trim()?.takeIf { it.isNotEmpty() }
            )
        }
        dao.insertCalculationWithTerms(entity, termEntities)
    }

    suspend fun deleteCalculation(id: Long) {
        dao.deleteCalculation(id)
    }

    suspend fun clearHistory() {
        dao.clearAll()
    }
}
