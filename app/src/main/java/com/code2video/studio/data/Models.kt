package com.code2video.studio.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

enum class CodeLanguage(val displayName: String, val extension: String) {
    JAVASCRIPT("JavaScript", "js"),
    TYPESCRIPT("TypeScript", "ts"),
    HTML("HTML", "html"),
    CSS("CSS", "css"),
    PYTHON("Python", "py"),
    JAVA("Java", "java"),
    KOTLIN("Kotlin", "kt"),
    JSON("JSON", "json"),
    XML("XML", "xml"),
    CPP("C++", "cpp");

    companion object {
        fun fromExtension(ext: String): CodeLanguage {
            return entries.find { it.extension.equals(ext, ignoreCase = true) } ?: JAVASCRIPT
        }
    }
}

enum class RenderMode(val displayName: String, val description: String) {
    CODE_PRESENTATION("Code Presentation", "Clean animated code slides"),
    ANIMATED_TYPING("Animated Typing", "Typewriter effect with syntax highlighting"),
    CODE_EXPLANATION("Code Explanation", "Line-by-line with explanations"),
    TERMINAL_SIMULATION("Terminal Simulation", "Terminal-style execution"),
    HTML_CSS_LIVE("HTML/CSS Live", "Live HTML/CSS rendering"),
    JS_CANVAS("JS Canvas Animation", "Canvas-based animations"),
    TUTORIAL("Programming Tutorial", "Step-by-step tutorial style")
}

enum class AspectRatio(val displayName: String, val width: Int, val height: Int) {
    RATIO_16_9("16:9", 1920, 1080),
    RATIO_9_16("9:16", 1080, 1920),
    RATIO_1_1("1:1", 1080, 1080)
}

enum class VideoResolution(val displayName: String, val width: Int, val height: Int) {
    P720("720p", 1280, 720),
    P1080("1080p", 1920, 1080)
}

data class CodeFile(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val language: CodeLanguage,
    val content: String,
    val isMain: Boolean = false
)

data class AnimationConfig(
    val mode: RenderMode = RenderMode.ANIMATED_TYPING,
    val durationSeconds: Float = 15f,
    val typingSpeed: Float = 30f, // chars per second
    val highlightDuration: Float = 0.8f,
    val cameraZoom: Boolean = true,
    val showLineNumbers: Boolean = true,
    val showCaptions: Boolean = true,
    val backgroundTheme: String = "dark",
    val fps: Int = 30
)

data class TimelineTrack(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val type: TrackType,
    val startMs: Long = 0,
    val durationMs: Long = 5000,
    val content: String = ""
)

enum class TrackType {
    CODE_ANIMATION, BACKGROUND, TEXT, AUDIO, TRANSITION
}

data class ProjectState(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Untitled Project",
    val files: List<CodeFile> = emptyList(),
    val activeFileId: String? = null,
    val renderMode: RenderMode = RenderMode.ANIMATED_TYPING,
    val animationConfig: AnimationConfig = AnimationConfig(),
    val aspectRatio: AspectRatio = AspectRatio.RATIO_16_9,
    val resolution: VideoResolution = VideoResolution.P1080,
    val timelineTracks: List<TimelineTrack> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val jsonData: String,
    val thumbnailPath: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val durationSeconds: Float = 0f
)

data class RenderFrame(
    val index: Int,
    val timestampMs: Long,
    val codeSnapshot: String,
    val highlightedLines: List<Int> = emptyList(),
    val caption: String = "",
    val zoomLevel: Float = 1f,
    val panX: Float = 0f,
    val panY: Float = 0f,
    val cursorPosition: Int = -1
)

data class ExportSettings(
    val resolution: VideoResolution = VideoResolution.P1080,
    val aspectRatio: AspectRatio = AspectRatio.RATIO_16_9,
    val fps: Int = 30,
    val durationSeconds: Float = 15f,
    val includeAudio: Boolean = false,
    val outputFileName: String = "code2video_export.mp4"
)

sealed class RenderProgress {
    data object Idle : RenderProgress()
    data class Analyzing(val progress: Float) : RenderProgress()
    data class GeneratingFrames(val current: Int, val total: Int) : RenderProgress()
    data class Encoding(val progress: Float) : RenderProgress()
    data class Completed(val filePath: String) : RenderProgress()
    data class Error(val message: String) : RenderProgress()
}
