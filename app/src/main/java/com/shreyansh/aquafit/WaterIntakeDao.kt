package com.shreyansh.aquafit

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface WaterIntakeDao {

    @Insert
    suspend fun insertWaterIntake(
        waterIntake: WaterIntakeEntity
    )

    @Query(
        "SELECT * FROM water_intake ORDER BY timestamp DESC"
    )
    suspend fun getAllWaterIntakes():
            List<WaterIntakeEntity>

    @Query("SELECT SUM(amount) FROM water_intake WHERE timestamp >= :startOfDay AND timestamp <= :endOfDay")
    suspend fun getIntakeForPeriod(startOfDay: Long, endOfDay: Long): Int?

    @Query("DELETE FROM water_intake WHERE timestamp >= :startOfDay AND timestamp <= :endOfDay")
    suspend fun deleteIntakeForPeriod(startOfDay: Long, endOfDay: Long)

    @Query("DELETE FROM water_intake")
    suspend fun deleteAllData()
}
