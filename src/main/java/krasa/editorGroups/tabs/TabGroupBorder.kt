package krasa.editorGroups.tabs

import com.intellij.util.ui.JBUI
import java.awt.Color
import java.awt.Component
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.Insets
import java.awt.RenderingHints
import java.awt.geom.RoundRectangle2D
import javax.swing.border.Border

/** Position of a tab inside its Tab Group, used to draw rounded caps. */
enum class TabGroupPosition { START, MIDDLE, END }

/**
 * Paints a colored bar along the bottom of a tab, with rounded ends on the
 * first and last tab of a Tab Group, so the group reads as one bracket.
 * Insets and the rest of the painting are delegated to [original].
 */
class TabGroupBorder(
  val original: Border?,
  private val color: Color,
  private val position: TabGroupPosition
) : Border {
  private val thickness get() = JBUI.scale(BAR_HEIGHT)

  override fun paintBorder(c: Component, g: Graphics, x: Int, y: Int, width: Int, height: Int) {
    original?.paintBorder(c, g, x, y, width, height)

    val g2 = g.create() as Graphics2D
    try {
      g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
      g2.color = color

      val round = thickness.toDouble()
      val left = if (position == TabGroupPosition.START) x + JBUI.scale(GAP) else x
      val right = if (position == TabGroupPosition.END) x + width - JBUI.scale(GAP) else x + width
      val top = y + height - thickness
      val barWidth = right - left

      val shape = RoundRectangle2D.Double(left.toDouble(), top.toDouble(), barWidth.toDouble(), round, round, round)
      g2.fill(shape)

      // Square off the ends that continue into a neighbouring tab.
      if (position == TabGroupPosition.MIDDLE || position == TabGroupPosition.END) {
        g2.fillRect(left, top, thickness, thickness)
      }
      if (position == TabGroupPosition.MIDDLE || position == TabGroupPosition.START) {
        g2.fillRect(right - thickness, top, thickness, thickness)
      }
    } finally {
      g2.dispose()
    }
  }

  override fun getBorderInsets(c: Component): Insets = original?.getBorderInsets(c) ?: JBUI.emptyInsets()

  override fun isBorderOpaque(): Boolean = false

  private companion object {
    const val BAR_HEIGHT = 3
    const val GAP = 2
  }
}
