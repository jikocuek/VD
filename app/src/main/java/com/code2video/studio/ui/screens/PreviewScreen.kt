package com.code2video.studio.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.code2video.studio.MainViewModel
import com.code2video.studio.data.*
import com.code2video.studio.engine.CodeAnalyzer
import com.code2video.studio.engine.TokenType
import com.code2video.studio.ui.components.*
import com.code2video.studio.ui.theme.*

@Composable
fun PreviewScreen(viewModel: MainViewModel) {
    val previewFrame by viewModel.previewFrame.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val progress by viewModel.previewProgress.collectAsState()
    val renderProgress by viewModel.renderProgress.collectAsState()
    val projectState by viewModel.projectState.collectAsState()
    val activeFile = viewModel.getActiveFile()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Surface)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Preview",
                style = MaterialTheme.typography.titleMedium,
                color = OnBackground,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Text(
                projectState.renderMode.displayName,
                color = Primary,
                style = MaterialTheme.typography.labelMedium
            )
        }

        // Preview canvas area
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(16.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(CodeBackground)
                .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            when (val rp = renderProgress) {
                is RenderProgress.Analyzing, is RenderProgress.GeneratingFrames, is RenderProgress.Encoding -> {
                    LoadingIndicator(
                        when (rp) {
                            is RenderProgress.Analyzing -> "Analyzing code..."
                            is RenderProgress.GeneratingFrames -> "Generating frames ${rp.current}/${rp.total}"
                            is RenderProgress.Encoding -> "Encoding video ${(rp.progress * 100).toInt()}%"
                            else -> "Processing..."
                        }
                    )
                }
                is RenderProgress.Error -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Error, null, tint = Error, modifier = Modifier.size(48.dp))
                        Spacer(Modifier.height(12.dp))
                        Text(rp.message, color = Error)
                        Spacer(Modifier.height(16.dp))
                        PrimaryButton("Retry", onClick = { viewModel.generatePreview() })
                    }
                }
                is RenderProgress.Completed -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.CheckCircle, null, tint = Success, modifier = Modifier.size(48.dp))
                        Spacer(Modifier.height(12.dp))
                        Text("Export complete!", color = OnBackground)
                        Text(rp.filePath, color = OnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                }
                else -> {
                    if (previewFrame != null && activeFile != null) {
                        CodePreviewCanvas(
                            frame = previewFrame!!,
                            language = activeFile.language,
                            modifier = Modifier.fillMaxSize().padding(8.dp)
                        )
                    } else {
                        EmptyState(
                            icon = Icons.Default.Movie,
                            title = "No Preview Yet",
                            subtitle = "Generate a preview from the Editor to see your animated code",
                            actionLabel = "Generate Preview",
                            onAction = { viewModel.generatePreview() }
                        )
                    }
                }
            }
        }

        // Timeline & controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Surface)
                .padding(16.dp)
        ) {
            // Progress slider
            Slider(
                value = progress,
                onValueChange = { viewModel.seekPreview(it) },
                modifier = Modifier.fillMaxWidth(),
                colors = SliderDefaults.colors(
                    thumbColor = Primary,
                    activeTrackColor = Primary,
                    inactiveTrackColor = SurfaceElevated
                )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { viewModel.seekPreview(0f) }) {
                    Icon(Icons.Default.SkipPrevious, "Start", tint = OnSurface)
                }
                IconButton(
                    onClick = {
                        if (isPlaying) viewModel.pausePreview() else viewModel.playPreview()
                    },
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Primary)
                ) {
                    Icon(
                        if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        if (isPlaying) "Pause" else "Play",
                        tint = OnPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }
                IconButton(onClick = { viewModel.seekPreview(1f) }) {
                    Icon(Icons.Default.SkipNext, "End", tint = OnSurface)
                }
            }

            Spacer(Modifier.height(8.dp))

            // Export settings row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = projectState.resolution == VideoResolution.P720,
                    onClick = { viewModel.setResolution(VideoResolution.P720) },
                    label = { Text("720p") }
                )
                FilterChip(
                    selected = projectState.resolution == VideoResolution.P1080,
                    onClick = { viewModel.setResolution(VideoResolution.P1080) },
                    label = { Text("1080p") }
                )
                FilterChip(
                    selected = projectState.aspectRatio == AspectRatio.RATIO_16_9,
                    onClick = { viewModel.setAspectRatio(AspectRatio.RATIO_16_9) },
                    label = { Text("16:9") }
                )
                FilterChip(
                    selected = projectState.aspectRatio == AspectRatio.RATIO_9_16,
                    onClick = { viewModel.setAspectRatio(AspectRatio.RATIO_9_16) },
                    label = { Text("9:16") }
                )
            }

            Spacer(Modifier.height(12.dp))

            PrimaryButton(
                text = "Export MP4",
                onClick = { viewModel.exportVideo() },
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Default.FileDownload,
                enabled = renderProgress !is RenderProgress.Encoding &&
                        renderProgress !is RenderProgress.GeneratingFrames
            )
        }
    }
}

@Composable
fun CodePreviewCanvas(
    frame: RenderFrame,
    language: CodeLanguage,
    modifier: Modifier = Modifier
) {
    val analyzer = remember { CodeAnalyzer() }
    val density = LocalDensity.current

    Canvas(modifier = modifier) {
        val padding = 24f
        val lineHeight = 28f
        val textSize = 18f

        // Background already set by parent

        val lines = frame.codeSnapshot.lines()
        var y = padding + 20f

        // Title
        drawIntoCanvas { canvas ->
            val paint = android.graphics.Paint().apply {
                color = android.graphics.Color.parseColor("#8B5CF6")
                this.textSize = 16f * density.density
                isAntiAlias = true
                typeface = android.graphics.Typeface.DEFAULT_BOLD
            }
            canvas.nativeCanvas.drawText("CODE2VIDEO PREVIEW", padding, y, paint)
        }
        y += 36f

        lines.forEachIndexed { lineIdx, line ->
            if (y > size.height - 60) return@forEachIndexed

            // Highlight
            if (lineIdx in frame.highlightedLines) {
                drawRect(
                    color = Color(0xFF2D1B4E),
                    topLeft = Offset(padding - 4f, y - lineHeight + 6f),
                    size = Size(size.width - padding * 2, lineHeight)
                )
            }

            // Line number
            drawIntoCanvas { canvas ->
                val paint = android.graphics.Paint().apply {
                    color = android.graphics.Color.parseColor("#4B5563")
                    this.textSize = textSize * density.density
                    isAntiAlias = true
                    typeface = android.graphics.Typeface.MONOSPACE
                    textAlign = android.graphics.Paint.Align.RIGHT
                }
                canvas.nativeCanvas.drawText("${lineIdx + 1}", padding + 36f, y, paint)
            }

            // Tokens
            val tokens = analyzer.tokenize(line, language)
            var x = padding + 48f
            tokens.forEach { token ->
                val color = when (token.type) {
                    TokenType.KEYWORD -> "#C084FC"
                    TokenType.STRING -> "#34D399"
                    TokenType.COMMENT -> "#6B7280"
                    TokenType.FUNCTION -> "#60A5FA"
                    TokenType.NUMBER -> "#FBBF24"
                    else -> "#D1D1D6"
                }
                drawIntoCanvas { canvas ->
                    val paint = android.graphics.Paint().apply {
                        this.color = android.graphics.Color.parseColor(color)
                        this.textSize = textSize * density.density
                        isAntiAlias = true
                        typeface = android.graphics.Typeface.MONOSPACE
                    }
                    canvas.nativeCanvas.drawText(token.text, x, y, paint)
                    x += paint.measureText(token.text)
                }
            }
            y += lineHeight
        }

        // Caption
        if (frame.caption.isNotBlank()) {
            drawRect(
                color = Color(0xFF25252D),
                topLeft = Offset(padding, size.height - 50f),
                size = Size(size.width - padding * 2, 36f)
            )
            drawIntoCanvas { canvas ->
                val paint = android.graphics.Paint().apply {
                    color = android.graphics.Color.parseColor("#E8E8ED")
                    this.textSize = 14f * density.density
                    isAntiAlias = true
                }
                canvas.nativeCanvas.drawText(frame.caption.take(60), padding + 12f, size.height - 26f, paint)
            }
        }
    }
}
