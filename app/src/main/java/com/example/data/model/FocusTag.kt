package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * User-customizable Focus Tags with colors and icons.
 */
@Entity(tableName = "focus_tags")
data class FocusTag(
    @PrimaryKey
    val name: String,
    val colorHex: Long,
    val iconName: String = "work",
    val isDefault: Boolean = false
) {
    companion object {
        val DEFAULT_TAGS = listOf(
            FocusTag("Deep Work", 0xFFFF5722, "work", true),
            FocusTag("Study", 0xFF2196F3, "school", true),
            FocusTag("Coding", 0xFF9C27B0, "code", true),
            FocusTag("Reading", 0xFF4CAF50, "book", true),
            FocusTag("Writing", 0xFFFF9800, "edit", true),
            FocusTag("Exercise", 0xFFE91E63, "fitness_center", true),
            FocusTag("Creative", 0xFF00BCD4, "palette", true),
            FocusTag("General", 0xFF607D8B, "category", true)
        )
    }
}
