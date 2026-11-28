package krasa.editorGroups.tabs2.impl.painter

import com.intellij.openapi.rd.fill2DRect
import com.intellij.openapi.rd.fill2DRoundRect
import com.intellij.openapi.rd.paint2DLine
import com.intellij.ui.ColorUtil
import com.intellij.ui.paint.LinePainter2D
import krasa.editorGroups.tabs2.EditorGroupsTabsPosition
import krasa.editorGroups.tabs2.impl.themes.EditorGroupDefaultTabTheme
import krasa.editorGroups.tabs2.impl.themes.EditorGroupTabTheme
import java.awt.Color
import java.awt.Graphics2D
import java.awt.Point
import java.awt.Rectangle

/** A regular tab painter that uses a [EditorGroupTabTheme] to paint the tabs. */
open class EditorGroupsDefaultTabPainter(private val theme: EditorGroupTabTheme = EditorGroupDefaultTabTheme()) : EditorGroupsTabPainter {
  override fun getTabTheme(): EditorGroupTabTheme = theme

  override fun getBackgroundColor(): Color = theme.background

  @Suppress("detekt:CyclomaticComplexMethod", "detekt:NestedBlockDepth") // NON-NLS
  override fun getCustomBackground(selected: Boolean, active: Boolean, hovered: Boolean): Color? {
    var bg: Color? = null

    when {
      !selected -> {
        if (hovered) {
          bg = when {
            active -> theme.hoverBackground
            else   -> theme.hoverInactiveBackground
          }
        }
      }

      else      -> {
        // The selected tab or selected inactive
        bg = when {
          active -> theme.underlinedTabBackground
          else   -> theme.underlinedTabInactiveBackground
        }

        // If it's hovered, blend the background with the hover color
        if (hovered) {
          when {
            active -> theme.hoverSelectedBackground
            else   -> theme.hoverSelectedInactiveBackground
          }.let { hover ->
            bg = bg?.let { ColorUtil.alphaBlending(hover, it) } ?: hover
          }
        }

        // Or, return the background
        bg = bg ?: theme.background
      }
    }

    return bg
  }

  override fun fillBackground(g: Graphics2D, rect: Rectangle) {
    theme.background.let { g.fill2DRect(rect, it) }
  }

  override fun paintTab(
    position: EditorGroupsTabsPosition,
    g: Graphics2D,
    rect: Rectangle,
    borderThickness: Int,
    active: Boolean,
    hovered: Boolean
  ) {
    getCustomBackground(
      selected = false,
      active = active,
      hovered = hovered
    )?.let { g.fill2DRect(rect, it) }
  }

  override fun paintSelectedTab(
    position: EditorGroupsTabsPosition,
    g: Graphics2D,
    rect: Rectangle,
    borderThickness: Int,
    active: Boolean,
    hovered: Boolean
  ) {
    getCustomBackground(
      selected = true,
      active = active,
      hovered = hovered
    )?.let { g.fill2DRect(rect, it) }

    paintUnderline(
      position = position,
      rect = rect,
      borderThickness = borderThickness,
      g = g,
      active = active
    )
  }

  override fun paintUnderline(position: EditorGroupsTabsPosition, rect: Rectangle, borderThickness: Int, g: Graphics2D, active: Boolean) {
    val underline = underlineRectangle(position, rect, theme.underlineHeight)
    val arc = theme.underlineArc
    val color = if (active) theme.underlineColor else theme.inactiveUnderlineColor
    when {
      arc > 0 -> g.fill2DRoundRect(underline, arc.toDouble(), color)
      else    -> g.fill2DRect(underline, color)
    }
  }

  override fun paintBorderLine(g: Graphics2D, thickness: Int, from: Point, to: Point): Unit =
    g.paint2DLine(from, to, LinePainter2D.StrokeType.INSIDE, thickness.toDouble(), theme.borderColor)

  private fun underlineRectangle(position: EditorGroupsTabsPosition, rect: Rectangle, thickness: Int): Rectangle = when (position) {
    EditorGroupsTabsPosition.BOTTOM -> Rectangle(rect.x, rect.y, rect.width, thickness)
    else                            -> Rectangle(rect.x, rect.y + rect.height - thickness, rect.width, thickness)
  }
}