package com.code2video.studio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.code2video.studio.MainViewModel
import com.code2video.studio.data.CodeLanguage
import com.code2video.studio.data.RenderMode
import com.code2video.studio.ui.components.PrimaryButton
import com.code2video.studio.ui.components.SecondaryButton
import com.code2video.studio.ui.theme.*

@Composable
fun EditorScreen(
    viewModel: MainViewModel,
    onNavigateToPreview: () -> Unit
) {
    val projectState by viewModel.projectState.collectAsState()
    val activeFile = viewModel.getActiveFile()
    var showLanguageMenu by remember { mutableStateOf(false) }
    var showModeMenu by remember { mutableStateOf(false) }
    var showAddFile by remember { mutableStateOf(false) }
    var newFileName by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
    ) {
        // Top toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Surface)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Project name
            Text(
                text = projectState.name,
                style = MaterialTheme.typography.titleSmall,
                color = OnBackground,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )

            // Language selector
            Box {
                TextButton(
                    onClick = { showLanguageMenu = true },
                    colors = ButtonDefaults.textButtonColors(contentColor = Primary)
                ) {
                    Text(activeFile?.language?.displayName ?: "JS", fontSize = 13.sp)
                    Icon(Icons.Default.ArrowDropDown, null, Modifier.size(18.dp))
                }
                DropdownMenu(expanded = showLanguageMenu, onDismissRequest = { showLanguageMenu = false }) {
                    CodeLanguage.entries.forEach { lang ->
                        DropdownMenuItem(
                            text = { Text(lang.displayName) },
                            onClick = {
                                viewModel.setLanguage(lang)
                                showLanguageMenu = false
                            }
                        )
                    }
                }
            }

            // Render mode
            Box {
                TextButton(onClick = { showModeMenu = true }) {
                    Text(projectState.renderMode.displayName, fontSize = 12.sp, color = OnSurfaceVariant)
                    Icon(Icons.Default.ArrowDropDown, null, Modifier.size(16.dp), tint = OnSurfaceVariant)
                }
                DropdownMenu(expanded = showModeMenu, onDismissRequest = { showModeMenu = false }) {
                    RenderMode.entries.forEach { mode ->
                        DropdownMenuItem(
                            text = { Text(mode.displayName) },
                            onClick = {
                                viewModel.setRenderMode(mode)
                                showModeMenu = false
                            }
                        )
                    }
                }
            }

            IconButton(onClick = { viewModel.saveProject() }) {
                Icon(Icons.Default.Save, "Save", tint = OnSurfaceVariant)
            }
        }

        // File tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceVariant)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            projectState.files.forEach { file ->
                val selected = file.id == projectState.activeFileId
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) SurfaceElevated else androidx.compose.ui.graphics.Color.Transparent)
                        .clickable { viewModel.switchFile(file.id) }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        file.name,
                        color = if (selected) Primary else OnSurfaceVariant,
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                    )
                    if (projectState.files.size > 1) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            Icons.Default.Close,
                            null,
                            modifier = Modifier
                                .size(14.dp)
                                .clickable { viewModel.closeFile(file.id) },
                            tint = OnSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.width(4.dp))
            }
            IconButton(onClick = { showAddFile = true }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Add, "Add file", tint = Primary, modifier = Modifier.size(18.dp))
            }
        }

        // Code editor area
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(CodeBackground)
        ) {
            if (activeFile != null) {
                CodeEditorField(
                    code = activeFile.content,
                    onCodeChange = { viewModel.updateCode(it) },
                    modifier = Modifier
                        .fillMaxSize()
                        .focusRequester(focusRequester)
                )
            }
        }

        // Bottom actions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Surface)
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SecondaryButton(
                text = "Generate Preview",
                onClick = {
                    viewModel.generatePreview()
                    onNavigateToPreview()
                },
                modifier = Modifier.weight(1f),
                icon = Icons.Default.PlayArrow
            )
            PrimaryButton(
                text = "Export Video",
                onClick = {
                    viewModel.generatePreview()
                    viewModel.exportVideo()
                    onNavigateToPreview()
                },
                modifier = Modifier.weight(1f),
                icon = Icons.Default.Movie
            )
        }
    }

    if (showAddFile) {
        AlertDialog(
            onDismissRequest = { showAddFile = false },
            title = { Text("Add File") },
            text = {
                OutlinedTextField(
                    value = newFileName,
                    onValueChange = { newFileName = it },
                    label = { Text("Filename (e.g. utils.py)") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val ext = newFileName.substringAfterLast('.', "js")
                    val lang = CodeLanguage.fromExtension(ext)
                    viewModel.addFile(newFileName.ifBlank { "untitled.$ext" }, lang)
                    newFileName = ""
                    showAddFile = false
                }) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { showAddFile = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun CodeEditorField(
    code: String,
    onCodeChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val lines = code.lines()
    val scrollState = rememberScrollState()
    val horizontalScroll = rememberScrollState()

    Row(modifier = modifier) {
        // Line numbers
        Column(
            modifier = Modifier
                .verticalScroll(scrollState)
                .background(SurfaceVariant.copy(alpha = 0.5f))
                .padding(horizontal = 8.dp, vertical = 12.dp)
        ) {
            lines.forEachIndexed { idx, _ ->
                Text(
                    text = "${idx + 1}",
                    color = CodeLineNumber,
                    fontSize = 13.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.height(20.dp)
                )
            }
        }

        // Code input
        BasicTextField(
            value = code,
            onValueChange = onCodeChange,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .verticalScroll(scrollState)
                .horizontalScroll(horizontalScroll)
                .padding(12.dp),
            textStyle = TextStyle(
                color = OnSurface,
                fontSize = 13.sp,
                fontFamily = FontFamily.Monospace,
                lineHeight = 20.sp
            ),
            cursorBrush = SolidColor(Primary)
        )
    }
}
