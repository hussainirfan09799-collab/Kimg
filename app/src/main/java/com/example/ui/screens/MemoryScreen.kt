package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.MemoryCategory
import com.example.ui.GmbUiState
import com.example.ui.components.GmbBackHeader
import com.example.ui.components.GmbPanel
import com.example.ui.components.GmbPrimaryButton
import com.example.ui.components.GmbSecondaryButton
import com.example.ui.components.GmbTextField
import com.example.ui.theme.LocalUltronPalette

@Composable
fun MemoryScreen(
    state: GmbUiState,
    onBackHome: () -> Unit,
    onSelectCategory: (MemoryCategory) -> Unit,
    onAddMemory: (String) -> Unit,
    onDeleteMemory: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBackHome() }
    val palette = LocalUltronPalette.current
    var memInput by rememberSaveable { mutableStateOf("") }
    val filtered = state.memories.filter { it.category == state.selectedMemoryCategory.key }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 880.dp)
                .fillMaxSize()
        ) {
            GmbBackHeader(title = "💾 ULTRON MEMORY", onBack = onBackHome)

            GmbPanel(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Organize your notes like Second Brain. Saved items stay in your existing GMB memory table.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.muted
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MemoryCategory.entries.forEach { cat ->
                        if (cat == state.selectedMemoryCategory) {
                            GmbPrimaryButton(
                                text = cat.label,
                                onClick = { onSelectCategory(cat) },
                                testTag = "mem_tab_${cat.key}"
                            )
                        } else {
                            GmbSecondaryButton(
                                text = cat.label,
                                onClick = { onSelectCategory(cat) },
                                testTag = "mem_tab_${cat.key}"
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GmbTextField(
                        value = memInput,
                        onValueChange = { memInput = it },
                        placeholder = "Save a note, project, or skill...",
                        testTag = "memory_input",
                        modifier = Modifier.weight(1f)
                    )
                    GmbPrimaryButton(
                        text = "Save",
                        onClick = {
                            if (memInput.isNotBlank()) {
                                onAddMemory(memInput)
                                memInput = ""
                            }
                        },
                        testTag = "memory_save_button"
                    )
                }

                state.memoryError?.let { err ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = err,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.error
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (filtered.isEmpty()) {
                    Text(
                        text = "No items in this folder yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.muted,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 12.dp)
                    ) {
                        items(filtered, key = { it.localId }) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item.content,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = palette.text,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { onDeleteMemory(item.localId) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("memory_delete_${item.localId}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Delete memory",
                                        tint = palette.cyan
                                    )
                                }
                            }
                            HorizontalDivider(color = palette.line.copy(alpha = 0.5f))
                        }
                    }
                }
            }
        }
    }
}
