package com.example.parser

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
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
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.UUID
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

    // Render PDF page 0 to a Bitmap using native Android PdfRenderer
    fun renderPdfPageToBitmap(context: Context, pdfUri: android.net.Uri): Bitmap? {
        try {
            val parcelFileDescriptor = context.contentResolver.openFileDescriptor(pdfUri, "r") ?: return null
            val pdfRenderer = PdfRenderer(parcelFileDescriptor)
            if (pdfRenderer.pageCount == 0) {
                pdfRenderer.close()
                parcelFileDescriptor.close()
                return null
            }
            val page = pdfRenderer.openPage(0)
            // Multiply size for readable quality scan on documents
            val width = page.width * 2
            val height = page.height * 2
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bitmap)
            canvas.drawColor(android.graphics.Color.WHITE)
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            page.close()
            pdfRenderer.close()
            parcelFileDescriptor.close()
            return bitmap
        } catch (e: Exception) {
            Log.e(TAG, "Error rendering PDF to Bitmap: ${e.message}", e)
            return null
        }
    }

    // Save URI to Internal Storage to secure local physical copying
    fun saveUriToInternalStorage(context: Context, uri: android.net.Uri, isPdf: Boolean): String? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri) ?: return null
            val ext = if (isPdf) "pdf" else "jpg"
            val directory = File(context.filesDir, "scanned_bills").apply { mkdirs() }
            val destFile = File(directory, "${UUID.randomUUID()}.$ext")
            val outputStream = FileOutputStream(destFile)
            inputStream.use { input ->
                outputStream.use { output ->
                    input.copyTo(output)
                }
            }
            destFile.absolutePath
        } catch (e: Exception) {
            Log.e(TAG, "Error saving URI to internal storage: ${e.message}", e)
            null
        }
    }

    suspend fun scanBillImage(context: Context, imageUri: android.net.Uri): ParsedEntry? = withContext(Dispatchers.IO) {
        try {
            val isPdf = context.contentResolver.getType(imageUri)?.contains("pdf", ignoreCase = true) == true || 
                        imageUri.path?.endsWith(".pdf", ignoreCase = true) == true
            
            val bitmap = if (isPdf) {
                renderPdfPageToBitmap(context, imageUri)
            } else {
                val inputStream: InputStream? = context.contentResolver.openInputStream(imageUri)
                BitmapFactory.decodeStream(inputStream)
            }
            
            if (bitmap == null) return@withContext null
            val parsedResult = scanBitmap(bitmap)
            
            // Link local secure file path copy
            if (parsedResult != null) {
                val localPath = saveUriToInternalStorage(context, imageUri, isPdf)
                return@withContext parsedResult.copy(localPhotoPath = localPath)
            }
            null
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
        
        // Multi-language Prompt instruction to analyze real receipt, billing invoices or handwritten logs
        val prompt = """
            You are an expert financial receipt/bill AI scanner.
            Analyze the attached image of a bill, invoice, receipt, cash memo, or handwritten notebook entry.
            The input could be printed, typed, or written by hand in Hindi, English, Spanish or any other language.
            Read it carefully, translate/map the values as needed, and extract the detailed transactional records.
            
            Extract the following precise information:
            1. Bill Date (format to readable string, e.g. "12 May 2026", map to "billDate")
            2. Invoice/Bill Number (map to "invoiceNumber")
            3. Business/Shop/Merchant Name (map to "party", e.g. "Starbucks", "राम किराना स्टोर", "Gas Station")
            4. Customer Name (map to "customerName")
            5. Mobile / Contact number if listed (map to "mobileNumber")
            6. List of products, commodities or items purchased (map to "productDetails", e.g., "5 KG Basmati Rice, 1 L Mustard Oil")
            7. Total Quantity (map to "quantity")
            8. Individual item prices (map to "price")
            9. Total Transaction Amount including taxes (map to "amount", a positive floating point number, e.g. 1050.0)
            10. GST or Tax details if available (map to "gstTax")
            11. Type of transaction (map to "type", either "debit" if this is a payment made / bill expense, or "credit" if it represent income / invoice payment received)
            12. Category classification of transaction (map to "category", choose ONLY one of: "dining", "transport", "shopping", "health", "entertainment", "utilities", "salary", "transfer", "other")
            13. Concise notes summary detailing the transaction (map to "notes")
            
            Format the response strictly as a single, valid JSON object with the following schema:
            {
              "billDate": "String",
              "invoiceNumber": "String",
              "party": "String",
              "customerName": "String",
              "mobileNumber": "String",
              "productDetails": "String",
              "quantity": "String",
              "price": "String",
              "amount": 0.0,
              "gstTax": "String",
              "type": "debit" | "credit",
              "category": "dining" | "transport" | "shopping" | "health" | "entertainment" | "utilities" | "salary" | "transfer" | "other",
              "notes": "String"
            }
            
            IMPORTANT: Return ONLY the raw JSON object. Do NOT include markdown blocks like ```json or any other text before or after.
        """.trimIndent()

        val requestJson = JSONObject().apply {
            put("contents", org.json.JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", org.json.JSONArray().apply {
                        put(JSONObject().apply {
                            put("text", prompt)
                        })
                        put(JSONObject().apply {
                            put("inlineData", JSONObject().apply {
                                put("mimeType", "image/jpeg")
                                put("data", base64Image)
                            })
                        })
                    })
                })
            })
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
                    Log.e(TAG, "Gemini API error response code: ${response.code}")
                    return@withContext null
                }

                val responseBodyStr = response.body?.string() ?: return@withContext null
                Log.d(TAG, "Gemini scan response: $responseBodyStr")

                val rootJson = JSONObject(responseBodyStr)
                val candidates = rootJson.optJSONArray("candidates") ?: return@withContext null
                val firstCandidate = candidates.optJSONObject(0) ?: return@withContext null
                val content = firstCandidate.optJSONObject("content") ?: return@withContext null
                val parts = content.optJSONArray("parts") ?: return@withContext null
                val firstPart = parts.optJSONObject(0) ?: return@withContext null
                val rawJsonText = firstPart.optString("text") ?: return@withContext null

                val cleanedJsonStr = rawJsonText.trim()
                    .removePrefix("```json")
                    .removePrefix("```")
                    .removeSuffix("```")
                    .trim()

                Log.d(TAG, "Parsed raw scan JSON content: $cleanedJsonStr")

                val parsedJson = JSONObject(cleanedJsonStr)
                val billDate = parsedJson.optString("billDate").takeIf { it.isNotBlank() && it != "null" }
                val invoiceNumber = parsedJson.optString("invoiceNumber").takeIf { it.isNotBlank() && it != "null" }
                val party = parsedJson.optString("party").takeIf { it.isNotBlank() && it != "null" }
                val customerName = parsedJson.optString("customerName").takeIf { it.isNotBlank() && it != "null" }
                val mobileNumber = parsedJson.optString("mobileNumber").takeIf { it.isNotBlank() && it != "null" }
                val productDetails = parsedJson.optString("productDetails").takeIf { it.isNotBlank() && it != "null" }
                val quantity = parsedJson.optString("quantity").takeIf { it.isNotBlank() && it != "null" }
                val price = parsedJson.optString("price").takeIf { it.isNotBlank() && it != "null" }
                val amount = parsedJson.optDouble("amount", 0.0)
                val gstTax = parsedJson.optString("gstTax").takeIf { it.isNotBlank() && it != "null" }
                val typeStr = parsedJson.optString("type", "debit").lowercase()
                val categoryStr = parsedJson.optString("category", "other").lowercase()
                val notes = parsedJson.optString("notes", "")

                ParsedEntry(
                    amount = if (amount > 0.0) amount else null,
                    type = if (typeStr == "credit") TransactionType.CREDIT else TransactionType.DEBIT,
                    category = TransactionCategory.fromValue(categoryStr),
                    party = party,
                    notes = notes.ifBlank { "Scanned bill" },
                    billDate = billDate,
                    invoiceNumber = invoiceNumber,
                    customerName = customerName,
                    mobileNumber = mobileNumber,
                    productDetails = productDetails,
                    quantity = quantity,
                    price = price,
                    gstTax = gstTax
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Gemini AI Bill Scan API failed", e)
            null
        }
    }
}
