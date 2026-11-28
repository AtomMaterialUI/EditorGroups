package krasa.editorGroups.services

import com.intellij.ide.bookmark.Bookmark
import com.intellij.ide.bookmark.BookmarkGroup
import com.intellij.ide.bookmark.BookmarksListener
import com.intellij.openapi.Disposable
import com.intellij.openapi.components.Service
import com.intellij.openapi.diagnostic.thisLogger
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.project.Project
import krasa.editorGroups.EditorGroupPanel
import krasa.editorGroups.model.BookmarksGroup
import krasa.editorGroups.model.EditorGroup
import java.util.function.BiConsumer

@Service(Service.Level.PROJECT)
class PanelRefresher(private val project: Project) : Disposable {

  init {
    addBookmarksListener()
  }

  private fun addBookmarksListener() {
    val connect = project.messageBus.connect(this)
    connect
      .subscribe(
        BookmarksListener.TOPIC,
        object : BookmarksListener {
          override fun bookmarkAdded(group: BookmarkGroup, bookmark: Bookmark) = refresh()

          override fun bookmarkRemoved(group: BookmarkGroup, bookmark: Bookmark) = refresh()

          override fun bookmarkChanged(group: BookmarkGroup, bookmark: Bookmark) = refresh()

          override fun groupsSorted() = refresh()

          override fun groupAdded(group: BookmarkGroup) = refresh()

          override fun groupRemoved(group: BookmarkGroup) = refresh()

          override fun groupRenamed(group: BookmarkGroup) = refresh()

          override fun bookmarksSorted(group: BookmarkGroup) = refresh()

          override fun bookmarkTypeChanged(bookmark: Bookmark) = refresh()

          override fun defaultGroupChanged(oldGroup: BookmarkGroup?, newGroup: BookmarkGroup?) = refresh()

          fun refresh() {
            iteratePanels(
              BiConsumer { panel: EditorGroupPanel, displayedGroup: EditorGroup ->
                if (displayedGroup !is BookmarksGroup) return@BiConsumer

                thisLogger().debug("BookmarksListener refreshing ${panel.file.name}") // NON-NLS
                panel.refreshPane(refresh = true, newGroup = displayedGroup)
              }
            )
          }
        }
      )
  }

  /**
   * Iterates over all editor panels in the current project and applies the given bi-consumer to each panel and its displayed group.
   *
   * @param biConsumer a BiConsumer that accepts an EditorGroupPanel and an EditorGroup and performs an operation on them
   */
  private fun iteratePanels(biConsumer: BiConsumer<EditorGroupPanel, EditorGroup>) {
    val manager = FileEditorManager.getInstance(project)
    for (selectedEditor in manager.allEditors) {
      val panel = selectedEditor.getUserData<EditorGroupPanel?>(EditorGroupPanel.EDITOR_PANEL) ?: continue

      val displayedGroup = panel.getDisplayedGroupOrEmpty()
      biConsumer.accept(panel, displayedGroup)
    }
  }

  /** Refresh all panels. */
  fun refresh() {
    val manager = FileEditorManager.getInstance(project)
    for (selectedEditor in manager.allEditors) {
      selectedEditor.getUserData<EditorGroupPanel?>(EditorGroupPanel.EDITOR_PANEL)
        ?.refreshPane(refresh = true, newGroup = null)
    }
  }

  override fun dispose() {
    // do nothing yet
  }

  companion object {
    fun getInstance(project: Project): PanelRefresher = project.getService(PanelRefresher::class.java)
  }
}
