package krasa.editorGroups.tabs

import com.intellij.openapi.Disposable
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.diagnostic.thisLogger
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.ui.tabs.JBTabsEx
import com.intellij.ui.tabs.TabInfo
import com.intellij.ui.tabs.TabsListener
import com.intellij.ui.tabs.impl.JBTabsImpl
import krasa.editorGroups.services.TabGroupColors
import java.util.*

/**
 * Decorates the tab labels of a Tab Group with a [TabGroupBorder], without
 * touching the tab background color (so File Colors keep working).
 * All access to the internal tab label classes is kept here and fails
 * silently.
 */
@Service(Service.Level.PROJECT)
class TabGroupDecorator(private val project: Project) : Disposable {
  private val groupKeys = WeakHashMap<JBTabsEx, Map<String, String>>()
  private val listening = WeakHashMap<JBTabsEx, Boolean>()

  /**
   * Decorates the tabs; [keys] maps a file path to its Tab Group key (only
   * files in a Tab Group).
   */
  fun apply(tabs: JBTabsEx, keys: Map<String, String>) {
    groupKeys[tabs] = keys
    listen(tabs)
    reapply(tabs)
  }

  /** Removes the decoration and restores the original borders. */
  fun clear(tabs: JBTabsEx) {
    groupKeys.remove(tabs)
    reapply(tabs)
  }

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

  private fun scheduleReapply(tabs: JBTabsEx) {
    ApplicationManager.getApplication().invokeLater({ reapply(tabs) }, project.disposed)
  }

  private fun reapply(tabs: JBTabsEx) {
    try {
      val keys = groupKeys[tabs] ?: emptyMap()
      val colors = TabGroupColors.getInstance(project)
      val infos = tabs.tabs
      val tabKeys = infos.map { info -> (info.`object` as? VirtualFile)?.path?.let { keys[it] } }

      infos.forEachIndexed { index, info ->
        val label = (tabs as? JBTabsImpl)?.getTabLabel(info) ?: return@forEachIndexed
        val original = when (val current = label.border) {
          is TabGroupBorder -> current.original
          else              -> current
        }

        val key = tabKeys[index]
        val color = (info.`object` as? VirtualFile)?.path?.let { colors.getColor(it) }
        val position = key?.let { position(tabKeys, index, it) }

        label.border = when {
          key == null || color == null || position == null -> original
          else                                             -> TabGroupBorder(original, color, position)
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
