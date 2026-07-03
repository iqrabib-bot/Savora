package com.example.data.api

import com.example.data.models.CategoryResponse
import com.example.data.models.TheMealDBResponse
import com.example.data.models.CalorieNinjasResponse
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

interface TheMealDBApi {
    @GET("api/json/v1/1/search.php")
    suspend fun searchRecipes(@Query("s") query: String): TheMealDBResponse

    @GET("api/json/v1/1/categories.php")
    suspend fun getCategories(): CategoryResponse

    @GET("api/json/v1/1/filter.php")
    suspend fun filterByCategory(@Query("c") category: String): TheMealDBResponse

    @GET("api/json/v1/1/lookup.php")
    suspend fun lookupRecipe(@Query("i") id: String): TheMealDBResponse
}

interface CalorieNinjasApi {
    @GET("v1/nutrition")
    suspend fun getNutrition(
        @Header("X-Api-Key") apiKey: String,
        @Query("query") query: String
    ): CalorieNinjasResponse
}
