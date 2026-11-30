package krasa.editorGroups.tabs2.impl.rounded

import com.intellij.ui.ColorUtil
import com.intellij.util.ui.JBInsets
import krasa.editorGroups.tabs2.EditorGroupsTabsPosition
import krasa.editorGroups.tabs2.impl.painter.EditorGroupsTabPainter
import krasa.editorGroups.tabs2.impl.themes.EditorGroupCustomTabTheme
import krasa.editorGroups.tabs2.impl.themes.EditorGroupTabTheme
import java.awt.*
import java.awt.geom.RoundRectangle2D

internal open class RoundedTabPainter : EditorGroupsTabPainter {
  private val theme = EditorGroupCustomTabTheme()

  private fun getColors(selected: Boolean, hovered: Boolean): Pair<Color?, Color?> = when {
    selected -> theme.underlinedTabBackground to theme.underlinedTabBorderColor
    hovered  -> theme.hoverBackground to theme.hoverBorderColor
    else     -> theme.background to theme.background
  }

  override val tabTheme: EditorGroupTabTheme
    get() = theme

  override val backgroundColor: Color
    get() = theme.background

  override fun paintBorderLine(g: Graphics2D, thickness: Int, from: Point, to: Point) {
    // do nothing
  }

  override fun fillBackground(g: Graphics2D, rect: Rectangle) {
    g.color = theme.background
    g.fillRect(rect.x, rect.y, rect.width, rect.height)
  }

  override fun paintTab(
    position: EditorGroupsTabsPosition,
    g: Graphics2D,
    rect: Rectangle,
    borderThickness: Int,
    hovered: Boolean
  ) {
    paintTab(
      g = g,
      rect = rect,
      selected = false,
      hovered = hovered
    )
  }

  override fun paintSelectedTab(
    position: EditorGroupsTabsPosition,
    g: Graphics2D,
    rect: Rectangle,
    borderThickness: Int,
    hovered: Boolean
  ) {
    paintTab(
      g = g,
      rect = rect,
      selected = true,
      hovered = hovered
    )
  }

  override fun paintUnderline(
    position: EditorGroupsTabsPosition,
    rect: Rectangle,
    borderThickness: Int,
    g: Graphics2D
  ) {
    // do nothing
  }

  fun paintTab(
    g: Graphics2D,
    rect: Rectangle,
    selected: Boolean,
    hovered: Boolean
  ) {
    val arc = theme.roundTabArc.toFloat()
    // Remove insets from rect
    JBInsets.removeFrom(rect, JBInsets.create(2, 1))

    val shape = RoundRectangle2D.Float(
      rect.x.toFloat(),
      rect.y.toFloat(),
      rect.width.toFloat(),
      rect.height.toFloat(),
      arc,
      arc
    )

    val (fill, draw) = getColors(
      selected = selected,
      hovered = hovered
    )

    if (fill != null && hovered) {
      // Paint rounded tab
      g.color = fill
      g.fill(shape)
    } else if (fill != null) {
      g.color = ColorUtil.withAlpha(fill, theme.roundTabOpacity.toDouble())
      g.fill(shape)
    }

    if (draw != null) {
      // Paint rounded border
      g.color = draw
      g.stroke = BasicStroke(theme.roundTabBorderWidth)
      g.draw(shape)
    }
  }
}