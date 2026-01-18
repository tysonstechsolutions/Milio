package com.tyson.milio.services

import android.util.Log
import com.tyson.milio.data.dao.BankingDao
import com.tyson.milio.data.dao.InventoryDao
import com.tyson.milio.data.dao.LifeAutopilotDao
import com.tyson.milio.data.entities.*
import kotlinx.coroutines.flow.first
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "MilioCommandProcessor"

@Singleton
class MilioCommandProcessor @Inject constructor(
    private val bankingDao: BankingDao,
    private val inventoryDao: InventoryDao,
    private val lifeAutopilotDao: LifeAutopilotDao,
    private val lifeAutopilot: LifeAutopilotService
) {

    suspend fun processCommand(command: String): CommandResult {
        val lowerCommand = command.lowercase().trim()

        return when {
            // --- ADDING / CREATING ITEMS ---
            
            // "Add milk to shopping list" or "We need some ranch"
            (lowerCommand.startsWith("add") && (lowerCommand.contains("list") || lowerCommand.contains("buy"))) ||
            (lowerCommand.contains("need") && (lowerCommand.contains("some") || lowerCommand.contains("buy"))) ->
                addShoppingItem(command)

            // "Set gas budget to 300"
            lowerCommand.startsWith("set") && lowerCommand.contains("budget") ->
                setBudget(command)

            // --- EXISTING READ/UPDATE COMMANDS ---

            // Balance and spending queries
            lowerCommand.contains("balance") || lowerCommand.contains("how much do i have") ->
                getBalanceSummary()

            lowerCommand.contains("spend") || lowerCommand.contains("safe to spend") ->
                getSafeToSpend()

            // Bill commands
            lowerCommand.contains("pay") && lowerCommand.contains("bill") ->
                payBill(extractBillName(command))

            lowerCommand.contains("bills") || lowerCommand.contains("due") ->
                getUpcomingBills()

            // Money movement
            lowerCommand.contains("move") || lowerCommand.contains("transfer") ->
                processTransfer(command)

            // Savings/Bucket queries
            lowerCommand.contains("saved") || lowerCommand.contains("savings") || lowerCommand.contains("bucket") ->
                getBucketSummary()

            // Grocery/Inventory
            lowerCommand.contains("grocery") || lowerCommand.contains("groceries") ||
            lowerCommand.contains("shopping list") || lowerCommand.contains("need to buy") ->
                getShoppingList()

            lowerCommand.contains("order") && (lowerCommand.contains("grocery") || lowerCommand.contains("groceries")) ->
                initiateGroceryOrder()

            lowerCommand.contains("check") && lowerCommand.contains("item") ->
                toggleChecklistItem(extractItemName(command), true)

            lowerCommand.contains("uncheck") && lowerCommand.contains("item") ->
                toggleChecklistItem(extractItemName(command), false)

            // Status/Summary
            lowerCommand.contains("status") || lowerCommand.contains("summary") ||
            lowerCommand.contains("briefing") || lowerCommand.contains("how am i doing") ->
                getFullStatus()

            // Goal tracking
            lowerCommand.contains("rv") || lowerCommand.contains("golf") || lowerCommand.contains("goal") ->
                getGoalProgress()

            // Morning briefing
            lowerCommand.contains("morning") && (lowerCommand.contains("briefing") || lowerCommand.contains("brief")) ->
                getMorningBriefing()

            // Routine commands
            lowerCommand.contains("morning") && lowerCommand.contains("routine") ->
                startMorningRoutine()

            lowerCommand.contains("bedtime") || lowerCommand.contains("bed time") ->
                startBedtimeReminder()

            // Medication
            (lowerCommand.contains("took") || lowerCommand.contains("take")) &&
                    (lowerCommand.contains("medication") || lowerCommand.contains("meds") || lowerCommand.contains("pill")) ->
                logMedicationTaken()

            // Hydration
            (lowerCommand.contains("drank") || lowerCommand.contains("drink") || lowerCommand.contains("water")) &&
                    !lowerCommand.contains("buy") ->
                logHydration(command)

            // Cleaning
            (lowerCommand.contains("cleaned") || lowerCommand.contains("clean")) &&
                    (lowerCommand.contains("kitchen") || lowerCommand.contains("bathroom") ||
                            lowerCommand.contains("bedroom") || lowerCommand.contains("living")) ->
                completeCleaningTask(command)

            lowerCommand.contains("cleaning") && lowerCommand.contains("task") ->
                getNextCleaningTask()

            // Relationship check-ins
            (lowerCommand.contains("called") || lowerCommand.contains("texted") || lowerCommand.contains("talked to")) &&
                    (lowerCommand.contains("mom") || lowerCommand.contains("dad") ||
                            lowerCommand.contains("parent") || lowerCommand.contains("friend")) ->
                recordRelationshipCheckIn(command)

            // Work driving
            lowerCommand.contains("start") && lowerCommand.contains("work") ->
                startWorkShift()

            lowerCommand.contains("end") && lowerCommand.contains("work") ->
                endWorkShift(command)

            // Business follow-ups
            lowerCommand.contains("follow") && lowerCommand.contains("up") ->
                getBusinessFollowUps()

            // Maintenance
            lowerCommand.contains("maintenance") || lowerCommand.contains("oil change") ||
                    lowerCommand.contains("tire") ->
                getMaintenanceReminders()

            else -> CommandResult(
                success = false,
                message = "I'm not sure how to do that yet. Try asking about your balance, bills, savings, groceries, routines, or cleaning tasks."
            )
        }
    }

    private suspend fun addShoppingItem(command: String): CommandResult {
        return try {
            // Patterns: 
            // 1. "Add milk to shopping list" -> extracts "milk"
            // 2. "We need some ranch" -> extracts "ranch"
            
            var itemName: String? = null
            
            val addPattern = Regex("add (.*?) (?:to|on)")
            val needPattern = Regex("need (?:some )?(.*)")
            
            if (command.lowercase().startsWith("add")) {
                val match = addPattern.find(command.lowercase())
                itemName = match?.groupValues?.get(1)?.trim()
            } else if (command.lowercase().contains("need")) {
                val match = needPattern.find(command.lowercase())
                itemName = match?.groupValues?.get(1)?.trim()
                // Remove trailing punctuation or context words if needed, though simpler is better for now
            }
            
            if (itemName == null) return CommandResult(false, "What did you want to add?")

            // Check if exists
            val existing = inventoryDao.getAllChecklistItems().first().find { it.name.equals(itemName, ignoreCase = true) }
            
            if (existing != null) {
                if (existing.isInStock) {
                    inventoryDao.setItemInStock(existing.id, false)
                    CommandResult(true, "I added ${existing.name} back to your shopping list.")
                } else {
                    CommandResult(true, "${existing.name} is already on your list.")
                }
            } else {
                // Determine category simply
                val category = when {
                    itemName.contains("milk") || itemName.contains("cheese") || itemName.contains("butter") -> InventoryCategory.DAIRY
                    itemName.contains("bread") || itemName.contains("rice") || itemName.contains("ranch") -> InventoryCategory.PANTRY
                    itemName.contains("chicken") || itemName.contains("beef") -> InventoryCategory.MEAT
                    else -> InventoryCategory.OTHER
                }
                
                inventoryDao.insertChecklistItem(
                    ChecklistItem(name = itemName.replaceFirstChar { it.uppercase() }, category = category, isInStock = false)
                )
                CommandResult(true, "Added $itemName to your shopping list.")
            }
        } catch (e: Exception) {
            CommandResult(false, "Couldn't add that item right now.")
        }
    }

    private suspend fun setBudget(command: String): CommandResult {
        return try {
            // "Set gas budget to 300"
            val amountMatch = Regex("(\\d+)").find(command)
            val amount = amountMatch?.groupValues?.get(1)?.toDoubleOrNull() ?: return CommandResult(false, "How much?")
            
            val buckets = bankingDao.getActiveBuckets().first()
            
            val targetBucket = buckets.find { command.lowercase().contains(it.name.lowercase()) }
                ?: return CommandResult(false, "Which budget? (Gas, Food, RV, etc.)")

            bankingDao.updateBucketTarget(targetBucket.id, amount)
            CommandResult(true, "Updated ${targetBucket.name} budget to $${amount.toInt()}.")
        } catch (e: Exception) {
            CommandResult(false, "Couldn't update the budget.")
        }
    }

    // ... [Previous helper methods: getBalanceSummary, getSafeToSpend, etc. remain unchanged below] ...
    
    private suspend fun getBalanceSummary(): CommandResult {
        return try {
            val accounts = bankingDao.getAllAccounts().first()
            if (accounts.isEmpty()) {
                return CommandResult(
                    success = true,
                    message = "You haven't connected your bank yet. Let's set that up so I can help manage your money."
                )
            }

            val total = accounts.sumOf { it.availableBalance }
            val primary = accounts.find { it.isPrimary }

            val message = buildString {
                append("Here's your money situation:\n\n")
                accounts.forEach { account ->
                    append("${account.institutionName} ${account.accountName}: $${String.format("%.2f", account.availableBalance)}\n")
                }
                append("\nTotal available: $${String.format("%.2f", total)}")
            }

            CommandResult(success = true, message = message, data = mapOf("totalBalance" to total))
        } catch (e: Exception) {
            Log.e(TAG, "Error getting balance", e)
            CommandResult(success = false, message = "Had trouble getting your balance. Try again in a moment.")
        }
    }

    private suspend fun getSafeToSpend(): CommandResult {
        return try {
            val accounts = bankingDao.getAllAccounts().first()
            val totalBalance = accounts.sumOf { it.availableBalance }

            val bills = bankingDao.getActiveBills().first()
            val today = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
            val daysInMonth = Calendar.getInstance().getActualMaximum(Calendar.DAY_OF_MONTH)

            // Bills remaining this month
            val remainingBills = bills.filter { it.dueDay >= today }
            val billsTotal = remainingBills.sumOf { it.amount }

            // Buffer for safety
            val safetyBuffer = 100.0

            val safeToSpend = maxOf(0.0, totalBalance - billsTotal - safetyBuffer)

            val message = buildString {
                append("You have $${String.format("%.2f", totalBalance)} available.\n\n")
                if (remainingBills.isNotEmpty()) {
                    append("Bills coming up: $${String.format("%.2f", billsTotal)}\n")
                    remainingBills.take(3).forEach { bill ->
                        append("  - ${bill.name}: $${String.format("%.2f", bill.amount)} (day ${bill.dueDay})\n")
                    }
                    if (remainingBills.size > 3) {
                        append("  + ${remainingBills.size - 3} more bills\n")
                    }
                    append("\n")
                }
                append("Safe to spend today: $${String.format("%.2f", safeToSpend)}")

                if (safeToSpend < 50) {
                    append("\n\nHeads up - money's tight right now. Be careful with spending!")
                }
            }

            CommandResult(success = true, message = message, data = mapOf("safeToSpend" to safeToSpend))
        } catch (e: Exception) {
            Log.e(TAG, "Error calculating safe spending", e)
            CommandResult(success = false, message = "Couldn't calculate that right now.")
        }
    }

    private suspend fun payBill(billName: String?): CommandResult {
        return try {
            val bills = bankingDao.getActiveBills().first()

            val bill = if (billName != null) {
                bills.find { it.name.lowercase().contains(billName.lowercase()) }
            } else {
                null
            }

            if (bill == null) {
                val billList = bills.joinToString("\n") { "- ${it.name}: $${String.format("%.2f", it.amount)}" }
                return CommandResult(
                    success = false,
                    message = "Which bill? Here are your bills:\n$billList"
                )
            }

            // Process the payment
            val payment = BillPayment(
                billId = bill.id,
                amount = bill.amount,
                paidDate = System.currentTimeMillis(),
                wasAutoPay = false,
                status = PaymentStatus.COMPLETED
            )
            bankingDao.insertPayment(payment)
            bankingDao.markBillPaid(bill.id, System.currentTimeMillis(), bill.amount)

            CommandResult(
                success = true,
                message = "Done! Paid ${bill.name} - $${String.format("%.2f", bill.amount)}",
                action = "BILL_PAID",
                data = mapOf("billId" to bill.id, "amount" to bill.amount)
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error paying bill", e)
            CommandResult(success = false, message = "Couldn't process that payment. Let me try again.")
        }
    }

    private suspend fun getUpcomingBills(): CommandResult {
        return try {
            val bills = bankingDao.getActiveBills().first()
            val today = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)

            val upcoming = bills.sortedBy {
                if (it.dueDay >= today) it.dueDay else it.dueDay + 31
            }

            if (upcoming.isEmpty()) {
                return CommandResult(success = true, message = "You don't have any bills set up yet.")
            }

            val message = buildString {
                append("Your upcoming bills:\n\n")
                upcoming.forEach { bill ->
                    val status = when {
                        bill.dueDay == today -> "(DUE TODAY!)"
                        bill.dueDay < today -> "(due day ${bill.dueDay})"
                        bill.dueDay <= today + 3 -> "(in ${bill.dueDay - today} days)"
                        else -> "(day ${bill.dueDay})"
                    }
                    append("${bill.name}: $${String.format("%.2f", bill.amount)} $status\n")
                }
                val total = upcoming.sumOf { it.amount }
                append("\nTotal monthly bills: $${String.format("%.2f", total)}")
            }

            CommandResult(success = true, message = message)
        } catch (e: Exception) {
            Log.e(TAG, "Error getting bills", e)
            CommandResult(success = false, message = "Couldn't get your bills right now.")
        }
    }

    private suspend fun processTransfer(command: String): CommandResult {
        return try {
            // Parse amount from command (e.g., "move $100 to RV fund")
            val amountMatch = Regex("""\$?(\d+(?:\.\d{2})?)""").find(command)
            val amount = amountMatch?.groupValues?.get(1)?.toDoubleOrNull()

            if (amount == null) {
                return CommandResult(
                    success = false,
                    message = "How much do you want to move? Try: 'Move $50 to RV fund'"
                )
            }

            // Find destination bucket
            val buckets = bankingDao.getActiveBuckets().first()
            val destinationBucket = buckets.find { bucket ->
                command.lowercase().contains(bucket.name.lowercase())
            }

            if (destinationBucket == null) {
                val bucketList = buckets.joinToString(", ") { it.name }
                return CommandResult(
                    success = false,
                    message = "Which bucket? Your buckets are: $bucketList"
                )
            }

            // Process the transfer
            bankingDao.addToBucket(destinationBucket.id, amount)

            val transfer = MoneyTransfer(
                fromAccount = "Checking",
                toAccount = destinationBucket.name,
                amount = amount,
                date = System.currentTimeMillis(),
                wasAutomatic = false,
                reason = "Manual transfer"
            )
            bankingDao.insertTransfer(transfer)

            val newBalance = destinationBucket.currentAmount + amount
            val progress = if (destinationBucket.targetAmount > 0) {
                (newBalance / destinationBucket.targetAmount * 100).toInt()
            } else 0

            CommandResult(
                success = true,
                message = "Done! Moved $${String.format("%.2f", amount)} to ${destinationBucket.name}.\n\n" +
                    "New balance: $${String.format("%.2f", newBalance)}" +
                    if (progress > 0) " ($progress% of goal)" else "",
                action = "TRANSFER_COMPLETE",
                data = mapOf("bucketId" to destinationBucket.id, "amount" to amount)
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error processing transfer", e)
            CommandResult(success = false, message = "Couldn't complete that transfer.")
        }
    }

    private suspend fun getBucketSummary(): CommandResult {
        return try {
            val buckets = bankingDao.getActiveBuckets().first()

            if (buckets.isEmpty()) {
                return CommandResult(
                    success = true,
                    message = "You don't have any savings buckets set up yet. Want me to create some?"
                )
            }

            val message = buildString {
                append("Your savings:\n\n")
                buckets.forEach { bucket ->
                    val progress = if (bucket.targetAmount > 0) {
                        (bucket.currentAmount / bucket.targetAmount * 100).toInt()
                    } else 0

                    append("${bucket.name}: $${String.format("%.2f", bucket.currentAmount)}")
                    if (bucket.targetAmount > 0) {
                        append(" / $${String.format("%.0f", bucket.targetAmount)} ($progress%)")
                    }
                    append("\n")
                }
                val total = buckets.sumOf { it.currentAmount }
                append("\nTotal saved: $${String.format("%.2f", total)}")
            }

            CommandResult(success = true, message = message)
        } catch (e: Exception) {
            Log.e(TAG, "Error getting buckets", e)
            CommandResult(success = false, message = "Couldn't get your savings info.")
        }
    }

    private suspend fun getShoppingList(): CommandResult {
        return try {
            val items = inventoryDao.getAllChecklistItems().first()
            val needToBuy = items.filter { !it.isInStock }

            if (needToBuy.isEmpty()) {
                return CommandResult(
                    success = true,
                    message = "You're all stocked up! Everything on your checklist is checked off."
                )
            }

            val grouped = needToBuy.groupBy { it.category }
            val message = buildString {
                append("You need to get ${needToBuy.size} items:\n\n")
                grouped.forEach { (category, categoryItems) ->
                    append("${category.name.lowercase().replaceFirstChar { it.uppercase() }}:\n")
                    categoryItems.forEach { item ->
                        append("  - ${item.name}\n")
                    }
                }
            }

            CommandResult(
                success = true,
                message = message,
                data = mapOf("itemCount" to needToBuy.size)
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error getting shopping list", e)
            CommandResult(success = false, message = "Couldn't get your shopping list.")
        }
    }

    private suspend fun initiateGroceryOrder(): CommandResult {
        return try {
            val items = inventoryDao.getAllChecklistItems().first()
            val needToBuy = items.filter { !it.isInStock }

            if (needToBuy.isEmpty()) {
                return CommandResult(
                    success = true,
                    message = "Your checklist is complete! Nothing to order."
                )
            }

            // In production, this would integrate with Walmart/Instacart API
            val message = buildString {
                append("Ready to order ${needToBuy.size} items:\n\n")
                needToBuy.forEach { item ->
                    append("- ${item.name}\n")
                }
                append("\nI'll find the best prices and set up a pickup order. Confirm to proceed.")
            }

            CommandResult(
                success = true,
                message = message,
                action = "GROCERY_ORDER_READY",
                requiresConfirmation = true,
                data = mapOf("items" to needToBuy.map { it.name })
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error initiating grocery order", e)
            CommandResult(success = false, message = "Couldn't set up the grocery order.")
        }
    }

    private suspend fun toggleChecklistItem(itemName: String?, checked: Boolean): CommandResult {
        return try {
            if (itemName == null) {
                return CommandResult(success = false, message = "Which item?")
            }

            val items = inventoryDao.getAllChecklistItems().first()
            val item = items.find { it.name.lowercase().contains(itemName.lowercase()) }

            if (item == null) {
                return CommandResult(success = false, message = "Couldn't find '$itemName' on your list.")
            }

            inventoryDao.setItemInStock(item.id, checked)

            val status = if (checked) "in stock" else "need to buy"
            CommandResult(
                success = true,
                message = "Got it - marked ${item.name} as $status."
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error toggling item", e)
            CommandResult(success = false, message = "Couldn't update that item.")
        }
    }

    private suspend fun getFullStatus(): CommandResult {
        return try {
            val accounts = bankingDao.getAllAccounts().first()
            val totalBalance = accounts.sumOf { it.availableBalance }

            val bills = bankingDao.getActiveBills().first()
            val totalBills = bills.sumOf { it.amount }

            val buckets = bankingDao.getActiveBuckets().first()
            val totalSaved = buckets.sumOf { it.currentAmount }

            val items = inventoryDao.getAllChecklistItems().first()
            val needToBuy = items.count { !it.isInStock }

            val today = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
            val billsDueSoon = bills.count { it.dueDay >= today && it.dueDay <= today + 7 }

            val message = buildString {
                append("Here's your life at a glance:\n\n")

                append("MONEY\n")
                append("Available: $${String.format("%.2f", totalBalance)}\n")
                append("Monthly bills: $${String.format("%.2f", totalBills)}\n")
                append("Total saved: $${String.format("%.2f", totalSaved)}\n")
                if (billsDueSoon > 0) {
                    append("$billsDueSoon bills due this week\n")
                }
                append("\n")

                append("GROCERIES\n")
                if (needToBuy > 0) {
                    append("$needToBuy items to buy\n")
                } else {
                    append("All stocked up!\n")
                }
                append("\n")

                // Find RV goal progress
                val rvBucket = buckets.find { it.name.lowercase().contains("rv") }
                if (rvBucket != null && rvBucket.targetAmount > 0) {
                    val progress = (rvBucket.currentAmount / rvBucket.targetAmount * 100).toInt()
                    append("GOAL: RV LIFE\n")
                    append("Progress: $progress% ($${String.format("%.0f", rvBucket.currentAmount)} / $${String.format("%.0f", rvBucket.targetAmount)})\n")
                }
            }

            CommandResult(success = true, message = message)
        } catch (e: Exception) {
            Log.e(TAG, "Error getting status", e)
            CommandResult(success = false, message = "Couldn't get your full status right now.")
        }
    }

    private suspend fun getGoalProgress(): CommandResult {
        return try {
            val buckets = bankingDao.getActiveBuckets().first()

            val rvBucket = buckets.find {
                it.name.lowercase().contains("rv") || it.name.lowercase().contains("travel")
            }
            val golfBucket = buckets.find {
                it.name.lowercase().contains("golf")
            }

            val message = buildString {
                append("Your journey to RV + Golf life:\n\n")

                if (golfBucket != null) {
                    val progress = if (golfBucket.targetAmount > 0) {
                        (golfBucket.currentAmount / golfBucket.targetAmount * 100).toInt()
                    } else 0
                    append("Golf Membership: $${String.format("%.0f", golfBucket.currentAmount)}")
                    if (golfBucket.targetAmount > 0) {
                        append(" / $${String.format("%.0f", golfBucket.targetAmount)} ($progress%)\n")
                    } else {
                        append("\n")
                    }
                }

                if (rvBucket != null) {
                    val progress = if (rvBucket.targetAmount > 0) {
                        (rvBucket.currentAmount / rvBucket.targetAmount * 100).toInt()
                    } else 0
                    append("RV Fund: $${String.format("%.0f", rvBucket.currentAmount)}")
                    if (rvBucket.targetAmount > 0) {
                        append(" / $${String.format("%.0f", rvBucket.targetAmount)} ($progress%)\n")
                    } else {
                        append("\n")
                    }
                }

                if (rvBucket == null && golfBucket == null) {
                    append("Let's set up your RV and Golf savings goals!")
                } else {
                    append("\nYou're making progress! Keep grinding with Work and we'll get there.")
                }
            }

            CommandResult(success = true, message = message)
        } catch (e: Exception) {
            Log.e(TAG, "Error getting goal progress", e)
            CommandResult(success = false, message = "Couldn't get your goal progress.")
        }
    }

    private fun extractBillName(command: String): String? {
        // Simple extraction - look for common bill keywords
        val billKeywords = listOf("phone", "rent", "power", "electric", "water", "internet",
            "insurance", "truck", "car", "credit", "gym", "subscription")
        return billKeywords.find { command.lowercase().contains(it) }
    }

    private fun extractItemName(command: String): String? {
        // Extract item name after "item" keyword
        val regex = Regex("""(?:check|uncheck)\s+(?:item\s+)?["']?([^"']+)["']?""", RegexOption.IGNORE_CASE)
        return regex.find(command)?.groupValues?.get(1)?.trim()
    }

    // ==================== LIFE AUTOPILOT COMMANDS ====================

    private suspend fun getMorningBriefing(): CommandResult {
        return try {
            val briefing = lifeAutopilot.getMorningBriefing()
            CommandResult(success = true, message = briefing)
        } catch (e: Exception) {
            Log.e(TAG, "Error getting morning briefing", e)
            CommandResult(success = false, message = "Couldn't get your morning briefing.")
        }
    }

    private suspend fun startMorningRoutine(): CommandResult {
        return try {
            lifeAutopilot.sendMorningRoutineStep(0)
            val steps = lifeAutopilotDao.getRoutineSteps(RoutineType.MORNING).first()
            val stepList = steps.joinToString("\n") { "- ${it.name} (~${it.estimatedMinutes} min)" }

            CommandResult(
                success = true,
                message = "Starting your morning routine! Here are your steps:\n\n$stepList\n\nFirst step notification sent. Let's do this!",
                action = "ROUTINE_STARTED"
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error starting morning routine", e)
            CommandResult(success = false, message = "Couldn't start morning routine.")
        }
    }

    private suspend fun startBedtimeReminder(): CommandResult {
        return try {
            lifeAutopilot.sendBedtimeReminder(0)
            CommandResult(
                success = true,
                message = "Bedtime reminder sent! Time to wind down. Put the phone away, brush your teeth, and get ready for tomorrow. Good night, Tyson!",
                action = "BEDTIME_REMINDER"
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error sending bedtime reminder", e)
            CommandResult(success = false, message = "Couldn't send bedtime reminder.")
        }
    }

    private suspend fun logMedicationTaken(): CommandResult {
        return try {
            val meds = lifeAutopilotDao.getActiveMedications().first()
            if (meds.isEmpty()) {
                return CommandResult(
                    success = true,
                    message = "Great! I've noted that you took your medication. Keep it up!"
                )
            }

            // Log it
            val stats = lifeAutopilotDao.getLifeStats() ?: LifeStats()
            lifeAutopilotDao.updateLifeStats(stats.copy(
                totalMedicationsTaken = stats.totalMedicationsTaken + 1
            ))

            CommandResult(
                success = true,
                message = "Great job taking your medication! Logged and streak updated. You're taking care of yourself!",
                action = "MEDICATION_LOGGED"
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error logging medication", e)
            CommandResult(success = false, message = "Couldn't log medication, but glad you took it!")
        }
    }

    private suspend fun logHydration(command: String): CommandResult {
        return try {
            // Try to extract ounces from command
            val ouncesMatch = Regex("""(\d+)\s*(?:oz|ounce|cup)""").find(command.lowercase())
            val ounces = ouncesMatch?.groupValues?.get(1)?.toIntOrNull() ?: 8 // Default 8oz

            lifeAutopilot.logHydration(ounces)

            val startOfDay = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
            }.timeInMillis
            val totalToday = lifeAutopilotDao.getTodayHydration(startOfDay, startOfDay + 86400000L) ?: 0

            val remaining = maxOf(0, 64 - totalToday)

            CommandResult(
                success = true,
                message = "Logged ${ounces}oz of water! You've had ${totalToday}oz today." +
                        if (remaining > 0) " ${remaining}oz to go!" else " You hit your goal!",
                action = "HYDRATION_LOGGED"
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error logging hydration", e)
            CommandResult(success = false, message = "Couldn't log that, but keep drinking water!")
        }
    }

    private suspend fun completeCleaningTask(command: String): CommandResult {
        return try {
            val room = when {
                command.lowercase().contains("kitchen") -> "Kitchen"
                command.lowercase().contains("bathroom") -> "Bathroom"
                command.lowercase().contains("bedroom") -> "Bedroom"
                command.lowercase().contains("living") -> "Living Room"
                else -> null
            }

            if (room == null) {
                return CommandResult(success = false, message = "Which room did you clean?")
            }

            // Get tasks for that room and mark one complete
            val tasks = lifeAutopilotDao.getCleaningMicroTasksForRoom(room).first()
            val incompleteTask = tasks.firstOrNull { it.lastCompleted == null ||
                    it.lastCompleted < System.currentTimeMillis() - 86400000L }

            if (incompleteTask != null) {
                lifeAutopilot.completeCleaningTask(incompleteTask.id)
            }

            CommandResult(
                success = true,
                message = "Nice work cleaning the $room! Every little bit counts. Your space is getting better!",
                action = "CLEANING_COMPLETE"
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error completing cleaning task", e)
            CommandResult(success = false, message = "Couldn't log that, but great job cleaning!")
        }
    }

    private suspend fun getNextCleaningTask(): CommandResult {
        return try {
            val now = System.currentTimeMillis()
            val tasks = lifeAutopilotDao.getDueCleaningTasks(
                now - 86400000L,
                now - 2 * 86400000L,
                now - 7 * 86400000L,
                now - 14 * 86400000L,
                now - 30 * 86400000L,
                limit = 3
            )

            if (tasks.isEmpty()) {
                return CommandResult(
                    success = true,
                    message = "You're all caught up on cleaning! Everything is done for now."
                )
            }

            val taskList = tasks.joinToString("\n") { "- ${it.name} (${it.room}) ~${it.estimatedMinutes} min" }

            CommandResult(
                success = true,
                message = "Here are some quick cleaning tasks:\n\n$taskList\n\nPick one and knock it out! Small steps add up."
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error getting cleaning tasks", e)
            CommandResult(success = false, message = "Couldn't get cleaning tasks.")
        }
    }

    private suspend fun recordRelationshipCheckIn(command: String): CommandResult {
        return try {
            val person = when {
                command.lowercase().contains("mom") -> "Mom"
                command.lowercase().contains("dad") -> "Dad"
                else -> "someone"
            }

            // Find the check-in and update it
            val checkIns = lifeAutopilotDao.getAllCheckIns().first()
            val checkIn = checkIns.find { it.personName.lowercase() == person.lowercase() }

            if (checkIn != null) {
                val nextDate = System.currentTimeMillis() + (checkIn.frequencyDays * 86400000L)
                lifeAutopilotDao.recordCheckInContact(checkIn.id, System.currentTimeMillis(), nextDate)
            }

            CommandResult(
                success = true,
                message = "That's great that you talked to $person! Relationships matter. I'll remind you to check in again in about a week.",
                action = "CHECKIN_LOGGED"
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error recording check-in", e)
            CommandResult(success = false, message = "Couldn't log that, but glad you connected!")
        }
    }

    private suspend fun startWorkShift(): CommandResult {
        return try {
            val shiftId = lifeAutopilot.startWorkShift()

            CommandResult(
                success = true,
                message = "Work shift started! Drive safe and make that money. I'll track your time. Tell me when you're done!",
                action = "WORK_STARTED",
                data = mapOf("shiftId" to shiftId)
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error starting Work shift", e)
            CommandResult(success = false, message = "Couldn't start the shift, but go make money!")
        }
    }

    private suspend fun endWorkShift(command: String): CommandResult {
        return try {
            // Try to extract earnings
            val earningsMatch = Regex("""\$?(\d+(?:\.\d{2})?)""").find(command)
            val earnings = earningsMatch?.groupValues?.get(1)?.toDoubleOrNull()

            val activeShift = lifeAutopilotDao.getActiveWorkShift()
            if (activeShift == null) {
                return CommandResult(
                    success = false,
                    message = "I don't see an active Work shift. Did you forget to start one?"
                )
            }

            lifeAutopilot.endWorkShift(activeShift.id, earnings)

            val duration = (System.currentTimeMillis() - activeShift.startTime) / 1000 / 60
            val hours = duration / 60
            val minutes = duration % 60

            val earningsText = earnings?.let { "$${String.format("%.2f", it)}" } ?: "earnings not recorded"

            CommandResult(
                success = true,
                message = "Work shift complete! You worked ${hours}h ${minutes}m and earned $earningsText. Great hustle!",
                action = "WORK_ENDED",
                data = mapOf("duration" to duration, "earnings" to (earnings ?: 0.0))
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error ending Work shift", e)
            CommandResult(success = false, message = "Couldn't end the shift properly.")
        }
    }

    private suspend fun getBusinessFollowUps(): CommandResult {
        return try {
            val today = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
            }.timeInMillis

            val dueFollowUps = lifeAutopilotDao.getDueFollowUps(today)

            if (dueFollowUps.isEmpty()) {
                return CommandResult(
                    success = true,
                    message = "No business follow-ups due today! You're on top of it."
                )
            }

            val list = dueFollowUps.take(5).joinToString("\n") { followUp ->
                "- ${followUp.contactName} at ${followUp.businessName} (${followUp.phone})"
            }

            CommandResult(
                success = true,
                message = "Business follow-ups for Tyson's Tech Solutions:\n\n$list\n\nTime to make some calls and grow the business!"
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error getting follow-ups", e)
            CommandResult(success = false, message = "Couldn't get follow-ups.")
        }
    }

    private suspend fun getMaintenanceReminders(): CommandResult {
        return try {
            val soon = System.currentTimeMillis() + (30L * 86400000L) // 30 days
            val reminders = lifeAutopilotDao.getDueMaintenanceReminders(soon)

            if (reminders.isEmpty()) {
                return CommandResult(
                    success = true,
                    message = "No maintenance coming up in the next month! Everything's good."
                )
            }

            val list = reminders.joinToString("\n") { reminder ->
                val dueText = reminder.nextDueMileage?.let { "at ${it.toInt()} miles" }
                    ?: reminder.nextDueDate?.let {
                        val days = ((it - System.currentTimeMillis()) / 86400000L).toInt()
                        if (days > 0) "in $days days" else "overdue!"
                    } ?: ""
                "- ${reminder.name}: $dueText"
            }

            CommandResult(
                success = true,
                message = "Upcoming maintenance:\n\n$list\n\nStay on top of it to avoid bigger problems!"
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error getting maintenance", e)
            CommandResult(success = false, message = "Couldn't get maintenance reminders.")
        }
    }
}

/**
 * Result of a command execution.
 */
data class CommandResult(
    val success: Boolean,
    val message: String,
    val action: String? = null,
    val requiresConfirmation: Boolean = false,
    val data: Map<String, Any>? = null
)
