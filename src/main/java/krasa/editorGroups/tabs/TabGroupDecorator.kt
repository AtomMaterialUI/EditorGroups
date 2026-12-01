package krasa.editorGroups.tabs

import com.intellij.openapi.Disposable
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.fileEditor.ex.FileEditorManagerEx
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.diagnostic.thisLogger
import com.intellij.openapi.progress.ProcessCanceledException
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.ui.tabs.JBTabsEx
import com.intellij.ui.tabs.TabInfo
import com.intellij.ui.tabs.TabsListener
import com.intellij.util.concurrency.annotations.RequiresBlockingContext
import krasa.editorGroups.index.LastGroupCache
import krasa.editorGroups.model.BookmarksGroup
import krasa.editorGroups.model.EditorGroup
import krasa.editorGroups.model.RegexGroup
import krasa.editorGroups.services.AutoGroupProvider
import krasa.editorGroups.services.ExternalGroupProvider
import krasa.editorGroups.services.RegexGroupProvider
import krasa.editorGroups.services.TabGroupColors
import krasa.editorGroups.settings.EditorGroupsSettings
import krasa.editorGroups.support.getNameWithoutTypeAndExt
import java.util.*
import javax.swing.JComponent

@Service(Service.Level.PROJECT)
class TabGroupDecorator(private val project: Project) : Disposable {
  /** Keep keys per tab strip. */
  private val groupKeys = WeakHashMap<JBTabsEx, Map<String, String>>()

  /** Keep listeners per tab strip. */
  private val listening = WeakHashMap<JBTabsEx, Boolean>()

  /** Keep autoreorder state per tab strip. */
  private val auto = WeakHashMap<JBTabsEx, Boolean>()

  /** Keep the grouping mode per tab strip. */
  private val modes = WeakHashMap<JBTabsEx, TabGroupMode>()

  init {
    // Redraw or clear the decorations when the settings change
    ApplicationManager.getApplication().messageBus.connect(this)
      .subscribe(EditorGroupsSettings.TOPIC, object : EditorGroupsSettings.SettingsNotifier {
        override fun configChanged(config: EditorGroupsSettings) = onSettingsChanged()
      })
  }

  private fun onSettingsChanged() {
    ApplicationManager.getApplication().invokeLater({
      val enabled = EditorGroupsSettings.instance.isAutoGroupTabs
      FileEditorManagerEx.getInstanceEx(project).windows.forEach { window ->
        val tabs = window.tabbedPane.tabs as? JBTabsEx ?: return@forEach

        when {
          // Auto grouping was switched off: remove the automatic decorations
          !enabled && auto[tabs] == true -> clear(tabs)
          // Auto grouping was switched on: group the tabs now
          enabled && auto[tabs] != true && groupKeys[tabs] == null -> autoGroup(tabs, sort = true)
          else -> reapply(tabs)
        }
      }
    }, project.disposed)
  }

  /** Returns the grouping mode of a tab strip. */
  fun getMode(tabs: JBTabsEx): TabGroupMode = modes[tabs] ?: TabGroupMode.PARENT_FOLDER

  /** Switches the grouping mode of a tab strip and regroups it. */
  fun setMode(tabs: JBTabsEx, mode: TabGroupMode) {
    modes[tabs] = mode
    autoGroup(tabs, sort = true)
  }

  /** Apply decoration to a tab strip. */
  fun apply(tabs: JBTabsEx, keys: Map<String, String>) {
    auto.remove(tabs)
    groupKeys[tabs] = keys
    listen(tabs)
    reapply(tabs)
  }

  /** Removes the decoration and restores the original borders. */
  fun clear(tabs: JBTabsEx) {
    auto.remove(tabs)
    groupKeys.remove(tabs)
    reapply(tabs)
  }

  /** Start autogroup on a tab strip. */
  fun autoGroup(tabs: JBTabsEx, sort: Boolean) {
    auto[tabs] = true
    listen(tabs)

    if (sort) {
      sortByFolder(tabs)
    }
    refreshAuto(tabs)
  }

  /** Maps the path of each open file to its key in the current mode. */
  private fun getFolderKeys(tabs: JBTabsEx): Map<String, String> {
    // Parent folder mode keeps the folder group lookup
    if (getMode(tabs) != TabGroupMode.PARENT_FOLDER) {
      return getModeKeys(tabs, getMode(tabs))
    }

    val files = tabs.tabs.mapNotNull { it.`object` as? VirtualFile }
    val provider = AutoGroupProvider.getInstance(project)
    val groups = HashMap<String, EditorGroup?>()

    val keyOf = HashMap<String, String>()
    files.forEach { file ->
      val parent = file.parent ?: return@forEach
      try {
        // Only group files that are linked to the same parent folder group; files in different groups are not grouped together.
        val group = groups.getOrPut(parent.path) { provider.getFolderGroup(file) } ?: return@forEach
        if (group.containsLink(project, file)) {
          keyOf[file.path] = parent.path
        }
      } catch (e: ProcessCanceledException) {
        throw e
      } catch (e: Exception) {
        thisLogger().debug("Cannot resolve the folder group of ${file.path}", e)
      }
    }

    // Only keep groups that have two or more files in the tab strip
    val sizes = keyOf.values.groupingBy { it }.eachCount()
    return keyOf.filterValues { (sizes[it] ?: 0) >= 2 }
  }

  /** Maps the path of each open file to a key for the non-folder modes; keys shared by fewer than two tabs are dropped. */
  private fun getModeKeys(tabs: JBTabsEx, mode: TabGroupMode): Map<String, String> {
    val keyOf = HashMap<String, String>()
    tabs.tabs.mapNotNull { it.`object` as? VirtualFile }.forEach { file ->
      try {
        val key = when (mode) {
          TabGroupMode.SAME_NAME    -> file.nameWithoutExtension
          TabGroupMode.LOGICAL_NAME -> getNameWithoutTypeAndExt(file.name).toString()
          TabGroupMode.REGEX        -> getRegexKey(file)
          TabGroupMode.BOOKMARK     -> getBookmarkKey(file)
          else                      -> null
        }

        if (!key.isNullOrEmpty()) {
          keyOf[file.path] = key
        }
      } catch (e: ProcessCanceledException) {
        throw e
      } catch (e: Exception) {
        thisLogger().debug("Cannot resolve the group of ${file.path}", e)
      }
    }

    val sizes = keyOf.values.groupingBy { it }.eachCount()
    return keyOf.filterValues { (sizes[it] ?: 0) >= 2 }
  }

  /** Regex group last displayed for the file, else the first matching one. */
  private fun getRegexKey(file: VirtualFile): String? {
    val displayed = LastGroupCache.getInstance(project)
      .getLastEditorGroup(file, file.path, includeAutoGroups = false, includeFavorites = true, stub = false)

    return when {
      displayed is RegexGroup -> displayed.id
      else                    -> RegexGroupProvider.getInstance(project).findFirstMatchingRegexGroup(file).takeIf { it.isValid }?.id
    }
  }

  /** Bookmark group last displayed for the file, else the first one containing it. */
  private fun getBookmarkKey(file: VirtualFile): String? {
    val displayed = LastGroupCache.getInstance(project)
      .getLastEditorGroup(file, file.path, includeAutoGroups = false, includeFavorites = true, stub = false)

    return when {
      displayed is BookmarksGroup -> displayed.id
      else                        -> ExternalGroupProvider.getInstance(project).findGroups(file).firstOrNull()?.id
    }
  }

  private fun sortByFolder(tabs: JBTabsEx) {
    try {
      val infos = tabs.tabs
      val folderKeys = getFolderKeys(tabs)

      val keyOf = { info: TabInfo ->
        (info.`object` as? VirtualFile)?.let { folderKeys[it.path] ?: it.path } ?: ("\uFFFF" + info.text)
      }

      val firstIndex = HashMap<String, Int>()
      infos.forEachIndexed { i, info -> firstIndex.putIfAbsent(keyOf(info), i) }

      val order = infos.withIndex().associate { it.value to it.index }

      // Sort by indexed tabs, then the usual order for non indexed
      tabs.sortTabs(compareBy<TabInfo> { firstIndex[keyOf(it)] ?: 0 }
        .thenBy { order[it] ?: 0 })
    } catch (e: Throwable) {
      thisLogger().debug("Cannot sort tabs by folder", e)
    }
  }

  private fun refreshAuto(tabs: JBTabsEx) {
    val keys = getFolderKeys(tabs)
    groupKeys[tabs] = keys

    // Colors are shared by all windows, so assign over the union of known windows.
    val all = HashMap<String, String>()
    groupKeys.forEach { (_, k) -> all.putAll(k) }

    TabGroupColors.getInstance(project).assignColors(all)
    reapply(tabs)
  }

  /** Add listeners for reapplying the decorations. */
  private fun listen(tabs: JBTabsEx) {
    if (listening.put(tabs, true) != null) return

    try {
      tabs.addListener(object : TabsListener {
        override fun tabsMoved() = scheduleReapply(tabs)

        override fun tabRemoved(tabToRemove: TabInfo) = scheduleReapply(tabs)

        override fun selectionChanged(oldSelection: TabInfo?, newSelection: TabInfo?) = scheduleReapply(tabs)
      }, this)
    } catch (e: Throwable) {
      thisLogger().debug("Cannot listen to tab changes", e)
    }
  }

  @RequiresBlockingContext
  private fun scheduleReapply(tabs: JBTabsEx) {
    ApplicationManager.getApplication().invokeLater({
      when {
        auto.containsKey(tabs) -> refreshAuto(tabs)
        else                   -> reapply(tabs)
      }
    }, project.disposed)
  }

  private fun reapply(tabs: JBTabsEx) {
    try {
      val keys = groupKeys[tabs] ?: emptyMap()
      // Style chosen in the settings
      val style = TabGroupStyle.fromName(EditorGroupsSettings.instance.tabGroupStyle)
      val tabGroupColors = TabGroupColors.getInstance(project)
      val infos = tabs.tabs
      val tabKeys = infos.map { info -> (info.`object` as? VirtualFile)?.path?.let { keys[it] } }

      infos.forEachIndexed { index, info ->
        val label = tabs.getTabLabel(info) as? JComponent ?: return@forEachIndexed
        val originalBorder = when (val current = label.border) {
          is TabGroupBorder -> current.original
          else              -> current
        }

        val key = tabKeys[index]
        val color = (info.`object` as? VirtualFile)?.path?.let { tabGroupColors.getColor(it) }
        // Get the position of the tab (start, middle or end of the group)
        val position = key?.let { position(tabKeys, index, it) }

        label.border = when {
          key == null || color == null || position == null -> originalBorder
          else                                             -> TabGroupBorder(originalBorder, color, position, style)
        }
        label.repaint()
      }
    } catch (e: Throwable) {
      thisLogger().debug("Cannot decorate tab groups", e)
    }
  }

  /**
   * Position in the run of adjacent tabs sharing [key]; null when the tab
   * has no neighbour in its group.
   */
  private fun position(tabKeys: List<String?>, index: Int, key: String): TabGroupPosition? {
    val hasPrevious = index > 0 && tabKeys[index - 1] == key
    val hasNext = index < tabKeys.lastIndex && tabKeys[index + 1] == key

    return when {
      hasPrevious && hasNext -> TabGroupPosition.MIDDLE
      hasNext                -> TabGroupPosition.START
      hasPrevious            -> TabGroupPosition.END
      else                   -> null
    }
  }

  override fun dispose() {
    groupKeys.clear()
    listening.clear()
  }

  companion object {
    fun getInstance(project: Project): TabGroupDecorator = project.service()
  }
}
