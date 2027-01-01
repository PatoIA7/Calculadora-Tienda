package com.patoia7.calculadoratienda.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "calculations")
data class CalculationEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val expressionText: String,
    val resultText: String,
    val hasLabels: Boolean,
    val timestampMillis: Long = System.currentTimeMillis(),
    val title: String? = null
)
