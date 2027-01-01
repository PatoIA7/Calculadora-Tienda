package com.patoia7.calculadoratienda.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface CalculationDao {
    @Transaction
    @Query("SELECT * FROM calculations ORDER BY timestampMillis DESC, id DESC")
    fun observeHistory(): Flow<List<CalculationWithTerms>>

    @Insert
    suspend fun insertCalculation(calculation: CalculationEntity): Long

    @Insert
    suspend fun insertTerms(terms: List<CalculationTermEntity>)

    @Transaction
    suspend fun insertCalculationWithTerms(
        calculation: CalculationEntity,
        terms: List<CalculationTermEntity>
    ): Long {
        val calcId = insertCalculation(calculation)
        val termsWithId = terms.map { it.copy(calculationId = calcId) }
        insertTerms(termsWithId)
        return calcId
    }

    @Query("UPDATE calculations SET title = :title WHERE id = :id")
    suspend fun updateCalculationTitle(id: Long, title: String?)

    @Query("DELETE FROM calculations WHERE id = :id")
    suspend fun deleteCalculation(id: Long)

    @Query("DELETE FROM calculations")
    suspend fun clearAll()
}
