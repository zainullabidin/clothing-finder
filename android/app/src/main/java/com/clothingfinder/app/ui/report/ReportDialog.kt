package com.clothingfinder.app.ui.report

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * S-16: Dialog for reporting an inaccurate clothing listing (FR-15 / AC-15.1–AC-15.7).
 */
@Composable
fun ReportListingDialog(
    listingName: String?,
    listingId: String,
    retailerName: String,
    viewModel: ReportViewModel,
    onDismiss: () -> Unit,
    onSignIn: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var details by remember(listingId) { mutableStateOf("") }

    val isSubmitting = state is ReportUiState.Submitting

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text("Report Inaccurate Listing") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Listing: ${listingName?.takeIf { it.isNotBlank() } ?: listingId}",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = "Retailer: $retailerName",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                when (val value = state) {
                    ReportUiState.SignedOut -> {
                        Text(
                            text = "Authentication is required. Sign in to report an inaccurate listing.",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }

                    ReportUiState.Submitting -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp))
                            Text("Submitting report…")
                        }
                    }

                    is ReportUiState.Success -> {
                        Text(
                            text = value.response.message,
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }

                    is ReportUiState.Error -> {
                        Text(
                            text = value.message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        OutlinedTextField(
                            value = details,
                            onValueChange = { details = it },
                            label = { Text("Describe what is inaccurate") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3,
                        )
                    }

                    ReportUiState.Idle -> {
                        OutlinedTextField(
                            value = details,
                            onValueChange = { details = it },
                            label = { Text("Describe what is inaccurate") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Reports are reviewed for quality. The original retailer remains responsible for correcting listing information.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        confirmButton = {
            when (state) {
                ReportUiState.SignedOut -> {
                    Button(onClick = {
                        onDismiss()
                        onSignIn()
                    }) {
                        Text("Sign in")
                    }
                }

                is ReportUiState.Success -> {
                    Button(onClick = onDismiss) {
                        Text("Done")
                    }
                }

                else -> {
                    Button(
                        onClick = { viewModel.submit(details) },
                        enabled = !isSubmitting && details.isNotBlank(),
                    ) {
                        Text("Submit Report")
                    }
                }
            }
        },
        dismissButton = {
            if (state !is ReportUiState.Success) {
                TextButton(
                    onClick = onDismiss,
                    enabled = !isSubmitting,
                ) {
                    Text("Cancel")
                }
            }
        },
    )
}
