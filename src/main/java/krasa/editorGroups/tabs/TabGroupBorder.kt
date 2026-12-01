package krasa.editorGroups.tabs

import com.intellij.util.ui.JBUI
import java.awt.*
import java.awt.geom.RoundRectangle2D
import javax.swing.border.Border

/**
 * Position of a tab inside its Tab Group, used to draw the rounded caps of
 * the bubble.
 */
enum class TabGroupPosition { START, MIDDLE, END }

/**
 * Paints a translucent rounded "bubble" behind the tabs of a Tab Group.
 * Each tab paints its slice of one pill that spans the whole group:
 * rounded caps on the first and last tab, open ends between neighbouring
 * tabs. The fill is translucent, so the tab background (e.g. File Colors)
 * stays visible. Insets and the rest of the painting are delegated to
 * [original].
 */
class TabGroupBorder(
  val original: Border?,
  private val color: Color,
  private val position: TabGroupPosition,
  private val style: TabGroupStyle = TabGroupStyle.PILL
) : Border {
  override fun paintBorder(c: Component, g: Graphics, x: Int, y: Int, width: Int, height: Int) {
    original?.paintBorder(c, g, x, y, width, height)

    val g2 = g.create(x, y, width, height) as Graphics2D
    try {
      g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
      g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE)

      val gap = JBUI.scale(GAP).toDouble()
      val inset = JBUI.scale(INSET_V).toDouble()
      val w = width.toDouble()
      val bubbleHeight = height - 2 * inset
      if (bubbleHeight <= 0) {
        return
      }

      // The pill is laid out in this tab's coordinates and extended past the
      // edges that continue into a neighbour; the graphics clip trims it.
      val left = when (position) {
        TabGroupPosition.START -> gap
        else                   -> -w
      }
      val right = when (position) {
        TabGroupPosition.END -> w - gap
        else                 -> 2 * w
      }

      // Underline style draws only a bar along the bottom
      if (style == TabGroupStyle.UNDERLINE) {
        val thickness = JBUI.scale(UNDERLINE_THICKNESS).toDouble()
        g2.color = withAlpha(color, OUTLINE_ALPHA)
        g2.fill(RoundRectangle2D.Double(left, height - thickness, right - left, thickness, thickness, thickness))

        return
      }

      // Corner arc: full height for the pill, small radius for the other shapes
      val arc = when (style) {
        TabGroupStyle.PILL -> bubbleHeight
        else               -> JBUI.scale(CORNER_ARC).toDouble()
      }
      val shape = RoundRectangle2D.Double(
        left + 0.5,
        inset + 0.5,
        right - left - 1.0,
        bubbleHeight - 1.0,
        arc,
        arc
      )

      // Border style has no fill, only the outline
      if (style != TabGroupStyle.BORDER) {
        g2.color = withAlpha(color, FILL_ALPHA)
        g2.fill(shape)
      }

      g2.stroke = BasicStroke(JBUI.scale(1).toFloat())
      g2.color = withAlpha(color, OUTLINE_ALPHA)
      g2.draw(shape)
    } finally {
      g2.dispose()
    }
  }

  override fun getBorderInsets(c: Component): Insets = original?.getBorderInsets(c) ?: JBUI.emptyInsets()

  override fun isBorderOpaque(): Boolean = false

  private fun withAlpha(color: Color, alpha: Int) = Color(color.red, color.green, color.blue, alpha)

  private companion object {
    const val GAP = 2
    const val INSET_V = 3
    const val FILL_ALPHA = 70
    const val OUTLINE_ALPHA = 200
    const val CORNER_ARC = 6
    const val UNDERLINE_THICKNESS = 3
  }
}
