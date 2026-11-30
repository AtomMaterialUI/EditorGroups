package krasa.editorGroups.actions

import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.fileEditor.ex.FileEditorManagerEx
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.ui.tabs.JBTabsEx
import krasa.editorGroups.messages.EditorGroupsBundle.message
import krasa.editorGroups.services.TabGroupColors

/** Removes the Tab Group tints. The tab order is not restored. */
class ClearTabGroupsAction : EditorGroupsAction() {
  override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.EDT

  override fun update(e: AnActionEvent) {
    val project = e.project
    e.presentation.text = message("action.krasa.editorGroups.ClearTabGroups.text")
    e.presentation.isEnabled = project != null && TabGroupColors.getInstance(project).paths().isNotEmpty()
  }

  override fun actionPerformed(e: AnActionEvent) {
    val project = e.project ?: return
    val colors = TabGroupColors.getInstance(project)
    val previous = colors.paths()
    colors.clear()

    val manager = FileEditorManagerEx.getInstanceEx(project)
    val tabs = manager.currentWindow?.tabbedPane?.tabs as? JBTabsEx
    tabs?.tabs?.forEach { info ->
      val file = info.`object` as? VirtualFile ?: return@forEach
      if (file.path in previous) {
        info.setTabColor(null)
        manager.updateFilePresentation(file)
      }
    }
  }
}
