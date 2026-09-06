package com.rekuro.app.ui.manage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun ArchivedTrackersScreen(viewModel: ArchivedTrackersViewModel, onBack: () -> Unit) {
    val archived by viewModel.archivedTrackers.collectAsStateWithLifecycle()

    Scaffold { padding ->
        Column(modifier = Modifier.padding(padding).padding(20.dp)) {
            TextButton(onClick = onBack) { Text("\u2039 Back") }

            Text(
                "Archived trackers",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            if (archived.isEmpty()) {
                Text(
                    "Nothing archived -- archived trackers keep all their history and show up here so you can bring them back anytime.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            archived.forEach { tracker ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${tracker.tracker.icon}  ${tracker.tracker.name}")
                    TextButton(onClick = { viewModel.unarchive(tracker.tracker.id) }) { Text("Unarchive") }
                }
                HorizontalDivider()
            }
        }
    }
}
