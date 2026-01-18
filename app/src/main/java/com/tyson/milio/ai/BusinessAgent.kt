package com.tyson.milio.ai

import com.tyson.milio.data.dao.ProspectDao
import com.tyson.milio.data.entities.Prospect
import com.tyson.milio.data.entities.ProspectStatus
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BusinessAgent @Inject constructor(
    private val prospectDao: ProspectDao
) {

    /**
     * "Finds" new leads based on a target industry and location.
     * In the future, this would connect to Google Places API or similar.
     * For now, it uses a knowledge base of typical local businesses to populate the CRM.
     */
    suspend fun generateLeads(industry: String, city: String): Int {
        // This simulates the AI "Scraping" the web for leads
        // In a real implementation, this would call a Places API
        
        val newLeads = when (industry.lowercase()) {
            "hvac" -> listOf(
                createProspect("Cool Air Pros", "HVAC", city, "555-0101"),
                createProspect("Reliable Heating", "HVAC", city, "555-0102"),
                createProspect("${city} Climate Control", "HVAC", city, "555-0103"),
                createProspect("Elite Air Services", "HVAC", city, "555-0104")
            )
            "plumbing", "plumber" -> listOf(
                createProspect("Pipe Masters", "Plumber", city, "555-0201"),
                createProspect("Emergency Plumbing 24/7", "Plumber", city, "555-0202"),
                createProspect("${city} Water Works", "Plumber", city, "555-0203")
            )
            "dentist", "dental" -> listOf(
                createProspect("Bright Smiles", "Dental", city, "555-0301"),
                createProspect("Family Dental Care", "Dental", city, "555-0302")
            )
            else -> emptyList()
        }

        // Filter out duplicates (simple check by name)
        val existingNames = prospectDao.getAllProspects().first().map { it.businessName }
        val uniqueLeads = newLeads.filter { !existingNames.contains(it.businessName) }

        if (uniqueLeads.isNotEmpty()) {
            prospectDao.insertAll(uniqueLeads)
        }

        return uniqueLeads.size
    }

    private fun createProspect(name: String, type: String, city: String, phone: String): Prospect {
        return Prospect(
            businessName = name,
            businessType = type,
            city = city,
            phone = phone,
            status = ProspectStatus.NEW,
            notes = "Auto-generated lead by Milio Business Agent. Needs qualification.",
            callScript = generateScript(name, type)
        )
    }

    private fun generateScript(name: String, type: String): String {
        return """
            "Hi, calling for $name? This is Tyson with Tyson's Tech Solutions here in Mount Vernon.
            
            I build AI chatbots that handle scheduling and questions for local $type companies so you don't miss calls when you're busy.
            
            Are you currently using any automation for your after-hours calls?"
        """.trimIndent()
    }

    /**
     * Analyzes current prospects and recommends the best next action.
     */
    suspend fun getNextAction(): String {
        val activeProspects = prospectDao.getAllProspects().first()
            .filter { it.status != ProspectStatus.WON && it.status != ProspectStatus.LOST }
        
        if (activeProspects.isEmpty()) {
            return "GENERATE_LEADS"
        }

        // Priority 1: Follow-ups due
        val now = System.currentTimeMillis()
        val followUps = activeProspects.filter { 
            it.nextFollowUpDate != null && it.nextFollowUpDate!! <= now 
        }
        
        if (followUps.isNotEmpty()) {
            return "CALL_FOLLOWUP"
        }

        // Priority 2: New leads
        val newLeads = activeProspects.filter { it.status == ProspectStatus.NEW }
        if (newLeads.isNotEmpty()) {
            return "CALL_NEW"
        }

        return "GENERATE_LEADS"
    }
}
