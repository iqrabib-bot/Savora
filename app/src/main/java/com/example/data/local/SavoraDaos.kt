package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.models.CachedRecipe
import com.example.data.models.FavoriteRecipe
import com.example.data.models.MealPlan
import com.example.data.models.RecipeViewLog
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteRecipesDao {
    @Query("SELECT * FROM favorites ORDER BY dateAdded DESC")
    fun getFavorites(): Flow<List<FavoriteRecipe>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE idMeal = :idMeal)")
    fun isFavoriteFlow(idMeal: String): Flow<Boolean>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE idMeal = :idMeal)")
    suspend fun isFavoriteSync(idMeal: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(recipe: FavoriteRecipe)

    @Query("DELETE FROM favorites WHERE idMeal = :idMeal")
    suspend fun removeFavorite(idMeal: String)
}

@Dao
interface MealPlanDao {
    @Query("SELECT * FROM meal_plans ORDER BY date ASC, slot ASC")
    fun getAllMealPlansFlow(): Flow<List<MealPlan>>

    @Query("SELECT * FROM meal_plans WHERE date = :date ORDER BY slot ASC")
    fun getMealPlansForDateFlow(date: String): Flow<List<MealPlan>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMealPlan(mealPlan: MealPlan)

    @Query("DELETE FROM meal_plans WHERE id = :id")
    suspend fun deleteMealPlan(id: Int)
}

@Dao
interface CachedRecipeDao {
    @Query("SELECT * FROM cached_recipes WHERE idMeal = :idMeal")
    suspend fun getCachedRecipeById(idMeal: String): CachedRecipe?

    @Query("SELECT * FROM cached_recipes ORDER BY cachedTime DESC")
    suspend fun getAllCachedRecipesSync(): List<CachedRecipe>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun cacheRecipe(recipe: CachedRecipe)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun cacheRecipes(recipes: List<CachedRecipe>)
}

@Dao
interface RecipeViewDao {
    @Query("SELECT * FROM recipe_views ORDER BY timestamp DESC")
    fun getAllViewsFlow(): Flow<List<RecipeViewLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertViewLog(log: RecipeViewLog)
}
