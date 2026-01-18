package com.tyson.milio.services

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val TAG = "MilioAccessibility"

class MilioAccessibilityService : AccessibilityService() {

    companion object {
        private val _isConnected = MutableStateFlow(false)
        val isConnected = _isConnected.asStateFlow()

        var autoAnalyzeWorkOffers = false
        var autoAcceptGoodOffers = false
        var minimumAcceptableRate = 20.0
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Log key events to understand app interactions
        when (event?.eventType) {
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED,
            AccessibilityEvent.TYPE_VIEW_SCROLLED,
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                val sourceNode = event.source ?: return
                // We recursively log the text content of the nodes for debugging
                logNodeText(sourceNode)
                sourceNode.recycle()
            }
        }
    }

    private fun logNodeText(nodeInfo: AccessibilityNodeInfo?) {
        if (nodeInfo == null) return

        if (!nodeInfo.text.isNullOrBlank()) {
            Log.d(TAG, "Node Text: ${nodeInfo.text}")
        }

        for (i in 0 until nodeInfo.childCount) {
            logNodeText(nodeInfo.getChild(i))
        }
    }

    override fun onInterrupt() {
        Log.w(TAG, "Accessibility service interrupted.")
        _isConnected.value = false
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        _isConnected.value = true
        Log.i(TAG, "Milio Accessibility Service connected.")
        // Configure the service to listen for events from the Work Driver app
        serviceInfo = serviceInfo.apply {
            // You can specify package names to listen to, e.g., com.walmart.sparkdriver
            // For now, we'll listen to everything for debugging.
            eventTypes = AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED or
                         AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or
                         AccessibilityEvent.TYPE_VIEW_SCROLLED

            feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            flags = AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS or
                    AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
        }
    }
}
