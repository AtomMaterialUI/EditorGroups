package krasa.editorGroups.actions

import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.fileEditor.ex.FileEditorManagerEx
import com.intellij.openapi.project.IndexNotReadyException
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.ui.tabs.JBTabsEx
import krasa.editorGroups.index.IndexNotReady
import krasa.editorGroups.index.LastGroupCache
import krasa.editorGroups.messages.EditorGroupsBundle.message
import krasa.editorGroups.model.AutoGroup
import krasa.editorGroups.model.HidePanelGroup
import krasa.editorGroups.services.ExternalGroupProvider
import krasa.editorGroups.services.RegexGroupProvider
import krasa.editorGroups.services.TabGroupColors
import krasa.editorGroups.settings.EditorGroupsSettings
import krasa.editorGroups.support.Notifications
import krasa.editorGroups.support.TabGroupOrdering

/**
 * Makes the open tabs of the current window that share a Displayed Group
 * adjacent (a Tab Group).
 */
class GroupOpenTabsAction : EditorGroupsAction() {
  override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.EDT

  override fun update(e: AnActionEvent) {
    val window = getWindow(e)
    e.presentation.text = message("action.krasa.editorGroups.GroupOpenTabs.text")
    e.presentation.isEnabled = window != null && window.tabCount > 1
  }

  override fun actionPerformed(e: AnActionEvent) {
    val project = e.project ?: return
    val window = getWindow(e) ?: return
    val tabs = window.tabbedPane.tabs as? JBTabsEx ?: return

    val infos = tabs.tabs
    val files = infos.mapNotNull { it.`object` as? VirtualFile }

    val keys: Map<String, String?>
    val ordered = try {
      keys = files.associate { it.path to displayedGroupKey(project, it) }
      TabGroupOrdering.order(files) { keys[it.path] }
    } catch (_: IndexNotReadyException) {
      Notifications.showWarning(message("notification.content.groupOpenTabs.indexNotReady"))
      return
    } catch (_: IndexNotReady) {
      Notifications.showWarning(message("notification.content.groupOpenTabs.indexNotReady"))
      return
    }

    val rank = ordered.withIndex().associate { (index, file) -> file.path to index }
    tabs.sortTabs(
      compareBy { info ->
        (info.`object` as? VirtualFile)?.let { rank[it.path] } ?: Int.MAX_VALUE
      }
    )

    val sizes = keys.values.filterNotNull().groupingBy { it }.eachCount()
    val tabGroupKeys = keys.entries
      .filter { (_, key) -> key != null && (sizes[key] ?: 0) > 1 }
      .associate { (path, key) -> path to key!! }
    val colors = TabGroupColors.getInstance(project)
    val previous = colors.paths()
    colors.assign(tabGroupKeys)

    val manager = FileEditorManagerEx.getInstanceEx(project)
    files.filter { it.path in previous || it.path in tabGroupKeys }.forEach { manager.updateFilePresentation(it) }
  }

  /**
   * Id of the Displayed Group: an explicit group (last shown
   * custom/regex/bookmark, then bookmark, then regex) wins; otherwise
   * the auto group last shown. Null when the file has no group.
   */
  private fun displayedGroupKey(project: Project, file: VirtualFile): String? {
    val last = LastGroupCache.getInstance(project).getLast(file.path)
    val lastIsAuto = last == AutoGroup.SAME_FILE_NAME || last == AutoGroup.DIRECTORY || last == AutoGroup.SAME_FEATURE

    if (last != null && !lastIsAuto && last != HidePanelGroup.ID) return last

    ExternalGroupProvider.getInstance(project).findGroups(file).firstOrNull()?.let { return it.id }

    if (EditorGroupsSettings.instance.state.isSelectRegexGroup) {
      val regex = RegexGroupProvider.getInstance(project).findFirstMatchingRegexGroup(file)
      if (regex.isValid) return regex.id
    }

    return if (lastIsAuto) last else null
  }

  private fun getWindow(e: AnActionEvent) =
    e.project?.let { FileEditorManagerEx.getInstanceEx(it).currentWindow }
}
