package com.code2video.studio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.code2video.studio.MainViewModel
import com.code2video.studio.data.AnimationConfig
import com.code2video.studio.ui.components.GlassCard
import com.code2video.studio.ui.components.SectionHeader
import com.code2video.studio.ui.theme.*

@Composable
fun SettingsScreen(viewModel: MainViewModel) {
    val projectState by viewModel.projectState.collectAsState()
    val config = projectState.animationConfig

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text(
            "Settings",
            style = MaterialTheme.typography.titleLarge,
            color = OnBackground,
            fontWeight = FontWeight.Bold
        )

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            SectionHeader(title = "Animation")
            Spacer(Modifier.height(16.dp))

            SettingSlider(
                label = "Duration (seconds)",
                value = config.durationSeconds,
                range = 5f..60f,
                onValueChange = {
                    viewModel.setAnimationConfig(config.copy(durationSeconds = it))
                }
            )
            Spacer(Modifier.height(12.dp))
            SettingSlider(
                label = "Typing Speed",
                value = config.typingSpeed,
                range = 10f..80f,
                onValueChange = {
                    viewModel.setAnimationConfig(config.copy(typingSpeed = it))
                }
            )
            Spacer(Modifier.height(12.dp))
            SettingSwitch(
                label = "Camera Zoom Effects",
                checked = config.cameraZoom,
                onCheckedChange = {
                    viewModel.setAnimationConfig(config.copy(cameraZoom = it))
                }
            )
            SettingSwitch(
                label = "Show Line Numbers",
                checked = config.showLineNumbers,
                onCheckedChange = {
                    viewModel.setAnimationConfig(config.copy(showLineNumbers = it))
                }
            )
            SettingSwitch(
                label = "Show Captions",
                checked = config.showCaptions,
                onCheckedChange = {
                    viewModel.setAnimationConfig(config.copy(showCaptions = it))
                }
            )
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            SectionHeader(title = "Export Defaults")
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("FPS", color = OnSurface, modifier = Modifier.weight(1f))
                listOf(30, 60).forEach { fps ->
                    FilterChip(
                        selected = config.fps == fps,
                        onClick = { viewModel.setAnimationConfig(config.copy(fps = fps)) },
                        label = { Text("$fps") },
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            SectionHeader(title = "About")
            Spacer(Modifier.height(12.dp))
            Text("CODE2VIDEO STUDIO", color = OnBackground, fontWeight = FontWeight.SemiBold)
            Text("Version 1.0.0", color = OnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(8.dp))
            Text(
                "Transform source code into professional animated videos. " +
                        "Supports multiple languages, render modes, and high-quality MP4 export.",
                color = OnSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        Spacer(Modifier.height(80.dp))
    }
}

@Composable
private fun SettingSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, color = OnSurface, style = MaterialTheme.typography.bodyMedium)
            Text("%.1f".format(value), color = Primary, style = MaterialTheme.typography.bodyMedium)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = Primary,
                activeTrackColor = Primary,
                inactiveTrackColor = SurfaceElevated
            )
        )
    }
}

@Composable
private fun SettingSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = OnSurface, style = MaterialTheme.typography.bodyMedium)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = OnPrimary,
                checkedTrackColor = Primary,
                uncheckedThumbColor = OnSurfaceVariant,
                uncheckedTrackColor = SurfaceElevated
            )
        )
    }
}
