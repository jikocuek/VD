package com.code2video.studio.engine

import com.code2video.studio.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import kotlin.math.min

class AnimationGenerator(
    private val analyzer: CodeAnalyzer = CodeAnalyzer()
) {

    suspend fun generateFrames(
        code: String,
        language: CodeLanguage,
        config: AnimationConfig,
        onProgress: (Int, Int) -> Unit = { _, _ -> }
    ): List<RenderFrame> = withContext(Dispatchers.Default) {
        val fps = config.fps
        val totalFrames = (config.durationSeconds * fps).toInt().coerceAtLeast(1)
        val frames = mutableListOf<RenderFrame>()

        when (config.mode) {
            RenderMode.ANIMATED_TYPING -> {
                generateTypingFrames(code, language, config, totalFrames, frames, onProgress)
            }
            RenderMode.CODE_PRESENTATION -> {
                generatePresentationFrames(code, language, config, totalFrames, frames, onProgress)
            }
            RenderMode.CODE_EXPLANATION -> {
                generateExplanationFrames(code, language, config, totalFrames, frames, onProgress)
            }
            RenderMode.TERMINAL_SIMULATION -> {
                generateTerminalFrames(code, language, config, totalFrames, frames, onProgress)
            }
            RenderMode.HTML_CSS_LIVE, RenderMode.JS_CANVAS, RenderMode.TUTORIAL -> {
                // Fallback to typing for these modes in core engine
                generateTypingFrames(code, language, config, totalFrames, frames, onProgress)
            }
        }
        frames
    }

    private fun generateTypingFrames(
        code: String,
        language: CodeLanguage,
        config: AnimationConfig,
        totalFrames: Int,
        frames: MutableList<RenderFrame>,
        onProgress: (Int, Int) -> Unit
    ) {
        val charsPerFrame = (code.length.toFloat() / totalFrames * 1.2f).coerceAtLeast(0.5f)
        var currentChars = 0f
        val lines = code.lines()

        for (frameIdx in 0 until totalFrames) {
            currentChars = min(code.length.toFloat(), currentChars + charsPerFrame)
            val visibleCode = code.take(currentChars.toInt())
            val cursorPos = currentChars.toInt()

            // Highlight the last few lines being typed
            val visibleLines = visibleCode.lines()
            val highlightStart = (visibleLines.size - 3).coerceAtLeast(0)

            val zoom = if (config.cameraZoom) {
                1f + 0.05f * kotlin.math.sin(frameIdx * 0.05f)
            } else 1f

            frames.add(
                RenderFrame(
                    index = frameIdx,
                    timestampMs = (frameIdx * 1000L / config.fps),
                    codeSnapshot = visibleCode,
                    highlightedLines = (highlightStart until visibleLines.size).toList(),
                    caption = if (config.showCaptions) "Typing code..." else "",
                    zoomLevel = zoom,
                    cursorPosition = cursorPos
                )
            )
            if (frameIdx % 5 == 0) onProgress(frameIdx, totalFrames)
        }
        onProgress(totalFrames, totalFrames)
    }

    private fun generatePresentationFrames(
        code: String,
        language: CodeLanguage,
        config: AnimationConfig,
        totalFrames: Int,
        frames: MutableList<RenderFrame>,
        onProgress: (Int, Int) -> Unit
    ) {
        val blocks = analyzer.identifyBlocks(code, language)
        if (blocks.isEmpty()) {
            generateTypingFrames(code, language, config, totalFrames, frames, onProgress)
            return
        }

        val framesPerBlock = totalFrames / blocks.size.coerceAtLeast(1)

        blocks.forEachIndexed { blockIdx, block ->
            val blockCode = code.lines().subList(
                block.startLine.coerceAtLeast(0),
                (block.endLine + 1).coerceAtMost(code.lines().size)
            ).joinToString("\n")

            for (f in 0 until framesPerBlock) {
                val frameIdx = blockIdx * framesPerBlock + f
                if (frameIdx >= totalFrames) break

                val progress = f.toFloat() / framesPerBlock
                val zoom = if (config.cameraZoom) 1f + 0.1f * progress else 1f

                frames.add(
                    RenderFrame(
                        index = frameIdx,
                        timestampMs = frameIdx * 1000L / config.fps,
                        codeSnapshot = blockCode,
                        highlightedLines = (block.startLine..block.endLine).toList(),
                        caption = if (config.showCaptions) block.explanation else "",
                        zoomLevel = zoom,
                        panY = block.startLine * 0.5f
                    )
                )
            }
            onProgress((blockIdx + 1) * framesPerBlock, totalFrames)
        }
        // Pad remaining frames
        while (frames.size < totalFrames) {
            val last = frames.lastOrNull() ?: RenderFrame(frames.size, 0, code)
            frames.add(last.copy(index = frames.size, timestampMs = frames.size * 1000L / config.fps))
        }
    }

    private fun generateExplanationFrames(
        code: String,
        language: CodeLanguage,
        config: AnimationConfig,
        totalFrames: Int,
        frames: MutableList<RenderFrame>,
        onProgress: (Int, Int) -> Unit
    ) {
        val blocks = analyzer.identifyBlocks(code, language)
        val explanations = analyzer.generateExplanations(blocks)
        val framesPerBlock = if (blocks.isEmpty()) totalFrames else totalFrames / blocks.size

        if (blocks.isEmpty()) {
            frames.addAll((0 until totalFrames).map { i ->
                RenderFrame(i, i * 1000L / config.fps, code, caption = "Full code overview")
            })
            return
        }

        blocks.forEachIndexed { idx, block ->
            val startLine = block.startLine
            val endLine = block.endLine
            val partialCode = code.lines().take(endLine + 1).joinToString("\n")

            for (f in 0 until framesPerBlock) {
                val frameIdx = idx * framesPerBlock + f
                if (frameIdx >= totalFrames) break
                frames.add(
                    RenderFrame(
                        index = frameIdx,
                        timestampMs = frameIdx * 1000L / config.fps,
                        codeSnapshot = partialCode,
                        highlightedLines = (startLine..endLine).toList(),
                        caption = explanations.getOrElse(idx) { block.explanation },
                        zoomLevel = 1.05f,
                        panY = startLine * 0.3f
                    )
                )
            }
            onProgress((idx + 1) * framesPerBlock, totalFrames)
        }
        while (frames.size < totalFrames) {
            val last = frames.last()
            frames.add(last.copy(index = frames.size, timestampMs = frames.size * 1000L / config.fps))
        }
    }

    private fun generateTerminalFrames(
        code: String,
        language: CodeLanguage,
        config: AnimationConfig,
        totalFrames: Int,
        frames: MutableList<RenderFrame>,
        onProgress: (Int, Int) -> Unit
    ) {
        val prompt = when (language) {
            CodeLanguage.PYTHON -> ">>> "
            CodeLanguage.JAVASCRIPT, CodeLanguage.TYPESCRIPT -> "$ "
            else -> "> "
        }
        val lines = code.lines().filter { it.isNotBlank() }
        val framesPerLine = totalFrames / (lines.size + 2).coerceAtLeast(1)

        // Intro
        for (f in 0 until framesPerLine) {
            frames.add(
                RenderFrame(
                    index = frames.size,
                    timestampMs = frames.size * 1000L / config.fps,
                    codeSnapshot = "$prompt\n",
                    caption = "Starting terminal session...",
                    cursorPosition = prompt.length
                )
            )
        }

        var currentOutput = ""
        lines.forEachIndexed { lineIdx, line ->
            currentOutput += "$prompt$line\n"
            // Simulate execution output
            val output = when {
                line.contains("print") || line.contains("console.log") -> "  → output\n"
                line.contains("return") -> "  → returned\n"
                else -> ""
            }
            currentOutput += output

            for (f in 0 until framesPerLine) {
                if (frames.size >= totalFrames) break
                frames.add(
                    RenderFrame(
                        index = frames.size,
                        timestampMs = frames.size * 1000L / config.fps,
                        codeSnapshot = currentOutput,
                        highlightedLines = listOf(lineIdx),
                        caption = "Executing: ${line.take(40)}...",
                        cursorPosition = currentOutput.length
                    )
                )
            }
            onProgress(frames.size, totalFrames)
        }

        while (frames.size < totalFrames) {
            frames.add(
                RenderFrame(
                    index = frames.size,
                    timestampMs = frames.size * 1000L / config.fps,
                    codeSnapshot = currentOutput + "$prompt",
                    caption = "Session complete",
                    cursorPosition = currentOutput.length + prompt.length
                )
            )
        }
    }

    fun generatePreviewFrame(
        code: String,
        language: CodeLanguage,
        config: AnimationConfig,
        progress: Float // 0f..1f
    ): RenderFrame {
        val frames = kotlinx.coroutines.runBlocking {
            generateFrames(code, language, config.copy(durationSeconds = 1f, fps = 10)) { _, _ -> }
        }
        val idx = (progress * (frames.size - 1)).toInt().coerceIn(0, frames.lastIndex)
        return frames.getOrElse(idx) {
            RenderFrame(0, 0, code)
        }
    }
}
