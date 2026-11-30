package krasa.editorGroups.services

import com.intellij.ide.bookmark.Bookmark
import com.intellij.ide.bookmark.BookmarkGroup
import com.intellij.ide.bookmark.BookmarksListener
import com.intellij.openapi.Disposable
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.application.ModalityState
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.diagnostic.debug
import com.intellij.openapi.diagnostic.thisLogger
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.project.Project
import krasa.editorGroups.EditorGroupPanel
import krasa.editorGroups.model.BookmarksGroup
import java.util.concurrent.atomic.AtomicBoolean

@Service(Service.Level.PROJECT)
class PanelRefresher(private val project: Project) : Disposable {
  private val bookmarksRefreshPending = AtomicBoolean(false)

  init {
    project.messageBus.connect(this).subscribe(
      BookmarksListener.TOPIC,
      object : BookmarksListener {
        override fun bookmarkAdded(group: BookmarkGroup, bookmark: Bookmark) = scheduleBookmarksRefresh()

        override fun bookmarkRemoved(group: BookmarkGroup, bookmark: Bookmark) = scheduleBookmarksRefresh()

        override fun bookmarkChanged(group: BookmarkGroup, bookmark: Bookmark) = scheduleBookmarksRefresh()

        override fun groupsSorted() = scheduleBookmarksRefresh()

        override fun groupAdded(group: BookmarkGroup) = scheduleBookmarksRefresh()

        override fun groupRemoved(group: BookmarkGroup) = scheduleBookmarksRefresh()

        override fun groupRenamed(group: BookmarkGroup) = scheduleBookmarksRefresh()

        override fun bookmarksSorted(group: BookmarkGroup) = scheduleBookmarksRefresh()

        override fun bookmarkTypeChanged(bookmark: Bookmark) = scheduleBookmarksRefresh()

        override fun defaultGroupChanged(oldGroup: BookmarkGroup?, newGroup: BookmarkGroup?) = scheduleBookmarksRefresh()
      }
    )
  }

  /** Bursts of bookmark events (bulk operations) are coalesced into a single refresh. */
  private fun scheduleBookmarksRefresh() {
    if (!bookmarksRefreshPending.compareAndSet(false, true)) return

    ApplicationManager.getApplication().invokeLater(
      {
        bookmarksRefreshPending.set(false)
        refreshBookmarksPanels()
      },
      ModalityState.nonModal(),
      project.disposed
    )
  }

  private fun refreshBookmarksPanels() {
    forEachPanel { panel ->
      val displayedGroup = panel.getDisplayedGroupOrEmpty()
      if (displayedGroup !is BookmarksGroup) return@forEachPanel

      thisLogger().debug { "BookmarksListener refreshing ${panel.file.name}" } // NON-NLS
      panel.refreshPane(refresh = true, newGroup = displayedGroup)
    }
  }

  /** Refresh all panels. */
  fun refresh() = forEachPanel { it.refreshPane(refresh = true, newGroup = null) }

  private inline fun forEachPanel(action: (EditorGroupPanel) -> Unit) {
    for (editor in FileEditorManager.getInstance(project).allEditors) {
      editor.getUserData(EditorGroupPanel.EDITOR_PANEL)?.let(action)
    }
  }

  override fun dispose() = Unit

  companion object {
    fun getInstance(project: Project): PanelRefresher = project.service()
  }
}
