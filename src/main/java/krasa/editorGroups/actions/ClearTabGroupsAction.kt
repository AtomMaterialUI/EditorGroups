package krasa.editorGroups.actions

import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.fileEditor.ex.FileEditorManagerEx
import com.intellij.ui.tabs.JBTabsEx
import krasa.editorGroups.messages.EditorGroupsBundle.message
import krasa.editorGroups.services.TabGroupColors
import krasa.editorGroups.tabs.TabGroupDecorator

/** Removes the Tab Group decorations. The tab order is not restored. */
class ClearTabGroupsAction : EditorGroupsAction() {
  override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.EDT

  override fun update(e: AnActionEvent) {
    val project = e.project
    e.presentation.text = message("action.krasa.editorGroups.ClearTabGroups.text")
    e.presentation.isEnabled = project != null && TabGroupColors.getInstance(project).paths().isNotEmpty()
  }

  override fun actionPerformed(e: AnActionEvent) {
    val project = e.project ?: return
    TabGroupColors.getInstance(project).clear()

    val tabs = FileEditorManagerEx.getInstanceEx(project).currentWindow?.tabbedPane?.tabs as? JBTabsEx
    if (tabs != null) TabGroupDecorator.getInstance(project).clear(tabs)
  }
}
