package com.example.system

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File

data class WorkspaceFileNode(
    val name: String,
    val relativePath: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModified: Long,
)

/**
 * Zero-permission app-scoped Project File Manager backed by real storage
 * under filesDir/bhavishya_projects/ with FileProvider export/share support.
 */
class BhavishyaFileManager(private val context: Context) {
    private val rootDir: File by lazy {
        File(context.filesDir, "bhavishya_projects").apply {
            if (!exists()) mkdirs()
            seedStarterProjectIfEmpty(this)
        }
    }

    private fun seedStarterProjectIfEmpty(root: File) {
        if (root.listFiles().isNullOrEmpty()) {
            val welcomeDir = File(root, "BhavishyaStarter").apply { mkdirs() }
            File(welcomeDir, "README.md").writeText(
                "# Bhavishya AI Workspace\n\nSave generated Kotlin, Python, JS, HTML, CSS, XML, and SQL files directly here.\nUse Share/Export to send files to Termux, Android Studio, or friends."
            )
            File(welcomeDir, "MainActivity.kt").writeText(
                "package com.demo\n\nfun greet(name: String): String = \"Namaste \$name from Bhavishya AI!\"\n"
            )
            File(welcomeDir, "hello.py").writeText(
                "def greet(name: str) -> str:\n    return f'Namaste {name} from Bhavishya AI!'\n\nprint(greet('Developer'))\n"
            )
        }
    }

    fun listFiles(relativeDir: String = ""): List<WorkspaceFileNode> {
        val dir = safeResolve(relativeDir)
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        return dir.listFiles()
            .orEmpty()
            .sortedWith(compareByDescending<File> { it.isDirectory }.thenBy { it.name.lowercase() })
            .map { f ->
                WorkspaceFileNode(
                    name = f.name,
                    relativePath = f.relativeTo(rootDir).path,
                    isDirectory = f.isDirectory,
                    sizeBytes = if (f.isDirectory) (f.listFiles()?.size ?: 0).toLong() else f.length(),
                    lastModified = f.lastModified(),
                )
            }
    }

    fun searchFiles(query: String): List<WorkspaceFileNode> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return listFiles("")
        return rootDir.walkTopDown()
            .filter { it != rootDir && it.name.lowercase().contains(q) }
            .take(50)
            .map { f ->
                WorkspaceFileNode(
                    name = f.name,
                    relativePath = f.relativeTo(rootDir).path,
                    isDirectory = f.isDirectory,
                    sizeBytes = if (f.isDirectory) (f.listFiles()?.size ?: 0).toLong() else f.length(),
                    lastModified = f.lastModified(),
                )
            }.toList()
    }

    fun readFile(relativePath: String): String {
        val file = safeResolve(relativePath)
        return if (file.exists() && file.isFile) file.readText() else ""
    }

    fun writeFile(relativePath: String, content: String): WorkspaceFileNode {
        val file = safeResolve(relativePath)
        file.parentFile?.mkdirs()
        file.writeText(content)
        return WorkspaceFileNode(
            name = file.name,
            relativePath = file.relativeTo(rootDir).path,
            isDirectory = false,
            sizeBytes = file.length(),
            lastModified = file.lastModified(),
        )
    }

    fun createFolder(relativePath: String): Boolean {
        val dir = safeResolve(relativePath)
        return dir.mkdirs() || dir.exists()
    }

    fun deletePath(relativePath: String): Boolean {
        val target = safeResolve(relativePath)
        return if (target == rootDir) false else target.deleteRecursively()
    }

    fun shareFile(relativePath: String) {
        val file = safeResolve(relativePath)
        if (!file.exists() || !file.isFile) return
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, file.name)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Export ${file.name}").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    private fun safeResolve(relativePath: String): File {
        val cleaned = relativePath.trim().trimStart('/')
        val candidate = File(rootDir, cleaned).canonicalFile
        val rootCanonical = rootDir.canonicalFile
        return if (candidate.path.startsWith(rootCanonical.path)) candidate else rootCanonical
    }
}
