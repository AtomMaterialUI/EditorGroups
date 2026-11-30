package krasa.editorGroups.actions

import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.fileEditor.ex.FileEditorManagerEx
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.text.NaturalComparator
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.ui.tabs.JBTabsEx
import com.intellij.ui.tabs.TabInfo
import krasa.editorGroups.messages.EditorGroupsBundle.message
import krasa.editorGroups.services.ExternalGroupProvider
import krasa.editorGroups.services.TabGroupColors
import krasa.editorGroups.support.getNameWithoutTypeAndExt

abstract class ReorderTabsAction(
  private val textKey: String,
  private val key: (VirtualFile, ExternalGroupProvider) -> String
) : EditorGroupsAction() {
  override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.EDT

  override fun update(e: AnActionEvent) {
    val window = getWindow(e)
    e.presentation.text = message(textKey)
    e.presentation.isEnabled = window != null && window.tabCount > 1
  }

  override fun actionPerformed(e: AnActionEvent) {
    val project = e.project ?: return
    val window = getWindow(e) ?: return
    val externalGroupProvider = ExternalGroupProvider.getInstance(project)
    val keys = mutableMapOf<String, String>()

    val tabs = window.tabbedPane.tabs as? JBTabsEx ?: return

    tabs.sortTabs(
      compareBy<TabInfo> {
        val file = it.`object` as? VirtualFile
        if (file == null) "\uFFFF" else keys.getOrPut(file.path) {
          key(file, externalGroupProvider)
        }
      }.thenComparator { first, second ->
        NaturalComparator.INSTANCE.compare(first.text, second.text)
      }
    )

    colorize(project, tabs, keys)
  }

  /**
   * Tints the tabs sharing a key (two or more tabs); tabs with no shared key
   * are left uncolored.
   */
  private fun colorize(project: Project, tabs: JBTabsEx, keys: Map<String, String>) {
    val sizes = keys.values.groupingBy { it }.eachCount()
    val groupKeys = tabs.tabs.mapNotNull { info ->
      val path = (info.`object` as? VirtualFile)?.path ?: return@mapNotNull null

      val key = keys[path] ?: return@mapNotNull null
      when {
        key.isEmpty() || key == "\uFFFF" || (sizes[key] ?: 0) < 2 -> null
        else                                                      -> path to key
      }
    }.toMap()

    val colors = TabGroupColors.getInstance(project)
    val previous = colors.paths()
    colors.assign(groupKeys)

    val manager = FileEditorManagerEx.getInstanceEx(project)
    tabs.tabs.forEach { info ->
      val file = info.`object` as? VirtualFile ?: return@forEach
      if (file.path in previous || file.path in groupKeys) {
        info.setTabColor(colors.getColor(file.path))
        manager.updateFilePresentation(file)
      }
    }
  }

  private fun getWindow(e: AnActionEvent) =
    e.project?.let { FileEditorManagerEx.getInstanceEx(it).currentWindow }
}

class ReorderTabsByParentFolderAction : ReorderTabsAction(
  textKey = "action.krasa.editorGroups.ReorderTabsByParentFolder.text",
  key = { file, _ -> file.parent?.path ?: "" }
) {
  companion object {
    const val ID: String = "krasa.editorGroups.ReorderTabsByParentFolder"
  }
}

class ReorderTabsByFilenameAction : ReorderTabsAction(
  textKey = "action.krasa.editorGroups.ReorderTabsByFilename.text",
  key = { file, _ -> file.nameWithoutExtension }
) {
  companion object {
    const val ID: String = "krasa.editorGroups.ReorderTabsByFilename"
  }
}

class ReorderTabsByLogicalNameAction : ReorderTabsAction(
  textKey = "action.krasa.editorGroups.ReorderTabsByLogicalName.text",
  key = { file, _ -> getNameWithoutTypeAndExt(file.name).toString() }
) {
  companion object {
    const val ID: String = "krasa.editorGroups.ReorderTabsByLogicalName"
  }
}

class ReorderTabsByBookmarksAction : ReorderTabsAction(
  textKey = "action.krasa.editorGroups.ReorderTabsByBookmarks.text",
  key = { file, provider ->
    provider.findGroups(file)
      .map { it.name }
      .sortedWith(NaturalComparator.INSTANCE)
      .joinToString("\u0000")
      .ifEmpty { "\uFFFF" }
  }
) {
  companion object {
    const val ID: String = "krasa.editorGroups.ReorderTabsByBookmarks"
  }
}
