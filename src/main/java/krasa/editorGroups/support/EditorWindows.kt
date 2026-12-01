package krasa.editorGroups.support

import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.PlatformCoreDataKeys
import com.intellij.openapi.fileEditor.ex.FileEditorManagerEx
import com.intellij.ui.tabs.JBTabsEx
import javax.swing.SwingUtilities

/** Finds the editor window (split) an action was invoked from, using public APIs only. */
object EditorWindows {
  /** Window whose tab strip contains the event's context component; falls back to the current window. */
  fun find(e: AnActionEvent) = e.project?.let { project ->
    val manager = FileEditorManagerEx.getInstanceEx(project)
    // Find the window whose tab strip contains the component the menu was opened on
    val context = e.getData(PlatformCoreDataKeys.CONTEXT_COMPONENT)
    val owner = manager.windows.firstOrNull { window ->
      val strip = (window.tabbedPane.tabs as? JBTabsEx)?.component
      context != null && strip != null && SwingUtilities.isDescendingFrom(context, strip)
    }

    owner ?: manager.currentWindow
  }

  /** Tab strip of the window the action was invoked from. */
  fun findTabs(e: AnActionEvent): JBTabsEx? = find(e)?.tabbedPane?.tabs as? JBTabsEx
}
