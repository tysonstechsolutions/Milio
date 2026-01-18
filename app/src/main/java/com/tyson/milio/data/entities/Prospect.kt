package com.tyson.milio.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
enum class ProspectStatus {
    NEW, CONTACTED, INTERESTED, MEETING_SCHEDULED, PROPOSAL_SENT, WON, LOST, NOT_INTERESTED
}

@Serializable
@Entity(tableName = "prospects")
data class Prospect(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val businessName: String,
    val businessType: String,  // "HVAC", "Plumber", "Restaurant", etc.
    val contactName: String? = null,
    val phone: String,
    val email: String? = null,
    val address: String? = null,
    val city: String,
    val website: String? = null,
    val facebookPage: String? = null,
    val notes: String? = null,
    val status: ProspectStatus = ProspectStatus.NEW,
    val lastContactDate: Long? = null,
    val nextFollowUpDate: Long? = null,
    val callAttempts: Int = 0,
    val interestLevel: Int? = null,  // 1-5
    val estimatedValue: Double? = null,  // Potential monthly revenue
    val callScript: String? = null  // Customized script for this prospect
)
