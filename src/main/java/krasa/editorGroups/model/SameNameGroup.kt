package krasa.editorGroups.model

import com.intellij.openapi.project.Project
import krasa.editorGroups.icons.EditorGroupsIcons
import krasa.editorGroups.messages.EditorGroupsBundle.message
import javax.swing.Icon

/** Find files that have the same name. */
class SameNameGroup(
  private val fileNameWithoutExtension: String,
  links: List<Link>
) : AutoGroup(links) {
  override val id: String = SAME_FILE_NAME
  override val title: String = SAME_FILE_NAME

  override fun icon(): Icon = EditorGroupsIcons.copy

  override fun getPresentableTitle(project: Project, presentableNameForUI: String, showSize: Boolean): String = message("by.same.file.name")

  override fun getTabTitle(project: Project, presentableNameForUI: String): String = presentableNameForUI

  override fun toString(): String =
    "SameNameGroup{fileNameWithoutExtension='$fileNameWithoutExtension', links=$links, valid=$isValid, stub='$isStub'}"

  companion object {
    val INSTANCE: SameNameGroup = SameNameGroup(
      fileNameWithoutExtension = "SAME_NAME_INSTANCE",
      links = emptyList(),
    )
  }
}
