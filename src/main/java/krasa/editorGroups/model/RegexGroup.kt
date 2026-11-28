package krasa.editorGroups.model

import com.intellij.openapi.diagnostic.thisLogger
import com.intellij.openapi.project.Project
import com.intellij.openapi.roots.ProjectRootManager
import com.intellij.openapi.vfs.VirtualFile
import krasa.editorGroups.icons.EditorGroupsIcons
import krasa.editorGroups.messages.EditorGroupsBundle.message
import krasa.editorGroups.settings.EditorGroupsSettings
import java.util.regex.Matcher
import javax.swing.Icon

class RegexGroup(
  regexGroupModel: RegexGroupModel,
  val folder: VirtualFile?,
  links: List<Link>,
  val fileName: String?
) : AutoGroup(links) {

  val regexGroupModel: RegexGroupModel = regexGroupModel.copy()

  override var isStub: Boolean = true

  // The model is a private copy that is never mutated, so the id is computed once
  override val id: String = ID_PREFIX + this.regexGroupModel.serialize()

  override val title: String
    get() = id

  val name: String
    get() = regexGroupModel.myName

  val pattern: String
    get() = regexGroupModel.regexPattern.toString()

  val scope: String
    get() = when (regexGroupModel.myScope) {
      Scope.CURRENT_FOLDER       -> message("scope.currentFolder")
      Scope.INCLUDING_SUBFOLDERS -> message("scope.includeSubfolders")
      Scope.WHOLE_PROJECT        -> message("scope.wholeProject")
    }

  override val switchDescription: String
    get() = scope

  val referenceMatcher: Matcher?
    get() {
      var referenceMatcher: Matcher? = null
      val resultFileName = fileName

      if (resultFileName != null) {
        val pattern = regexGroupModel.regexPattern ?: return null
        referenceMatcher = pattern.matcher(resultFileName)
        val matches = referenceMatcher.matches()
        if (!matches) {
          thisLogger().warn("$resultFileName does not match $regexGroupModel") // NON-NLS
          return null
        }
      }
      return referenceMatcher
    }

  constructor(model: RegexGroupModel, folder: VirtualFile?) : this(model, folder, emptyList<Link>(), null)

  constructor(model: RegexGroupModel, folder: VirtualFile?, fileName: String?) : this(model, folder, emptyList<Link>(), fileName)

  override fun icon(): Icon = regexGroupModel.icon ?: EditorGroupsIcons.regex

  override fun switchTitle(project: Project): String? {
    val doShowSize = EditorGroupsSettings.instance.isShowSize
    val size = size(project)
    val nameForUI = "[$name] - $pattern"

    return when {
      doShowSize -> "$nameForUI ($size)"
      else       -> nameForUI
    }
  }

  override fun isSelected(editorGroup: EditorGroup): Boolean = when (editorGroup) {
    is RegexGroup -> regexGroupModel == editorGroup.regexGroupModel
    else          -> super.isSelected(editorGroup)
  }

  override fun needSmartMode(): Boolean = regexGroupModel.scope == Scope.WHOLE_PROJECT

  override fun equals(other: Any?): Boolean {
    if (this === other) return true
    if (other == null || javaClass != other.javaClass) return false
    if (!super.equals(other)) return false

    val that = other as RegexGroup

    if (regexGroupModel != that.regexGroupModel) return false
    return folder == that.folder
  }

  override fun hashCode(): Int {
    var result = regexGroupModel.hashCode()
    result = 31 * result + folder.hashCode()
    return result
  }

  override fun toString(): String =
    "RegexGroup{model='$regexGroupModel', fileName='$fileName', folderPath='$folder', links=${links.size}, stub='$isStub'}"

  fun getScopes(project: Project): List<VirtualFile?> {
    val paths: MutableList<VirtualFile?> = ArrayList()

    // If we want to find all files of the same regex in the whole project
    if (regexGroupModel.scope == Scope.WHOLE_PROJECT) {
      paths.addAll(ProjectRootManager.getInstance(project).contentRoots)
    } else {
      // Only return current folder
      paths.add(folder)
    }

    return paths
  }

  companion object {
    const val ID_PREFIX: String = "RegexGroup: "
  }
}
