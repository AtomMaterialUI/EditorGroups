package krasa.editorGroups.model

import com.intellij.openapi.project.Project
import krasa.editorGroups.icons.EditorGroupsIcons
import krasa.editorGroups.messages.EditorGroupsBundle.message
import javax.swing.Icon

/** Find files that have the same feature (e.g. test.service|controller). */
class SameFeatureGroup(
  private val fileNameWithoutExtension: String,
  links: List<Link>
) : AutoGroup(links) {
  override val id: String = SAME_FEATURE
  override val title: String = SAME_FEATURE

  override fun icon(): Icon = EditorGroupsIcons.feature

  override fun getPresentableTitle(project: Project, presentableNameForUI: String, showSize: Boolean): String =
    message("by.same.logical.name")

  override fun getTabTitle(project: Project, presentableNameForUI: String): String = presentableNameForUI

  override fun toString(): String =
    "SameFeatureGroup{fileNameWithoutExtension='$fileNameWithoutExtension', links=$links, valid=$isValid, stub='$isStub'}"

  companion object {
    val INSTANCE: SameFeatureGroup = SameFeatureGroup(
      fileNameWithoutExtension = "SAME_FEATURE_INSTANCE",
      links = emptyList(),
    )
  }
}
