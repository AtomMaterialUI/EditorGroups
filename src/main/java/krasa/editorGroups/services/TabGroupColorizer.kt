package krasa.editorGroups.services

import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.fileEditor.ex.FileEditorManagerEx
import com.intellij.openapi.project.Project
import krasa.editorGroups.EditorGroupManager
import krasa.editorGroups.settings.EditorGroupsSettings

@Service(Service.Level.PROJECT)
class TabGroupColorizer(private val project: Project) {
  fun refreshTabs(force: Boolean = false) {
    if (!force && !EditorGroupsSettings.instance.isColorTabs) return

    // Resolved once for all the tabs
    val lastGroup = EditorGroupManager.getInstance(project).lastGroup
    val color = when {
      lastGroup.isStub || !EditorGroupsSettings.instance.isColorTabs -> null
      else                                                           -> lastGroup.bgColor
    }

    FileEditorManagerEx.getInstanceEx(project).windows.forEach { window ->
      window.tabbedPane.tabs.tabs.forEach { tabInfo ->
        val tabColor = when {
          color != null && lastGroup.containsLink(project, tabInfo.text) -> color
          else -> null
        }
        tabInfo.setTabColor(tabColor)
      }
    }
  }

  companion object {
    fun getInstance(project: Project): TabGroupColorizer = project.service()
  }
}
