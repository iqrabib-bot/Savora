package com.example.data.repository

import android.util.Log
import com.example.core.constants.ApiConstants
import com.example.data.api.CalorieNinjasApi
import com.example.data.api.TheMealDBApi
import com.example.data.local.CachedRecipeDao
import com.example.data.local.FavoriteRecipesDao
import com.example.data.local.MealPlanDao
import com.example.data.local.RecipeViewDao
import com.example.data.models.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class SavoraRepository(
    private val mealDBApi: TheMealDBApi,
    private val calorieNinjasApi: CalorieNinjasApi,
    private val favoriteDao: FavoriteRecipesDao,
    private val mealPlanDao: MealPlanDao,
    private val cachedRecipeDao: CachedRecipeDao,
    private val viewDao: RecipeViewDao
) {
    private val tag = "SavoraRepository"

    // ==========================================
    // LOCAL ROOM PERSISTENCE READ FLOWS
    // ==========================================

    val favoritesFlow: Flow<List<Recipe>> = favoriteDao.getFavorites().map { list ->
        list.map { favoriteToRecipe(it) }
    }

    val mealPlansFlow: Flow<List<MealPlan>> = mealPlanDao.getAllMealPlansFlow()

    val recipeViewLogsFlow: Flow<List<RecipeViewLog>> = viewDao.getAllViewsFlow()

    fun isFavoriteRecipeFlow(idMeal: String): Flow<Boolean> = favoriteDao.isFavoriteFlow(idMeal)

    suspend fun isFavoriteSync(idMeal: String): Boolean = favoriteDao.isFavoriteSync(idMeal)

    // ==========================================
    // RECIPIENTS & SEARCH LOGIC
    // ==========================================

    /**
     * Search recipes from web. Fall back to local search in cached recipes list of same query.
     */
    fun searchRecipes(query: String): Flow<Result<List<Recipe>>> = flow {
        emit(Result.success(emptyList())) // loading start in viewmodel
        try {
            val response = mealDBApi.searchRecipes(query)
            val rawMeals = response.meals
            if (rawMeals != null) {
                // Parse and check if they are in favorites
                val list = rawMeals.mapNotNull { mealMap ->
                    val id = mealMap["idMeal"]?.toString() ?: return@mapNotNull null
                    val isFav = favoriteDao.isFavoriteSync(id)
                    mapMealMapToRecipe(mealMap, isFav)
                }

                // Cache search results for offline
                withContext(Dispatchers.IO) {
                    val cachedList = list.map { recipeToCachedRecipe(it) }
                    cachedRecipeDao.cacheRecipes(cachedList)
                }
                emit(Result.success(list))
            } else {
                emit(Result.success(emptyList()))
            }
        } catch (e: Exception) {
            Log.e(tag, "searchRecipes network failed. Fetching cached instead: ${e.message}")
            try {
                // Return cached list containing query
                val cached = cachedRecipeDao.getAllCachedRecipesSync()
                val list = cached.map { cachedRecipeToRecipe(it, favoriteDao.isFavoriteSync(it.idMeal)) }
                    .filter { it.name.contains(query, ignoreCase = true) }
                emit(Result.success(list))
            } catch (cacheEx: Exception) {
                emit(Result.failure(e))
            }
        }
    }

    /**
     * Category list fetch.
     */
    suspend fun getCategories(): Result<List<TheMealDBCategory>> {
        return try {
            val response = mealDBApi.getCategories()
            Result.success(response.categories ?: emptyList())
        } catch (e: Exception) {
            Log.e(tag, "fetch categories failed: ${e.localizedMessage}")
            Result.failure(e)
        }
    }

    /**
     * Filter recipe details by category name.
     */
    fun getRecipesByCategory(category: String): Flow<Result<List<Recipe>>> = flow {
        try {
            val response = mealDBApi.filterByCategory(category)
            val rawMeals = response.meals
            if (rawMeals != null) {
                // The filter endpoint only returns strMeal, strMealThumb, idMeal.
                // We map them to lightweight Recipe objects, then fetch details if clicked.
                val list = rawMeals.mapNotNull { mealMap ->
                    val id = mealMap["idMeal"]?.toString() ?: return@mapNotNull null
                    val isFav = favoriteDao.isFavoriteSync(id)
                    mapMealMapToRecipe(mealMap, isFav)
                }
                emit(Result.success(list))
            } else {
                emit(Result.success(emptyList()))
            }
        } catch (e: Exception) {
            Log.e(tag, "getRecipesByCategory failed. Serving cached for category: ${e.message}")
            try {
                val cached = cachedRecipeDao.getAllCachedRecipesSync()
                val list = cached.map { cachedRecipeToRecipe(it, favoriteDao.isFavoriteSync(it.idMeal)) }
                    .filter { it.category.equals(category, ignoreCase = true) }
                emit(Result.success(list))
            } catch (ex: Exception) {
                Result.failure<List<Recipe>>(e)
            }
        }
    }

    /**
     * Gets a comprehensive recipe detail. Check favorites, database, or network.
     */
    suspend fun getRecipeDetails(id: String): Result<Recipe> {
        if (id.startsWith("gemini_")) {
            return try {
                val cached = cachedRecipeDao.getCachedRecipeById(id)
                if (cached != null) {
                    val isFav = favoriteDao.isFavoriteSync(id)
                    val recipe = cachedRecipeToRecipe(cached, isFav)
                    viewDao.insertViewLog(RecipeViewLog(recipeId = recipe.id, recipeName = recipe.name, category = recipe.category))
                    Result.success(recipe)
                } else {
                    // Try to restore from Favorites database
                    val favFlowValue = favoriteDao.isFavoriteSync(id)
                    if (favFlowValue) {
                        val favList = favoriteDao.getFavorites().first()
                        val matched = favList.find { it.idMeal == id }
                        if (matched != null) {
                            val recipe = favoriteToRecipe(matched)
                            Result.success(recipe)
                        } else {
                            Result.failure(Exception("No cached recipe offline"))
                        }
                    } else {
                        Result.failure(Exception("Gemini recipe not found in cache"))
                    }
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

        return try {
            // Log this recipe view for analytics page
            val response = mealDBApi.lookupRecipe(id)
            val rawMeal = response.meals?.firstOrNull()
            if (rawMeal != null) {
                val isFav = favoriteDao.isFavoriteSync(id)
                val recipe = mapMealMapToRecipe(rawMeal, isFav)
                if (recipe != null) {
                    // Cache details
                    cachedRecipeDao.cacheRecipe(recipeToCachedRecipe(recipe))
                    // Log view limit to 1 per session/quick interval
                    viewDao.insertViewLog(RecipeViewLog(recipeId = recipe.id, recipeName = recipe.name, category = recipe.category))
                    Result.success(recipe)
                } else {
                    Result.failure(Exception("Failed to decode recipe fields"))
                }
            } else {
                Result.failure(Exception("Recipe not found"))
            }
        } catch (e: Exception) {
            Log.e(tag, "getRecipeDetails network failure, checking cache for $id")
            try {
                val cached = cachedRecipeDao.getCachedRecipeById(id)
                if (cached != null) {
                    val isFav = favoriteDao.isFavoriteSync(id)
                    val recipe = cachedRecipeToRecipe(cached, isFav)
                    viewDao.insertViewLog(RecipeViewLog(recipeId = recipe.id, recipeName = recipe.name, category = recipe.category))
                    Result.success(recipe)
                } else {
                    // Try to restore from Favorites database
                    val favFlowValue = favoriteDao.isFavoriteSync(id)
                    if (favFlowValue) {
                        val favList = favoriteDao.getFavorites().first()
                        val matched = favList.find { it.idMeal == id }
                        if (matched != null) {
                            val recipe = favoriteToRecipe(matched)
                            Result.success(recipe)
                        } else {
                            Result.failure(Exception("No cached recipe offline"))
                        }
                    } else {
                        Result.failure(e)
                    }
                }
            } catch (ex: Exception) {
                Result.failure(e)
            }
        }
    }

    // ==========================================
    // NUTRITION ANALYSIS LOGIC
    // ==========================================

    /**
     * Analyze recipe nutrients from CalorieNinjas API.
     */
    suspend fun getNutritionForIngredients(ingredients: List<IngredientItem>, userKeyOverride: String? = null): Result<Nutrition> {
        if (ingredients.isEmpty()) return Result.success(Nutrition())
        
        // Assemble ingredients into a clean comma prompt
        val queryStr = ingredients.joinToString(", ") { "${it.measure} ${it.name}" }
        val finalApiKey = if (!userKeyOverride.isNullOrBlank() && userKeyOverride != ApiConstants.CALORIE_NINJAS_API_KEY) {
            userKeyOverride
        } else {
            ApiConstants.CALORIE_NINJAS_API_KEY
        }

        if (finalApiKey == "PLACEHOLDER_CALORIE_NINJAS_API_KEY") {
            Log.w(tag, "No CalorieNinjas API Key configured")
            return Result.failure(Exception("CalorieNinjas api key is missing. Add your key in Settings!"))
        }

        return try {
            val response = calorieNinjasApi.getNutrition(finalApiKey, queryStr)
            val items = response.items
            if (!items.isNullOrEmpty()) {
                // Sum all computed nutrition items
                var calories = 0.0
                var protein = 0.0
                var carbs = 0.0
                var fat = 0.0
                var sugar = 0.0
                var sodium = 0.0
                var fiber = 0.0

                for (item in items) {
                    calories += item.calories
                    protein += item.protein_g
                    carbs += item.carbohydrates_total_g
                    fat += item.fat_total_g
                    sugar += item.sugar_g
                    sodium += item.sodium_mg
                    fiber += item.fiber_g
                }

                Result.success(
                    Nutrition(
                        calories = calories,
                        protein = protein,
                        carbohydrates = carbs,
                        fat = fat,
                        sugar = sugar,
                        sodium = sodium,
                        fiber = fiber
                    )
                )
            } else {
                Result.success(Nutrition()) // Empty items returned
            }
        } catch (e: Exception) {
            Log.e(tag, "getNutritionForIngredients error: ${e.message}")
            Result.failure(e)
        }
    }

    // ==========================================
    // MUTATION FUNCTIONS (FAVORITES & PLANS)
    // ==========================================

    suspend fun addFavorite(recipe: Recipe) {
        withContext(Dispatchers.IO) {
            favoriteDao.addFavorite(recipeToFavorite(recipe))
        }
    }

    suspend fun removeFavorite(idMeal: String) {
        withContext(Dispatchers.IO) {
            favoriteDao.removeFavorite(idMeal)
        }
    }

    suspend fun insertMealPlan(date: String, slot: MealSlot, recipe: Recipe) {
        withContext(Dispatchers.IO) {
            val mealPlan = MealPlan(
                date = date,
                slot = slot.name,
                idMeal = recipe.id,
                strMeal = recipe.name,
                strMealThumb = recipe.thumbnail,
                strCategory = recipe.category,
                cookingTime = recipe.cookingTime
            )
            mealPlanDao.insertMealPlan(mealPlan)
        }
    }

    suspend fun deleteMealPlan(id: Int) {
        withContext(Dispatchers.IO) {
            mealPlanDao.deleteMealPlan(id)
        }
    }

    // ==========================================
    // DATA MAPPERS CODES
    // ==========================================

    private fun favoriteToRecipe(fav: FavoriteRecipe): Recipe {
        val steps = fav.strInstructions.split("|").filter { it.isNotEmpty() }
        val ingredients = fav.ingredientsJson.split(";").mapNotNull {
            val parts = it.split("|")
            if (parts.size >= 2) IngredientItem(parts[0], parts[1]) else null
        }
        return Recipe(
            id = fav.idMeal,
            name = fav.strMeal,
            thumbnail = fav.strMealThumb,
            category = fav.strCategory,
            instructions = steps,
            ingredients = ingredients,
            cookingTime = fav.cookingTime,
            isFavorite = true
        )
    }

    private fun recipeToFavorite(recipe: Recipe): FavoriteRecipe {
        val ingredientsJson = recipe.ingredients.joinToString(";") { "${it.name}|${it.measure}" }
        return FavoriteRecipe(
            idMeal = recipe.id,
            strMeal = recipe.name,
            strMealThumb = recipe.thumbnail,
            strCategory = recipe.category,
            strInstructions = recipe.instructions.joinToString("|"),
            ingredientsJson = ingredientsJson,
            cookingTime = recipe.cookingTime
        )
    }

    private fun recipeToCachedRecipe(recipe: Recipe): CachedRecipe {
        val ingredientsJson = recipe.ingredients.joinToString(";") { "${it.name}|${it.measure}" }
        return CachedRecipe(
            idMeal = recipe.id,
            strMeal = recipe.name,
            strMealThumb = recipe.thumbnail,
            strCategory = recipe.category,
            strInstructions = recipe.instructions.joinToString("|"),
            ingredientsJson = ingredientsJson,
            cookingTime = recipe.cookingTime
        )
    }

    private fun cachedRecipeToRecipe(cached: CachedRecipe, isFav: Boolean): Recipe {
        val steps = cached.strInstructions.split("|").filter { it.isNotEmpty() }
        val ingredients = cached.ingredientsJson.split(";").mapNotNull {
            val parts = it.split("|")
            if (parts.size >= 2) IngredientItem(parts[0], parts[1]) else null
        }
        return Recipe(
            id = cached.idMeal,
            name = cached.strMeal,
            thumbnail = cached.strMealThumb,
            category = cached.strCategory,
            instructions = steps,
            ingredients = ingredients,
            cookingTime = cached.cookingTime,
            isFavorite = isFav
        )
    }

    private fun mapMealMapToRecipe(map: Map<String, Any?>, isFav: Boolean): Recipe? {
        val idMeal = map["idMeal"]?.toString() ?: return null
        val strMeal = map["strMeal"]?.toString() ?: "Recipe"
        val strMealThumb = map["strMealThumb"]?.toString() ?: ""
        val strCategory = map["strCategory"]?.toString() ?: "General"
        val strInstructions = map["strInstructions"]?.toString() ?: ""

        val steps = if (strInstructions.isNotBlank()) {
            strInstructions.split(Regex("(?<=\\.)\\s+|\\r?\\n+"))
                .map { it.trim() }
                .filter { it.isNotEmpty() && it.length > 3 }
        } else {
            emptyList()
        }

        // Search flat layout from 1 to 20 for ingredients
        val ingredients = mutableListOf<IngredientItem>()
        for (i in 1..20) {
            val ingredient = map["strIngredient$i"]?.toString()?.trim()
            val measure = map["strMeasure$i"]?.toString()?.trim() ?: ""
            if (!ingredient.isNullOrEmpty()) {
                ingredients.add(IngredientItem(ingredient, measure))
            }
        }

        return Recipe(
            id = idMeal,
            name = strMeal,
            thumbnail = strMealThumb,
            category = strCategory,
            instructions = steps,
            ingredients = ingredients,
            cookingTime = Recipe.calculateDerivedCookingTime(idMeal),
            isFavorite = isFav
        )
    }
}
