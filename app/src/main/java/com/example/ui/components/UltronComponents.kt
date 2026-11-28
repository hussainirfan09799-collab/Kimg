package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalUltronPalette

@Composable
fun UltronBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val palette = LocalUltronPalette.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.bgTopGlow, palette.bgMid, palette.bgBottom)
                )
            )
    ) {
        content()
    }
}

@Composable
fun UltronOrb(
    size: Dp = 44.dp,
    isActive: Boolean = false,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "orb_pulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isActive) 900 else 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_scale"
    )

    Canvas(modifier = modifier.size(size)) {
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val radius = (this.size.minDimension / 2f)

        // Outer ambient cyan + orange aura
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x55FF7B36),
                    Color(0x331ACFFF),
                    Color.Transparent
                ),
                center = center,
                radius = radius * 1.15f * pulse
            ),
            radius = radius * 1.15f * pulse,
            center = center
        )

        // Core plasma orb matching CSS radial-gradient
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.00f to Color.White,
                    0.12f to Color(0xFFFFB35D),
                    0.34f to Color(0xFFFF792B),
                    0.46f to Color(0xFF183A67),
                    0.88f to Color(0xFF0C172C),
                    1.00f to Color.Transparent
                ),
                center = center,
                radius = radius * 0.92f
            ),
            radius = radius * 0.92f,
            center = center
        )

        // Crisp orange/cyan orbital ring
        drawCircle(
            color = if (isActive) Color(0xFF54E2A0) else Color(0xFFFF9A4C),
            radius = radius * 0.92f,
            center = center,
            style = Stroke(width = (radius * 0.06f).coerceAtLeast(1.5f))
        )
    }
}

@Composable
fun GmbPanel(
    modifier: Modifier = Modifier,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalUltronPalette.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = palette.panel,
        border = BorderStroke(1.dp, palette.line),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun GmbTileCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalUltronPalette.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 108.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF121D33), Color(0xFF0A1121))
                )
            )
            .border(1.dp, palette.line, RoundedCornerShape(15.dp))
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
            .padding(15.dp)
            .testTag(testTag)
    ) {
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconTint,
                modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = palette.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = palette.muted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun GmbBackHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalUltronPalette.current
    Column(modifier = modifier.fillMaxWidth()) {
        TextButton(
            onClick = onBack,
            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("back_home_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back to Home",
                tint = palette.cyan,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Home",
                color = palette.cyan,
                fontWeight = FontWeight.SemiBold
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = palette.text,
            modifier = Modifier.padding(top = 2.dp, bottom = 12.dp)
        )
    }
}

@Composable
fun GmbPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    testTag: String = ""
) {
    val palette = LocalUltronPalette.current
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(11.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = palette.cyan,
            contentColor = Color(0xFF00121B),
            disabledContainerColor = palette.cyan.copy(alpha = 0.4f),
            disabledContentColor = Color(0xFF00121B).copy(alpha = 0.6f)
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it }
    ) {
        Text(text = text, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
fun GmbOrangeButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    testTag: String = ""
) {
    val palette = LocalUltronPalette.current
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(11.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = palette.orange,
            contentColor = Color(0xFF1A0C03),
            disabledContainerColor = palette.orange.copy(alpha = 0.4f),
            disabledContentColor = Color(0xFF1A0C03).copy(alpha = 0.6f)
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it }
    ) {
        Text(text = text, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
fun GmbSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    testTag: String = ""
) {
    val palette = LocalUltronPalette.current
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(11.dp),
        border = BorderStroke(1.dp, palette.line),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFF172640),
            contentColor = palette.text,
            disabledContainerColor = Color(0xFF172640).copy(alpha = 0.5f),
            disabledContentColor = palette.muted
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it }
    ) {
        Text(text = text, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun GmbTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 5,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    testTag: String = ""
) {
    val palette = LocalUltronPalette.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, color = palette.muted) },
        singleLine = singleLine,
        maxLines = maxLines,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        shape = RoundedCornerShape(11.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Color(0xFF080F20),
            unfocusedContainerColor = Color(0xFF080F20),
            focusedBorderColor = palette.cyan,
            unfocusedBorderColor = palette.line,
            focusedTextColor = palette.text,
            unfocusedTextColor = palette.text,
            cursorColor = palette.cyan
        ),
        modifier = modifier
            .fillMaxWidth()
            .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it }
    )
}
