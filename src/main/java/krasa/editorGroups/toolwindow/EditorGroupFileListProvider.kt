package krasa.editorGroups.toolwindow

import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import krasa.editorGroups.EditorGroupPanel
import krasa.editorGroups.model.EditorGroup
import krasa.editorGroups.model.Link
import krasa.editorGroups.support.UniqueTabNameBuilder
import krasa.editorGroups.support.getFileIcon
import javax.swing.Icon

/**
 * Provides the list of files (Links) and their display names for the current editor group.
 */
object EditorGroupFileListProvider {
  data class FileEntry(
    val link: Link,
    val displayName: String,
    val icon: Icon,
    val file: VirtualFile?
  )

  /** The group displayed by the selected editor. Must be called on the EDT. */
  fun getDisplayedGroup(project: Project): EditorGroup? = FileEditorManager.getInstance(project)
    .selectedEditors
    .firstOrNull()
    ?.getUserData(EditorGroupPanel.EDITOR_PANEL)
    ?.getDisplayedGroupOrEmpty()

  /** Resolves the entries of the [group]. Slow: meant to run in a background read action. */
  fun getFileEntries(project: Project, group: EditorGroup): List<FileEntry> {
    val links: List<Link> = group.getLinks(project)
    val namesByPath = UniqueTabNameBuilder(project).getNamesByPath(
      paths = links,
      currentFile = null
    )

    return links.map { link ->
      val file = link.virtualFile
      FileEntry(
        link = link,
        displayName = namesByPath[link] ?: link.name,
        icon = getFileIcon(file, project),
        file = file
      )
    }
  }
}
