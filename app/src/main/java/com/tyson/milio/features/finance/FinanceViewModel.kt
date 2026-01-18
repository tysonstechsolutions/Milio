package com.tyson.milio.features.finance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tyson.milio.core.Constants
import com.tyson.milio.data.dao.DebtDao
import com.tyson.milio.data.dao.GolfDao
import com.tyson.milio.data.dao.SavingsDao
import com.tyson.milio.data.entities.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FinanceUiState(
    val savingsGoals: List<SavingsGoal> = emptyList(),
    val debts: List<Debt> = emptyList(),
    val totalDebt: Double = 0.0,
    val totalPaidOff: Double = 0.0,
    val golfMembership: GolfMembership? = null,
    val totalSavings: Double = 0.0,
    val isLoading: Boolean = true
)

@HiltViewModel
class FinanceViewModel @Inject constructor(
    private val savingsDao: SavingsDao,
    private val debtDao: DebtDao,
    private val golfDao: GolfDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(FinanceUiState())
    val uiState: StateFlow<FinanceUiState> = _uiState.asStateFlow()

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            // Load savings goals
            savingsDao.getActiveGoals().collect { goals ->
                val totalSavings = savingsDao.getTotalSavings() ?: 0.0
                _uiState.update { it.copy(savingsGoals = goals, totalSavings = totalSavings) }
            }
        }

        viewModelScope.launch {
            // Load debts
            debtDao.getActiveDebts().collect { debts ->
                val totalDebt = debtDao.getTotalDebt() ?: 0.0
                val paidOff = debtDao.getTotalPaidOff() ?: 0.0
                _uiState.update {
                    it.copy(
                        debts = debts,
                        totalDebt = totalDebt,
                        totalPaidOff = paidOff,
                        isLoading = false
                    )
                }
            }
        }

        viewModelScope.launch {
            val membership = golfDao.getMembership()
            _uiState.update { it.copy(golfMembership = membership) }
        }
    }

    fun addToSavingsGoal(goalId: Long, amount: Double, note: String? = null) {
        viewModelScope.launch {
            savingsDao.addToGoal(goalId, amount)
            val transaction = SavingsTransaction(
                goalId = goalId,
                amount = amount,
                date = System.currentTimeMillis(),
                note = note
            )
            savingsDao.insertTransaction(transaction)
        }
    }

    fun makeDebtPayment(debtId: Long, amount: Double, note: String? = null) {
        viewModelScope.launch {
            debtDao.makePayment(debtId, amount)
            val payment = DebtPayment(
                debtId = debtId,
                amount = amount,
                date = System.currentTimeMillis(),
                note = note
            )
            debtDao.insertPayment(payment)
        }
    }

    fun addToGolfMembership(amount: Double) {
        viewModelScope.launch {
            golfDao.addToMembershipSavings(amount)
            val membership = golfDao.getMembership()
            _uiState.update { it.copy(golfMembership = membership) }
        }
    }

    fun createSavingsGoal(name: String, target: Double, monthlyContribution: Double) {
        viewModelScope.launch {
            val goal = SavingsGoal(
                name = name,
                targetAmount = target,
                monthlyContribution = monthlyContribution
            )
            savingsDao.insertGoal(goal)
        }
    }

    fun createDebt(name: String, originalAmount: Double, minimumPayment: Double, dueDay: Int) {
        viewModelScope.launch {
            val debt = Debt(
                name = name,
                originalAmount = originalAmount,
                currentBalance = originalAmount,
                minimumPayment = minimumPayment,
                dueDay = dueDay
            )
            debtDao.insertDebt(debt)
        }
    }
}
