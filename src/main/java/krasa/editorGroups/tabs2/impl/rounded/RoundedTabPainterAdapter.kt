package krasa.editorGroups.tabs2.impl.rounded

import com.intellij.util.ui.GraphicsUtil
import com.intellij.util.ui.JBInsets
import krasa.editorGroups.settings.EditorGroupsSettings
import krasa.editorGroups.tabs2.impl.KrTabsImpl
import krasa.editorGroups.tabs2.impl.painter.EditorGroupsDefaultTabPainterAdapter
import krasa.editorGroups.tabs2.impl.painter.EditorGroupsTabPainter
import krasa.editorGroups.tabs2.impl.painter.EditorGroupsTabPainterAdapter
import krasa.editorGroups.tabs2.label.EditorGroupTabLabel
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.Rectangle

class RoundedTabPainterAdapter : EditorGroupsTabPainterAdapter {
  private val editorAdapter = EditorGroupsDefaultTabPainterAdapter()

  val isEnabled: Boolean
    get() = EditorGroupsSettings.instance.isRoundedTabs

  private val roundedPainter = RoundedTabPainter()

  override val tabPainter: EditorGroupsTabPainter
    get() = if (isEnabled) roundedPainter else editorAdapter.tabPainter

  override val firstTabOffset: Int
    get() = if (isEnabled) ROUNDED_FIRST_TAB_OFFSET else editorAdapter.firstTabOffset

  override fun paintBackground(
    label: EditorGroupTabLabel,
    g: Graphics,
    tabs: KrTabsImpl
  ) {
    if (!isEnabled) {
      editorAdapter.paintBackground(label, g, tabs)
      return
    }

    val info = label.info
    val isSelected = info == tabs.selectedInfo
    val isHovered = tabs.isHoveredTab(label)

    val rect = Rectangle(label.size)
    val g2d = g.create() as Graphics2D

    try {
      GraphicsUtil.setupAAPainting(g2d)
      roundedPainter.fillBackground(g2d, rect)

      val accentedRect = Rectangle(rect)
      JBInsets.removeFrom(accentedRect, JBInsets(5, 3, 5, 3))

      roundedPainter.paintTab(
        g = g2d,
        rect = accentedRect,
        selected = isSelected,
        hovered = isHovered
      )
    } finally {
      g2d.dispose()
    }
  }

  private companion object {
    const val ROUNDED_FIRST_TAB_OFFSET = 5
  }
}
