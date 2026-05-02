package com.divyanshupatel.intentos.core.planner

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.ui.graphics.vector.ImageVector

data class PlanStep(
    val id: Int,
    val action: String,
    val description: String,
    val category: String,
    val icon: ImageVector = Icons.Default.PlayArrow
)

data class PlanResult(
    val steps: List<PlanStep>,
    val summary: String = ""
)

object StepIcons {
    fun forCategory(category: String): ImageVector = when (category.uppercase()) {
        "APP_LAUNCH", "APP LAUNCH" -> Icons.Default.Apps
        "CONTACT_SEARCH", "CONTACT SEARCH" -> Icons.Default.ContactPhone
        "INPUT_ACTION", "INPUT ACTION", "TYPE" -> Icons.Default.Edit
        "EXECUTE", "SEND" -> Icons.Default.Send
        "SEARCH" -> Icons.Default.Search
        "SETTING", "SETTINGS", "TOGGLE" -> Icons.Default.Settings
        "AUDIO", "VOLUME" -> Icons.Default.VolumeUp
        else -> Icons.Default.PlayArrow
    }
}
