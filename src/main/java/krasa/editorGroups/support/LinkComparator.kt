package krasa.editorGroups.support

import com.intellij.ide.util.treeView.FileNameComparator
import krasa.editorGroups.model.Link

object LinkComparator : Comparator<Link> {
  override fun compare(link1: Link, link2: Link): Int = FileNameComparator.getInstance().compare(link1.path, link2.path)
}
