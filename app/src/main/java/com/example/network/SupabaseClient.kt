package com.example.network

import android.content.Context
import android.util.Log
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

object SupabaseClient {
    private const val TAG = "SupabaseClient"
    private const val PREFS_NAME = "supabase_prefs"
    private const val KEY_URL = "supabase_url"
    private const val KEY_ANON_KEY = "supabase_anon_key"

    // Default connection values hardcoded directly as requested
    private const val DEFAULT_URL = "https://placeholder-project.supabase.co"
    private const val DEFAULT_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.placeholder-key"

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    fun getUrl(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_URL, DEFAULT_URL) ?: DEFAULT_URL
    }

    fun getKey(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_ANON_KEY, DEFAULT_KEY) ?: DEFAULT_KEY
    }

    fun saveConfig(context: Context, url: String, anonKey: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_URL, url.trim())
            .putString(KEY_ANON_KEY, anonKey.trim())
            .apply()
    }

    fun isConfigured(context: Context): Boolean {
        val url = getUrl(context)
        val key = getKey(context)
        return url.isNotEmpty() && url != DEFAULT_URL && key.isNotEmpty() && key != DEFAULT_KEY
    }

    // Helper to perform network calls
    private fun executeRequest(context: Context, requestBuilder: Request.Builder): String? {
        val url = getUrl(context)
        val key = getKey(context)

        if (url == DEFAULT_URL || key == DEFAULT_KEY) {
            Log.w(TAG, "Supabase connection is using placeholder credentials.")
        }

        val request = requestBuilder
            .header("apikey", key)
            .header("Authorization", "Bearer $key")
            .build()

        return try {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string()
                if (!response.isSuccessful) {
                    Log.e(TAG, "Request failed code: ${response.code}, message: ${response.message}, body: $body")
                    throw IOException("HTTP ${response.code}: $body")
                }
                body
            }
        } catch (e: Exception) {
            Log.e(TAG, "Network request error: ${e.message}", e)
            null
        }
    }

    // Test connection
    fun testConnection(context: Context, url: String, key: String, onResult: (Boolean, String) -> Unit) {
        val testClient = OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .build()

        val request = Request.Builder()
            .url("${url.trim().removeSuffix("/")}/rest/v1/?select=*")
            .header("apikey", key.trim())
            .header("Authorization", "Bearer ${key.trim()}")
            .get()
            .build()

        Thread {
            try {
                testClient.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        onResult(true, "¡Conexión exitosa con Supabase!")
                    } else {
                        onResult(false, "Código: ${response.code} - ${response.message}")
                    }
                }
            } catch (e: Exception) {
                onResult(false, "Error: ${e.message}")
            }
        }.start()
    }

    // Dynamic select all
    fun select(context: Context, tableName: String): String? {
        val baseUrl = getUrl(context).removeSuffix("/")
        val request = Request.Builder()
            .url("$baseUrl/rest/v1/$tableName?select=*")
            .get()
        return executeRequest(context, request)
    }

    // Dynamic insert (upsert support if primary key matches)
    fun upsert(context: Context, tableName: String, jsonBody: String): String? {
        val baseUrl = getUrl(context).removeSuffix("/")
        val request = Request.Builder()
            .url("$baseUrl/rest/v1/$tableName")
            .header("Prefer", "resolution=merge-duplicates")
            .post(jsonBody.toRequestBody(jsonMediaType))
        return executeRequest(context, request)
    }

    // Dynamic update
    fun update(context: Context, tableName: String, id: Int, jsonBody: String): String? {
        val baseUrl = getUrl(context).removeSuffix("/")
        val request = Request.Builder()
            .url("$baseUrl/rest/v1/$tableName?id=eq.$id")
            .patch(jsonBody.toRequestBody(jsonMediaType))
        return executeRequest(context, request)
    }

    // Dynamic delete
    fun delete(context: Context, tableName: String, id: Int): String? {
        val baseUrl = getUrl(context).removeSuffix("/")
        val request = Request.Builder()
            .url("$baseUrl/rest/v1/$tableName?id=eq.$id")
            .delete()
        return executeRequest(context, request)
    }
}
