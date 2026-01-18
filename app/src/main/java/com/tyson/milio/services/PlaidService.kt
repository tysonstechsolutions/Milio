package com.tyson.milio.services

import android.content.Context
import android.util.Log
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import com.tyson.milio.data.dao.BankingDao
import com.tyson.milio.data.entities.BankAccount
import com.tyson.milio.data.entities.PlaidConnection
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.logging.HttpLoggingInterceptor
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "PlaidService"

/**
 * Plaid API Service for connecting bank accounts and syncing data.
 *
 * To use Plaid:
 * 1. Sign up at https://dashboard.plaid.com/signup
 * 2. Get your client_id and secret from the dashboard
 * 3. Set them in the app settings or BuildConfig
 *
 * For testing, use Plaid's sandbox environment.
 */
@Singleton
class PlaidService @Inject constructor(
    @ApplicationContext private val context: Context,
    private val bankingDao: BankingDao
) {
    companion object {
        // Plaid environments
        const val SANDBOX_URL = "https://sandbox.plaid.com"
        const val DEVELOPMENT_URL = "https://development.plaid.com"
        const val PRODUCTION_URL = "https://production.plaid.com"

        // Use sandbox for testing, production for real accounts
        private const val BASE_URL = SANDBOX_URL
    }

    // These should be stored securely - for now using placeholders
    // In production, use BuildConfig or encrypted preferences
    private var clientId: String = ""
    private var secret: String = ""

    private val gson = Gson()
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        })
        .build()

    private val jsonMediaType = "application/json".toMediaType()

    /**
     * Set Plaid API credentials.
     * Call this before using any Plaid features.
     */
    fun setCredentials(clientId: String, secret: String) {
        this.clientId = clientId
        this.secret = secret
        Log.i(TAG, "Plaid credentials configured")
    }

    /**
     * Check if credentials are configured.
     */
    fun isConfigured(): Boolean = clientId.isNotBlank() && secret.isNotBlank()

    /**
     * Create a Link token for connecting a new bank account.
     * This token is used by Plaid Link to authenticate the connection.
     */
    suspend fun createLinkToken(userId: String = "tyson"): Result<String> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(Exception("Plaid credentials not configured"))
        }

        try {
            val request = CreateLinkTokenRequest(
                clientId = clientId,
                secret = secret,
                user = PlaidUser(clientUserId = userId),
                clientName = "Milio",
                products = listOf("transactions", "auth"),
                countryCodes = listOf("US"),
                language = "en"
            )

            val response = makeRequest<CreateLinkTokenResponse>(
                endpoint = "/link/token/create",
                body = request
            )

            response.linkToken?.let { token ->
                Log.i(TAG, "Link token created successfully")
                Result.success(token)
            } ?: Result.failure(Exception(response.errorMessage ?: "Failed to create link token"))
        } catch (e: Exception) {
            Log.e(TAG, "Error creating link token", e)
            Result.failure(e)
        }
    }

    /**
     * Exchange a public token (from Plaid Link) for an access token.
     * The access token is used for all subsequent API calls.
     */
    suspend fun exchangePublicToken(publicToken: String): Result<PlaidConnection> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(Exception("Plaid credentials not configured"))
        }

        try {
            val request = ExchangeTokenRequest(
                clientId = clientId,
                secret = secret,
                publicToken = publicToken
            )

            val response = makeRequest<ExchangeTokenResponse>(
                endpoint = "/item/public_token/exchange",
                body = request
            )

            if (response.accessToken != null && response.itemId != null) {
                // Get institution info
                val institutionName = getInstitutionName(response.accessToken) ?: "Unknown Bank"

                val connection = PlaidConnection(
                    itemId = response.itemId,
                    institutionId = "",
                    institutionName = institutionName,
                    accessToken = response.accessToken,
                    lastUpdated = System.currentTimeMillis(),
                    isActive = true
                )

                bankingDao.insertConnection(connection)
                Log.i(TAG, "Bank connection saved: $institutionName")

                // Sync accounts
                syncAccounts(response.accessToken)

                Result.success(connection)
            } else {
                Result.failure(Exception(response.errorMessage ?: "Failed to exchange token"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error exchanging public token", e)
            Result.failure(e)
        }
    }

    /**
     * Get the institution name for a connected account.
     */
    private suspend fun getInstitutionName(accessToken: String): String? {
        return try {
            val request = mapOf(
                "client_id" to clientId,
                "secret" to secret,
                "access_token" to accessToken
            )

            val response = makeRequest<ItemGetResponse>(
                endpoint = "/item/get",
                body = request
            )

            response.item?.institutionId?.let { institutionId ->
                getInstitutionById(institutionId)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting institution name", e)
            null
        }
    }

    /**
     * Get institution details by ID.
     */
    private suspend fun getInstitutionById(institutionId: String): String? {
        return try {
            val request = mapOf(
                "client_id" to clientId,
                "secret" to secret,
                "institution_id" to institutionId,
                "country_codes" to listOf("US")
            )

            val response = makeRequest<InstitutionGetResponse>(
                endpoint = "/institutions/get_by_id",
                body = request
            )

            response.institution?.name
        } catch (e: Exception) {
            Log.e(TAG, "Error getting institution", e)
            null
        }
    }

    /**
     * Sync accounts for a connection.
     */
    suspend fun syncAccounts(accessToken: String): Result<List<BankAccount>> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(Exception("Plaid credentials not configured"))
        }

        try {
            val request = mapOf(
                "client_id" to clientId,
                "secret" to secret,
                "access_token" to accessToken
            )

            val response = makeRequest<AccountsGetResponse>(
                endpoint = "/accounts/get",
                body = request
            )

            val accounts = response.accounts?.map { plaidAccount ->
                BankAccount(
                    accountId = plaidAccount.accountId,
                    institutionName = "Connected Bank", // Would get from item/get
                    accountName = plaidAccount.name ?: plaidAccount.officialName ?: "Account",
                    accountType = plaidAccount.type ?: "unknown",
                    currentBalance = plaidAccount.balances?.current ?: 0.0,
                    availableBalance = plaidAccount.balances?.available ?: plaidAccount.balances?.current ?: 0.0,
                    lastUpdated = System.currentTimeMillis(),
                    isPrimary = false,
                    accessToken = accessToken
                )
            } ?: emptyList()

            // Save accounts to database
            accounts.forEachIndexed { index, account ->
                // First account is primary
                val accountToSave = if (index == 0) account.copy(isPrimary = true) else account
                bankingDao.insertAccount(accountToSave)
            }

            Log.i(TAG, "Synced ${accounts.size} accounts")
            Result.success(accounts)
        } catch (e: Exception) {
            Log.e(TAG, "Error syncing accounts", e)
            Result.failure(e)
        }
    }

    /**
     * Refresh balances for all connected accounts.
     */
    suspend fun refreshAllBalances(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val connections = bankingDao.getActiveConnections()
            connections.collect { connectionList ->
                connectionList.forEach { connection ->
                    try {
                        syncAccounts(connection.accessToken)
                    } catch (e: Exception) {
                        Log.e(TAG, "Error refreshing ${connection.institutionName}", e)
                    }
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Error refreshing balances", e)
            Result.failure(e)
        }
    }

    /**
     * Get recent transactions for analysis.
     */
    suspend fun getTransactions(
        accessToken: String,
        startDate: String,
        endDate: String
    ): Result<List<PlaidTransaction>> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(Exception("Plaid credentials not configured"))
        }

        try {
            val request = mapOf(
                "client_id" to clientId,
                "secret" to secret,
                "access_token" to accessToken,
                "start_date" to startDate,
                "end_date" to endDate
            )

            val response = makeRequest<TransactionsGetResponse>(
                endpoint = "/transactions/get",
                body = request
            )

            val transactions = response.transactions ?: emptyList()
            Log.i(TAG, "Retrieved ${transactions.size} transactions")
            Result.success(transactions)
        } catch (e: Exception) {
            Log.e(TAG, "Error getting transactions", e)
            Result.failure(e)
        }
    }

    /**
     * Detect income deposits to trigger bucket allocations.
     */
    suspend fun detectIncomeDeposits(accessToken: String): List<PlaidTransaction> {
        val today = java.time.LocalDate.now()
        val thirtyDaysAgo = today.minusDays(30)

        val result = getTransactions(
            accessToken,
            thirtyDaysAgo.toString(),
            today.toString()
        )

        return result.getOrNull()?.filter { transaction ->
            // Income is typically positive amounts in checking
            // Common income categories in Plaid
            val incomeCategories = listOf("Payroll", "Income", "Transfer", "Deposit")
            transaction.amount < 0 && // Negative = money coming in
                (incomeCategories.any { category ->
                    transaction.category?.any { it.contains(category, ignoreCase = true) } == true
                } || transaction.amount < -500) // Large deposits likely income
        } ?: emptyList()
    }

    /**
     * Make a request to the Plaid API.
     */
    private inline fun <reified T> makeRequest(endpoint: String, body: Any): T {
        val jsonBody = gson.toJson(body).toRequestBody(jsonMediaType)

        val request = Request.Builder()
            .url("$BASE_URL$endpoint")
            .post(jsonBody)
            .addHeader("Content-Type", "application/json")
            .build()

        val response = httpClient.newCall(request).execute()
        val responseBody = response.body?.string() ?: throw Exception("Empty response")

        if (!response.isSuccessful) {
            val error = gson.fromJson(responseBody, PlaidErrorResponse::class.java)
            throw Exception(error.errorMessage ?: "API error: ${response.code}")
        }

        return gson.fromJson(responseBody, T::class.java)
    }
}

// Request/Response data classes

data class CreateLinkTokenRequest(
    @SerializedName("client_id") val clientId: String,
    val secret: String,
    val user: PlaidUser,
    @SerializedName("client_name") val clientName: String,
    val products: List<String>,
    @SerializedName("country_codes") val countryCodes: List<String>,
    val language: String
)

data class PlaidUser(
    @SerializedName("client_user_id") val clientUserId: String
)

data class CreateLinkTokenResponse(
    @SerializedName("link_token") val linkToken: String?,
    @SerializedName("expiration") val expiration: String?,
    @SerializedName("error_message") val errorMessage: String?
)

data class ExchangeTokenRequest(
    @SerializedName("client_id") val clientId: String,
    val secret: String,
    @SerializedName("public_token") val publicToken: String
)

data class ExchangeTokenResponse(
    @SerializedName("access_token") val accessToken: String?,
    @SerializedName("item_id") val itemId: String?,
    @SerializedName("error_message") val errorMessage: String?
)

data class ItemGetResponse(
    val item: PlaidItem?,
    @SerializedName("error_message") val errorMessage: String?
)

data class PlaidItem(
    @SerializedName("item_id") val itemId: String,
    @SerializedName("institution_id") val institutionId: String?
)

data class InstitutionGetResponse(
    val institution: PlaidInstitution?,
    @SerializedName("error_message") val errorMessage: String?
)

data class PlaidInstitution(
    @SerializedName("institution_id") val institutionId: String,
    val name: String
)

data class AccountsGetResponse(
    val accounts: List<PlaidAccount>?,
    @SerializedName("error_message") val errorMessage: String?
)

data class PlaidAccount(
    @SerializedName("account_id") val accountId: String,
    val name: String?,
    @SerializedName("official_name") val officialName: String?,
    val type: String?,
    val subtype: String?,
    val balances: PlaidBalances?
)

data class PlaidBalances(
    val available: Double?,
    val current: Double?,
    val limit: Double?
)

data class TransactionsGetResponse(
    val accounts: List<PlaidAccount>?,
    val transactions: List<PlaidTransaction>?,
    @SerializedName("error_message") val errorMessage: String?
)

data class PlaidTransaction(
    @SerializedName("transaction_id") val transactionId: String,
    @SerializedName("account_id") val accountId: String,
    val amount: Double,
    val date: String,
    val name: String?,
    @SerializedName("merchant_name") val merchantName: String?,
    val category: List<String>?,
    val pending: Boolean?
)

data class PlaidErrorResponse(
    @SerializedName("error_type") val errorType: String?,
    @SerializedName("error_code") val errorCode: String?,
    @SerializedName("error_message") val errorMessage: String?
)
