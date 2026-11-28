package krasa.editorGroups.services

import com.intellij.ide.bookmark.BookmarkGroup
import com.intellij.ide.bookmark.BookmarksManager
import com.intellij.ide.bookmark.FileBookmark
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.diagnostic.debug
import com.intellij.openapi.diagnostic.thisLogger
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import krasa.editorGroups.model.BookmarksGroup
import krasa.editorGroups.model.EditorGroup

@Service(Service.Level.PROJECT)
class ExternalGroupProvider(private val project: Project) {
  val defaultBookmarkGroup: BookmarksGroup
    get() {
      val defaultGroup = BookmarksManager.getInstance(project)?.defaultGroup
      return BookmarksGroup(defaultGroup, project)
    }

  val bookmarkGroups: List<BookmarksGroup>
    get() {
      val bookmarksManager = BookmarksManager.getInstance(project)
      val allGroups = bookmarksManager?.groups ?: return emptyList()

      return allGroups
        .map { BookmarksGroup(it, project) }
    }

  /** Get a Bookmark group by its bookmarks name. */
  fun getBookmarkGroup(name: String): EditorGroup {
    val group = BookmarksManager.getInstance(project)?.getGroup(name) ?: return EditorGroup.EMPTY
    return BookmarksGroup(group, project)
  }

  /** Find Bookmark groups that contain the file. */
  fun findGroups(currentFile: VirtualFile): List<BookmarksGroup> {
    val start = System.currentTimeMillis()

    // Only wrap (and load the links of) the groups that actually match
    val bookmarkGroups = BookmarksManager.getInstance(project)?.groups.orEmpty()
      .filter { it.contains(currentFile) }
      .map { BookmarksGroup(it, project) }

    thisLogger().debug { "findGroups ${System.currentTimeMillis() - start}ms" } // NON-NLS

    return bookmarkGroups
  }

  /** Whether a file bookmark points to [file], or to its parent folder. */
  private fun BookmarkGroup.contains(file: VirtualFile): Boolean = getBookmarks().any { bookmark ->
    val bookmarked = (bookmark as? FileBookmark)?.file ?: return@any false
    bookmarked == file || (bookmarked.isDirectory && file.parent == bookmarked)
  }

  companion object {
    fun getInstance(project: Project): ExternalGroupProvider = project.service()
  }
}