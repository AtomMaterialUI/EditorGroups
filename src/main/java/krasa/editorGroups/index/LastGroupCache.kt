package krasa.editorGroups.index

import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.diagnostic.debug
import com.intellij.openapi.diagnostic.logger
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import krasa.editorGroups.model.*
import krasa.editorGroups.services.ExternalGroupProvider
import krasa.editorGroups.services.RegexGroupProvider
import krasa.editorGroups.settings.EditorGroupProjectStorage
import krasa.editorGroups.settings.EditorGroupProjectStorage.KeyValuePair
import krasa.editorGroups.settings.EditorGroupsSettings
import java.util.concurrent.ConcurrentHashMap

/** Remembers the last group displayed for each file path, and persists it through [EditorGroupProjectStorage]. */
@Service(Service.Level.PROJECT)
class LastGroupCache(private val project: Project) {

  private val lastGroups: MutableMap<String, String> = ConcurrentHashMap()
  private val config: EditorGroupsSettings
    get() = EditorGroupsSettings.instance
  private val externalGroupProvider: ExternalGroupProvider
    get() = ExternalGroupProvider.getInstance(project)

  val state: EditorGroupProjectStorage.State
    get() {
      val state = EditorGroupProjectStorage.State()
      val autoSameName = config.isAutoSameName
      val autoSameFeature = config.isAutoSameFeature
      val autoFolders = config.isAutoFolders

      for ((key, last) in lastGroups) {
        when {
          autoSameFeature && last == AutoGroup.SAME_FEATURE -> continue
          autoSameName && last == AutoGroup.SAME_FILE_NAME  -> continue
          autoFolders && last == AutoGroup.DIRECTORY        -> continue
        }

        if (state.lastGroup.size >= MAX_HISTORY_SIZE) break

        state.lastGroup.add(KeyValuePair(key, last))
      }
      return state
    }

  /**
   * Retrieves the last editor group based on the provided parameters.
   *
   * @param currentFile The VirtualFile currently open in the editor.
   * @param currentFilePath The path of the current file.
   * @param includeAutoGroups Whether to include auto groups in the result.
   * @param includeFavorites Whether to include favorite groups in the result.
   * @param stub Whether to return a stub group if no other valid group is found.
   * @return The last EditorGroup based on the provided parameters.
   */
  fun getLastEditorGroup(
    currentFile: VirtualFile,
    currentFilePath: String,
    includeAutoGroups: Boolean,
    includeFavorites: Boolean,
    stub: Boolean
  ): EditorGroup {
    var result = EditorGroup.EMPTY
    if (!config.isRememberLastGroup) return result

    val last = lastGroups[currentFilePath] ?: return result

    result = getResultGroup(
      last = last,
      includeAutoGroups = includeAutoGroups,
      includeFavorites = includeFavorites,
      stub = stub,
      currentFile = currentFile
    )

    if (result.isInvalid) {
      result = getMultiGroup(currentFile)
    }

    LOG.debug { "getLastEditorGroup $result" } // NON-NLS

    return result
  }

  private fun getResultGroup(
    last: String,
    includeAutoGroups: Boolean,
    includeFavorites: Boolean,
    stub: Boolean,
    currentFile: VirtualFile
  ): EditorGroup = when {
    includeAutoGroups && config.isAutoSameName && last == AutoGroup.SAME_FILE_NAME  -> SameNameGroup.INSTANCE
    includeAutoGroups && config.isAutoFolders && last == AutoGroup.DIRECTORY        -> FolderGroup.INSTANCE
    includeAutoGroups && config.isAutoSameFeature && last == AutoGroup.SAME_FEATURE -> SameFeatureGroup.INSTANCE
    last == HidePanelGroup.ID                                                       -> HidePanelGroup.INSTANCE

    includeFavorites && last.startsWith(RegexGroup.ID_PREFIX)                       -> {
      val groupName = last.substring(RegexGroup.ID_PREFIX.length)
      RegexGroupProvider.getInstance(project).findRegexGroup(currentFile, groupName)
    }

    includeFavorites && last == BookmarksGroup.ID_PREFIX                            -> externalGroupProvider.defaultBookmarkGroup

    stub                                                                            -> StubGroup()

    else                                                                            -> EditorGroup.EMPTY
  }

  /**
   * Finds all groups associated with the given file.
   *
   * @param currentFile The [VirtualFile] for which groups are to be found.
   */
  fun findGroups(currentFile: VirtualFile): List<EditorGroup> = externalGroupProvider.findGroups(currentFile)

  /**
   * Retrieves the group associated with the given VirtualFile.
   *
   * @param currentFile The [VirtualFile] for which the [EditorGroup] is to be retrieved.
   * @return The [EditorGroup] corresponding to the currentFile. Returns an empty [EditorGroup] if no groups are found.
   */
  fun getMultiGroup(currentFile: VirtualFile): EditorGroup {
    val groups = findGroups(currentFile)

    return when (groups.size) {
      0    -> EditorGroup.EMPTY
      1    -> groups[0]
      else -> EditorGroups(groups)
    }
  }

  fun setLast(currentFile: String, result: EditorGroup) {
    if (!result.isValid || result.isStub) return

    lastGroups[currentFile] = result.id
  }

  fun getLast(currentFilePath: String): String? = lastGroups[currentFilePath]

  fun loadState(state: EditorGroupProjectStorage.State) {
    state.lastGroup.forEach { (key, value) ->
      if (value != null) lastGroups[key] = value
    }
  }

  companion object {
    const val MAX_HISTORY_SIZE: Int = 1000
    private val LOG = logger<LastGroupCache>()

    fun getInstance(project: Project): LastGroupCache = project.service()
  }
}
