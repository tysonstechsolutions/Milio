package com.tyson.milio.ai

import com.tyson.milio.core.Constants
import com.tyson.milio.data.dao.*
import com.tyson.milio.data.entities.MedicationStatus
import com.tyson.milio.data.entities.TaskCategory
import kotlinx.coroutines.flow.first
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CoordinatorAgent @Inject constructor(
    private val bankingDao: BankingDao,
    private val scheduleBlockDao: ScheduleBlockDao,
    private val prospectDao: ProspectDao,
    private val medicationDao: MedicationDao,
    private val workShiftDao: WorkShiftDao,
    private val businessAgent: BusinessAgent
) {

    data class Recommendation(
        val title: String,
        val subtitle: String,
        val actionLabel: String,
        val actionType: ActionType,
        val priority: Priority,
        val payload: String? = null // ID or other data
    )

    enum class ActionType {
        PAY_BILL,
        START_WORK,
        CALL_LEAD,
        TAKE_MEDS,
        GENERATE_LEADS,
        GOAL_CHECK,
        NONE
    }

    enum class Priority {
        CRITICAL, // Urgent bills, health
        HIGH,     // Scheduled work/business
        MEDIUM,   // Routine
        LOW       // General goals
    }

    suspend fun getOneThing(): Recommendation {
        val now = System.currentTimeMillis()
        val calendar = Calendar.getInstance()
        val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK) - 1 // 0-6
        val currentHour = calendar.get(Calendar.HOUR_OF_DAY)
        val currentMinute = calendar.get(Calendar.MINUTE)
        val currentTime = String.format("%02d:%02d", currentHour, currentMinute)

        // 1. CRITICAL: Bills due today
        val today = calendar.get(Calendar.DAY_OF_MONTH)
        val bills = bankingDao.getActiveBills().first()
        val urgentBill = bills.find { it.dueDay == today || it.dueDay == today + 1 }

        if (urgentBill != null) {
            val dueText = if (urgentBill.dueDay == today) "due TODAY" else "due tomorrow"
            return Recommendation(
                title = "Pay ${urgentBill.name}",
                subtitle = "$${urgentBill.amount} is $dueText. Don't fall behind.",
                actionLabel = "Pay Now",
                actionType = ActionType.PAY_BILL,
                priority = Priority.CRITICAL,
                payload = urgentBill.name
            )
        }

        // 2. CRITICAL: Medication Missed (if late morning/evening)
        if (currentHour >= 10) {
            // Create a new calendar for start of day to avoid mutating the original
            val todayStart = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val todayEnd = todayStart + 86400000L

            val medLog = medicationDao.getTodaysMedicationLog(todayStart, todayEnd).first()

            if (medLog == null || medLog.status == MedicationStatus.PENDING) {
                 return Recommendation(
                    title = "Take Medication",
                    subtitle = "You haven't logged your meds yet today.",
                    actionLabel = "Log Now",
                    actionType = ActionType.TAKE_MEDS,
                    priority = Priority.CRITICAL
                )
            }
        }

        // 3. HIGH: Scheduled Activity
        val blocks = scheduleBlockDao.getBlocksForDay(dayOfWeek).first()
        val currentBlock = blocks.find { 
            currentTime >= it.startTime && currentTime < it.endTime 
        }

        if (currentBlock != null) {
            when (currentBlock.category) {
                TaskCategory.MONEY -> {
                    // Check if already working
                    val activeShift = workShiftDao.getActiveShift()
                    if (activeShift == null) {
                        return Recommendation(
                            title = "Start Work Shift",
                            subtitle = "Scheduled: ${currentBlock.title}",
                            actionLabel = "Start Driving",
                            actionType = ActionType.START_WORK,
                            priority = Priority.HIGH
                        )
                    }
                }
                TaskCategory.BUSINESS -> {
                    // Use Business Agent logic
                    val nextAction = businessAgent.getNextAction()
                    
                    if (nextAction == "GENERATE_LEADS") {
                        return Recommendation(
                            title = "Find New Leads",
                            subtitle = "Pipeline is empty. Let's find some HVAC/Plumbers.",
                            actionLabel = "Find Leads",
                            actionType = ActionType.GENERATE_LEADS,
                            priority = Priority.HIGH
                        )
                    } else {
                        val prospect = prospectDao.getRandomActiveProspect()
                        if (prospect != null) {
                            return Recommendation(
                                title = "Call ${prospect.businessName}",
                                subtitle = "Money Time: Call ${prospect.contactName ?: "them"}",
                                actionLabel = "View Script",
                                actionType = ActionType.CALL_LEAD,
                                priority = Priority.HIGH,
                                payload = prospect.id.toString()
                            )
                        }
                    }
                }
                else -> {
                    // Other schedule blocks
                    return Recommendation(
                        title = currentBlock.title,
                        subtitle = "Current Schedule Block",
                        actionLabel = "View Schedule",
                        actionType = ActionType.NONE,
                        priority = Priority.MEDIUM
                    )
                }
            }
        }

        // 4. LOW: Default / Goal Check
        val rvBucket = bankingDao.getActiveBuckets().first().find { it.name.contains("RV", ignoreCase = true) }
        val savings = rvBucket?.currentAmount ?: 0.0
        val target = rvBucket?.targetAmount ?: 100000.0
        val percent = (savings / target * 100).toInt()

        return Recommendation(
            title = "RV Fund: $${String.format("%.0f", savings)}",
            subtitle = "$percent% to freedom. Pick up a Work shift?",
            actionLabel = "Find Work",
            actionType = ActionType.START_WORK,
            priority = Priority.LOW
        )
    }
}
