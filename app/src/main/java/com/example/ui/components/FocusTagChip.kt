package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.FocusTag
import com.example.ui.theme.PillShape
import com.example.ui.theme.Space
import com.example.ui.theme.activeTint
import com.example.ui.theme.glass
import com.example.ui.theme.soft

@Composable
fun FocusTagChip(
    tag: FocusTag,
    isSelected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tagColor = Color(tag.colorHex)
    val icon = getTagIcon(tag.iconName)

    Row(
        modifier = modifier
            .heightIn(min = 36.dp)
            .glass(PillShape, tint = if (isSelected) MaterialTheme.activeTint else Color.Transparent)
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onSelect)
            .testTag("tag_chip_${tag.name.lowercase().replace(" ", "_")}")
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.x1)
    ) {
        // The icon carries the category color, so no extra dot is needed.
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (MaterialTheme.soft.isDark) lerp(tagColor, Color.White, 0.35f) else lerp(tagColor, Color.Black, 0.12f),
            modifier = Modifier.size(Space.x2)
        )
        Text(
            text = tag.name,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

fun getTagIcon(iconName: String): ImageVector {
    return when (iconName.lowercase()) {
        "work" -> Icons.Default.Work
        "school" -> Icons.Default.School
        "code" -> Icons.Default.Code
        "book" -> Icons.Default.Book
        "edit" -> Icons.Default.Create
        "fitness_center" -> Icons.Default.FitnessCenter
        "palette" -> Icons.Default.Palette
        "category" -> Icons.Default.Category
        else -> Icons.Default.Label
    }
}
