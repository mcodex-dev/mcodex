package com.remodex.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.remodex.core.model.ThreadSummary
import com.remodex.ui.viewmodel.ArchivedListViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArchivedListScreen(
    onNavigateUp: () -> Unit,
    viewModel: ArchivedListViewModel = hiltViewModel()
) {
    val archivedThreads by viewModel.archivedThreads.collectAsState()
    var threadToUnarchive by remember { mutableStateOf<ThreadSummary?>(null) }
    var threadToDelete by remember { mutableStateOf<ThreadSummary?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Archived Threads") },
                navigationIcon = {
                    IconButton(onClick = onNavigateUp) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        if (archivedThreads.isEmpty()) {
            EmptyArchivedState(
                modifier = Modifier.padding(padding)
            )
        } else {
            ArchivedThreadList(
                threads = archivedThreads,
                onUnarchive = { threadToUnarchive = it },
                onDelete = { threadToDelete = it },
                modifier = Modifier.padding(padding)
            )
        }
    }

    threadToUnarchive?.let { thread ->
        AlertDialog(
            onDismissRequest = { threadToUnarchive = null },
            title = { Text("Unarchive Thread") },
            text = { Text("Restore \"${thread.title ?: "Untitled"}\" to your active threads?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.unarchiveThread(thread.id)
                        threadToUnarchive = null
                    }
                ) {
                    Text("Restore")
                }
            },
            dismissButton = {
                TextButton(onClick = { threadToUnarchive = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    threadToDelete?.let { thread ->
        AlertDialog(
            onDismissRequest = { threadToDelete = null },
            title = { Text("Delete Thread") },
            text = { Text("Permanently delete \"${thread.title ?: "Untitled"}\"? This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteThread(thread.id)
                        threadToDelete = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { threadToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun EmptyArchivedState(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp)
        ) {
            Text(
                text = "No archived threads",
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Archived threads will appear here",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ArchivedThreadList(
    threads: List<ThreadSummary>,
    onUnarchive: (ThreadSummary) -> Unit,
    onDelete: (ThreadSummary) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize()
    ) {
        items(threads, key = { it.id }) { thread ->
            ArchivedThreadItem(
                thread = thread,
                onUnarchive = { onUnarchive(thread) },
                onDelete = { onDelete(thread) }
            )
        }
    }
}

@Composable
private fun ArchivedThreadItem(
    thread: ThreadSummary,
    onUnarchive: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = thread.title ?: "Untitled",
                style = MaterialTheme.typography.titleMedium
            )

            thread.preview?.let {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            androidx.compose.foundation.layout.Row {
                IconButton(onClick = onUnarchive) {
                    Icon(
                        Icons.Default.Restore,
                        contentDescription = "Restore",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Delete",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
