package com.code2video.studio.data

import android.content.Context
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class ProjectRepository(context: Context) {
    private val dao = AppDatabase.getInstance(context).projectDao()
    private val gson = Gson()

    fun getAllProjects(): Flow<List<ProjectEntity>> = dao.getAllProjects()

    suspend fun getProject(id: String): ProjectState? = withContext(Dispatchers.IO) {
        dao.getProjectById(id)?.let { entity ->
            try {
                gson.fromJson(entity.jsonData, ProjectState::class.java)
            } catch (e: Exception) {
                null
            }
        }
    }

    suspend fun saveProject(state: ProjectState) = withContext(Dispatchers.IO) {
        val entity = ProjectEntity(
            id = state.id,
            name = state.name,
            jsonData = gson.toJson(state),
            createdAt = state.createdAt,
            updatedAt = System.currentTimeMillis(),
            durationSeconds = state.animationConfig.durationSeconds
        )
        dao.insertProject(entity)
    }

    suspend fun deleteProject(id: String) = withContext(Dispatchers.IO) {
        dao.deleteById(id)
    }

    suspend fun duplicateProject(id: String): ProjectState? = withContext(Dispatchers.IO) {
        val original = getProject(id) ?: return@withContext null
        val copy = original.copy(
            id = java.util.UUID.randomUUID().toString(),
            name = "${original.name} (Copy)",
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        saveProject(copy)
        copy
    }

    suspend fun renameProject(id: String, newName: String) = withContext(Dispatchers.IO) {
        val state = getProject(id) ?: return@withContext
        saveProject(state.copy(name = newName, updatedAt = System.currentTimeMillis()))
    }
}
