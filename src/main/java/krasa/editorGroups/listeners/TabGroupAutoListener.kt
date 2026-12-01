package krasa.editorGroups.listeners

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.fileEditor.FileEditorManagerListener
import com.intellij.openapi.fileEditor.ex.FileEditorManagerEx
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.ui.tabs.JBTabsEx
import krasa.editorGroups.settings.EditorGroupsSettings
import krasa.editorGroups.tabs.TabGroupDecorator

/** Automatically groups open tabs by parent folder whenever a tab is opened or closed. */
class TabGroupAutoListener : FileEditorManagerListener {
  override fun fileOpened(source: FileEditorManager, file: VirtualFile) = update(source, sort = true)

  override fun fileClosed(source: FileEditorManager, file: VirtualFile) = update(source, sort = false)

  private fun update(source: FileEditorManager, sort: Boolean) {
    val project = source.project

    // Do nothing when auto-reorder and colorize is disabled in the settings
    if (!EditorGroupsSettings.instance.isAutoGroupTabs) {
      return
    }

    ApplicationManager.getApplication().invokeLater({
      val decorator = TabGroupDecorator.getInstance(project)
      FileEditorManagerEx.getInstanceEx(project).windows.forEach { window ->
        val tabs = window.tabbedPane.tabs as? JBTabsEx ?: return@forEach
        decorator.autoGroup(tabs, sort)
      }
    }, project.disposed)
  }
}
