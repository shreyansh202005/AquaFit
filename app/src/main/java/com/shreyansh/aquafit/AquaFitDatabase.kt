package com.shreyansh.aquafit

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [WaterIntakeEntity::class, ChatMessage::class, AiReport::class],
    version = 2
)
abstract class AquaFitDatabase :
    RoomDatabase() {

    abstract fun waterIntakeDao():
            WaterIntakeDao

    abstract fun aiDao(): AiDao
}
