package com.tyson.milio.services

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.telephony.SmsManager
import android.telephony.SmsMessage
import android.telephony.TelephonyManager
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.*

/**
 * Manages SMS and Call handling.
 * Features:
 * - Auto-respond when driving (Spark shift active)
 * - Read incoming SMS for hands-free access
 * - Block spam calls/texts
 * - SMS history for Milio context
 */
object SmsCallManager {
    private const val TAG = "SmsCallManager"

    // State
    private val _isDrivingMode = MutableStateFlow(false)
    val isDrivingMode: StateFlow<Boolean> = _isDrivingMode.asStateFlow()

    private val _recentMessages = MutableStateFlow<List<SmsInfo>>(emptyList())
    val recentMessages: StateFlow<List<SmsInfo>> = _recentMessages.asStateFlow()

    private val _recentCalls = MutableStateFlow<List<CallInfo>>(emptyList())
    val recentCalls: StateFlow<List<CallInfo>> = _recentCalls.asStateFlow()

    // Settings
    var autoRespondEnabled = true
    var autoRespondMessage = "I'm currently driving for Spark. I'll respond when I'm done with my deliveries."
    var blockSpamEnabled = true

    // Spam number patterns
    private val spamPatterns = mutableListOf(
        Regex("""^1?8(00|33|44|55|66|77|88)"""), // Toll-free numbers
    )

    // Trusted contacts who bypass driving mode
    private val trustedContacts = mutableSetOf<String>()

    fun setDrivingMode(enabled: Boolean) {
        _isDrivingMode.value = enabled
        Log.i(TAG, "Driving mode: $enabled")
    }

    fun addTrustedContact(phoneNumber: String) {
        trustedContacts.add(normalizePhoneNumber(phoneNumber))
    }

    fun removeTrustedContact(phoneNumber: String) {
        trustedContacts.remove(normalizePhoneNumber(phoneNumber))
    }

    fun isSpamNumber(phoneNumber: String): Boolean {
        if (!blockSpamEnabled) return false
        val normalized = normalizePhoneNumber(phoneNumber)
        return spamPatterns.any { it.containsMatchIn(normalized) }
    }

    fun isTrustedContact(phoneNumber: String): Boolean {
        return normalizePhoneNumber(phoneNumber) in trustedContacts
    }

    private fun normalizePhoneNumber(phone: String): String {
        return phone.replace(Regex("""[^\d]"""), "")
    }

    fun sendSms(context: Context, phoneNumber: String, message: String): Boolean {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS)
            != PackageManager.PERMISSION_GRANTED) {
            Log.e(TAG, "No SMS permission")
            return false
        }

        return try {
            val smsManager = SmsManager.getDefault()
            smsManager.sendTextMessage(phoneNumber, null, message, null, null)
            Log.i(TAG, "SMS sent to $phoneNumber")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send SMS", e)
            false
        }
    }

    fun addReceivedMessage(sms: SmsInfo) {
        val current = _recentMessages.value.toMutableList()
        current.add(0, sms)
        // Keep last 50 messages
        _recentMessages.value = current.take(50)
    }

    fun addReceivedCall(call: CallInfo) {
        val current = _recentCalls.value.toMutableList()
        current.add(0, call)
        // Keep last 50 calls
        _recentCalls.value = current.take(50)
    }

    fun handleIncomingSms(context: Context, sender: String, body: String) {
        Log.i(TAG, "Incoming SMS from: $sender")

        // Check if spam
        if (isSpamNumber(sender)) {
            Log.i(TAG, "Blocked spam SMS from: $sender")
            return
        }

        // Add to history
        addReceivedMessage(SmsInfo(
            sender = sender,
            body = body,
            timestamp = System.currentTimeMillis(),
            isIncoming = true
        ))

        // Auto-respond if driving and not trusted contact
        if (_isDrivingMode.value && autoRespondEnabled && !isTrustedContact(sender)) {
            Log.i(TAG, "Auto-responding to: $sender")
            sendSms(context, sender, autoRespondMessage)
        }
    }

    fun handleIncomingCall(context: Context, phoneNumber: String, state: Int) {
        when (state) {
            TelephonyManager.CALL_STATE_RINGING -> {
                Log.i(TAG, "Incoming call from: $phoneNumber")

                // Check if spam
                if (isSpamNumber(phoneNumber)) {
                    Log.i(TAG, "Spam call detected from: $phoneNumber")
                    // Note: Blocking calls programmatically requires CALL_PHONE permission
                    // and may not work on all devices
                }

                addReceivedCall(CallInfo(
                    phoneNumber = phoneNumber,
                    timestamp = System.currentTimeMillis(),
                    type = CallType.INCOMING,
                    wasAnswered = false
                ))

                // If driving and not trusted, we could send an SMS response
                if (_isDrivingMode.value && autoRespondEnabled && !isTrustedContact(phoneNumber)) {
                    sendSms(context, phoneNumber, autoRespondMessage)
                }
            }
            TelephonyManager.CALL_STATE_OFFHOOK -> {
                // Call answered
                val recent = _recentCalls.value.toMutableList()
                if (recent.isNotEmpty()) {
                    recent[0] = recent[0].copy(wasAnswered = true)
                    _recentCalls.value = recent
                }
            }
            TelephonyManager.CALL_STATE_IDLE -> {
                // Call ended
                Log.d(TAG, "Call ended")
            }
        }
    }
}

/**
 * SMS information.
 */
data class SmsInfo(
    val sender: String,
    val body: String,
    val timestamp: Long,
    val isIncoming: Boolean
) {
    fun getTimeFormatted(): String {
        return SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(timestamp))
    }

    fun getDateFormatted(): String {
        return SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(timestamp))
    }
}

/**
 * Call information.
 */
data class CallInfo(
    val phoneNumber: String,
    val timestamp: Long,
    val type: CallType,
    val wasAnswered: Boolean = false,
    val durationSeconds: Int = 0
) {
    fun getTimeFormatted(): String {
        return SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(timestamp))
    }
}

enum class CallType {
    INCOMING,
    OUTGOING,
    MISSED
}

/**
 * BroadcastReceiver for incoming SMS.
 */
class SmsReceiver : BroadcastReceiver() {
    companion object {
        private const val TAG = "SmsReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != "android.provider.Telephony.SMS_RECEIVED") return

        val bundle: Bundle? = intent.extras
        if (bundle != null) {
            val pdus = bundle.get("pdus") as? Array<*> ?: return
            val format = bundle.getString("format") ?: return

            for (pdu in pdus) {
                val message = SmsMessage.createFromPdu(pdu as ByteArray, format)
                val sender = message.originatingAddress ?: continue
                val body = message.messageBody ?: continue

                Log.i(TAG, "SMS received from: $sender")
                SmsCallManager.handleIncomingSms(context, sender, body)
            }
        }
    }
}

/**
 * BroadcastReceiver for incoming calls.
 */
class CallReceiver : BroadcastReceiver() {
    companion object {
        private const val TAG = "CallReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return

        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE) ?: return
        val phoneNumber = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER) ?: ""

        val callState = when (state) {
            TelephonyManager.EXTRA_STATE_RINGING -> TelephonyManager.CALL_STATE_RINGING
            TelephonyManager.EXTRA_STATE_OFFHOOK -> TelephonyManager.CALL_STATE_OFFHOOK
            TelephonyManager.EXTRA_STATE_IDLE -> TelephonyManager.CALL_STATE_IDLE
            else -> return
        }

        Log.i(TAG, "Call state changed: $state from $phoneNumber")
        SmsCallManager.handleIncomingCall(context, phoneNumber, callState)
    }
}
