package krasa.editorGroups.services

import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.project.Project
import com.intellij.ui.JBColor
import java.awt.Color
import java.util.concurrent.ConcurrentHashMap

/**
 * Holds the decoration color of each open Tab Group, keyed by file path.
 * In-memory only.
 */
@Service(Service.Level.PROJECT)
class TabGroupColors {
  private val colors: MutableMap<String, Color> = ConcurrentHashMap()

  /**
   * Replaces the colors; [groupKeys] maps a file path to its Tab Group key
   * (only files in a Tab Group).
   */
  fun assignColors(groupKeys: Map<String, String>) {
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
      JBColor(Color(0xA8C8FF), Color(0x35588F)),
      JBColor(Color(0xA8E0A8), Color(0x2F7A38)),
      JBColor(Color(0xFFCF9A), Color(0x8F5E1F)),
      JBColor(Color(0xE3A8EB), Color(0x7A3590)),
      JBColor(Color(0xFFA8A8), Color(0x8F3535)),
      JBColor(Color(0xA8E0E0), Color(0x2F7A7A)),
      JBColor(Color(0xEDE48F), Color(0x7A7228))
    )

    fun getInstance(project: Project): TabGroupColors = project.service()
  }
}
