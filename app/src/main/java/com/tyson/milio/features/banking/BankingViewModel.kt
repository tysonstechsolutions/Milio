package com.tyson.milio.features.banking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tyson.milio.data.dao.BankingDao
import com.tyson.milio.data.entities.*
import com.tyson.milio.services.PlaidService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BankingUiState(
    val isLoading: Boolean = true,
    val accounts: List<BankAccount> = emptyList(),
    val bills: List<Bill> = emptyList(),
    val buckets: List<MoneyBucket> = emptyList(),
    val recentTransfers: List<MoneyTransfer> = emptyList(),
    val totalBalance: Double = 0.0,
    val totalBills: Double = 0.0,
    val totalSaved: Double = 0.0,
    val safeToSpend: Double = 0.0,
    val isPlaidConfigured: Boolean = false,
    val showConnectBank: Boolean = false,
    val linkToken: String? = null,
    val error: String? = null,
    val successMessage: String? = null
)

@HiltViewModel
class BankingViewModel @Inject constructor(
    private val bankingDao: BankingDao,
    private val plaidService: PlaidService
) : ViewModel() {

    private val _uiState = MutableStateFlow(BankingUiState())
    val uiState: StateFlow<BankingUiState> = _uiState.asStateFlow()

    init {
        loadData()
        checkPlaidConfig()
    }

    private fun loadData() {
        // Load accounts
        viewModelScope.launch {
            bankingDao.getAllAccounts()
                .catch { e -> _uiState.update { it.copy(error = e.message) } }
                .collect { accounts ->
                    val totalBalance = accounts.sumOf { it.availableBalance }
                    _uiState.update {
                        it.copy(
                            accounts = accounts,
                            totalBalance = totalBalance,
                            isLoading = false
                        )
                    }
                    calculateSafeToSpend()
                }
        }

        // Load bills
        viewModelScope.launch {
            bankingDao.getActiveBills()
                .catch { e -> _uiState.update { it.copy(error = e.message) } }
                .collect { bills ->
                    val totalBills = bills.sumOf { it.amount }
                    _uiState.update { it.copy(bills = bills, totalBills = totalBills) }
                    calculateSafeToSpend()
                }
        }

        // Load buckets
        viewModelScope.launch {
            bankingDao.getActiveBuckets()
                .catch { e -> _uiState.update { it.copy(error = e.message) } }
                .collect { buckets ->
                    val totalSaved = buckets.sumOf { it.currentAmount }
                    _uiState.update { it.copy(buckets = buckets, totalSaved = totalSaved) }
                }
        }

        // Load recent transfers
        viewModelScope.launch {
            bankingDao.getRecentTransfers(20)
                .catch { e -> _uiState.update { it.copy(error = e.message) } }
                .collect { transfers ->
                    _uiState.update { it.copy(recentTransfers = transfers) }
                }
        }
    }

    private fun checkPlaidConfig() {
        _uiState.update { it.copy(isPlaidConfigured = plaidService.isConfigured()) }
    }

    private fun calculateSafeToSpend() {
        val state = _uiState.value
        val today = java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_MONTH)
        val remainingBills = state.bills.filter { it.dueDay >= today }.sumOf { it.amount }
        val buffer = 100.0 // Safety buffer
        val safeToSpend = maxOf(0.0, state.totalBalance - remainingBills - buffer)
        _uiState.update { it.copy(safeToSpend = safeToSpend) }
    }

    fun configurePlaid(clientId: String, secret: String) {
        plaidService.setCredentials(clientId, secret)
        _uiState.update { it.copy(isPlaidConfigured = true) }
    }

    fun showConnectBank() {
        viewModelScope.launch {
            _uiState.update { it.copy(showConnectBank = true, isLoading = true) }

            val result = plaidService.createLinkToken()
            result.fold(
                onSuccess = { token ->
                    _uiState.update {
                        it.copy(linkToken = token, isLoading = false)
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            error = "Failed to connect: ${error.message}",
                            isLoading = false,
                            showConnectBank = false
                        )
                    }
                }
            )
        }
    }

    fun onPlaidSuccess(publicToken: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, showConnectBank = false) }

            val result = plaidService.exchangePublicToken(publicToken)
            result.fold(
                onSuccess = { connection ->
                    _uiState.update {
                        it.copy(
                            successMessage = "Connected ${connection.institutionName}!",
                            isLoading = false,
                            linkToken = null
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            error = "Connection failed: ${error.message}",
                            isLoading = false,
                            linkToken = null
                        )
                    }
                }
            )
        }
    }

    fun onPlaidExit() {
        _uiState.update { it.copy(showConnectBank = false, linkToken = null) }
    }

    fun refreshBalances() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            plaidService.refreshAllBalances()
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    fun addBill(name: String, amount: Double, dueDay: Int, category: BillCategory) {
        viewModelScope.launch {
            val bill = Bill(
                name = name,
                amount = amount,
                dueDay = dueDay,
                category = category
            )
            bankingDao.insertBill(bill)
            _uiState.update { it.copy(successMessage = "Added $name") }
        }
    }

    fun updateBill(bill: Bill) {
        viewModelScope.launch {
            bankingDao.updateBill(bill)
        }
    }

    fun deleteBill(bill: Bill) {
        viewModelScope.launch {
            bankingDao.deleteBill(bill)
        }
    }

    fun addBucket(name: String, targetAmount: Double, monthlyAllocation: Double) {
        viewModelScope.launch {
            val bucket = MoneyBucket(
                name = name,
                targetAmount = targetAmount,
                monthlyAllocation = monthlyAllocation
            )
            bankingDao.insertBucket(bucket)
            _uiState.update { it.copy(successMessage = "Created $name bucket") }
        }
    }

    fun addToBucket(bucketId: Long, amount: Double) {
        viewModelScope.launch {
            bankingDao.addToBucket(bucketId, amount)

            val bucket = bankingDao.getBucketById(bucketId)
            val transfer = MoneyTransfer(
                fromAccount = "Checking",
                toAccount = bucket?.name ?: "Bucket",
                amount = amount,
                date = System.currentTimeMillis(),
                wasAutomatic = false,
                reason = "Manual transfer"
            )
            bankingDao.insertTransfer(transfer)

            _uiState.update { it.copy(successMessage = "Added $${"%.2f".format(amount)} to ${bucket?.name}") }
        }
    }

    fun withdrawFromBucket(bucketId: Long, amount: Double) {
        viewModelScope.launch {
            val bucket = bankingDao.getBucketById(bucketId)
            if (bucket != null && bucket.currentAmount >= amount) {
                bankingDao.withdrawFromBucket(bucketId, amount)

                val transfer = MoneyTransfer(
                    fromAccount = bucket.name,
                    toAccount = "Checking",
                    amount = amount,
                    date = System.currentTimeMillis(),
                    wasAutomatic = false,
                    reason = "Manual withdrawal"
                )
                bankingDao.insertTransfer(transfer)
            }
        }
    }

    fun payBill(bill: Bill) {
        viewModelScope.launch {
            val payment = BillPayment(
                billId = bill.id,
                amount = bill.amount,
                paidDate = System.currentTimeMillis(),
                wasAutoPay = false,
                status = PaymentStatus.COMPLETED
            )
            bankingDao.insertPayment(payment)
            bankingDao.markBillPaid(bill.id, System.currentTimeMillis(), bill.amount)
            _uiState.update { it.copy(successMessage = "Paid ${bill.name}") }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    fun clearSuccessMessage() {
        _uiState.update { it.copy(successMessage = null) }
    }
}
