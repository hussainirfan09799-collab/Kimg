package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ui.components.GmbBackHeader
import com.example.ui.components.GmbPanel
import com.example.ui.components.GmbPrimaryButton
import com.example.ui.components.GmbTextField
import com.example.ui.theme.LocalUltronPalette

@Composable
fun BuildScreen(
    onBackHome: () -> Unit,
    onCreateBuildPlan: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBackHome() }
    val palette = LocalUltronPalette.current
    var prompt by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 880.dp)) {
            GmbBackHeader(title = "⚡ BUILD WORKSPACE", onBack = onBackHome)

            GmbPanel {
                Text(
                    text = "Describe what you want to build",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.text
                )
                Spacer(modifier = Modifier.height(10.dp))
                GmbTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    placeholder = "Example: Build a booking website for my shop...",
                    singleLine = false,
                    maxLines = 6,
                    testTag = "build_prompt_input"
                )
                Spacer(modifier = Modifier.height(12.dp))
                GmbPrimaryButton(
                    text = "Create plan with GMB AI",
                    enabled = prompt.isNotBlank(),
                    onClick = { onCreateBuildPlan(prompt) },
                    testTag = "build_submit_button",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
