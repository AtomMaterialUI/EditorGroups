package krasa.editorGroups.toolwindow

import com.intellij.openapi.actionSystem.ActionManager
import com.intellij.openapi.actionSystem.ActionToolbar
import com.intellij.openapi.actionSystem.DefaultActionGroup
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.application.ModalityState
import com.intellij.openapi.application.ReadAction
import com.intellij.openapi.fileEditor.FileEditor
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.fileEditor.FileEditorManagerEvent
import com.intellij.openapi.fileEditor.FileEditorManagerListener
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowFactory
import com.intellij.ui.ColoredListCellRenderer
import com.intellij.ui.SimpleTextAttributes
import com.intellij.ui.CollectionListModel
import com.intellij.ui.ScrollPaneFactory
import com.intellij.ui.TreeUIHelper
import com.intellij.ui.components.JBList
import com.intellij.ui.content.ContentFactory
import com.intellij.util.concurrency.AppExecutorUtil
import com.intellij.util.ui.JBUI
import krasa.editorGroups.EditorGroupManager
import krasa.editorGroups.EditorGroupPanel
import krasa.editorGroups.actions.RefreshAction
import krasa.editorGroups.actions.SwitchGroupAction
import krasa.editorGroups.events.EditorGroupChangeListener
import krasa.editorGroups.messages.EditorGroupsBundle.message
import krasa.editorGroups.model.EditorGroup
import krasa.editorGroups.settings.EditorGroupsSettings
import krasa.editorGroups.support.Splitters
import java.awt.BorderLayout
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import javax.swing.JList
import javax.swing.JPanel

internal class EditorGroupsToolWindowFactory : ToolWindowFactory {
  override suspend fun isApplicableAsync(project: Project): Boolean = EditorGroupsSettings.instance.isShowToolWindow

  override fun createToolWindowContent(project: Project, toolWindow: ToolWindow) {
    val panel = JPanel(BorderLayout())
    val listModel = CollectionListModel<EditorGroupFileListProvider.FileEntry>()
    val tabList = JBList(listModel)
    panel.add(ScrollPaneFactory.createScrollPane(tabList), BorderLayout.CENTER)

    // Add action toolbar with RefreshAction and SwitchGroupAction
    val actionManager = ActionManager.getInstance()
    val actionGroup = DefaultActionGroup().apply {
      add(actionManager.getAction(RefreshAction.ID))
      add(actionManager.getAction(SwitchGroupAction.ID))
    }
    val actionToolbar: ActionToolbar = actionManager.createActionToolbar("EditorGroupsToolbar", actionGroup, true)
    actionToolbar.targetComponent = panel
    panel.add(actionToolbar.component, BorderLayout.NORTH)

    // Updated on the EDT only, read by the renderer instead of querying the editors for every cell
    var currentFile: VirtualFile? = null

    // Use ColoredListCellRenderer for native look and feel
    tabList.cellRenderer = object : ColoredListCellRenderer<EditorGroupFileListProvider.FileEntry>() {
      override fun customizeCellRenderer(
        list: JList<out EditorGroupFileListProvider.FileEntry?>,
        value: EditorGroupFileListProvider.FileEntry?,
        index: Int,
        selected: Boolean,
        hasFocus: Boolean
      ) {
        if (value != null) {
          icon = value.icon
          val attrs = when (value.file) {
            currentFile -> SimpleTextAttributes.REGULAR_BOLD_ATTRIBUTES
            else        -> SimpleTextAttributes.REGULAR_ATTRIBUTES
          }

          append(value.displayName, attrs)
          toolTipText = value.link.path
        }
        border = JBUI.Borders.empty(6, 12)
      }
    }

    // Add speed search for quick filtering
    TreeUIHelper.getInstance().installListSpeedSearch(tabList) { it.displayName }

    fun updateTabs(selectCurrent: Boolean = true) {
      ApplicationManager.getApplication().invokeLater({
        val group = EditorGroupFileListProvider.getDisplayedGroup(project)
        val file = getCurrentFile(project)
        if (group == null) {
          currentFile = file
          listModel.removeAll()
          return@invokeLater
        }

        // Coalesced: a newer update cancels the pending one, so results can't arrive out of order
        ReadAction.nonBlocking<List<EditorGroupFileListProvider.FileEntry>> {
          EditorGroupFileListProvider.getFileEntries(project, group)
        }
          .coalesceBy(tabList)
          .expireWith(toolWindow.disposable)
          .finishOnUiThread(ModalityState.any()) { entries ->
            currentFile = file
            listModel.replaceAll(entries)
            if (selectCurrent) {
              val idx = entries.indexOfFirst { it.file == file }
              if (idx >= 0) tabList.selectedIndex = idx
            }
          }
          .submit(AppExecutorUtil.getAppExecutorService())
      }, project.disposed)
    }

    updateTabs()

    // Listen for tab changes and update selection
    val connect = project.messageBus.connect(toolWindow.disposable)

    connect.subscribe(FileEditorManagerListener.FILE_EDITOR_MANAGER, object : FileEditorManagerListener {
      override fun selectionChanged(event: FileEditorManagerEvent) {
        updateTabs()
      }
    })

    // Listen for editor group changes and update tabs
    connect.subscribe(
      EditorGroupChangeListener.TOPIC,
      object : EditorGroupChangeListener {
        override fun groupChanged(newGroup: EditorGroup) = updateTabs()
      }
    )

    // Switch tab on click, only if not already open
    tabList.addMouseListener(object : MouseAdapter() {
      override fun mouseClicked(e: MouseEvent) {
        if (e.clickCount != 1) return

        // locationToIndex returns the closest cell, so make sure the click is actually on it
        val index = tabList.locationToIndex(e.point)
        if (index < 0 || tabList.getCellBounds(index, index)?.contains(e.point) != true) return

        val virtualFile = listModel.getElementAt(index).file ?: return
        val groupPanel = getCurrentEditorGroupPanel(project) ?: return

        if (virtualFile != getCurrentFile(project)) {
          // The selection change triggers the list update
          EditorGroupManager.getInstance(project).openGroupFile(
            groupPanel = groupPanel,
            fileToOpen = virtualFile,
            line = null,
            newWindow = false,
            newTab = false,
            split = Splitters.NONE
          )
        }
      }
    })

    val contentFactory = ContentFactory.getInstance()
    val content = contentFactory.createContent(panel, message("tab.title.current.editor.group"), false)
    toolWindow.contentManager.addContent(content)
  }

  private fun getCurrentEditorGroupPanel(project: Project): EditorGroupPanel? {
    val fileEditorManager = FileEditorManager.getInstance(project)
    val selectedEditor: FileEditor? = fileEditorManager.selectedEditors.firstOrNull()
    return selectedEditor?.getUserData(EditorGroupPanel.EDITOR_PANEL)
  }

  private fun getCurrentFile(project: Project): VirtualFile? {
    val fileEditorManager = FileEditorManager.getInstance(project)
    return fileEditorManager.selectedFiles.firstOrNull()
  }
}