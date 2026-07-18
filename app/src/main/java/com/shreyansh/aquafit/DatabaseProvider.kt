package com.shreyansh.aquafit

import android.content.Context
import androidx.room.Room

object DatabaseProvider {

    @Volatile
    private var INSTANCE: AquaFitDatabase? = null

    fun getDatabase(
        context: Context
    ): AquaFitDatabase {

        return INSTANCE ?: synchronized(this) {

            val instance = Room.databaseBuilder(
                context.applicationContext,
                AquaFitDatabase::class.java,
                "aquafit_database"
            )
                .fallbackToDestructiveMigration()
                .build()

            INSTANCE = instance

            instance
        }
    }
}