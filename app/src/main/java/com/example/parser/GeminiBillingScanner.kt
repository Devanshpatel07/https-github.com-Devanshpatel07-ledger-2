package com.example.parser

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import com.example.types.ParsedEntry
import com.example.types.TransactionCategory
import com.example.types.TransactionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.concurrent.TimeUnit

object GeminiBillingScanner {
    private const val TAG = "GeminiBillingScanner"
    private const val BASE_URL = "https://generativelanguage.googleapis.com"
    private const val MODEL_NAME = "gemini-3.5-flash"

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    // Helper to compress and convert Bitmap to Base64 (JPEG format)
    private fun Bitmap.toBase64(): String {
        val outputStream = ByteArrayOutputStream()
        compress(Bitmap.CompressFormat.JPEG, 75, outputStream)
        return Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
    }

    suspend fun scanBillImage(context: Context, imageUri: android.net.Uri): ParsedEntry? = withContext(Dispatchers.IO) {
        try {
            val inputStream: InputStream? = context.contentResolver.openInputStream(imageUri)
            val bitmap = BitmapFactory.decodeStream(inputStream) ?: return@withContext null
            scanBitmap(bitmap)
        } catch (e: Exception) {
            Log.e(TAG, "Error decoding image URI: ${e.message}", e)
            null
        }
    }

    suspend fun scanBitmap(bitmap: Bitmap): ParsedEntry? = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.e(TAG, "Gemini API Key is empty or placeholder! Scanning cannot proceed.")
            return@withContext null
        }

        val base64Image = bitmap.toBase64()
        
        // Dynamic Multilanguage Prompt instructing Gemini to analyze the receipt
        val prompt = """
            You are an expert financial receipt/bill AI scanner. 
            Analyze the attached image of a bill, invoice, receipt, or cash memo and extract the transaction details.
            
            The receipt might be in Hindi, Spanish, English, or any other language. Read it carefully, translate/map the values as needed, and produce a unified response.
            
            Please extract:
            1. Name of the contact, shop, merchant, or person (map to "party", e.g., "Starbucks", "राम किराना स्टोर", "Gas Station").
            2. Total transaction amount including taxes (map to "amount", a positive floating-point number, e.g., 250.00). If no clear amount, provide an estimate or 0.0.
            3. Type of transaction (map to "type", either "debit" if this is an expense/bill/payment made, or "credit" if it represents income/invoice/payment received).
            4. Category of transaction (map to "category", choose ONLY one of: "dining", "transport", "shopping", "health", "entertainment", "utilities", "salary", "transfer", "other").
            5. A concise notes summary describing the bill (map to "notes", e.g., "Monthly wifi bill", "चाय और नाश्ता", "Groceries buy").
            
            Format the response strictly as a single, valid JSON object with the following schema:
            {
              "party": "String",
              "amount": 0.0,
              "type": "debit" | "credit",
              "category": "dining" | "transport" | "shopping" | "health" | "entertainment" | "utilities" | "salary" | "transfer" | "other",
              "notes": "String"
            }
            
            IMPORTANT: Return ONLY the raw JSON object. Do NOT include markdown blocks like ```json or any other text before or after.
        """.trimIndent()

        // Prepare request body matching Gemini REST structure
        val requestJson = JSONObject().apply {
            put("contents", org.json.JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", org.json.JSONArray().apply {
                        // Part 1: Text prompt
                        put(JSONObject().apply {
                            put("text", prompt)
                        })
                        // Part 2: Multimodal Inline Image Data
                        put(JSONObject().apply {
                            put("inlineData", JSONObject().apply {
                                put("mimeType", "image/jpeg")
                                put("data", base64Image)
                            })
                        })
                    })
                })
            })
            // Force JSON response format (optional but recommended in newer models)
            put("generationConfig", JSONObject().apply {
                put("responseMimeType", "application/json")
                put("temperature", 0.1)
            })
        }

        val requestBody = requestJson.toString().toRequestBody("application/json".toMediaType())
        val url = "$BASE_URL/v1beta/models/$MODEL_NAME:generateContent?key=$apiKey"

        val request = Request.Builder()
            .url(url)
            .post(requestBody)
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.e(TAG, "Gemini API error response code: ${response.code}, body: ${response.body?.string()}")
                    return@withContext null
                }

                val responseBodyStr = response.body?.string() ?: return@withContext null
                Log.d(TAG, "Gemini scan response: $responseBodyStr")

                // Extract text response
                val rootJson = JSONObject(responseBodyStr)
                val candidates = rootJson.optJSONArray("candidates") ?: return@withContext null
                val firstCandidate = candidates.optJSONObject(0) ?: return@withContext null
                val content = firstCandidate.optJSONObject("content") ?: return@withContext null
                val parts = content.optJSONArray("parts") ?: return@withContext null
                val firstPart = parts.optJSONObject(0) ?: return@withContext null
                val rawJsonText = firstPart.optString("text") ?: return@withContext null

                // Clean-up markdown code formatting if present
                val cleanedJsonStr = rawJsonText.trim()
                    .removePrefix("```json")
                    .removePrefix("```")
                    .removeSuffix("```")
                    .trim()

                Log.d(TAG, "Parsed raw scan JSON content: $cleanedJsonStr")

                val parsedJson = JSONObject(cleanedJsonStr)
                val party = parsedJson.optString("party").takeIf { it.isNotBlank() && it != "null" }
                val amount = parsedJson.optDouble("amount", 0.0)
                val typeStr = parsedJson.optString("type", "debit").lowercase()
                val categoryStr = parsedJson.optString("category", "other").lowercase()
                val notes = parsedJson.optString("notes", "")

                ParsedEntry(
                    amount = if (amount > 0.0) amount else null,
                    type = if (typeStr == "credit") TransactionType.CREDIT else TransactionType.DEBIT,
                    category = TransactionCategory.fromValue(categoryStr),
                    party = party,
                    notes = notes.ifBlank { "Scanned bill" }
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Gemini AI Bill Scan API failed", e)
            null
        }
    }
}
