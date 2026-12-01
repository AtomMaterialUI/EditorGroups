package krasa.editorGroups.actions

import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.ToggleAction
import com.intellij.openapi.fileEditor.ex.FileEditorManagerEx
import com.intellij.ui.tabs.JBTabsEx
import krasa.editorGroups.tabs.TabGroupDecorator
import krasa.editorGroups.tabs.TabGroupMode

/** Radio-style action selecting how the tabs of the current editor window are grouped automatically. */
abstract class TabGroupModeAction(private val mode: TabGroupMode) : ToggleAction() {
  override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.EDT

  override fun update(e: AnActionEvent) {
    super.update(e)
    e.presentation.isEnabled = getTabs(e) != null
  }

  override fun isSelected(e: AnActionEvent): Boolean {
    val project = e.project ?: return false
    val tabs = getTabs(e) ?: return false

    return TabGroupDecorator.getInstance(project).getMode(tabs) == mode
  }

  override fun setSelected(e: AnActionEvent, state: Boolean) {
    val project = e.project ?: return
    val tabs = getTabs(e) ?: return

    // Radio behavior: selecting always applies the mode
    TabGroupDecorator.getInstance(project).setMode(tabs, mode)
  }

  private fun getTabs(e: AnActionEvent): JBTabsEx? =
    e.project?.let { FileEditorManagerEx.getInstanceEx(it).currentWindow?.tabbedPane?.tabs as? JBTabsEx }
}

class TabGroupModeParentFolderAction : TabGroupModeAction(TabGroupMode.PARENT_FOLDER)

class TabGroupModeSameNameAction : TabGroupModeAction(TabGroupMode.SAME_NAME)

class TabGroupModeLogicalNameAction : TabGroupModeAction(TabGroupMode.LOGICAL_NAME)

class TabGroupModeRegexAction : TabGroupModeAction(TabGroupMode.REGEX)

class TabGroupModeBookmarkAction : TabGroupModeAction(TabGroupMode.BOOKMARK)
