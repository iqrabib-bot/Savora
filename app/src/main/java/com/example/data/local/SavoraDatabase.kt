package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.models.CachedRecipe
import com.example.data.models.FavoriteRecipe
import com.example.data.models.MealPlan
import com.example.data.models.RecipeViewLog

@Database(
    entities = [
        FavoriteRecipe::class,
        MealPlan::class,
        CachedRecipe::class,
        RecipeViewLog::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SavoraDatabase : RoomDatabase() {

    abstract fun favoritesDao(): FavoriteRecipesDao
    abstract fun mealPlanDao(): MealPlanDao
    abstract fun cachedRecipeDao(): CachedRecipeDao
    abstract fun recipeViewDao(): RecipeViewDao

    companion object {
        @Volatile
        private var INSTANCE: SavoraDatabase? = null

        fun getDatabase(context: Context): SavoraDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    SavoraDatabase::class.java,
                    "savora_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
