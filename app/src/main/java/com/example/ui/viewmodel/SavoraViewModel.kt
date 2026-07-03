package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.constants.ApiConstants
import com.example.data.api.CalorieNinjasApi
import com.example.data.api.TheMealDBApi
import com.example.data.local.SavoraDatabase
import com.example.data.models.MealPlan
import com.example.data.models.MealSlot
import com.example.data.models.Nutrition
import com.example.data.models.Recipe
import com.example.data.models.RecipeViewLog
import com.example.data.models.TheMealDBCategory
import com.example.data.repository.SavoraRepository
import com.example.services.audio.VoiceIntroService
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import com.example.data.models.IngredientItem
import com.example.data.models.CachedRecipe

sealed class UIState<out T> {
    object Idle : UIState<Nothing>()
    object Loading : UIState<Nothing>()
    data class Success<out T>(val data: T) : UIState<T>()
    data class Error(val message: String) : UIState<Nothing>()
}

class SavoraViewModel(application: Application) : AndroidViewModel(application) {

    private val tag = "SavoraViewModel"
    private val prefs = application.getSharedPreferences("savora_prefs", Context.MODE_PRIVATE)

    // ==========================================
    // SERVICES & REPOSITORY INIT
    // ==========================================
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.HEADERS
        })
        .build()

    private val mealDBApi: TheMealDBApi = Retrofit.Builder()
        .baseUrl(ApiConstants.THE_MEAL_DB_BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(TheMealDBApi::class.java)

    private val calorieNinjasApi: CalorieNinjasApi = Retrofit.Builder()
        .baseUrl(ApiConstants.CALORIE_NINJAS_BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(CalorieNinjasApi::class.java)

    private val database = SavoraDatabase.getDatabase(application)
    private val repository = SavoraRepository(
        mealDBApi = mealDBApi,
        calorieNinjasApi = calorieNinjasApi,
        favoriteDao = database.favoritesDao(),
        mealPlanDao = database.mealPlanDao(),
        cachedRecipeDao = database.cachedRecipeDao(),
        viewDao = database.recipeViewDao()
    )

    val voiceIntroService = VoiceIntroService(application)

    // ==========================================
    // SYSTEM SETTINGS STATES
    // ==========================================
    private val _isDarkMode = MutableStateFlow(prefs.getBoolean("bg_dark_mode", false))
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    private val _isTtsEnabled = MutableStateFlow(prefs.getBoolean("tts_enabled", true))
    val isTtsEnabled: StateFlow<Boolean> = _isTtsEnabled.asStateFlow()

    private val _hasSeenOnboarding = MutableStateFlow(prefs.getBoolean("onboarding_seen", false))
    val hasSeenOnboarding: StateFlow<Boolean> = _hasSeenOnboarding.asStateFlow()

    private val _calorieNinjasKey = MutableStateFlow(prefs.getString("cn_key_override", ApiConstants.CALORIE_NINJAS_API_KEY) ?: ApiConstants.CALORIE_NINJAS_API_KEY)
    val calorieNinjasKey: StateFlow<String> = _calorieNinjasKey.asStateFlow()

    // ==========================================
    // NETWORK CONNECTIVITY AUTOMATION
    // ==========================================
    private val _isOnline = MutableStateFlow(true)
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    // ==========================================
    // RECIPES & CATEGORIES CORE STATES
    // ==========================================
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    // Max prep time filter on search (range 15-60)
    private val _maxCookingTimeFilter = MutableStateFlow(60)
    val maxCookingTimeFilter: StateFlow<Int> = _maxCookingTimeFilter.asStateFlow()

    // Remote category definitions
    private val _categories = MutableStateFlow<List<TheMealDBCategory>>(emptyList())
    val categories: StateFlow<List<TheMealDBCategory>> = _categories.asStateFlow()

    // Master list of recipes from API
    private val _recipesState = MutableStateFlow<UIState<List<Recipe>>>(UIState.Idle)
    val recipesState: StateFlow<UIState<List<Recipe>>> = _recipesState.asStateFlow()

    // Gemini AI Search Mode state
    private val _isGeminiSearchMode = MutableStateFlow(false)
    val isGeminiSearchMode: StateFlow<Boolean> = _isGeminiSearchMode.asStateFlow()

    // Active details page state loaded
    private val _recipeDetailState = MutableStateFlow<UIState<Recipe>>(UIState.Idle)
    val recipeDetailState: StateFlow<UIState<Recipe>> = _recipeDetailState.asStateFlow()

    // Nutrition analysis of currently displayed detail
    private val _nutritionState = MutableStateFlow<UIState<Nutrition>>(UIState.Idle)
    val nutritionState: StateFlow<UIState<Nutrition>> = _nutritionState.asStateFlow()

    // ==========================================
    // ROOM STREAMS DATABASE STATES
    // ==========================================
    val favorites: StateFlow<List<Recipe>> = repository.favoritesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val mealPlans: StateFlow<List<MealPlan>> = repository.mealPlansFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recipeViewLogs: StateFlow<List<RecipeViewLog>> = repository.recipeViewLogsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Weekly scheduler selected date (defaults to current date YYYY-MM-DD)
    private val _selectedScheduleDate = MutableStateFlow("")
    val selectedScheduleDate: StateFlow<String> = _selectedScheduleDate.asStateFlow()

    init {
        // Initialize Date
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        _selectedScheduleDate.value = sdf.format(Date())

        setupConnectivityListener()
        fetchCategories()
        triggerDefaultRecipes()
    }

    // ==========================================
    // CONNECTIVITY HELPERS
    // ==========================================
    private fun setupConnectivityListener() {
        val connectivityManager = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        
        // Initial state assessment
        val activeNetwork = connectivityManager.activeNetwork
        val capabilities = connectivityManager.getNetworkCapabilities(activeNetwork)
        _isOnline.value = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true

        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()

        connectivityManager.registerNetworkCallback(request, object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                _isOnline.value = true
                Log.d(tag, "Internet is back Online! Silent self-refresh triggered.")
                // Silent refresh of queries on network re-establish
                triggerDefaultRecipes()
            }

            override fun onLost(network: Network) {
                _isOnline.value = false
                Log.w(tag, "App went Offline.")
            }
        })
    }

    // ==========================================
    // MUTATION HANDLERS
    // ==========================================

    fun toggleDarkMode(enabled: Boolean) {
        _isDarkMode.value = enabled
        prefs.edit().putBoolean("bg_dark_mode", enabled).apply()
    }

    fun toggleTtsMode(enabled: Boolean) {
        _isTtsEnabled.value = enabled
        prefs.edit().putBoolean("tts_enabled", enabled).apply()
    }

    fun setOnboardingSeen() {
        _hasSeenOnboarding.value = true
        prefs.edit().putBoolean("onboarding_seen", true).apply()
    }

    fun updateCalorieNinjasKey(newKey: String) {
        val trimmed = newKey.trim()
        _calorieNinjasKey.value = trimmed
        prefs.edit().putString("cn_key_override", trimmed).apply()
    }

    fun setMaxCookingTime(mins: Int) {
        _maxCookingTimeFilter.value = mins
    }

    fun toggleGeminiSearchMode(enabled: Boolean) {
        _isGeminiSearchMode.value = enabled
        _searchQuery.value = "" // clear active search
        triggerDefaultRecipes()
    }

    fun setSelectedCategory(category: String) {
        _selectedCategory.value = category
        _searchQuery.value = "" // Clear query if choosing category
        triggerDefaultRecipes()
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
        if (query.isNotBlank()) {
            _selectedCategory.value = "All"
            if (_isGeminiSearchMode.value) {
                executeGeminiSearch(query)
            } else {
                executeSearch(query)
            }
        } else {
            triggerDefaultRecipes()
        }
    }

    fun setSelectedScheduleDate(dateStr: String) {
        _selectedScheduleDate.value = dateStr
    }

    fun triggerSplashVoice() {
        voiceIntroService.speakSavora(_isTtsEnabled.value)
    }

    // ==========================================
    // DATA LAYER INTEGRATION FLOWS
    // ==========================================

    private fun fetchCategories() {
        viewModelScope.launch {
            repository.getCategories().onSuccess { catList ->
                _categories.value = catList
            }.onFailure {
                Log.e(tag, "Failed to load categories")
            }
        }
    }

    fun triggerDefaultRecipes() {
        val categoryChoice = _selectedCategory.value
        val currentQuery = _searchQuery.value

        if (currentQuery.isNotBlank()) {
            executeSearch(currentQuery)
            return
        }

        viewModelScope.launch {
            _recipesState.value = UIState.Loading
            val flowSource = if (categoryChoice == "All") {
                // Fetch random/default search results
                repository.searchRecipes("Chicken")
            } else {
                repository.getRecipesByCategory(categoryChoice)
            }

            flowSource.collect { result ->
                result.onSuccess { list ->
                    _recipesState.value = UIState.Success(list)
                }.onFailure { err ->
                    _recipesState.value = UIState.Error(err.localizedMessage ?: "Unknown Error occurred")
                }
            }
        }
    }

    private fun executeSearch(query: String) {
        viewModelScope.launch {
            _recipesState.value = UIState.Loading
            // Debounce-like safety wait
            delay(300)
            repository.searchRecipes(query).collect { result ->
                result.onSuccess { list ->
                    _recipesState.value = UIState.Success(list)
                }.onFailure { err ->
                    _recipesState.value = UIState.Error(err.localizedMessage ?: "Search request failed")
                }
            }
        }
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

    fun executeGeminiSearch(query: String) {
        viewModelScope.launch {
            _recipesState.value = UIState.Loading
            delay(300) // Debounce delay
            
            try {
                val apiKey = com.example.BuildConfig.GEMINI_API_KEY
                if (apiKey.isNullOrBlank() || apiKey == "MY_GEMINI_API_KEY") {
                    _recipesState.value = UIState.Error("Please configure your Gemini API key in AI Studio Secrets first.")
                    return@launch
                }

                val prompt = """
                    Generate a list of exactly 6 unique, creative recipes matching the query "${query}". 
                    The output MUST be a JSON object containing a 'recipes' array of objects with the following schema:
                    {
                      "recipes": [
                        {
                          "id": "gemini_[unique_lowercase_id]",
                          "name": "Recipe name",
                          "thumbnail": "[URL of a delicious food image from Unsplash, e.g. https://images.unsplash.com/photo-1546069901-ba9599a7e63c?w=500]",
                          "category": "Beef",
                          "cookingTime": 30,
                          "instructions": ["Step 1...", "Step 2..."],
                          "ingredients": [
                            {"name": "Ingredient Name", "measure": "Quantity"}
                          ]
                        }
                      ]
                    }
                    Each recipe should have realistic instructions and exact ingredients. Make the thumbnail look like a highly professional food photograph on Unsplash. Ensure the category matches either beef, chicken, dessert, pasta, vegetarian, seafood, salad, breakfast, or general. Output ONLY raw JSON. No markdown blocks.
                """.trimIndent()

                val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=$apiKey"

                val jsonBody = JSONObject().apply {
                    val contentsArray = JSONArray().apply {
                        put(JSONObject().apply {
                            put("parts", JSONArray().apply {
                                put(JSONObject().apply {
                                    put("text", prompt)
                                })
                            })
                        })
                    }
                    put("contents", contentsArray)
                    put("generationConfig", JSONObject().apply {
                        put("responseMimeType", "application/json")
                    })
                }

                val mediaType = "application/json; charset=utf-8".toMediaTypeOrNull()
                val body = jsonBody.toString().toRequestBody(mediaType)
                val request = okhttp3.Request.Builder()
                    .url(url)
                    .post(body)
                    .build()

                val responseStr = withContext(Dispatchers.IO) {
                    okHttpClient.newCall(request).execute().use { response ->
                        if (!response.isSuccessful) {
                            throw Exception("HTTP Error: ${response.code} ${response.message}")
                        }
                        response.body?.string() ?: throw Exception("Empty response body")
                    }
                }

                val rootObj = JSONObject(responseStr)
                val candidates = rootObj.optJSONArray("candidates")
                val contentText = if (candidates != null && candidates.length() > 0) {
                    val firstCandidate = candidates.getJSONObject(0)
                    val content = firstCandidate.optJSONObject("content")
                    val parts = content?.optJSONArray("parts")
                    if (parts != null && parts.length() > 0) {
                        parts.getJSONObject(0).optString("text")
                    } else {
                        null
                    }
                } else {
                    null
                }

                if (contentText != null) {
                    val geminiRecipes = mutableListOf<Recipe>()
                    val resultObj = JSONObject(contentText)
                    val recipesArray = resultObj.optJSONArray("recipes")
                    if (recipesArray != null) {
                        for (i in 0 until recipesArray.length()) {
                            val recJson = recipesArray.getJSONObject(i)
                            val id = recJson.optString("id", "gemini_" + System.currentTimeMillis() + "_$i")
                            val name = recJson.optString("name", "AI Recipe")
                            val thumbnail = recJson.optString("thumbnail", "https://images.unsplash.com/photo-1498837167922-ddd27525d352?w=500")
                            val category = recJson.optString("category", "General")
                            val cookingTime = recJson.optInt("cookingTime", 30)
                            
                            val instructionsList = mutableListOf<String>()
                            val instArray = recJson.optJSONArray("instructions")
                            if (instArray != null) {
                                for (j in 0 until instArray.length()) {
                                    instructionsList.add(instArray.getString(j))
                                }
                            }
                            
                            val ingredientsList = mutableListOf<IngredientItem>()
                            val ingArray = recJson.optJSONArray("ingredients")
                            if (ingArray != null) {
                                for (j in 0 until ingArray.length()) {
                                    val ingJson = ingArray.getJSONObject(j)
                                    ingredientsList.add(
                                        IngredientItem(
                                            name = ingJson.optString("name", ""),
                                            measure = ingJson.optString("measure", "")
                                        )
                                    )
                                }
                            }
                            
                            val isFav = repository.isFavoriteSync(id)
                            val recipe = Recipe(
                                id = id,
                                name = name,
                                thumbnail = thumbnail,
                                category = category,
                                instructions = instructionsList,
                                ingredients = ingredientsList,
                                cookingTime = cookingTime,
                                isFavorite = isFav
                            )
                            geminiRecipes.add(recipe)
                        }
                        
                        // Cache these recipes in Local DB so details lookup works offline/immediately
                        withContext(Dispatchers.IO) {
                            val cachedList = geminiRecipes.map { recipeToCachedRecipe(it) }
                            database.cachedRecipeDao().cacheRecipes(cachedList)
                        }
                        
                        _recipesState.value = UIState.Success(geminiRecipes)
                    } else {
                        _recipesState.value = UIState.Error("Invalid response format from AI")
                    }
                } else {
                    _recipesState.value = UIState.Error("AI generated an empty response")
                }

            } catch (e: Exception) {
                _recipesState.value = UIState.Error(e.localizedMessage ?: "AI Search failed")
            }
        }
    }

    fun loadRecipeDetails(idMeal: String) {
        viewModelScope.launch {
            _recipeDetailState.value = UIState.Loading
            _nutritionState.value = UIState.Loading

            repository.getRecipeDetails(idMeal).onSuccess { recipe ->
                _recipeDetailState.value = UIState.Success(recipe)
                // Fetch nutrition matching parsed ingredients list
                fetchNutritionForIngredients(recipe.ingredients)
            }.onFailure { err ->
                _recipeDetailState.value = UIState.Error(err.localizedMessage ?: "Failed to find recipe detail")
                _nutritionState.value = UIState.Error("Recipe parsing failed, nutrition unavailable")
            }
        }
    }

    private fun fetchNutritionForIngredients(ingredients: List<com.example.data.models.IngredientItem>) {
        viewModelScope.launch {
            _nutritionState.value = UIState.Loading
            repository.getNutritionForIngredients(ingredients, _calorieNinjasKey.value).onSuccess { nutrition ->
                _nutritionState.value = UIState.Success(nutrition)
            }.onFailure { err ->
                Log.e(tag, "CalorieNinjas analytics failed: ${err.message}")
                _nutritionState.value = UIState.Error(err.localizedMessage ?: "Nutrition computation failed")
            }
        }
    }

    fun retryNutritionAnalysis(ingredients: List<com.example.data.models.IngredientItem>) {
        fetchNutritionForIngredients(ingredients)
    }

    // ==========================================
    // MUTATION OPERATIONS (FAVORITES & SCHEDULES)
    // ==========================================

    fun toggleFavorite(recipe: Recipe) {
        viewModelScope.launch {
            val isFav = favorites.value.any { it.id == recipe.id }
            if (isFav) {
                repository.removeFavorite(recipe.id)
                // Update active state if currently viewing details of this recipe
                updateDetailFavoriteState(recipe.id, false)
            } else {
                repository.addFavorite(recipe)
                updateDetailFavoriteState(recipe.id, true)
            }
        }
    }

    private fun updateDetailFavoriteState(recipeId: String, isFav: Boolean) {
        val currentDetail = _recipeDetailState.value
        if (currentDetail is UIState.Success && currentDetail.data.id == recipeId) {
            _recipeDetailState.value = UIState.Success(currentDetail.data.copy(isFavorite = isFav))
        }
    }

    fun scheduleMeal(dateStr: String, slot: MealSlot, recipe: Recipe) {
        viewModelScope.launch {
            repository.insertMealPlan(dateStr, slot, recipe)
        }
    }

    fun removeMealPlan(mealPlanId: Int) {
        viewModelScope.launch {
            repository.deleteMealPlan(mealPlanId)
        }
    }

    override fun onCleared() {
        voiceIntroService.shutdown()
        super.onCleared()
    }
}
