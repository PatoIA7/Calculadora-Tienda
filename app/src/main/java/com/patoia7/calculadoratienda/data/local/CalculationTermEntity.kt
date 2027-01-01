package com.patoia7.calculadoratienda.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "calculation_terms",
    foreignKeys = [
        ForeignKey(
            entity = CalculationEntity::class,
            parentColumns = ["id"],
            childColumns = ["calculationId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["calculationId"])]
)
data class CalculationTermEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val calculationId: Long,
    val position: Int,
    val operatorSymbol: String?,
    val valueText: String,
    val label: String?
)
