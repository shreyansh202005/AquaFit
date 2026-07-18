package com.shreyansh.aquafit

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "water_intake")
data class WaterIntakeEntity(

    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val amount: Int,

    val timestamp: Long
)