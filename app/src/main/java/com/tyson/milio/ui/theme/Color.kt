package com.tyson.milio.ui.theme

import androidx.compose.ui.graphics.Color

// New Orange & Black Theme
val OrangePrimary = Color(0xFFFF9800)        // A vibrant, primary orange
val OrangeSecondary = Color(0xFFFFB74D)      // A lighter orange for accents
val OrangeTertiary = Color(0xFFE65100)       // A deeper orange for emphasis
val DarkBackground = Color(0xFF121212)        // A true black for the background
val DarkSurface = Color(0xFF1E1E1E)          // A slightly lighter black for surfaces
val DarkOnPrimary = Color(0xFF000000)         // Black text on orange buttons
val DarkOnBackground = Color(0xFFFFFFFF)     // White text on black background
val DarkOnSurface = Color(0xFFE0E0E0)        // A slightly off-white for less important text

// Legacy aliases - now point to orange theme
val MilioPrimary = OrangePrimary
val MilioPrimaryDark = OrangeTertiary
val MilioPrimaryLight = OrangeSecondary

// Category colors (matching TaskCategory)
val CategoryHealth = Color(0xFF10B981)
val CategoryFood = Color(0xFFF59E0B)
val CategoryMoney = Color(0xFF22C55E)
val CategoryFitness = Color(0xFFEF4444)
val CategoryHome = Color(0xFF8B5CF6)
val CategoryPersonal = Color(0xFF3B82F6)
val CategoryBusiness = Color(0xFF14B8A6)
val CategoryGolf = Color(0xFF2E7D32)        // Golf course green

// Status colors
val StatusPending = Color(0xFF9CA3AF)
val StatusInProgress = Color(0xFFFBBF24)
val StatusCompleted = Color(0xFF22C55E)
val StatusSkipped = Color(0xFFEF4444)

// Streak and progress colors
val StreakFire = Color(0xFFF97316)
val ProgressBackground = Color(0xFFE5E7EB)
