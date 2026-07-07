package com.example.network

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class TicketOcrResult(
    @Json(name = "fecha") val fecha: String = "",
    @Json(name = "acreedor") val acreedor: String = "",
    @Json(name = "tipo_gasto") val tipoGasto: String = "",
    @Json(name = "importe") val importe: Double = 0.0,
    @Json(name = "observaciones") val observaciones: String = ""
)

// Gemini API REST payload definitions
@JsonClass(generateAdapter = true)
data class GeminiInlineData(
    val mimeType: String,
    val data: String
)

@JsonClass(generateAdapter = true)
data class GeminiPart(
    val text: String? = null,
    val inlineData: GeminiInlineData? = null
)

@JsonClass(generateAdapter = true)
data class GeminiContent(
    val parts: List<GeminiPart>
)

@JsonClass(generateAdapter = true)
data class GeminiResponseFormatText(
    val mimeType: String
)

@JsonClass(generateAdapter = true)
data class GeminiResponseFormat(
    val text: GeminiResponseFormatText? = null
)

@JsonClass(generateAdapter = true)
data class GeminiGenerationConfig(
    val responseMimeType: String? = null,
    val temperature: Float? = null
)

@JsonClass(generateAdapter = true)
data class GeminiRequest(
    val contents: List<GeminiContent>,
    val generationConfig: GeminiGenerationConfig? = null,
    val systemInstruction: GeminiContent? = null
)

@JsonClass(generateAdapter = true)
data class GeminiResponsePart(
    val text: String? = null
)

@JsonClass(generateAdapter = true)
data class GeminiResponseContent(
    val parts: List<GeminiResponsePart>
)

@JsonClass(generateAdapter = true)
data class GeminiCandidate(
    val content: GeminiResponseContent
)

@JsonClass(generateAdapter = true)
data class GeminiResponse(
    val candidates: List<GeminiCandidate>? = null
)

object GeminiClient {
    private const val TAG = "GeminiClient"
    private const val MODEL = "gemini-3.5-flash"
    private const val API_URL = "https://generativelanguage.googleapis.com/v1beta/models/$MODEL:generateContent"

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private fun loadAndResizeBitmap(context: Context, uriString: String): Bitmap? {
        return try {
            val uri = Uri.parse(uriString)
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                BitmapFactory.decodeStream(inputStream, null, options)
            }

            // Target max dimension of 1024 for faster upload/processing
            val maxDimension = 1024
            var scale = 1
            if (options.outWidth > maxDimension || options.outHeight > maxDimension) {
                scale = Math.max(options.outWidth, options.outHeight) / maxDimension
            }

            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = scale
            }
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                BitmapFactory.decodeStream(inputStream, null, decodeOptions)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error loading/resizing image: ${e.message}", e)
            null
        }
    }

    private fun Bitmap.toBase64(): String {
        val outputStream = ByteArrayOutputStream()
        this.compress(Bitmap.CompressFormat.JPEG, 75, outputStream)
        return Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
    }

    suspend fun analyzeTicket(context: Context, imageUriString: String): TicketOcrResult? {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.e(TAG, "Gemini API Key is not configured in Secrets panel.")
            return null
        }

        val bitmap = loadAndResizeBitmap(context, imageUriString) ?: return null
        val base64Image = bitmap.toBase64()

        val prompt = """
            Analiza esta imagen de un ticket, factura o recibo de gasto y extrae la información requerida en un objeto JSON.
            Es sumamente importante que devuelvas ÚNICAMENTE un objeto JSON con los siguientes campos y tipos exactos:
            {
              "fecha": "fecha del ticket en formato YYYY-MM-DD (si no encuentras el año, asume 2026)",
              "acreedor": "nombre del comercio o proveedor (ej. Mercadona, Bar Paco, Repsol, Renfe, etc.)",
              "tipo_gasto": "asigna una categoría lógica: Comidas, Desplazamientos, Alojamiento, u Otros gastos",
              "importe": total_numerico_con_decimales_si_aplica,
              "observaciones": "breve resumen de los artículos o concepto detectado (ej. Almuerzo menú, Gasolina, Ticket de compra, etc.)"
            }
            Por favor, asegúrate de que el formato sea JSON puro y no contenga caracteres markdown adicionales ni texto explicativo.
        """.trimIndent()

        val requestPayload = GeminiRequest(
            contents = listOf(
                GeminiContent(
                    parts = listOf(
                        GeminiPart(text = prompt),
                        GeminiPart(inlineData = GeminiInlineData(mimeType = "image/jpeg", data = base64Image))
                    )
                )
            ),
            generationConfig = GeminiGenerationConfig(
                responseMimeType = "application/json",
                temperature = 0.2f
            ),
            systemInstruction = GeminiContent(
                parts = listOf(
                    GeminiPart(text = "Eres un asistente financiero experto en lectura y digitalización de tickets. Devuelves únicamente JSON estructurado.")
                )
            )
        )

        val jsonRequest = moshi.adapter(GeminiRequest::class.java).toJson(requestPayload)
        val request = Request.Builder()
            .url("$API_URL?key=$apiKey")
            .post(jsonRequest.toRequestBody(jsonMediaType))
            .build()

        return try {
            val responseString = withContextNoBlock {
                client.newCall(request).execute().use { response ->
                    val bodyStr = response.body?.string()
                    if (!response.isSuccessful) {
                        Log.e(TAG, "Gemini API call failed with code ${response.code}: $bodyStr")
                        throw Exception("HTTP ${response.code}")
                    }
                    bodyStr
                }
            } ?: return null

            val responseObj = moshi.adapter(GeminiResponse::class.java).fromJson(responseString)
            val extractedText = responseObj?.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            if (extractedText != null) {
                Log.d(TAG, "Gemini output text: $extractedText")
                // Parse output text as TicketOcrResult
                moshi.adapter(TicketOcrResult::class.java).fromJson(extractedText.trim())
            } else {
                Log.e(TAG, "Gemini returned empty or null content parts.")
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error calling Gemini API: ${e.message}", e)
            null
        }
    }

    // Run block in IO thread helper
    private suspend fun <T> withContextNoBlock(block: () -> T): T {
        return kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            block()
        }
    }
}
