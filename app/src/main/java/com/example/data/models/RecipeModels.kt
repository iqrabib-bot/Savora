package com.example.data.models

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

// ==========================================
// 1. DOMAIN & WEB MODELS
// ==========================================

/**
 * Domain model representing a fully parsed recipe with clean list of ingredients.
 */
data class Recipe(
    val id: String,
    val name: String,
    val thumbnail: String,
    val category: String,
    val instructions: List<String>, // Parsed step-by-step
    val ingredients: List<IngredientItem>,
    val cookingTime: Int, // Derived pseudo cooking time in minutes
    val isFavorite: Boolean = false
) {
    // Generate a pseudo cooking time based on the recipe's ID hash code (range: 15–60 mins)
    companion object {
        fun calculateDerivedCookingTime(recipeId: String): Int {
            val hash = Math.abs(recipeId.hashCode())
            return 15 + (hash % 46) // Will yield 15 to 60 minutes
        }
    }
}

data class IngredientItem(
    val name: String,
    val measure: String
)

/**
 * Domain model representing nutritional value of ingredients computed via CalorieNinjas API.
 */
@JsonClass(generateAdapter = true)
data class Nutrition(
    val calories: Double = 0.0,
    val protein: Double = 0.0,
    val carbohydrates: Double = 0.0,
    val fat: Double = 0.0,
    val sugar: Double = 0.0,
    val sodium: Double = 0.0, // in mg
    val fiber: Double = 0.0
)

// ==========================================
// 2. THE MEAL DB API SPECIFIC SCHEMAS
// ==========================================

@JsonClass(generateAdapter = true)
data class TheMealDBResponse(
    val meals: List<Map<String, Any?>>?
)

@JsonClass(generateAdapter = true)
data class CategoryResponse(
    val categories: List<TheMealDBCategory>?
)

@JsonClass(generateAdapter = true)
data class TheMealDBCategory(
    val idCategory: String,
    val strCategory: String,
    val strCategoryThumb: String,
    val strCategoryDescription: String?
)

// ==========================================
// 3. CALORIE NINJAS NUTRITION API SCHEMAS
// ==========================================

@JsonClass(generateAdapter = true)
data class CalorieNinjasResponse(
    val items: List<CalorieNinjasItem>?
)

@JsonClass(generateAdapter = true)
data class CalorieNinjasItem(
    val name: String,
    val calories: Double,
    val protein_g: Double,
    val carbohydrates_total_g: Double,
    val fat_total_g: Double,
    val sugar_g: Double,
    val sodium_mg: Double,
    val fiber_g: Double
)

// ==========================================
// 4. LOCAL PERSISTENCE ROOM ENTITIES
// ==========================================

/**
 * Represents a user's favorited recipe stored offline.
 */
@Entity(tableName = "favorites")
data class FavoriteRecipe(
    @PrimaryKey val idMeal: String,
    val strMeal: String,
    val strMealThumb: String,
    val strCategory: String,
    val strInstructions: String,
    val ingredientsJson: String, // Stored as comma or newline-separated string
    val cookingTime: Int,
    val dateAdded: Long = System.currentTimeMillis()
)

/**
 * Represents a scheduled meal on the calendar.
 */
@Entity(tableName = "meal_plans")
data class MealPlan(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val date: String, // Formatted as YYYY-MM-DD
    val slot: String, // BREAKFAST, LUNCH, DINNER, SNACK
    val idMeal: String,
    val strMeal: String,
    val strMealThumb: String,
    val strCategory: String,
    val cookingTime: Int
)

enum class MealSlot(val label: String, val iconUnicode: String) {
    BREAKFAST("Breakfast", "🍳"),
    LUNCH("Lunch", "🥙"),
    DINNER("Dinner", "🍛"),
    SNACK("Snack", "🍎")
}

/**
 * Local cache of recipes fetched from network for uninterrupted offline access.
 */
@Entity(tableName = "cached_recipes")
data class CachedRecipe(
    @PrimaryKey val idMeal: String,
    val strMeal: String,
    val strMealThumb: String,
    val strCategory: String,
    val strInstructions: String,
    val ingredientsJson: String,
    val cookingTime: Int,
    val cachedTime: Long = System.currentTimeMillis()
)

/**
 * Tracks stats of recipe viewed for analytics.
 */
@Entity(tableName = "recipe_views")
data class RecipeViewLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val recipeId: String,
    val recipeName: String,
    val category: String,
    val timestamp: Long = System.currentTimeMillis()
)
