package krasa.editorGroups.services

import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.project.Project
import com.intellij.ui.JBColor
import java.awt.Color
import java.util.concurrent.ConcurrentHashMap

/** Holds the color tint of each open Tab Group, keyed by file path. In-memory only. */
@Service(Service.Level.PROJECT)
class TabGroupColors {
  private val colors: MutableMap<String, Color> = ConcurrentHashMap()

  /** Replaces the tints; [groupKeys] maps a file path to its Tab Group key (only files in a Tab Group). */
  fun assign(groupKeys: Map<String, String>) {
    colors.clear()
    val colorOfGroup = HashMap<String, Color>()
    groupKeys.forEach { (path, key) ->
      colors[path] = colorOfGroup.getOrPut(key) { PALETTE[colorOfGroup.size % PALETTE.size] }
    }
  }

  fun getColor(path: String): Color? = colors[path]

  fun paths(): Set<String> = colors.keys.toSet()

  fun clear() = colors.clear()

  companion object {
    private val PALETTE = listOf(
      JBColor(Color(0xD6E4FF), Color(0x2F4468)),
      JBColor(Color(0xD9F2D9), Color(0x2F5A33)),
      JBColor(Color(0xFFE8CC), Color(0x6B4A22)),
      JBColor(Color(0xF3D9F5), Color(0x5A2F63)),
      JBColor(Color(0xFFD9D9), Color(0x6B2F2F)),
      JBColor(Color(0xD9F2F2), Color(0x2F5A5A)),
      JBColor(Color(0xF5F2CC), Color(0x5A5628))
    )

    fun getInstance(project: Project): TabGroupColors = project.service()
  }
}
