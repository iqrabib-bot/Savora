package com.example.network

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

object DeepAiService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    // Regular Expression to parse JSON "output_url"
    private fun parseUrl(json: String): String? {
        val regex = "\"output_url\"\\s*:\\s*\"([^\"]+)\"".toRegex()
        return regex.find(json)?.groupValues?.get(1)
    }

    suspend fun restoreImage(context: Context, imageUri: Uri, apiKey: String): String = withContext(Dispatchers.IO) {
        val bytes = context.contentResolver.openInputStream(imageUri)?.use { it.readBytes() }
            ?: throw IOException("Unable to read selected image bytes")

        val requestBody = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart(
                "image",
                "image_to_restore.jpg",
                bytes.toRequestBody("image/jpeg".toMediaTypeOrNull())
            )
            .build()

        val request = Request.Builder()
            .url("https://api.deepai.org/api/image-editor")
            .addHeader("api-key", apiKey)
            .post(requestBody)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Server error: ${response.code} - ${response.message}")
            }
            val bodyString = response.body?.string() ?: throw IOException("Empty response body")
            parseUrl(bodyString) ?: throw IOException("Could not parse restored image URL from response")
        }
    }

    suspend fun enhanceImage(context: Context, imageUri: Uri, apiKey: String): String = withContext(Dispatchers.IO) {
        val bytes = context.contentResolver.openInputStream(imageUri)?.use { it.readBytes() }
            ?: throw IOException("Unable to read selected image bytes")

        val requestBody = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart(
                "image",
                "image_to_enhance.jpg",
                bytes.toRequestBody("image/jpeg".toMediaTypeOrNull())
            )
            .build()

        // Try primary Super Resolution API first (torch-srgan)
        val request = Request.Builder()
            .url("https://api.deepai.org/api/torch-srgan")
            .addHeader("api-key", apiKey)
            .post(requestBody)
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val bodyString = response.body?.string() ?: ""
                    val url = parseUrl(bodyString)
                    if (url != null) return@withContext url
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            // Fallback automatically on error
        }

        // Fallback: Waifu2x API
        val fallbackRequestBody = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart(
                "image",
                "image_to_enhance_fallback.jpg",
                bytes.toRequestBody("image/jpeg".toMediaTypeOrNull())
            )
            .build()

        val fallbackRequest = Request.Builder()
            .url("https://api.deepai.org/api/waifu2x")
            .addHeader("api-key", apiKey)
            .post(fallbackRequestBody)
            .build()

        client.newCall(fallbackRequest).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Enhancement failed on primary (SRGAN) and fallback (Waifu2x): ${response.code}")
            }
            val bodyString = response.body?.string() ?: throw IOException("Empty fallback response")
            parseUrl(bodyString) ?: throw IOException("Could not parse enhanced image URL from response")
        }
    }
}
