package krasa.editorGroups.tabs2.impl.singleRow

import krasa.editorGroups.tabs2.label.EditorGroupTabInfo
import java.awt.Rectangle

abstract class EditorGroupsLayoutPassInfo protected constructor(
  val visibleTabInfos: MutableList<EditorGroupTabInfo>
) {
  var entryPointRect: Rectangle = Rectangle()

  var moreRect: Rectangle = Rectangle()

  abstract val headerRectangle: Rectangle?

  abstract val requiredLength: Int

  abstract val scrollExtent: Int
}
