package krasa.editorGroups.tabs

import com.intellij.openapi.fileEditor.impl.EditorTabColorProvider
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import krasa.editorGroups.services.TabGroupColors
import java.awt.Color

/** Tints the editor tabs of each Tab Group with a shared color. */
class TabGroupColorProvider : EditorTabColorProvider {
  override fun getEditorTabColor(project: Project, file: VirtualFile): Color? =
    TabGroupColors.getInstance(project).getColor(file.path)
}
