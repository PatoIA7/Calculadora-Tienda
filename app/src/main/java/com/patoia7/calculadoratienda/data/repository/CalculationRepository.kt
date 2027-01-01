package com.patoia7.calculadoratienda.data.repository

import com.patoia7.calculadoratienda.data.local.CalculationDao
import com.patoia7.calculadoratienda.data.local.CalculationEntity
import com.patoia7.calculadoratienda.data.local.CalculationTermEntity
import com.patoia7.calculadoratienda.data.local.CalculationWithTerms
import com.patoia7.calculadoratienda.ui.model.ExpressionTerm
import kotlinx.coroutines.flow.Flow

class CalculationRepository(
    private val dao: CalculationDao
) {
    val history: Flow<List<CalculationWithTerms>> = dao.observeHistory()

    suspend fun saveCalculation(
        terms: List<ExpressionTerm>,
        expressionText: String,
        resultText: String,
        title: String? = null
    ): Long {
        val entity = CalculationEntity(
            expressionText = expressionText,
            resultText = resultText,
            hasLabels = terms.any { !it.label.isNullOrBlank() },
            title = title?.trim()?.takeIf { it.isNotEmpty() }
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
        return dao.insertCalculationWithTerms(entity, termEntities)
    }

    suspend fun updateCalculationTitle(id: Long, title: String?) {
        val cleaned = title?.trim()?.takeIf { it.isNotEmpty() }
        dao.updateCalculationTitle(id, cleaned)
    }

    suspend fun deleteCalculation(id: Long) {
        dao.deleteCalculation(id)
    }

    suspend fun clearHistory() {
        dao.clearAll()
    }
}
