package com.example.baseacademy

import android.graphics.Color

object CourseColorUtils {
    
    // Predefined color schemes for courses
    private val courseColors = listOf(
        Color.parseColor("#137FEC"), // Blue
        Color.parseColor("#059669"), // Green
        Color.parseColor("#DC2626"), // Red
        Color.parseColor("#7C3AED"), // Purple
        Color.parseColor("#EA580C"), // Orange
        Color.parseColor("#0891B2"), // Cyan
        Color.parseColor("#BE185D"), // Pink
        Color.parseColor("#65A30D"), // Lime
        Color.parseColor("#9333EA"), // Violet
        Color.parseColor("#CA8A04")  // Yellow
    )
    
    // Get color for a course based on its name (consistent across app)
    fun getCourseColor(courseName: String): Int {
        val hash = courseName.hashCode()
        val index = Math.abs(hash) % courseColors.size
        return courseColors[index]
    }
    
    // Get text color that contrasts well with background
    fun getContrastTextColor(backgroundColor: Int): Int {
        val red = Color.red(backgroundColor)
        val green = Color.green(backgroundColor)
        val blue = Color.blue(backgroundColor)
        
        // Calculate luminance
        val luminance = (0.299 * red + 0.587 * green + 0.114 * blue) / 255
        
        // Return white for dark backgrounds, black for light backgrounds
        return if (luminance > 0.5) Color.BLACK else Color.WHITE
    }
    
    // Get a lighter version of the color for backgrounds
    fun getLightBackgroundColor(color: Int): Int {
        val red = Color.red(color)
        val green = Color.green(color)
        val blue = Color.blue(color)
        
        // Make it 20% opacity
        return Color.argb(51, red, green, blue) // 51 = 20% of 255
    }
    
    // Get a medium version for progress bars
    fun getMediumColor(color: Int): Int {
        val red = Color.red(color)
        val green = Color.green(color)
        val blue = Color.blue(color)
        
        // Make it 60% opacity
        return Color.argb(153, red, green, blue) // 153 = 60% of 255
    }
}
