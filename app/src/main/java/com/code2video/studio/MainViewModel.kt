package com.code2video.studio

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.code2video.studio.data.*
import com.code2video.studio.engine.AnimationGenerator
import com.code2video.studio.export.VideoRenderer
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ProjectRepository(application)
    private val generator = AnimationGenerator()
    private val renderer = VideoRenderer(application)

    private val _projectState = MutableStateFlow(ProjectState())
    val projectState: StateFlow<ProjectState> = _projectState.asStateFlow()

    private val _projects = MutableStateFlow<List<ProjectEntity>>(emptyList())
    val projects: StateFlow<List<ProjectEntity>> = _projects.asStateFlow()

    private val _renderProgress = MutableStateFlow<RenderProgress>(RenderProgress.Idle)
    val renderProgress: StateFlow<RenderProgress> = _renderProgress.asStateFlow()

    private val _previewFrame = MutableStateFlow<RenderFrame?>(null)
    val previewFrame: StateFlow<RenderFrame?> = _previewFrame.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _previewProgress = MutableStateFlow(0f)
    val previewProgress: StateFlow<Float> = _previewProgress.asStateFlow()

    private var previewJob: Job? = null
    private var generatedFrames: List<RenderFrame> = emptyList()

    init {
        viewModelScope.launch {
            repository.getAllProjects().collect { list ->
                _projects.value = list
            }
        }
        // Create default file
        if (_projectState.value.files.isEmpty()) {
            val defaultFile = CodeFile(
                name = "main.js",
                language = CodeLanguage.JAVASCRIPT,
                content = DEFAULT_CODE,
                isMain = true
            )
            _projectState.value = _projectState.value.copy(
                files = listOf(defaultFile),
                activeFileId = defaultFile.id
            )
        }
    }

    fun updateCode(content: String) {
        val state = _projectState.value
        val activeId = state.activeFileId ?: return
        val updatedFiles = state.files.map {
            if (it.id == activeId) it.copy(content = content) else it
        }
        _projectState.value = state.copy(files = updatedFiles, updatedAt = System.currentTimeMillis())
        scheduleAutoSave()
    }

    fun setLanguage(language: CodeLanguage) {
        val state = _projectState.value
        val activeId = state.activeFileId ?: return
        val updatedFiles = state.files.map {
            if (it.id == activeId) it.copy(language = language) else it
        }
        _projectState.value = state.copy(files = updatedFiles)
    }

    fun setRenderMode(mode: RenderMode) {
        _projectState.value = _projectState.value.copy(
            renderMode = mode,
            animationConfig = _projectState.value.animationConfig.copy(mode = mode)
        )
    }

    fun setAnimationConfig(config: AnimationConfig) {
        _projectState.value = _projectState.value.copy(animationConfig = config)
    }

    fun setAspectRatio(ratio: AspectRatio) {
        _projectState.value = _projectState.value.copy(aspectRatio = ratio)
    }

    fun setResolution(res: VideoResolution) {
        _projectState.value = _projectState.value.copy(resolution = res)
    }

    fun addFile(name: String, language: CodeLanguage) {
        val newFile = CodeFile(name = name, language = language, content = "")
        val state = _projectState.value
        _projectState.value = state.copy(
            files = state.files + newFile,
            activeFileId = newFile.id
        )
    }

    fun switchFile(fileId: String) {
        _projectState.value = _projectState.value.copy(activeFileId = fileId)
    }

    fun closeFile(fileId: String) {
        val state = _projectState.value
        val remaining = state.files.filter { it.id != fileId }
        if (remaining.isEmpty()) return
        val newActive = if (state.activeFileId == fileId) remaining.first().id else state.activeFileId
        _projectState.value = state.copy(files = remaining, activeFileId = newActive)
    }

    fun renameProject(name: String) {
        _projectState.value = _projectState.value.copy(name = name, updatedAt = System.currentTimeMillis())
        viewModelScope.launch { repository.saveProject(_projectState.value) }
    }

    fun renameProjectById(id: String, name: String) {
        viewModelScope.launch { repository.renameProject(id, name) }
    }

    fun newProject() {
        val defaultFile = CodeFile(
            name = "main.js",
            language = CodeLanguage.JAVASCRIPT,
            content = DEFAULT_CODE,
            isMain = true
        )
        _projectState.value = ProjectState(
            files = listOf(defaultFile),
            activeFileId = defaultFile.id
        )
        generatedFrames = emptyList()
        _previewFrame.value = null
    }

    fun loadProject(id: String) {
        viewModelScope.launch {
            repository.getProject(id)?.let { state ->
                _projectState.value = state
                generatedFrames = emptyList()
                _previewFrame.value = null
            }
        }
    }

    fun saveProject() {
        viewModelScope.launch {
            repository.saveProject(_projectState.value)
        }
    }

    private var autoSaveJob: Job? = null
    private fun scheduleAutoSave() {
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            kotlinx.coroutines.delay(2000)
            repository.saveProject(_projectState.value)
        }
    }

    fun deleteProject(id: String) {
        viewModelScope.launch {
            repository.deleteProject(id)
        }
    }

    fun duplicateProject(id: String) {
        viewModelScope.launch {
            repository.duplicateProject(id)
        }
    }

    fun generatePreview() {
        viewModelScope.launch {
            val state = _projectState.value
            val file = state.files.find { it.id == state.activeFileId } ?: return@launch
            _renderProgress.value = RenderProgress.Analyzing(0.2f)

            generatedFrames = generator.generateFrames(
                code = file.content,
                language = file.language,
                config = state.animationConfig
            ) { current, total ->
                _renderProgress.value = RenderProgress.GeneratingFrames(current, total)
            }

            _previewFrame.value = generatedFrames.firstOrNull()
            _previewProgress.value = 0f
            _renderProgress.value = RenderProgress.Idle
        }
    }

    fun playPreview() {
        if (generatedFrames.isEmpty()) {
            generatePreview()
            return
        }
        _isPlaying.value = true
        previewJob?.cancel()
        previewJob = viewModelScope.launch {
            val fps = _projectState.value.animationConfig.fps
            val delayMs = 1000L / fps
            var idx = (_previewProgress.value * generatedFrames.size).toInt()
            while (_isPlaying.value && idx < generatedFrames.size) {
                _previewFrame.value = generatedFrames[idx]
                _previewProgress.value = idx.toFloat() / generatedFrames.size
                idx++
                kotlinx.coroutines.delay(delayMs)
            }
            _isPlaying.value = false
        }
    }

    fun pausePreview() {
        _isPlaying.value = false
        previewJob?.cancel()
    }

    fun seekPreview(progress: Float) {
        _previewProgress.value = progress.coerceIn(0f, 1f)
        if (generatedFrames.isNotEmpty()) {
            val idx = (progress * (generatedFrames.size - 1)).toInt().coerceIn(0, generatedFrames.lastIndex)
            _previewFrame.value = generatedFrames[idx]
        }
    }

    fun exportVideo() {
        viewModelScope.launch {
            val state = _projectState.value
            val file = state.files.find { it.id == state.activeFileId } ?: return@launch
            val settings = ExportSettings(
                resolution = state.resolution,
                aspectRatio = state.aspectRatio,
                fps = state.animationConfig.fps,
                durationSeconds = state.animationConfig.durationSeconds,
                outputFileName = "${state.name.replace(" ", "_")}_${System.currentTimeMillis()}.mp4"
            )

            renderer.renderVideo(
                code = file.content,
                language = file.language,
                config = state.animationConfig,
                settings = settings
            ).collect { progress ->
                _renderProgress.value = progress
            }
        }
    }

    fun getActiveFile(): CodeFile? {
        val state = _projectState.value
        return state.files.find { it.id == state.activeFileId }
    }

    companion object {
        val DEFAULT_CODE = """
// Welcome to CODE2VIDEO STUDIO
// Write your code and transform it into stunning animated videos

function fibonacci(n) {
  if (n <= 1) return n;
  return fibonacci(n - 1) + fibonacci(n - 2);
}

const result = fibonacci(10);
console.log(`Fibonacci(10) = ${'$'}{result}`);

// Try different render modes:
// - Animated Typing
// - Code Explanation
// - Terminal Simulation
""".trimIndent()
    }
}
