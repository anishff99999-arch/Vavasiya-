package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.system.WorkspaceFileNode
import com.example.ui.components.GlassCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalBhavishyaColors

@Composable
fun CodingStudioScreen(
    codingOutput: String,
    codingBusy: Boolean,
    files: List<WorkspaceFileNode>,
    currentFolder: String,
    onBack: () -> Unit,
    onRunPrompt: (String, String, String) -> Unit,
    onRefreshFiles: (String) -> Unit,
    onSearchFiles: (String) -> Unit,
    onCreateFolder: (String) -> Unit,
    onSaveFile: (String, String) -> Unit,
    onReadFile: (String) -> String,
    onDeletePath: (String) -> Unit,
    onShareFile: (String) -> Unit,
    onShowToast: (String) -> Unit,
) {
    val ext = LocalBhavishyaColors.current
    val clipboard = LocalClipboardManager.current
    var selectedTab by remember { mutableIntStateOf(0) }

    val languages = listOf("Kotlin", "Python", "Java", "JavaScript", "HTML", "CSS", "XML", "SQL")
    val modes = listOf("Generate", "Debug & Fix", "Explain", "Build Guide (Hindi)")
    var selectedLang by remember { mutableStateOf("Kotlin") }
    var selectedMode by remember { mutableStateOf("Generate") }
    var promptText by remember { mutableStateOf("") }
    var saveFileName by remember { mutableStateOf("generated.kt") }

    // File manager state
    var fileSearch by remember { mutableStateOf("") }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var editingFilePath by remember { mutableStateOf<String?>(null) }
    var editingContent by remember { mutableStateOf("") }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.fillMaxSize().widthIn(max = 760.dp)) {
            Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.desc_back))
                }
                Column {
                    Text("Coding Studio & Files", style = MaterialTheme.typography.headlineMedium)
                    Text("8 Languages • Project Workspace • Export to Termux/Studio", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Master Coder") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1; onRefreshFiles(currentFolder) }, text = { Text("File Manager") })
            }

            if (selectedTab == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Text("Language", style = MaterialTheme.typography.labelLarge)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            languages.forEach { lang ->
                                FilterChip(selected = selectedLang == lang, onClick = {
                                    selectedLang = lang
                                    saveFileName = when (lang) {
                                        "Kotlin" -> "Main.kt"
                                        "Python" -> "script.py"
                                        "Java" -> "Main.java"
                                        "JavaScript" -> "app.js"
                                        "HTML" -> "index.html"
                                        "CSS" -> "styles.css"
                                        "XML" -> "layout.xml"
                                        else -> "schema.sql"
                                    }
                                }, label = { Text(lang) })
                            }
                        }
                    }
                    item {
                        Text("Task Mode", style = MaterialTheme.typography.labelLarge)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            modes.forEach { mode ->
                                FilterChip(selected = selectedMode == mode, onClick = { selectedMode = mode }, label = { Text(mode) })
                            }
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = promptText,
                            onValueChange = { promptText = it },
                            label = { Text("Describe code, paste error log, or ask in Hindi...") },
                            modifier = Modifier.fillMaxWidth().height(130.dp).testTag("coding_prompt_input"),
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { onRunPrompt(selectedLang, selectedMode, promptText) },
                            enabled = !codingBusy && promptText.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().testTag("run_coder_button"),
                        ) {
                            if (codingBusy) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            } else {
                                Icon(Icons.Rounded.Code, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Run Master Coding Assistant")
                            }
                        }
                    }
                    if (codingOutput.isNotBlank()) {
                        item {
                            GlassCard(borderColor = ext.cyanGlow.copy(alpha = 0.45f)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Generated Output", style = MaterialTheme.typography.titleMedium, color = ext.cyanGlow)
                                    IconButton(onClick = {
                                        clipboard.setText(AnnotatedString(codingOutput))
                                        onShowToast("Code copied!")
                                    }) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy output")
                                    }
                                }
                                Surface(shape = RoundedCornerShape(12.dp), color = ext.codeSurface, modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = codingOutput,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = Color(0xFFE2E8F0),
                                        modifier = Modifier.padding(12.dp),
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(value = saveFileName, onValueChange = { saveFileName = it }, label = { Text("Filename") }, modifier = Modifier.weight(1f), singleLine = true)
                                    Button(onClick = { onSaveFile(saveFileName, codingOutput) }) {
                                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Save")
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Real File Manager Tab
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = fileSearch,
                                onValueChange = { fileSearch = it; onSearchFiles(it) },
                                label = { Text("Search project files...") },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                            )
                            IconButton(onClick = { showNewFolderDialog = true }) {
                                Icon(Icons.Rounded.CreateNewFolder, contentDescription = "New folder", tint = ext.cyanGlow)
                            }
                        }
                        if (currentFolder.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            TextButton(onClick = {
                                val parent = currentFolder.substringBeforeLast('/', "")
                                onRefreshFiles(parent)
                            }) {
                                Text("← Up from /$currentFolder")
                            }
                        }
                    }

                    items(files, key = { it.relativePath }) { node ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ext.glassFill,
                            onClick = {
                                if (node.isDirectory) {
                                    onRefreshFiles(node.relativePath)
                                } else {
                                    editingFilePath = node.relativePath
                                    editingContent = onReadFile(node.relativePath)
                                }
                            },
                        ) {
                            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    if (node.isDirectory) Icons.Rounded.Folder else Icons.Rounded.Description,
                                    contentDescription = null,
                                    tint = if (node.isDirectory) ext.warning else ext.cyanGlow,
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(node.name, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        if (node.isDirectory) "${node.sizeBytes} items" else "${node.sizeBytes} bytes",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (!node.isDirectory) {
                                    IconButton(onClick = { onShareFile(node.relativePath) }) {
                                        Icon(Icons.Rounded.Share, contentDescription = "Export file", tint = ext.tealGlow)
                                    }
                                }
                                IconButton(onClick = { onDeletePath(node.relativePath) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = ext.danger)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewFolderDialog) {
        var folderName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            title = { Text("Create Project Folder") },
            text = { OutlinedTextField(value = folderName, onValueChange = { folderName = it }, label = { Text("Folder Name") }, singleLine = true) },
            confirmButton = {
                Button(onClick = { onCreateFolder(folderName); showNewFolderDialog = false }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (editingFilePath != null) {
        val path = editingFilePath!!
        AlertDialog(
            onDismissRequest = { editingFilePath = null },
            title = { Text(path.substringAfterLast('/')) },
            text = {
                OutlinedTextField(
                    value = editingContent,
                    onValueChange = { editingContent = it },
                    modifier = Modifier.fillMaxWidth().height(260.dp),
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                )
            },
            confirmButton = {
                Button(onClick = { onSaveFile(path.substringAfterLast('/'), editingContent); editingFilePath = null }) { Text("Save") }
            },
            dismissButton = {
                OutlinedButton(onClick = { onShareFile(path) }) { Text("Share/Export") }
            },
        )
    }
}
