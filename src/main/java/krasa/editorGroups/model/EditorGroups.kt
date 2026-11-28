package krasa.editorGroups.model

import com.intellij.openapi.project.Project
import krasa.editorGroups.icons.EditorGroupsIcons
import krasa.editorGroups.messages.EditorGroupsBundle.message
import java.util.concurrent.ConcurrentHashMap
import javax.swing.Icon

class EditorGroups : EditorGroup, GroupsHolder {

  private val groupsMap: MutableMap<String, EditorGroup> = ConcurrentHashMap()

  override val id: String
    get() = ID

  override val switchDescription: String
    get() = message("owner.0", ownerPath)

  override val title: String = ""

  override val isValid: Boolean = true

  override val isCustom: Boolean = true

  override val groups: Collection<EditorGroup>
    get() = groupsMap.values

  constructor()

  /** no filtering by type */
  constructor(editorGroups: List<EditorGroup>) {
    editorGroups.forEach { addGroup(it) }
  }

  /** no filtering by type */
  constructor(result: EditorGroup, editorGroups: List<EditorGroup>) {
    addGroup(result)
    editorGroups.forEach { group -> addGroup(group) }
  }

  private fun addGroup(group: EditorGroup) {
    when (group) {
      is GroupsHolder -> group.groups.toList().associateByTo(groupsMap, EditorGroup::id)

      else            -> groupsMap[group.id] = group
    }
  }

  fun add(editorGroup: EditorGroup) {
    when (editorGroup) {
      is AutoGroup      -> return
      is EditorGroups   -> return
      is BookmarksGroup -> return
      else              -> addGroup(editorGroup)
    }
  }

  fun remove(editorGroup: EditorGroup) {
    groupsMap.remove(editorGroup.id)
  }

  override fun icon(): Icon = EditorGroupsIcons.groupBy

  override fun invalidate(): Unit = Unit

  override fun size(project: Project): Int = groupsMap.size

  override fun getLinks(project: Project): List<Link> = emptyList()

  override fun isOwner(ownerPath: String): Boolean = false

  override fun toString(): String = "EditorGroups{map=$groupsMap}"

  companion object {
    const val ID: String = "EDITOR_GROUPS"
  }
}