package com.tyson.milio.features.receipts

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.tyson.milio.ai.ClaudeClient
import com.tyson.milio.data.dao.ChatDao
import com.tyson.milio.data.dao.ReceiptDao
import com.tyson.milio.data.entities.Receipt
import com.tyson.milio.data.entities.ReceiptCategory
import com.tyson.milio.data.entities.ReceiptItem
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

private const val TAG = "ReceiptsViewModel"

data class ReceiptsUiState(
    val receipts: List<Receipt> = emptyList(),
    val selectedReceipt: Receipt? = null,
    val isLoading: Boolean = false,
    val isProcessing: Boolean = false,
    val error: String? = null,
    val hasApiKey: Boolean = false,
    val showImagePicker: Boolean = false,
    val totalSpentThisMonth: Double = 0.0,
    val unprocessedCount: Int = 0
)

@HiltViewModel
class ReceiptsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val receiptDao: ReceiptDao,
    private val chatDao: ChatDao,
    private val claudeClient: ClaudeClient
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReceiptsUiState())
    val uiState: StateFlow<ReceiptsUiState> = _uiState.asStateFlow()

    private val gson = Gson()

    init {
        loadReceipts()
        checkApiKey()
        loadMonthlySpending()
    }

    private fun loadReceipts() {
        viewModelScope.launch {
            receiptDao.getAllReceipts().collect { receipts ->
                _uiState.update { it.copy(receipts = receipts, isLoading = false) }
            }
        }
        viewModelScope.launch {
            receiptDao.getUnprocessedCount().collect { count ->
                _uiState.update { it.copy(unprocessedCount = count) }
            }
        }
    }

    private fun checkApiKey() {
        viewModelScope.launch {
            val apiKey = chatDao.getApiKey()
            _uiState.update { it.copy(hasApiKey = !apiKey.isNullOrBlank()) }
        }
    }

    private fun loadMonthlySpending() {
        viewModelScope.launch {
            val calendar = Calendar.getInstance()
            calendar.set(Calendar.DAY_OF_MONTH, 1)
            calendar.set(Calendar.HOUR_OF_DAY, 0)
            calendar.set(Calendar.MINUTE, 0)
            calendar.set(Calendar.SECOND, 0)
            val startOfMonth = calendar.timeInMillis

            calendar.add(Calendar.MONTH, 1)
            val endOfMonth = calendar.timeInMillis

            receiptDao.getTotalSpendingInRange(startOfMonth, endOfMonth).collect { total ->
                _uiState.update { it.copy(totalSpentThisMonth = total ?: 0.0) }
            }
        }
    }

    fun showImagePicker() {
        _uiState.update { it.copy(showImagePicker = true) }
    }

    fun hideImagePicker() {
        _uiState.update { it.copy(showImagePicker = false) }
    }

    /**
     * Process an image URI from camera or gallery.
     * Saves the image locally and sends to Claude for extraction.
     */
    fun processImage(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(showImagePicker = false, isProcessing = true, error = null) }

            try {
                // Save image locally
                val imagePath = saveImageLocally(uri)
                if (imagePath == null) {
                    _uiState.update { it.copy(isProcessing = false, error = "Failed to save image") }
                    return@launch
                }

                // Create receipt entry
                val receipt = Receipt(imagePath = imagePath)
                val receiptId = receiptDao.insertReceipt(receipt)

                // Get API key from stored settings
                val storedKey = chatDao.getApiKey()
                if (storedKey.isNullOrBlank()) {
                    _uiState.update { it.copy(isProcessing = false, error = "Please set your Claude API key in Settings") }
                    return@launch
                }
                val apiKey = storedKey

                // Convert to base64 and process with Claude
                val base64 = imageToBase64(imagePath)
                if (base64 == null) {
                    _uiState.update { it.copy(isProcessing = false, error = "Failed to encode image") }
                    return@launch
                }

                val prompt = """
                    Analyze this receipt image and extract the following information in JSON format:
                    {
                        "storeName": "store name",
                        "storeAddress": "full address if visible",
                        "date": "YYYY-MM-DD format if visible",
                        "subtotal": numeric value or null,
                        "tax": numeric value or null,
                        "total": numeric value,
                        "paymentMethod": "Cash", "Credit", "Debit", or null,
                        "items": [
                            {"name": "item name", "quantity": 1, "price": numeric}
                        ]
                    }

                    Important:
                    - Extract all line items you can read
                    - Use null for values you can't determine
                    - Amounts should be numbers without $ signs
                    - Be accurate with the total amount

                    Return ONLY the JSON, no other text.
                """.trimIndent()

                val result = claudeClient.processImage(
                    apiKey = apiKey,
                    imageBase64 = base64,
                    mediaType = "image/jpeg",
                    prompt = prompt
                )

                result.onSuccess { response ->
                    parseAndSaveReceiptData(receiptId, response)
                    _uiState.update { it.copy(isProcessing = false) }
                }.onFailure { error ->
                    Log.e(TAG, "Failed to process receipt", error)
                    _uiState.update { it.copy(
                        isProcessing = false,
                        error = "Failed to process: ${error.message}"
                    )}
                }

            } catch (e: Exception) {
                Log.e(TAG, "Error processing image", e)
                _uiState.update { it.copy(
                    isProcessing = false,
                    error = "Error: ${e.message}"
                )}
            }
        }
    }

    private suspend fun parseAndSaveReceiptData(receiptId: Long, jsonResponse: String) {
        try {
            // Clean up JSON response (remove markdown code blocks if present)
            val cleanJson = jsonResponse
                .replace("```json", "")
                .replace("```", "")
                .trim()

            val data = gson.fromJson(cleanJson, ReceiptExtractedData::class.java)

            // Parse date
            val purchaseDate = try {
                data.date?.let {
                    SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(it)?.time
                }
            } catch (e: Exception) {
                null
            }

            // Convert items to JSON
            val itemsJson = data.items?.let { gson.toJson(it) }

            // Determine category from store name
            val category = ReceiptCategory.fromStoreName(data.storeName)

            receiptDao.updateExtractedData(
                id = receiptId,
                isProcessed = true,
                storeName = data.storeName,
                address = data.storeAddress,
                purchaseDate = purchaseDate,
                subtotal = data.subtotal,
                tax = data.tax,
                total = data.total,
                paymentMethod = data.paymentMethod,
                category = category,
                itemsJson = itemsJson,
                rawText = jsonResponse
            )

            Log.i(TAG, "Receipt $receiptId processed: ${data.storeName} - $${data.total}")

        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse receipt data", e)
            // Still mark as processed but with raw text only
            receiptDao.updateExtractedData(
                id = receiptId,
                isProcessed = true,
                storeName = null,
                address = null,
                purchaseDate = null,
                subtotal = null,
                tax = null,
                total = null,
                paymentMethod = null,
                category = ReceiptCategory.OTHER,
                itemsJson = null,
                rawText = jsonResponse
            )
        }
    }

    private fun saveImageLocally(uri: Uri): String? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri)
            val bitmap = BitmapFactory.decodeStream(inputStream)
            inputStream?.close()

            if (bitmap == null) return null

            // Create receipts directory
            val receiptsDir = File(context.filesDir, "receipts")
            if (!receiptsDir.exists()) receiptsDir.mkdirs()

            // Save with timestamp name
            val fileName = "receipt_${System.currentTimeMillis()}.jpg"
            val file = File(receiptsDir, fileName)

            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
            }

            file.absolutePath
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save image", e)
            null
        }
    }

    private fun imageToBase64(path: String): String? {
        return try {
            val bitmap = BitmapFactory.decodeFile(path)
            if (bitmap == null) return null

            // Resize if too large (Claude has limits)
            val maxSize = 1024
            val scaledBitmap = if (bitmap.width > maxSize || bitmap.height > maxSize) {
                val scale = maxSize.toFloat() / maxOf(bitmap.width, bitmap.height)
                Bitmap.createScaledBitmap(
                    bitmap,
                    (bitmap.width * scale).toInt(),
                    (bitmap.height * scale).toInt(),
                    true
                )
            } else bitmap

            val outputStream = ByteArrayOutputStream()
            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 80, outputStream)
            Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to encode image", e)
            null
        }
    }

    fun selectReceipt(receipt: Receipt) {
        _uiState.update { it.copy(selectedReceipt = receipt) }
    }

    fun clearSelectedReceipt() {
        _uiState.update { it.copy(selectedReceipt = null) }
    }

    fun updateCategory(receiptId: Long, category: ReceiptCategory) {
        viewModelScope.launch {
            receiptDao.updateCategory(receiptId, category)
        }
    }

    fun updateNotes(receiptId: Long, notes: String) {
        viewModelScope.launch {
            receiptDao.updateNotes(receiptId, notes)
        }
    }

    fun deleteReceipt(receipt: Receipt) {
        viewModelScope.launch {
            // Delete image file
            try {
                File(receipt.imagePath).delete()
            } catch (e: Exception) {
                Log.w(TAG, "Failed to delete image file", e)
            }
            receiptDao.deleteReceipt(receipt)
            _uiState.update { it.copy(selectedReceipt = null) }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    fun getReceiptItems(receipt: Receipt): List<ReceiptItem> {
        return try {
            receipt.itemsJson?.let {
                gson.fromJson(it, Array<ReceiptItem>::class.java).toList()
            } ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }
}

// Data class for parsing Claude's response
private data class ReceiptExtractedData(
    val storeName: String?,
    val storeAddress: String?,
    val date: String?,
    val subtotal: Double?,
    val tax: Double?,
    val total: Double?,
    val paymentMethod: String?,
    val items: List<ReceiptItem>?
)
