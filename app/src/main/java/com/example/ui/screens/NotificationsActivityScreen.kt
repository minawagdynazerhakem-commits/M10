package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.ActivityCategory
import com.example.domain.model.ActivityEvent
import com.example.domain.model.ActivitySeverity
import com.example.ui.components.M10AmbientBackground
import com.example.ui.components.M10GlassCard
import com.example.ui.components.M10ScreenTopBar
import com.example.ui.theme.M10Amber
import com.example.ui.theme.M10Crimson
import com.example.ui.theme.M10Cyan
import com.example.ui.theme.M10Emerald
import com.example.ui.theme.M10TextPrimary
import com.example.ui.theme.M10TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NotificationsActivityScreen(
    activities: List<ActivityEvent>,
    onClearAll: () -> Unit,
    onBack: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf<ActivityCategory?>(null) }
    val filtered = remember(activities, selectedCategory) {
        if (selectedCategory == null) activities else activities.filter { it.category == selectedCategory }
    }
    val fmt = SimpleDateFormat("MMM dd, HH:mm:ss", Locale.getDefault())

    M10AmbientBackground(modifier = Modifier.testTag("notifications_activity_screen")) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            M10ScreenTopBar(
                title = "Activity & Alerts",
                subtitle = "${filtered.size} audit event(s)",
                onBack = onBack,
                trailing = {
                    IconButton(
                        onClick = onClearAll,
                        modifier = Modifier.testTag("clear_activity_logs_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = "Clear activity history",
                            tint = M10TextSecondary
                        )
                    }
                }
            )

            LazyRow(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All") }
                    )
                }
                items(ActivityCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.name.replace('_', ' ')) }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (filtered.isEmpty()) {
                    item {
                        M10GlassCard {
                            Text(
                                text = "No activity events in this filter.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = M10TextSecondary
                            )
                        }
                    }
                }
                items(filtered, key = { it.id }) { event ->
                    val badgeColor = when (event.severity) {
                        ActivitySeverity.SUCCESS -> M10Emerald
                        ActivitySeverity.WARNING -> M10Amber
                        ActivitySeverity.ERROR -> M10Crimson
                        ActivitySeverity.INFO -> M10Cyan
                    }
                    M10GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = event.category.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeColor
                            )
                            Text(
                                text = fmt.format(Date(event.timestampMs)),
                                style = MaterialTheme.typography.labelSmall,
                                color = M10TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = event.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = M10TextPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = event.detail,
                            style = MaterialTheme.typography.bodyMedium,
                            color = M10TextSecondary
                        )
                    }
                }
            }
        }
    }
}
