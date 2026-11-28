package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.ui.GmbUiState
import com.example.ui.components.GmbBackHeader
import com.example.ui.components.GmbPanel
import com.example.ui.components.GmbPrimaryButton
import com.example.ui.components.GmbTextField
import com.example.ui.theme.LocalUltronPalette

@Composable
fun TasksScreen(
    state: GmbUiState,
    onBackHome: () -> Unit,
    onAddTask: (String) -> Unit,
    onToggleTask: (String) -> Unit,
    onDeleteTask: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBackHome() }
    val palette = LocalUltronPalette.current
    var taskText by rememberSaveable { mutableStateOf("") }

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
            GmbBackHeader(title = "📝 TASKS", onBack = onBackHome)

            GmbPanel(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GmbTextField(
                        value = taskText,
                        onValueChange = { taskText = it },
                        placeholder = "Add a task...",
                        testTag = "task_input",
                        modifier = Modifier.weight(1f)
                    )
                    GmbPrimaryButton(
                        text = "Add",
                        onClick = {
                            if (taskText.isNotBlank()) {
                                onAddTask(taskText)
                                taskText = ""
                            }
                        },
                        testTag = "task_add_button"
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (state.tasks.isEmpty()) {
                    Text(
                        text = "No tasks yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.muted,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 12.dp)
                    ) {
                        items(state.tasks, key = { it.localId }) { task ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = task.done,
                                    onCheckedChange = { onToggleTask(task.localId) },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = palette.cyan,
                                        uncheckedColor = palette.muted
                                    ),
                                    modifier = Modifier.testTag("task_checkbox_${task.localId}")
                                )
                                Text(
                                    text = task.text,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (task.done) palette.muted else palette.text,
                                    textDecoration = if (task.done) TextDecoration.LineThrough else TextDecoration.None,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 8.dp)
                                )
                                IconButton(
                                    onClick = { onDeleteTask(task.localId) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("task_delete_${task.localId}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Delete task",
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
