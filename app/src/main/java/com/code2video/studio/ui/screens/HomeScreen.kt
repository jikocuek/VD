package com.code2video.studio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.code2video.studio.MainViewModel
import com.code2video.studio.data.RenderMode
import com.code2video.studio.ui.components.*
import com.code2video.studio.ui.theme.*

@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    onNavigateToEditor: () -> Unit,
    onNavigateToProjects: () -> Unit
) {
    val projects by viewModel.projects.collectAsState()
    val projectState by viewModel.projectState.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Spacer(Modifier.height(16.dp))
            Text(
                text = "CODE2VIDEO",
                style = MaterialTheme.typography.displayMedium,
                color = OnBackground,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "STUDIO",
                style = MaterialTheme.typography.headlineMedium,
                color = Primary,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Transform source code into animated visual videos",
                style = MaterialTheme.typography.bodyMedium,
                color = OnSurfaceVariant
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PrimaryButton(
                    text = "New Project",
                    onClick = {
                        viewModel.newProject()
                        onNavigateToEditor()
                    },
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.Add
                )
                SecondaryButton(
                    text = "Open Projects",
                    onClick = onNavigateToProjects,
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.FolderOpen
                )
            }
        }

        item {
            SectionHeader(title = "Render Modes")
            Spacer(Modifier.height(12.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(RenderMode.entries) { mode ->
                    ModeCard(
                        mode = mode,
                        selected = projectState.renderMode == mode,
                        onClick = {
                            viewModel.setRenderMode(mode)
                            onNavigateToEditor()
                        }
                    )
                }
            }
        }

        item {
            SectionHeader(title = "Quick Start")
            Spacer(Modifier.height(12.dp))
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                FeatureRow(Icons.Outlined.Code, "Professional Code Editor", "Syntax highlighting, multi-file tabs, formatting")
                Spacer(Modifier.height(12.dp))
                FeatureRow(Icons.Outlined.Movie, "Real-time Preview", "Instant visual feedback as you edit")
                Spacer(Modifier.height(12.dp))
                FeatureRow(Icons.Outlined.VideoLibrary, "MP4 Export", "720p / 1080p • 30/60 FPS • Multiple aspect ratios")
            }
        }

        if (projects.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Recent Projects",
                    action = {
                        TextButton(onClick = onNavigateToProjects) {
                            Text("See all", color = Primary)
                        }
                    }
                )
                Spacer(Modifier.height(12.dp))
            }
            items(projects.take(3)) { project ->
                ProjectCard(
                    name = project.name,
                    updatedAt = project.updatedAt,
                    duration = project.durationSeconds,
                    onClick = {
                        viewModel.loadProject(project.id)
                        onNavigateToEditor()
                    }
                )
            }
        }

        item { Spacer(Modifier.height(80.dp)) }
    }
}

@Composable
private fun ModeCard(mode: RenderMode, selected: Boolean, onClick: () -> Unit) {
    val bg = if (selected) Primary.copy(alpha = 0.2f) else SurfaceVariant
    val border = if (selected) Primary else BorderSubtle
    Column(
        modifier = Modifier
            .width(160.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Text(
            text = mode.displayName,
            style = MaterialTheme.typography.titleSmall,
            color = if (selected) Primary else OnBackground,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = mode.description,
            style = MaterialTheme.typography.bodySmall,
            color = OnSurfaceVariant,
            maxLines = 2
        )
    }
}

@Composable
private fun FeatureRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = Primary, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = OnBackground, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariant)
        }
    }
}

@Composable
private fun ProjectCard(name: String, updatedAt: Long, duration: Float, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceVariant)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Primary.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Code, null, tint = Primary, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleSmall, color = OnBackground)
            Text(
                "${"%.1f".format(duration)}s • ${formatTime(updatedAt)}",
                style = MaterialTheme.typography.bodySmall,
                color = OnSurfaceVariant
            )
        }
        Icon(Icons.Default.ChevronRight, null, tint = OnSurfaceVariant)
    }
}

private fun formatTime(ts: Long): String {
    val diff = System.currentTimeMillis() - ts
    return when {
        diff < 60_000 -> "Just now"
        diff < 3_600_000 -> "${diff / 60_000}m ago"
        diff < 86_400_000 -> "${diff / 3_600_000}h ago"
        else -> "${diff / 86_400_000}d ago"
    }
}

