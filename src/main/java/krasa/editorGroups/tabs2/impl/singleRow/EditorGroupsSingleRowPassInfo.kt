package krasa.editorGroups.tabs2.impl.singleRow

import krasa.editorGroups.tabs2.impl.KrTabsImpl
import krasa.editorGroups.tabs2.label.EditorGroupTabInfo
import java.awt.Dimension
import java.awt.Insets
import java.awt.Rectangle
import java.lang.ref.WeakReference
import javax.swing.JComponent

class EditorGroupsSingleRowPassInfo(
  layout: EditorGroupsSingleRowLayout,
  visibleTabInfos: MutableList<EditorGroupTabInfo>
) : EditorGroupsLayoutPassInfo(visibleTabInfos) {
  private val tabs: KrTabsImpl = layout.tabs

  val layoutSize: Dimension = tabs.size

  var position: Int = 0

  override var requiredLength: Int = 0

  var toFitLength: Int = 0

  val toLayout: MutableList<EditorGroupTabInfo> = mutableListOf()

  val entryPointAxisSize: Int = layout.strategy.entryPointAxisSize

  val moreRectAxisSize: Int = layout.strategy.moreRectAxisSize

  var insets: Insets = Insets(0, 0, 0, 0)

  var component: WeakReference<JComponent?>? = null

  var tabRectangle: Rectangle? = null

  override val headerRectangle: Rectangle?
    get() = tabRectangle?.clone() as? Rectangle

  override val scrollExtent: Int
    get() = when {
      !moreRect.isEmpty       -> moreRect.x - tabs.actionsInsets.left
      !entryPointRect.isEmpty -> entryPointRect.x - tabs.actionsInsets.left
      else                    -> layoutSize.width
    }
}