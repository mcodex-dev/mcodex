package com.remodex.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.remodex.ui.viewmodel.SettingsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateUp: () -> Unit,
    onOpenSecurity: () -> Unit,
    onOpenPaywall: () -> Unit,
    onOpenArchived: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onNavigateUp) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            SettingsChoiceSection(
                title = "Reasoning effort",
                selectedValue = settings.reasoningEffort,
                options = listOf(
                    "low" to "Low",
                    "medium" to "Medium",
                    "high" to "High",
                ),
                onSelect = viewModel::updateReasoningEffort,
            )

            Spacer(modifier = Modifier.height(16.dp))

            SettingsChoiceSection(
                title = "Access mode",
                selectedValue = settings.accessMode,
                options = listOf(
                    "on_request" to "On-request approval",
                    "full_access" to "Full access",
                ),
                onSelect = viewModel::updateAccessMode,
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(text = "Security", style = MaterialTheme.typography.titleMedium)

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(onClick = onOpenSecurity, modifier = Modifier.fillMaxWidth()) {
                Text("Open security settings")
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(text = "Remodex Pro", style = MaterialTheme.typography.titleMedium)

            Spacer(modifier = Modifier.height(8.dp))

            Button(onClick = onOpenPaywall, modifier = Modifier.fillMaxWidth()) {
                Text("Manage subscription")
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (isSaving) {
                Text(
                    text = "Saving your preferences…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )

            Spacer(modifier = Modifier.height(16.dp))

            Text(text = "Archived Threads", style = MaterialTheme.typography.titleMedium)

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(onClick = onOpenArchived, modifier = Modifier.fillMaxWidth()) {
                Text("View archived threads")
            }

            Spacer(modifier = Modifier.height(16.dp))
            }

            Text(text = "About", style = MaterialTheme.typography.titleMedium)

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Remodex v1.0.0",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun SettingsChoiceSection(
    title: String,
    selectedValue: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit,
) {
    Text(text = title, style = MaterialTheme.typography.titleMedium)

    Spacer(modifier = Modifier.height(8.dp))

    options.forEach { (value, label) ->
        val isSelected = selectedValue == value
        if (isSelected) {
            Button(onClick = { }, enabled = false, modifier = Modifier.fillMaxWidth()) {
                Text("$label · Selected")
            }
        } else {
            OutlinedButton(onClick = { onSelect(value) }, modifier = Modifier.fillMaxWidth()) {
                Text(label)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}
