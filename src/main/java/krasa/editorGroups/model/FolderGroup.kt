package krasa.editorGroups.model

import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.testFramework.LightVirtualFile
import krasa.editorGroups.icons.EditorGroupsIcons
import krasa.editorGroups.messages.EditorGroupsBundle.message
import javax.swing.Icon

class FolderGroup(
  private val folder: VirtualFile?,
  links: List<Link>
) : AutoGroup(links) {
  override var isValid: Boolean = false
    get() = folder != null && (DIRECTORY_INSTANCE == folder || folder.isDirectory)

  override val id: String = DIRECTORY
  override val title: String = DIRECTORY

  override fun icon(): Icon = EditorGroupsIcons.folder

  override fun getPresentableTitle(project: Project, presentableNameForUI: String, showSize: Boolean): String = message("current.folder")

  override fun getTabTitle(project: Project, presentableNameForUI: String): String = presentableNameForUI

  override fun toString(): String = "FolderGroup{links=${links.size}, stub='$isStub'}"

  companion object {
    val DIRECTORY_INSTANCE: LightVirtualFile = LightVirtualFile("DIRECTORY_INSTANCE")
    val INSTANCE: FolderGroup = FolderGroup(DIRECTORY_INSTANCE, emptyList())
  }
}
